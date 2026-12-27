package dev.picbranch.source;

import dev.picbranch.Diagnostics;

import dev.picbranch.core.LocalizedIOException;

import dev.picbranch.R;

import com.hierynomus.mserref.NtStatus;
import com.hierynomus.msdtyp.AccessMask;
import com.hierynomus.msfscc.FileAttributes;
import com.hierynomus.msfscc.fileinformation.FileBasicInformation;
import com.hierynomus.msfscc.fileinformation.FileIdBothDirectoryInformation;
import com.hierynomus.mssmb2.SMB2CreateDisposition;
import com.hierynomus.mssmb2.SMB2CreateOptions;
import com.hierynomus.mssmb2.SMB2ShareAccess;
import com.hierynomus.mssmb2.SMBApiException;
import com.hierynomus.protocol.transport.PacketHandlers;
import com.hierynomus.protocol.transport.PacketReceiver;
import com.hierynomus.protocol.transport.TransportException;
import com.hierynomus.smb.SMBPacketData;
import com.hierynomus.smbj.SMBClient;
import com.hierynomus.smbj.SmbConfig;
import com.hierynomus.smbj.auth.AuthenticationContext;
import com.hierynomus.smbj.connection.Connection;
import com.hierynomus.smbj.share.Directory;
import com.hierynomus.smbj.share.DiskShare;
import com.hierynomus.smbj.share.DiskEntry;
import com.hierynomus.smbj.share.File;
import com.hierynomus.smbj.transport.tcp.direct.DirectTcpTransport;
import dev.picbranch.core.Cancel;
import dev.picbranch.core.Entry;
import dev.picbranch.core.Sink;
import dev.picbranch.core.Source;
import dev.picbranch.core.SourceUnavailableException;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

final class SmbSource implements Source {
    @Override public boolean supportsPhotoMetadata(){return true;}
    private final SmbEndpoint endpoint;
    private final SMBClient client;
    private Connection connection;
    private DiskShare share;
    private boolean closed;
    private volatile boolean unavailable;

    SmbSource(SmbEndpoint endpoint, SmbConfig config) {
        this.endpoint = endpoint;
        this.client = new SMBClient(config);
    }

    static SmbConfig.Builder config() {
        return SmbConfig.builder().withTimeout(12, TimeUnit.SECONDS)
                .withEncryptData(true).withDirectoryLeasingEnabled(false)
                .withTransportLayerFactory((handlers, config) -> {
                    // SMBJ's background reader reports TransportException to pending requests.
                    // Adapt decoder failures at that same boundary before they reach Android's
                    // process-wide uncaught exception handler.
                    PacketReceiver<SMBPacketData<?>> receiver = new PacketReceiver<>() {
                        public void handle(SMBPacketData<?> packet) throws TransportException {
                            try {
                                handlers.getReceiver().handle(packet);
                            } catch (RuntimeException e) {
                                throw new TransportException("Unsupported SMB response");
                            }
                        }
                        public void handleError(Throwable error) { handlers.getReceiver().handleError(error); }
                    };
                    return new DirectTcpTransport<>(config.getSocketFactory(), config.getSoTimeout(),
                            new PacketHandlers<>(handlers.getSerializer(), receiver, handlers.getPacketFactory()));
                });
    }

    @Override public String root() { return ""; }

    private synchronized DiskShare share() throws IOException {
        if (closed || unavailable) throw new SourceUnavailableException(R.string.pb_source_smb_reopen);
        if (share != null) {
            if(connection.isConnected() && share.isConnected())return share;
            unavailable=true;
            throw new SourceUnavailableException(R.string.pb_source_smb_reopen);
        }
        AuthenticationContext auth = new AuthenticationContext(endpoint.username, endpoint.password, endpoint.domain);
        try {
            client.close();
            connection = client.connect(endpoint.host, endpoint.port);
            var session=connection.authenticate(auth);
            requireIdentity(endpoint.username,session.isAnonymous(),session.isGuest());
            share = (DiskShare) session.connectShare(endpoint.share);
            return share;
        } catch (IOException | RuntimeException e) {
            client.close();
            share = null;
            unavailable=true;
            if(e instanceof LocalizedIOException denied)throw denied;
            throw failure(e,true);
        } finally {
            Arrays.fill(auth.getPassword(), '\0'); // DFS is disabled; no delegated session needs these.
        }
    }

    private IOException failure(Exception e) { return failure(e,false); }

