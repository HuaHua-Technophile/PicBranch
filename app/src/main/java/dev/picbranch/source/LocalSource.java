package dev.picbranch.source;

import dev.picbranch.core.LocalizedIOException;

import dev.picbranch.R;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.os.CancellationSignal;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;

import dev.picbranch.core.Cancel;
import dev.picbranch.core.Entry;
import dev.picbranch.core.Sink;
import dev.picbranch.core.Source;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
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
            if(c==null||!c.moveToFirst()||c.isNull(0)||Document.MIME_TYPE_DIR.equals(c.getString(0))!=directory
                    ||(c.getInt(1)&flag)==0)throw new LocalizedIOException(R.string.pb_source_provider_denied);
        }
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

    @Override public void checkMoveFolder(String id) throws IOException {
        if(!"com.android.externalstorage.documents".equals(tree.getAuthority())
                || !Sources.externalStorageContains(root(),id,false))
            throw new LocalizedIOException(R.string.pb_source_move_unavailable);
        try{
            requireWrite();
            checkFlags(resolver,document(id),true,Document.FLAG_DIR_SUPPORTS_CREATE);
        }catch(RuntimeException failure){throw new LocalizedIOException(R.string.pb_source_move_failed,failure);}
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

    private void checkSelectedDocument(Uri item,Entry file,int flag) throws IOException {
        String[] columns={Document.COLUMN_MIME_TYPE,Document.COLUMN_FLAGS,Document.COLUMN_DISPLAY_NAME,
                Document.COLUMN_SIZE,Document.COLUMN_LAST_MODIFIED};
        try(Cursor row=resolver.query(item,columns,null,null,null)){
            if(row==null || !row.moveToFirst() || row.isNull(0) || Document.MIME_TYPE_DIR.equals(row.getString(0))!=file.directory
                    || (row.getInt(1)&flag)==0)
                throw new LocalizedIOException(R.string.pb_source_provider_denied);
            if(!file.name.equals(row.getString(2)) || !file.directory && (
                    file.size>=0 && (row.isNull(3) || file.size!=row.getLong(3))
                    || file.modified>0 && (row.isNull(4) || file.modified!=row.getLong(4))))
                throw new LocalizedIOException(R.string.pb_source_selected_item_changed);
        }
    }

    private Uri document(String id){return DocumentsContract.buildDocumentUriUsingTree(tree,id);}

    static String moveParent(String root,Entry file)throws IOException {
        if(file.directory || !Sources.externalStorageContains(root,file.id,false) || root.equals(file.id))
            throw new LocalizedIOException(R.string.pb_source_move_unavailable);
        int colon=file.id.indexOf(':'),slash=file.id.lastIndexOf('/');
        int separator=Math.max(colon,slash);
        if(!file.name.equals(file.id.substring(separator+1)))
            throw new LocalizedIOException(R.string.pb_source_item_gone);
        return file.id.substring(0,slash>colon?slash:colon+1);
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
