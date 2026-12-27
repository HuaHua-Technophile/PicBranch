package dev.picbranch.source;

import android.database.MatrixCursor;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import androidx.test.core.app.ApplicationProvider;
import dev.picbranch.core.BrowseOrder;
import dev.picbranch.core.Entry;
import dev.picbranch.core.Source;
import dev.picbranch.index.Index;
import java.io.IOException;
import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

/** Simulated provider replies only. No system picker, real grant or writable document. */
public final class LocalSelectionDeviceTest {
    private static final int FLAGS=Document.FLAG_SUPPORTS_DELETE|Document.FLAG_SUPPORTS_RENAME
            |Document.FLAG_SUPPORTS_MOVE;
    private static final Entry PICK=new Entry("opaque-id","frame.png","image/png",false,123,456);

    @Test @androidx.test.filters.SdkSuppress(minSdkVersion=29)
    public void readOnlyShareRechecksTheExactDocumentBeforeAndAfterCopy()throws Exception{
        android.content.Context context=ApplicationProvider.getApplicationContext();
        String authority=context.getPackageName()+".read-only";
        android.net.Uri tree=DocumentsContract.buildTreeDocumentUri(authority,"root");
        var info=new android.content.pm.ProviderInfo();
        info.authority=authority;
        int[] opened={0},checked={0};
        long[] modified={PICK.modified};
        String[] reported={PICK.id};
        java.io.File file=java.io.File.createTempFile("selected",".png",context.getCacheDir());
        try{
            java.nio.file.Files.write(file.toPath(),new byte[(int)PICK.size]);
            var provider=new android.content.ContentProvider(){
                public boolean onCreate(){return true;}
                public android.database.Cursor query(android.net.Uri uri,String[] cols,String s,String[] args,String order){
                    assertEquals(PICK.id,DocumentsContract.getDocumentId(uri));
                    checked[0]++;
                    var result=new MatrixCursor(cols);
                    result.addRow(new Object[]{PICK.mime,0,PICK.name,PICK.size,modified[0],reported[0]});
                    return result;
                }
                public android.os.ParcelFileDescriptor openFile(android.net.Uri uri,String mode)throws java.io.FileNotFoundException{
                    assertEquals("r",mode);
                    assertEquals(PICK.id,DocumentsContract.getDocumentId(uri));
                    opened[0]++;
                    return android.os.ParcelFileDescriptor.open(file,android.os.ParcelFileDescriptor.MODE_READ_ONLY);
                }
                public String getType(android.net.Uri uri){return PICK.mime;}
                public android.net.Uri insert(android.net.Uri uri,android.content.ContentValues values){throw new AssertionError();}
                public int update(android.net.Uri uri,android.content.ContentValues v,String s,String[] a){throw new AssertionError();}
                public int delete(android.net.Uri uri,String s,String[] a){throw new AssertionError();}
            };
            provider.attachInfo(context,info);
            try(var local=new LocalSource(android.content.ContentResolver.wrap(provider),tree)){
                Sources.readForShare(local,PICK,in->assertEquals(0,in.read()));
                assertEquals(2,checked[0]);
                reported[0]="neighbor-id";
                assertThrows(IOException.class,()->Sources.readForShare(local,PICK,in->{throw new AssertionError();}));
                reported[0]=PICK.id;
                modified[0]++;
                assertThrows(IOException.class,()->Sources.readForShare(local,PICK,in->{throw new AssertionError();}));
                assertEquals(1,opened[0]);
                modified[0]=PICK.modified;
                assertThrows(IOException.class,()->Sources.readForShare(local,PICK,in->{
                    assertEquals(0,in.read());
                    modified[0]++;
                }));
                assertEquals(2,opened[0]);
                assertEquals(PICK.size,file.length());
            }
        }finally{org.junit.Assert.assertTrue(file.delete());}
    }

    private static MatrixCursor row(String type){
        return row(PICK,type);
    }

    private static MatrixCursor row(Entry file,String type){
        MatrixCursor cursor=new MatrixCursor(new String[]{Document.COLUMN_MIME_TYPE,Document.COLUMN_FLAGS,
                Document.COLUMN_DISPLAY_NAME,Document.COLUMN_SIZE,Document.COLUMN_LAST_MODIFIED,
                Document.COLUMN_DOCUMENT_ID});
        cursor.addRow(new Object[]{type,FLAGS,file.name,file.size,file.modified,file.id});
        return cursor;
    }