    private IOException failure(Exception e,boolean disconnected) {
        Diagnostics.log(disconnected ? Diagnostics.Event.SMB_CONNECT_FAILED : Diagnostics.Event.SMB_IO_FAILED,e);
        if (e instanceof SMBApiException) {
            // Numeric status identifies authentication and permission failures without exposing paths or identities.
            long status = ((SMBApiException) e).getStatusCode();
            String code = Long.toHexString(status);
            return switch ((int) status) {
                case 0xc00000c9, 0xc0000203, 0xc000020c, 0xc000035c -> {unavailable=true;yield new SourceUnavailableException(R.string.pb_source_smb_status,code);}
                default -> disconnected?new SourceUnavailableException(R.string.pb_source_smb_status,code)
                        :new LocalizedIOException(R.string.pb_source_smb_status,code);
            };
        }
        unavailable=true;
        return new SourceUnavailableException(R.string.pb_source_smb_read);
    }

    // A server can map rejected credentials to a guest account on any reconnect.
    static void requireIdentity(String username,boolean anonymous,boolean guest)throws IOException{
        if(!username.isEmpty() && !username.equalsIgnoreCase("guest") && (anonymous || guest))
            throw new LocalizedIOException(R.string.pb_source_folder_permissions);
    }

    void verifyRoot() throws IOException {
        DiskShare disk=share();
        try {
            try(Directory dir=disk.openDirectory(endpoint.remote(root()),EnumSet.of(AccessMask.FILE_LIST_DIRECTORY),
                    null,SMB2ShareAccess.ALL,SMB2CreateDisposition.FILE_OPEN,null)){
                // Force the first QUERY_DIRECTORY. An empty result is also a readable directory.
                dir.iterator().hasNext();
            }
        }catch(RuntimeException failure){throw failure(failure);}
    }

    @Override public void list(String id, Sink sink, Cancel cancel) throws IOException {
        list(id,sink,cancel,null);
    }
    private void list(String id,Sink sink,Cancel cancel,Entry deletingFolder) throws IOException {
        boolean deleting=deletingFolder!=null;
        cancel.check();
        String remote = endpoint.remote(id);
        boolean incomplete = false;
        EnumSet<AccessMask> access=EnumSet.of(AccessMask.FILE_LIST_DIRECTORY);
        if(deleting)access.add(AccessMask.FILE_READ_ATTRIBUTES);
        try (Directory dir = share().openDirectory(remote,access,null,SMB2ShareAccess.ALL,SMB2CreateDisposition.FILE_OPEN,
                deleting?EnumSet.of(SMB2CreateOptions.FILE_OPEN_REPARSE_POINT):null)) {
            if(deleting)checkSelectedEntry(dir,deletingFolder);
            for (FileIdBothDirectoryInformation item : dir) {
                cancel.check();
                String name = item.getFileName();
                if (".".equals(name) || "..".equals(name)) continue;
                if (!SmbEndpoint.validName(name)) {
                    incomplete = true;
                    continue;
                }
                long attrs = item.getFileAttributes();
                boolean directory = (attrs & FileAttributes.FILE_ATTRIBUTE_DIRECTORY.getValue()) != 0;
                if (reparse(attrs)) {
                    // Following a junction can leave the chosen root, or return to an ancestor.
                    incomplete = true;
                    continue;
                }
                String child = id.isEmpty() ? name : id + "/" + name;
                sink.accept(new Entry(child, name, "", directory, item.getEndOfFile(),
                        item.getLastWriteTime().toEpochMillis(),null,null,item.getCreationTime().toEpochMillis(),
                        item.getLastAccessTime().toEpochMillis(),item.getChangeTime().toEpochMillis()));
            }
            cancel.check();
        } catch (RuntimeException e) {
            throw failure(e);
        }
        if (incomplete) throw new LocalizedIOException(R.string.pb_source_smb_unsafe);
    }

    @Override public InputStream open(String id) throws IOException {
        String remote = endpoint.remote(id);
        try {
            File handle = share().openFile(remote, EnumSet.of(AccessMask.FILE_READ_DATA),
                    null, SMB2ShareAccess.ALL, SMB2CreateDisposition.FILE_OPEN, null);
            return new FilterInputStream(handle.getInputStream()) {
                private boolean released;

                @Override public int read() throws IOException {
                    try { return in.read(); } catch (RuntimeException | IOException e) { throw failure(e); }
                }

                @Override public int read(byte[] b, int off, int len) throws IOException {
                    try { return in.read(b, off, len); } catch (RuntimeException | IOException e) { throw failure(e); }
                }

                @Override public long skip(long n) throws IOException {
                    try { return in.skip(n); } catch (RuntimeException | IOException e) { throw failure(e); }
                }

                @Override public void close() throws IOException {
                    if (released) return;
                    released = true;
                    try {
                        try { super.close(); } finally { handle.close(); }
                    } catch (RuntimeException e) { throw failure(e); }
                }
            };
        } catch (RuntimeException e) {
            throw failure(e);
        }
    }

