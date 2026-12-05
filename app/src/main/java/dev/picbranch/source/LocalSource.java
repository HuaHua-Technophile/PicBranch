package dev.picbranch.source;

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
            if (closed) throw new IOException("目录已关闭");
            queries.add(signal);
        }
        try (Cursor cursor = resolver.query(children, COLUMNS, null, null, null, signal)) {
            if (cursor == null) throw new IOException("无法读取目录");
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
                if (mime == null) { incomplete = true; mime = ""; }
                sink.accept(new Entry(id, name, mime, Document.MIME_TYPE_DIR.equals(mime),
                        cursor.isNull(3) ? -1 : cursor.getLong(3), cursor.isNull(4) ? -1 : cursor.getLong(4)));
            }
            if (incomplete || cursor.getExtras().getBoolean(DocumentsContract.EXTRA_LOADING)
                    || cursor.getExtras().containsKey(DocumentsContract.EXTRA_ERROR)) {
                throw new IOException("文件提供方仅返回了部分目录内容，请稍后刷新");
            }
            cancel.check();
        } catch (RuntimeException e) {
            throw new IOException("无法读取目录，请检查授权");
        } finally {
            synchronized (this) { queries.remove(signal); }
        }
    }

    @Override public InputStream open(String id) throws IOException {
        synchronized (this) {
            if (closed) throw new IOException("目录已关闭");
        }
        OpenDocument opened;
        try {
            InputStream in = resolver.openInputStream(DocumentsContract.buildDocumentUriUsingTree(tree, id));
            if (in == null) throw new IOException("无法读取图片");
            opened=new OpenDocument(in);
        } catch (RuntimeException | java.io.FileNotFoundException e) {
            throw new IOException("无法读取图片，请检查文件或目录授权");
        }
        synchronized(this){
            if(!closed){documents.add(opened);return opened;}
        }
        opened.close();
        throw new IOException("目录已关闭");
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
    private void requireWrite() throws IOException {
        if(resolver.getPersistedUriPermissions().stream().noneMatch(p->tree.equals(p.getUri())&&p.isWritePermission()))
            throw new IOException("此文件夹仅获读取授权，请重新选择并授予写入权限");
    }
    private void delete(String id,boolean directory) throws IOException {
        if(root().equals(id))throw new IOException("不能删除来源目录");
        Uri document=DocumentsContract.buildDocumentUriUsingTree(tree,id);
        try {
            requireWrite();
            deleteDocumentChecked(resolver,document,directory);
        }catch(RuntimeException failure){throw new IOException("无法删除此项，请检查文件或授权");}
    }
    static void deleteDocumentChecked(ContentResolver resolver,Uri document)throws IOException {
        deleteDocumentChecked(resolver,document,false);
    }
    private static void deleteDocumentChecked(ContentResolver resolver,Uri document,boolean directory)throws IOException {
        checkFlags(resolver,document,directory,Document.FLAG_SUPPORTS_DELETE);
        if(!DocumentsContract.deleteDocument(resolver,document))throw new IOException("文件提供方未删除此项");
    }
    private static void checkFlags(ContentResolver resolver,Uri document,boolean directory,int flag)throws IOException {
        try(Cursor c=resolver.query(document,new String[]{Document.COLUMN_MIME_TYPE,Document.COLUMN_FLAGS},null,null,null)){
            if(c==null||!c.moveToFirst()||c.isNull(0)||Document.MIME_TYPE_DIR.equals(c.getString(0))!=directory
                    ||(c.getInt(1)&flag)==0)throw new IOException("文件提供方不允许操作此项");
        }
    }
    @Override public String rename(String id,String name,boolean directory) throws IOException {
        if(root().equals(id))throw new IOException("来源目录需要从其上级目录重命名");
        try{
            requireWrite();
            Uri document=DocumentsContract.buildDocumentUriUsingTree(tree,id);
            checkFlags(resolver,document,directory,Document.FLAG_SUPPORTS_RENAME);
            Uri renamed=DocumentsContract.renameDocument(resolver,document,name);
            if(renamed==null)throw new IOException("文件提供方未重命名此项");
            return DocumentsContract.getDocumentId(renamed);
        }catch(RuntimeException failure){throw new IOException("无法重命名，请检查名称或授权");}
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