    @Test public void genericDocumentTypesRoundTripThroughTheIndex()throws Exception{
        String key="local.selection-probe-"+UUID.randomUUID();
        try(Index index=new Index(ApplicationProvider.getApplicationContext())){
            try{
                index.scan(key,new Source(){
                    public String root(){return "root";}
                    public void list(String id,dev.picbranch.core.Sink sink,dev.picbranch.core.Cancel cancel)throws IOException{
                        for(String name:new String[]{"sample.txt","movie.mp4","item.png"})
                            sink.accept(new Entry("id-"+name,name,"application/octet-stream",false,123,456));
                    }
                    public java.io.InputStream open(String id){throw new AssertionError("No file reads");}
                    public void close(){}
                },()->{},()->{});
                var page=index.explorerPage(key,null,false,true,BrowseOrder.NAME,false,0,8);
                assertEquals(3,page.size());
                for(Entry file:page){
                    if(file.name.equals("movie.mp4"))assertEquals("video/mp4",file.mime);
                    if(file.name.equals("sample.txt"))assertEquals("text/plain",file.mime);
                    try(MatrixCursor fresh=row(file,"application/octet-stream")){
                        LocalSource.requireSelectedRow(fresh,file,Document.FLAG_SUPPORTS_MOVE);
                    }
                    try(MatrixCursor replaced=row(file,"application/pdf")){
                        assertThrows(IOException.class,()->LocalSource.requireSelectedRow(replaced,file,0));
                    }
                }
            }finally{index.clear(key);}
        }
    }

    @Test public void changingOnlyTheTypeInvalidatesThePreviousSelection()throws Exception{
        for(int flag:new int[]{0,Document.FLAG_SUPPORTS_DELETE,Document.FLAG_SUPPORTS_RENAME,Document.FLAG_SUPPORTS_MOVE}){
            try(MatrixCursor current=row("IMAGE/PNG")){
                LocalSource.requireSelectedRow(current,PICK,flag);
            }
            for(String type:new String[]{"video/mp4",Document.MIME_TYPE_DIR,null," "}){
                try(MatrixCursor changed=row(type)){
                    assertThrows(IOException.class,()->LocalSource.requireSelectedRow(changed,PICK,flag));
                }
            }
        }
    }

    @Test public void missingTypeFromPartialScanDoesNotMatchAnUnrelatedReplacement()throws Exception{
        for(String type:new String[]{null,""}){
            Entry partial=new Entry(PICK.id,PICK.name,type,false,PICK.size,PICK.modified);
            try(MatrixCursor confirmed=row("image/png");MatrixCursor other=row("video/mp4")){
                LocalSource.requireSelectedRow(confirmed,partial,Document.FLAG_SUPPORTS_RENAME);
                assertThrows(IOException.class,()->LocalSource.requireSelectedRow(other,partial,Document.FLAG_SUPPORTS_DELETE));
            }
        }
    }

    @Test public void partialOrAmbiguousResultCannotAuthorizeMutation()throws Exception{
        try(MatrixCursor current=row(PICK.mime)){
            Bundle loading=new Bundle();
            loading.putBoolean(DocumentsContract.EXTRA_LOADING,true);
            current.setExtras(loading);
            assertThrows(IOException.class,()->LocalSource.requireSelectedRow(current,PICK,Document.FLAG_SUPPORTS_DELETE));
            Bundle error=new Bundle();
            error.putString(DocumentsContract.EXTRA_ERROR,"offline");
            current.setExtras(error);
            assertThrows(IOException.class,()->LocalSource.requireSelectedRow(current,PICK,Document.FLAG_SUPPORTS_RENAME));
            current.setExtras(Bundle.EMPTY);
            LocalSource.requireSelectedRow(current,PICK,Document.FLAG_SUPPORTS_DELETE);
            current.addRow(new Object[]{PICK.mime,FLAGS,PICK.name,PICK.size,PICK.modified,"other-id"});
            assertThrows(IOException.class,()->LocalSource.requireSelectedRow(current,PICK,0));
        }
    }
}