    void readForShare(Entry entry,Sources.ShareRead copy)throws IOException{
        if(!SmbEndpoint.validName(entry.name) || !entry.name.equals(entry.id.substring(entry.id.lastIndexOf('/')+1)))
            throw new LocalizedIOException(R.string.pb_source_selected_item_changed);
        // Query and read one handle so a path swap cannot direct the copy to another file.
        // The parent check uses READ_ATTRIBUTES only. No modification request is issued.
        checkMutableFolder(moveParent(entry.id));
        try(File handle=share().openFile(endpoint.remote(entry.id),
                EnumSet.of(AccessMask.FILE_READ_DATA,AccessMask.FILE_READ_ATTRIBUTES),null,SMB2ShareAccess.ALL,
                SMB2CreateDisposition.FILE_OPEN,EnumSet.of(SMB2CreateOptions.FILE_NON_DIRECTORY_FILE,
                        SMB2CreateOptions.FILE_OPEN_REPARSE_POINT))){
            checkSelectedEntry(handle,entry);
            try(InputStream in=handle.getInputStream()){
                copy.read(in);
                checkSelectedEntry(handle,entry);
            }
        }catch(RuntimeException problem){throw failure(problem);}
    }

    android.media.MediaDataSource openVideo(String id) throws IOException {
        String remote=endpoint.remote(id);
        try {
            File handle=share().openFile(remote,EnumSet.of(AccessMask.FILE_READ_DATA,AccessMask.FILE_READ_ATTRIBUTES),
                    null,SMB2ShareAccess.ALL,SMB2CreateDisposition.FILE_OPEN,null);
            try {
                long length=handle.getLength();
                return new android.media.MediaDataSource(){
                    private final java.util.concurrent.atomic.AtomicBoolean released=new java.util.concurrent.atomic.AtomicBoolean();

                    @Override public int readAt(long position,byte[] buffer,int offset,int size) throws IOException {
                        if(released.get())throw new LocalizedIOException(R.string.pb_source_video_closed);
                        if(size==0)return 0;
                        if(position>=length)return -1;
                        try {
                            int bytes=handle.read(buffer,position,offset,(int)Math.min(size,length-position));
                            return bytes==0?-1:bytes;
                        } catch(RuntimeException error){throw failure(error);}
                    }
                    @Override public long getSize(){return length;}
                    @Override public void close(){
                        if(!released.compareAndSet(false,true))return;
                        // MediaPlayer can close this from JNI after the share has already disconnected.
                        try{handle.close();}catch(RuntimeException disconnected){}
                        try{SmbSource.this.close();}catch(RuntimeException disconnected){}
                    }
                };
            } catch(RuntimeException error){
                try{handle.close();}catch(RuntimeException ignored){}
                throw error;
            }
        } catch(RuntimeException error){throw failure(error);}
    }

    @Override public void deleteFile(String id) throws IOException {
        if(id.isEmpty())throw new LocalizedIOException(R.string.pb_source_smb_root_delete);
        deleteOnClose(id,false);
    }

    @Override public void deleteSelected(Entry entry) throws IOException {
        if(entry.id.isEmpty())throw new LocalizedIOException(R.string.pb_source_smb_root_delete);
        if(!entry.name.equals(entry.id.substring(entry.id.lastIndexOf('/')+1)))
            throw new LocalizedIOException(R.string.pb_source_item_gone);
        checkMutableFolder(moveParent(entry.id));
        if(entry.directory){
            try(DiskEntry directory=openMutable(entry.id,true,true)){checkSelectedEntry(directory,entry);}
            catch(RuntimeException problem){throw failure(problem);}
            deleteTree(entry);
        }else deleteOnClose(entry.id,false,entry);
    }

    private void deleteOnClose(String id,boolean directory)throws IOException{
        deleteOnClose(id,directory,null);
    }

