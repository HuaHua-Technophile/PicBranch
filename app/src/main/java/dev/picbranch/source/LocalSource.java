package dev.picbranch.source;

import dev.picbranch.core.LocalizedIOException;

import dev.picbranch.R;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructStat;

import dev.picbranch.core.Cancel;
import dev.picbranch.core.Entry;
import dev.picbranch.core.FileCopy;
import dev.picbranch.core.Sink;
import dev.picbranch.core.Source;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

final class LocalSource implements Source {
    @Override public boolean supportsPhotoMetadata(){return true;}
    private static final String[] COLUMNS = {Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME,
            Document.COLUMN_MIME_TYPE, Document.COLUMN_SIZE, Document.COLUMN_LAST_MODIFIED};
    private final ContentResolver resolver;
    private final Uri tree;
    private final Set<CancellationSignal> queries = new HashSet<>();
    private final Set<OpenDocument> documents = new HashSet<>();
    private boolean closed;

    LocalSource(ContentResolver resolver, Uri tree) {
        this.resolver = resolver;
        this.tree = tree;
    }

    @Override public String root() {
        return DocumentsContract.getTreeDocumentId(tree);
    }

    @Override public void list(String directory, Sink sink, Cancel cancel) throws IOException {
        cancel.check();
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, directory);
        CancellationSignal signal = new CancellationSignal();
        synchronized (this) {
            if (closed) throw new LocalizedIOException(R.string.pb_source_folder_closed);
            queries.add(signal);
        }
        try (Cursor cursor = resolver.query(children, COLUMNS, null, null, null, signal)) {
            if (cursor == null) throw new LocalizedIOException(R.string.pb_source_folder_unreadable);
            boolean incomplete = false;
            while (cursor.moveToNext()) {
                cancel.check();
                String id = cursor.getString(0);
                String name = cursor.getString(1);
                String mime = cursor.getString(2);
                if (id == null || name == null) {
                    incomplete = true;
                    continue;
                }
                // Keep a missing type distinct from a known file with no MIME (e.g. SMB).
                // A new photo can still be discovered by extension during this partial scan.
                if (mime == null || mime.trim().isEmpty()) { incomplete = true; mime = null; }
                sink.accept(new Entry(id, name, mime, Document.MIME_TYPE_DIR.equals(mime),
                        cursor.isNull(3) ? -1 : cursor.getLong(3), cursor.isNull(4) ? -1 : cursor.getLong(4)));
            }
            if (incomplete || cursor.getExtras().getBoolean(DocumentsContract.EXTRA_LOADING)
                    || cursor.getExtras().containsKey(DocumentsContract.EXTRA_ERROR)) {
                throw new LocalizedIOException(R.string.pb_source_folder_partial);
            }
            cancel.check();
        } catch (RuntimeException e) {
            throw new LocalizedIOException(R.string.pb_source_folder_permissions);
        } finally {
            synchronized (this) { queries.remove(signal); }
        }
    }

    @Override public InputStream open(String id) throws IOException {
        synchronized (this) {
            if (closed) throw new LocalizedIOException(R.string.pb_source_folder_closed);
        }
        OpenDocument opened;
        try {
            InputStream in = resolver.openInputStream(DocumentsContract.buildDocumentUriUsingTree(tree, id));
            if (in == null) throw new LocalizedIOException(R.string.pb_source_file_read);
            opened=new OpenDocument(in);
        } catch (RuntimeException | java.io.FileNotFoundException e) {
            throw new LocalizedIOException(R.string.pb_source_file_permissions);
        }
        synchronized(this){
            if(!closed){documents.add(opened);return opened;}
        }
        opened.close();
        throw new LocalizedIOException(R.string.pb_source_folder_closed);
    }

    private final class OpenDocument extends FilterInputStream {
        private final AtomicBoolean released=new AtomicBoolean();

        OpenDocument(InputStream input){super(input);}

        @Override public void close() throws IOException {
            if(!released.compareAndSet(false,true))return;
            try{super.close();}
            finally{synchronized(LocalSource.this){documents.remove(this);}}
        }
    }

    @Override public void deleteFile(String id) throws IOException {
        delete(id,false);
    }
    @Override public void deleteFolder(String id) throws IOException {
        delete(id,true);
    }
    @Override public void deleteSelected(Entry entry) throws IOException {
        if(root().equals(entry.id))throw new LocalizedIOException(R.string.pb_source_root_delete);
        try{
            requireWrite();
            Uri item=document(entry.id);
            checkSelectedDocument(item,entry,Document.FLAG_SUPPORTS_DELETE);
            if(!DocumentsContract.deleteDocument(resolver,item))
                throw new LocalizedIOException(R.string.pb_source_delete_provider);
        }catch(RuntimeException failure){throw new LocalizedIOException(R.string.pb_source_delete_permissions,failure);}
    }
    private void requireWrite() throws IOException {
        if(resolver.getPersistedUriPermissions().stream().noneMatch(p->tree.equals(p.getUri())&&p.isWritePermission()))
            throw new LocalizedIOException(R.string.pb_source_folder_readonly);
    }
    private void delete(String id,boolean directory) throws IOException {
        if(root().equals(id))throw new LocalizedIOException(R.string.pb_source_root_delete);
        Uri document=DocumentsContract.buildDocumentUriUsingTree(tree,id);
        try {
            requireWrite();
            deleteDocumentChecked(resolver,document,directory);
        }catch(RuntimeException failure){throw new LocalizedIOException(R.string.pb_source_delete_permissions);}
    }
    static void deleteDocumentChecked(ContentResolver resolver,Uri document)throws IOException {
        deleteDocumentChecked(resolver,document,false);
    }
    private static void deleteDocumentChecked(ContentResolver resolver,Uri document,boolean directory)throws IOException {
        checkFlags(resolver,document,directory,Document.FLAG_SUPPORTS_DELETE);
        if(!DocumentsContract.deleteDocument(resolver,document))throw new LocalizedIOException(R.string.pb_source_delete_provider);
    }
    private static void checkFlags(ContentResolver resolver,Uri document,boolean directory,int flag)throws IOException {
        try(Cursor c=resolver.query(document,new String[]{Document.COLUMN_MIME_TYPE,Document.COLUMN_FLAGS},null,null,null)){
            if(!completeDocument(c,directory)
                    ||(c.getInt(1)&flag)==0)throw new LocalizedIOException(R.string.pb_source_provider_denied);
        }
    }

    // A provider can return a cached row while loading or alongside an error. Do not
    // treat it as a fresh confirmation for a mutation, even if it has the expected ID.
    private static boolean completeDocument(Cursor row,boolean directory){
        if(row==null || row.getCount()!=1 || !row.moveToFirst() || row.isNull(0)
                || row.getString(0).trim().isEmpty()
                || Document.MIME_TYPE_DIR.equals(row.getString(0))!=directory)return false;
        var extras=row.getExtras();
        return !extras.getBoolean(DocumentsContract.EXTRA_LOADING)
                && !extras.containsKey(DocumentsContract.EXTRA_ERROR);
    }
    @Override public String rename(String id,String name,boolean directory) throws IOException {
        if(root().equals(id))throw new LocalizedIOException(R.string.pb_source_root_rename);
        try{
            requireWrite();
            Uri document=DocumentsContract.buildDocumentUriUsingTree(tree,id);
            checkFlags(resolver,document,directory,Document.FLAG_SUPPORTS_RENAME);
            Uri renamed=DocumentsContract.renameDocument(resolver,document,name);
            if(renamed==null)throw new LocalizedIOException(R.string.pb_source_rename_provider);
            return DocumentsContract.getDocumentId(renamed);
        }catch(RuntimeException failure){throw new LocalizedIOException(R.string.pb_source_rename_permissions);}
    }

    @Override public String renameSelected(Entry entry,String name) throws IOException {
        if(root().equals(entry.id) || !SmbEndpoint.validName(name))
            throw new LocalizedIOException(R.string.pb_source_no_rename);
        // DAVx and other document providers use opaque IDs. Only local storage IDs encode a parent.
        String parent=isExternalStorage()?selectedParent(root(),entry):null;
        try{
            requireWrite();
            Uri item=document(entry.id);
            if(name.equals(entry.name)){
                checkSelectedDocument(item,entry,Document.FLAG_SUPPORTS_RENAME);
                return entry.id;
            }
            if(parent!=null)list(parent,other->{
                if(!other.id.equals(entry.id) && other.name.equalsIgnoreCase(name))
                    throw new LocalizedIOException(R.string.pb_source_name_conflict,name);
            },()->{});
            checkSelectedDocument(item,entry,Document.FLAG_SUPPORTS_RENAME);
            Uri renamed=DocumentsContract.renameDocument(resolver,item,name);
            if(renamed==null)throw new LocalizedIOException(R.string.pb_source_rename_provider);
            return DocumentsContract.getDocumentId(renamed);
        }catch(RuntimeException failure){throw new LocalizedIOException(R.string.pb_source_rename_permissions,failure);}
    }

    private boolean isExternalStorage(){
        return "com.android.externalstorage.documents".equals(tree.getAuthority());
    }

    @Override public void checkMoveFolder(String id) throws IOException {
        checkTransferFolder(id,R.string.pb_source_move_unavailable,R.string.pb_source_move_failed);
    }

    @Override public void checkCopyFolder(String id) throws IOException {
        checkTransferFolder(id,R.string.pb_source_copy_unavailable,R.string.pb_source_copy_failed);
    }

    private void checkTransferFolder(String id,int unavailable,int failed) throws IOException {
        if(!isExternalStorage() || !Sources.externalStorageContains(root(),id,false))
            throw new LocalizedIOException(unavailable);
        try{
            requireWrite();
            checkFlags(resolver,document(id),true,Document.FLAG_DIR_SUPPORTS_CREATE);
        }catch(RuntimeException failure){throw new LocalizedIOException(failed,failure);}
    }

    @Override public String moveFile(Entry file,String destination) throws IOException {
        checkMoveFolder(destination);
        String parent=moveParent(root(),file);
        if(parent.equals(destination))throw new LocalizedIOException(R.string.pb_source_move_same_folder);
        Uri item=document(file.id);
        try{
            checkSelectedDocument(item,file,Document.FLAG_SUPPORTS_MOVE);
            Uri moved=DocumentsContract.moveDocument(resolver,item,document(parent),document(destination));
            if(moved==null)throw new LocalizedIOException(R.string.pb_source_move_failed);
            return DocumentsContract.getDocumentId(moved);
        }catch(RuntimeException failure){throw new LocalizedIOException(R.string.pb_source_move_failed,failure);}
    }

    @Override public String copyFile(Entry file,String destination) throws IOException {
        checkCopyFolder(destination);
        String expected=copyDestination(root(),file,destination);
        Set<String> previous=new HashSet<>();
        list(destination,item->{
            previous.add(item.id);
            if(item.name.equalsIgnoreCase(file.name))
                throw new LocalizedIOException(R.string.pb_source_move_conflict,file.name);
        },()->{});
        Uri copy=null;
        String copyId=null;
        CopyIdentity identity=new CopyIdentity();
        try{
            Uri original=document(file.id);
            DocumentSnapshot snapshot=checkSelectedDocument(original,file,0);
            boolean nativeCopy=(snapshot.flags()&Document.FLAG_SUPPORTS_COPY)!=0;
            if((snapshot.flags()&(Document.FLAG_VIRTUAL_DOCUMENT|Document.FLAG_PARTIAL))!=0)
                throw new LocalizedIOException(R.string.pb_source_copy_unavailable);
            if(nativeCopy)copy=DocumentsContract.copyDocument(resolver,original,document(destination));
            else{
                // This provider uses createNewFile, allocating a new name when there is a collision.
                copy=DocumentsContract.createDocument(resolver,document(destination),snapshot.mime(),file.name);
            }
            if(copy==null || !tree.getAuthority().equals(copy.getAuthority()))
                throw new LocalizedIOException(R.string.pb_source_copy_failed);
            copyId=DocumentsContract.getDocumentId(copy);
            if(previous.contains(copyId) || !expected.equals(copyId))
                throw new LocalizedIOException(R.string.pb_source_move_conflict,file.name);
            Uri target=document(copyId);
            if(!nativeCopy)streamCopy(file,target,identity);
            checkSelectedDocument(original,file,0);
            checkSelectedDocument(target,new Entry(copyId,file.name,file.mime,false,file.size,-1),0);
            if(!copyStillMatches(target,identity))throw new LocalizedIOException(R.string.pb_source_copy_uncertain);
            return copyId;
        }catch(IOException | RuntimeException failure){
            // Only a new direct child returned by this operation is eligible for cleanup.
            if(copyId!=null && !previous.contains(copyId)
                    && destination.equals(storageParent(root(),copyId))){
                try{
                    Uri target=document(copyId);
                    // Before the first safe open, a path alone cannot identify the file we created.
                    if(identity.attributes==null || !copyStillMatches(target,identity)
                            || !DocumentsContract.deleteDocument(resolver,target))
                        throw new IOException("Provider did not remove the unconfirmed copy");
                }catch(IOException | RuntimeException cleanup){
                    failure.addSuppressed(cleanup);
                    throw new LocalizedIOException(R.string.pb_source_copy_uncertain,failure);
                }
            }
            if(failure instanceof LocalizedIOException localized)throw localized;
            throw new LocalizedIOException(R.string.pb_source_copy_failed,failure);
        }
    }

    private static final class CopyIdentity {
        StructStat attributes;
        boolean changed;
    }

    private void streamCopy(Entry file,Uri target,CopyIdentity identity) throws IOException {
        try(InputStream input=open(file.id)){
            // Open without truncation and only write the empty document created for this copy.
            ParcelFileDescriptor descriptor=resolver.openFileDescriptor(target,"rw");
            if(descriptor==null)throw new LocalizedIOException(R.string.pb_source_copy_failed);
            try(OutputStream output=new ParcelFileDescriptor.AutoCloseOutputStream(descriptor)){
                StructStat attributes=copyAttributes(descriptor);
                if(!OsConstants.S_ISREG(attributes.st_mode) || attributes.st_size!=0){
                    identity.changed=true;
                    throw new LocalizedIOException(R.string.pb_source_copy_uncertain);
                }
                identity.attributes=attributes;
                FileCopy.transfer(input,output,file.size);
            }
        }
    }

    private boolean copyStillMatches(Uri target,CopyIdentity expected)throws IOException {
        if(expected.changed)return false;
        if(expected.attributes==null)return true;
        try(ParcelFileDescriptor descriptor=resolver.openFileDescriptor(target,"r")){
            if(descriptor==null)return false;
            StructStat current=copyAttributes(descriptor);
            return current.st_dev==expected.attributes.st_dev && current.st_ino==expected.attributes.st_ino;
        }
    }

    private static StructStat copyAttributes(ParcelFileDescriptor descriptor)throws IOException {
        try{return Os.fstat(descriptor.getFileDescriptor());}
        catch(ErrnoException problem){throw new LocalizedIOException(R.string.pb_source_copy_failed,problem);}
    }

    private record DocumentSnapshot(String mime,int flags) {}

    void checkShareItem(Entry file)throws IOException{
        // Share does not require write/delete flags or a filename-derived document ID.
        checkSelectedDocument(document(file.id),file,0);
    }

    private DocumentSnapshot checkSelectedDocument(Uri item,Entry file,int flag) throws IOException {
        String[] columns={Document.COLUMN_MIME_TYPE,Document.COLUMN_FLAGS,Document.COLUMN_DISPLAY_NAME,
                Document.COLUMN_SIZE,Document.COLUMN_LAST_MODIFIED,Document.COLUMN_DOCUMENT_ID};
        try(Cursor row=resolver.query(item,columns,null,null,null)){
            requireSelectedRow(row,file,flag);
            return new DocumentSnapshot(row.getString(0),row.getInt(1));
        }
    }

    static void requireSelectedRow(Cursor row,Entry file,int flag)throws IOException{
        if(!completeDocument(row,file.directory) || !file.id.equals(row.getString(5))
                || flag!=0 && (row.getInt(1)&flag)==0)
            throw new LocalizedIOException(R.string.pb_source_provider_denied);
        if(!file.name.equals(row.getString(2)) || !file.directory && (
                !matchesType(file,row.getString(0))
                || file.size>=0 && (row.isNull(3) || file.size!=row.getLong(3))
                || file.modified>0 && (row.isNull(4) || file.modified!=row.getLong(4))))
            throw new LocalizedIOException(R.string.pb_source_selected_item_changed);
    }

    private static boolean matchesType(Entry selected,String actual){
        // Partial scans may admit an image by extension without a provider type.
        // A newly reported type must agree with that inference, not just the suffix.
        if(selected.mime==null || selected.mime.isEmpty())
            return Sources.indexedFileMime(selected).equalsIgnoreCase(actual);
        if(selected.mime.equalsIgnoreCase(actual))return true;
        if(selected.isImage() || !"application/octet-stream".equalsIgnoreCase(actual))return false;
        Entry generic=new Entry(selected.id,selected.name,"application/octet-stream",false,selected.size,selected.modified);
        return selected.mime.equalsIgnoreCase(Sources.indexedFileMime(generic));
    }

    Uri exifUri(String id)throws IOException{
        if(!"com.android.externalstorage.documents".equals(tree.getAuthority())
                || id.equals(root()) || !Sources.externalStorageContains(root(),id,false))throw new IOException();
        Uri target=document(id);
        String[] columns={Document.COLUMN_DOCUMENT_ID,Document.COLUMN_FLAGS,Document.COLUMN_MIME_TYPE};
        try(Cursor row=resolver.query(target,columns,null,null,null)){
            if(row==null || row.getCount()!=1 || !row.moveToFirst() || !id.equals(row.getString(0))
                    || (row.getInt(1)&Document.FLAG_SUPPORTS_WRITE)==0
                    || Document.MIME_TYPE_DIR.equals(row.getString(2)))throw new IOException();
        }
        return target;
    }

    private Uri document(String id){return DocumentsContract.buildDocumentUriUsingTree(tree,id);}

    static String moveParent(String root,Entry file)throws IOException {
        if(file.directory || !Sources.externalStorageContains(root,file.id,false) || root.equals(file.id))
            throw new LocalizedIOException(R.string.pb_source_move_unavailable);
        return selectedParent(root,file);
    }

    private static String selectedParent(String root,Entry file)throws IOException {
        String parent=storageParent(root,file.id);
        if(parent==null)throw new LocalizedIOException(R.string.pb_source_item_gone);
        if(!file.name.equals(file.id.substring(Math.max(file.id.indexOf(':'),file.id.lastIndexOf('/'))+1)))
            throw new LocalizedIOException(R.string.pb_source_item_gone);
        return parent;
    }

    private static String storageParent(String root,String id){
        if(!Sources.externalStorageContains(root,id,false) || root.equals(id))return null;
        int colon=id.indexOf(':'),slash=id.lastIndexOf('/');
        return id.substring(0,slash>colon?slash:colon+1);
    }

    static String copyDestination(String root,Entry item,String destination)throws IOException {
        if(item.directory || !Sources.externalStorageContains(root,destination,false))
            throw new LocalizedIOException(R.string.pb_source_copy_unavailable);
        if(selectedParent(root,item).equalsIgnoreCase(destination))
            throw new LocalizedIOException(R.string.pb_source_move_conflict,item.name);
        return (destination.endsWith(":")?destination:destination+"/")+item.name;
    }

    @Override public void close() {
        CancellationSignal[] pending;
        OpenDocument[] streams;
        synchronized (this) {
            if(closed)return;
            closed = true;
            pending = queries.toArray(new CancellationSignal[0]);
            streams = documents.toArray(new OpenDocument[0]);
        }
        for(CancellationSignal signal:pending){
            try{signal.cancel();}catch(RuntimeException ignored){/* Release the rest of the source. */}
        }
        for(OpenDocument stream:streams){
            try{stream.close();}catch(IOException|RuntimeException ignored){/* Release the remaining streams. */}
        }
    }
}
