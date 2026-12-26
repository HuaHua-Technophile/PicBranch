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