    private void deleteOnClose(String id,boolean directory,Entry entry)throws IOException{
        boolean submitted=false,accepted=false;
        try(DiskEntry handle=openMutable(id,directory,entry!=null)){
            if(entry!=null)checkSelectedEntry(handle,entry);
            submitted=true;
            handle.deleteOnClose();
            accepted=true;
        }catch(RuntimeException error){
            throw deleteFailure(submitted,accepted,failure(error));
        }
    }

    static IOException deleteFailure(boolean submitted,boolean accepted,IOException error){
        if(accepted || (submitted && error instanceof SourceUnavailableException))
            return new LocalizedIOException(R.string.pb_source_smb_delete_uncertain,error);
        return error;
    }

    @Override public String rename(String id,String name,boolean directory) throws IOException {
        if(id.isEmpty() || !SmbEndpoint.validName(name))throw new LocalizedIOException(R.string.pb_source_smb_name_invalid);
        String next=id.substring(0,id.lastIndexOf('/')+1)+name;
        try(DiskEntry handle=openMutable(id,directory)){handle.rename(endpoint.remote(next),false);return next;}
        catch(RuntimeException error){throw failure(error);}
    }

    @Override public String renameSelected(Entry entry,String name) throws IOException {
        if(entry.id.isEmpty() || !SmbEndpoint.validName(name))
            throw new LocalizedIOException(R.string.pb_source_smb_name_invalid);
        int separator=entry.id.lastIndexOf('/')+1;
        if(!entry.name.equals(entry.id.substring(separator)))
            throw new LocalizedIOException(R.string.pb_source_selected_item_changed);
        checkMutableFolder(moveParent(entry.id));
        String next=entry.id.substring(0,separator)+name;
        try(DiskEntry handle=openMutable(entry.id,entry.directory,true)){
            checkSelectedEntry(handle,entry);
            if(next.equals(entry.id))return entry.id;
            handle.rename(endpoint.remote(next),false);
            return next;
        }catch(SMBApiException problem){
            if(problem.getStatusCode()==NtStatus.STATUS_OBJECT_NAME_COLLISION.getValue())
                throw new LocalizedIOException(R.string.pb_source_name_conflict,problem,name);
            throw failure(problem);
        }catch(RuntimeException problem){throw failure(problem);}
    }

    @Override public void checkMoveFolder(String id) throws IOException {
        checkMutableFolder(id);
    }

    @Override public void checkCopyFolder(String id) throws IOException {
        checkMutableFolder(id);
    }

    private void checkMutableFolder(String id) throws IOException {
        endpoint.remote(id);
        checkDirectoryWithoutLinks(root());
        for(int end=id.indexOf('/');end>=0;end=id.indexOf('/',end+1))checkDirectoryWithoutLinks(id.substring(0,end));
        if(!id.isEmpty())checkDirectoryWithoutLinks(id);
    }

    private void checkDirectoryWithoutLinks(String id) throws IOException {
        try(Directory directory=share().openDirectory(endpoint.remote(id),EnumSet.of(AccessMask.FILE_READ_ATTRIBUTES),
                null,SMB2ShareAccess.ALL,SMB2CreateDisposition.FILE_OPEN,
                EnumSet.of(SMB2CreateOptions.FILE_OPEN_REPARSE_POINT))){
            if(reparse(directory.getFileInformation(FileBasicInformation.class).getFileAttributes()))
                throw new LocalizedIOException(R.string.pb_source_provider_denied);
        }catch(RuntimeException problem){throw failure(problem);}
    }

    @Override public String moveFile(Entry file,String destination) throws IOException {
        String next=moveDestination(file,destination);
        checkMutableFolder(moveParent(file.id));
        checkMutableFolder(destination);
        try(DiskEntry item=openMutable(file.id,false,true)){
            checkSelectedEntry(item,file);
            item.rename(endpoint.remote(next),false);
            return next;
        }catch(SMBApiException problem){
            if(problem.getStatusCode()==NtStatus.STATUS_OBJECT_NAME_COLLISION.getValue())
                throw new LocalizedIOException(R.string.pb_source_move_conflict,problem,file.name);
            throw failure(problem);
        }catch(RuntimeException problem){throw failure(problem);}
    }

    @Override public String copyFile(Entry file,String destination) throws IOException {
        String next=copyDestination(file,destination);
        checkMutableFolder(moveParent(file.id));
        checkMutableFolder(destination);
        String staging=childPath(destination,".picbranch-copy-"+UUID.randomUUID()+".part");
        boolean committed=false;
        try(File original=share().openFile(endpoint.remote(file.id),
                EnumSet.of(AccessMask.FILE_READ_DATA,AccessMask.FILE_READ_ATTRIBUTES),null,
                EnumSet.of(SMB2ShareAccess.FILE_SHARE_READ),SMB2CreateDisposition.FILE_OPEN,
                EnumSet.of(SMB2CreateOptions.FILE_NON_DIRECTORY_FILE,SMB2CreateOptions.FILE_OPEN_REPARSE_POINT))){
            checkSelectedEntry(original,file);
            try(File staged=share().openFile(endpoint.remote(staging),EnumSet.of(AccessMask.FILE_WRITE_DATA,
                    AccessMask.FILE_READ_ATTRIBUTES,AccessMask.DELETE),null,EnumSet.noneOf(SMB2ShareAccess.class),
                    SMB2CreateDisposition.FILE_CREATE,EnumSet.of(SMB2CreateOptions.FILE_NON_DIRECTORY_FILE))){
                try{
                    transferCopy(original,staged);
                    checkSelectedEntry(original,file);
                    // The new name becomes visible only after all bytes are safely written.
                    staged.rename(endpoint.remote(next),false);
                    committed=true;
                }catch(IOException | RuntimeException problem){
                    try{staged.deleteOnClose();}
                    catch(RuntimeException unavailable){
                        problem.addSuppressed(unavailable);
                        throw new LocalizedIOException(R.string.pb_source_copy_uncertain,problem);
                    }
                    throw problem;
                }
            }
            return next;
        }catch(SMBApiException problem){
            if(committed){failure(problem);return next;}
            if(problem.getStatusCode()==NtStatus.STATUS_OBJECT_NAME_COLLISION.getValue())
                throw new LocalizedIOException(R.string.pb_source_move_conflict,problem,file.name);
            throw failure(problem);
        }catch(RuntimeException problem){
            if(committed){failure(problem);return next;}
            throw failure(problem);
        }
    }

    void replaceExif(String id,java.io.File backup,java.io.File edited)throws IOException{
        checkMutableFolder(moveParent(id));
        boolean verified=false;
        try(File handle=share().openFile(endpoint.remote(id),EnumSet.of(AccessMask.FILE_READ_DATA,
                AccessMask.FILE_WRITE_DATA,AccessMask.FILE_READ_ATTRIBUTES),null,EnumSet.noneOf(SMB2ShareAccess.class),
                SMB2CreateDisposition.FILE_OPEN,EnumSet.of(SMB2CreateOptions.FILE_NON_DIRECTORY_FILE,
                        SMB2CreateOptions.FILE_OPEN_REPARSE_POINT))){
            if(reparse(handle.getFileInformation(FileBasicInformation.class).getFileAttributes()))throw new IOException();
            ExifTarget.update(new ExifTarget.Handle(){
                public long length()throws IOException{return handle.getLength();}
                public int read(byte[] b,long p,int n)throws IOException{return handle.read(b,p,0,n);}
                public long write(byte[] b,long p,int n)throws IOException{return handle.write(b,p,0,n);}
                public void finish(long size)throws IOException{handle.setLength(size);handle.flush();}
            },backup,edited);
            verified=true;
        }catch(RuntimeException error){
            if(verified)throw new ExifTarget.Uncertain(error);
            throw failure(error);
        }
    }

    private static void transferCopy(File source,File target)throws IOException {
        byte[] buffer=new byte[64*1024];
        long total=source.getLength(),offset=0;
        while(offset<total){
            int read=source.read(buffer,offset,0,(int)Math.min(total-offset,buffer.length));
            if(read<=0 || target.write(buffer,offset,0,read)!=read)
                throw new LocalizedIOException(R.string.pb_source_copy_failed);
            offset+=read;
        }
        target.flush();
        if(target.getLength()!=total)throw new LocalizedIOException(R.string.pb_source_copy_failed);
    }

    private void checkSelectedEntry(DiskEntry handle,Entry entry)throws IOException {
        FileBasicInformation current=handle.getFileInformation(FileBasicInformation.class);
        if(reparse(current.getFileAttributes()))
            throw new LocalizedIOException(R.string.pb_source_provider_denied);
        if(entry.directory && entry.created>0 && entry.created!=current.getCreationTime().toEpochMillis())
            throw new LocalizedIOException(R.string.pb_source_selected_item_changed);
        if(handle instanceof File item)requireSameFile(entry,item.getLength(),
                current.getLastWriteTime().toEpochMillis(),current.getCreationTime().toEpochMillis(),
                current.getChangeTime().toEpochMillis());
    }

    static void requireSameFile(Entry entry,long size,long modified,long created,long changed)throws IOException{
        // Readers can change last access time. Creation and change times can expose a same-size
        // replacement even when a sync tool preserved the original modification timestamp.
        if(entry.modified>0 && entry.modified!=modified || entry.size>=0 && entry.size!=size
                || entry.created>0 && entry.created!=created || entry.changed>0 && entry.changed!=changed)
            throw new LocalizedIOException(R.string.pb_source_selected_item_changed);
    }

    static String moveParent(String id){return id.substring(0,Math.max(0,id.lastIndexOf('/')));}

    static String moveDestination(Entry file,String destination)throws IOException {
        int slash=file.id.lastIndexOf('/');
        if(file.directory || !SmbEndpoint.validName(file.name) || !file.name.equals(file.id.substring(slash+1)))
            throw new LocalizedIOException(R.string.pb_source_move_unavailable);
        if(moveParent(file.id).equalsIgnoreCase(destination))
            throw new LocalizedIOException(R.string.pb_source_move_same_folder);
        return childPath(destination,file.name);
    }

    static String copyDestination(Entry file,String destination)throws IOException {
        if(file.directory || !SmbEndpoint.validName(file.name)
                || !file.name.equals(file.id.substring(file.id.lastIndexOf('/')+1)))
            throw new LocalizedIOException(R.string.pb_source_copy_unavailable);
        if(moveParent(file.id).equalsIgnoreCase(destination))
            throw new LocalizedIOException(R.string.pb_source_move_conflict,file.name);
        return childPath(destination,file.name);
    }

    private static String childPath(String directory,String name){
        return directory.isEmpty()?name:directory+"/"+name;
    }

    @Override public void deleteFolder(String id) throws IOException {
        if(id.isEmpty())throw new LocalizedIOException(R.string.pb_source_smb_root_delete);
        deleteTree(new Entry(id,"","",true,-1,-1));
    }

    private void deleteTree(Entry rootItem)throws IOException{
        java.util.ArrayDeque<Entry> todo=new java.util.ArrayDeque<>(), reverse=new java.util.ArrayDeque<>();
        todo.add(rootItem);
        while(!todo.isEmpty()){
            Entry item=todo.removeFirst();
            reverse.addFirst(item);
            if(item.directory){
                checkMutableFolder(moveParent(item.id));
                list(item.id,todo::addLast,()->{},item);
            }
        }
        deleteListedEntries(reverse,item->{
            // A listed path may have been replaced. Never request FILE_DELETE_ON_CLOSE at open.
            checkMutableFolder(moveParent(item.id));
            deleteOnClose(item.id,item.directory,item);
        });
    }

    /** Enumeration has finished. Never retry an uncertain write against a newly listed tree. */
    static void deleteListedEntries(Iterable<Entry> entries,Sink delete)throws IOException {
        boolean completedAny=false;
        for(Entry item:entries){
            try{
                delete.accept(item);
                completedAny=true;
            }catch(IOException failure){
                // The first denied request is definitive. A lost reply can conceal a committed write.
                if(!completedAny && !(failure instanceof SourceUnavailableException))throw failure;
                throw new LocalizedIOException(R.string.pb_source_smb_delete_uncertain,failure);
            }
        }
    }

    private DiskEntry openMutable(String id,boolean directory)throws IOException {
        return openMutable(id,directory,false);
    }

    private DiskEntry openMutable(String id,boolean directory,boolean attributes)throws IOException {
        EnumSet<SMB2CreateOptions> options=EnumSet.of(SMB2CreateOptions.FILE_OPEN_REPARSE_POINT);
        EnumSet<AccessMask> access=EnumSet.of(AccessMask.DELETE);
        if(attributes)access.add(AccessMask.FILE_READ_ATTRIBUTES);
        String path=endpoint.remote(id);
        if(directory)return share().openDirectory(path,access,null,SMB2ShareAccess.ALL,
                SMB2CreateDisposition.FILE_OPEN,options);
        return share().openFile(path,access,null,SMB2ShareAccess.ALL,
                SMB2CreateDisposition.FILE_OPEN,options);
    }
    private static boolean reparse(long attrs){
        return (attrs & FileAttributes.FILE_ATTRIBUTE_REPARSE_POINT.getValue())!=0;
    }

    @Override public synchronized void close() {
        closed = true;
        endpoint.close();
        client.close();
        share = null;
    }
}
