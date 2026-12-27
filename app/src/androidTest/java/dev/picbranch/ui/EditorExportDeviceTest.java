package dev.picbranch.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.RectF;
import android.net.Uri;
import android.provider.MediaStore;
import android.util.Size;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.ui.EditorExport.Format;
import dev.picbranch.ui.EditorExport.Options;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Test;
import static org.junit.Assert.*;

public final class EditorExportDeviceTest {
    private static Context app(){
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertEquals("dev.picbranch.audit",app.getPackageName());
        return app;
    }

    @Test public void exportSizeUsesRoundedPixelsAndPostCropGeometry()throws Exception{
        var large=EditorExport.sizes(8000,6000,List.of(),Format.JPEG).get(0);
        assertTrue(large.edge()>4096 && large.edge()<8000);
        assertTrue((long)large.result().getWidth()*large.result().getHeight()<=EditorSource.MAX_PIXELS);
        var next=EditorSource.dimensions(8000,6000,large.edge()+1);
        assertTrue((long)next.getWidth()*next.getHeight()>EditorSource.MAX_PIXELS);
        assertEquals(16383,EditorExport.sizes(27000,700,List.of(),Format.WEBP).get(0).edge());
        assertEquals(65500,EditorExport.sizes(65500,100,List.of(),Format.JPEG).get(0).edge());
        assertEquals(65500,EditorExport.sizes(100,65501,List.of(),Format.JPEG).get(0).edge());
        assertEquals(65500,EditorExport.sizes(65535,100,List.of(),Format.JPEG).get(0).edge());
        assertEquals(65535,EditorExport.sizes(65535,100,List.of(),Format.PNG).get(0).edge());
        var crop=new CropTools.Transform(new float[]{0,0,1,0,1,1,0,1},new int[3],new RectF(.25f,0,.75f,1));
        List<EditorOp> ops=List.of(crop);
        // The post-crop output fits the encoder, so the input must not be downscaled first.
        assertEquals(65535,EditorExport.sizes(65535,100,ops,Format.JPEG).get(0).edge());
        var source=EditorSource.read(new ByteArrayInputStream(UiImageFixture.png(Color.BLUE,1200,801)));
        var choices=EditorExport.sizes(source.width,source.height,ops,Format.PNG);
        assertEquals(List.of(new EditorExport.Choice(1200,new Size(600,801)),
                new EditorExport.Choice(720,new Size(360,481))),choices);
        for(var choice:choices){
            Bitmap rendered=EditorSource.render(source.decode(app(),choice.edge()),ops);
            try{assertEquals(choice.result(),new Size(rendered.getWidth(),rendered.getHeight()));}
            finally{rendered.recycle();}
        }
    }

    @Test public void snapshotAtBufferBoundaryAndRenderFailureReleaseOwnedBitmaps()throws Exception{
        byte[] bytes=UiImageFixture.png(Color.BLUE,10,9);
        for(int n:new int[]{65535,65536,65537}){
            var snapshot=EditorSource.read(new ByteArrayInputStream(Arrays.copyOf(bytes,n)));
            assertEquals(10,snapshot.width);
            assertEquals(9,snapshot.height);
        }
        Bitmap input=Bitmap.createBitmap(10,9,Bitmap.Config.ARGB_8888);
        Bitmap intermediate=Bitmap.createBitmap(7,8,Bitmap.Config.ARGB_8888);
        assertThrows(IOException.class,()->EditorSource.render(input,List.of(b->intermediate,b->null)));
        assertTrue(input.isRecycled());
        assertTrue(intermediate.isRecycled());
    }

    @Test @SdkSuppress(minSdkVersion=30)
    public void losslessCopiesKeepAlphaAndJpegUsesChosenMatte()throws Exception{
        var context=app();
        var resolver=context.getContentResolver();
        for(Format format:Format.values())for(int background:new int[]{Color.WHITE,Color.BLACK}){
            if(format!=Format.JPEG && background==Color.BLACK)continue;
            Bitmap sample=Bitmap.createBitmap(192,120,Bitmap.Config.ARGB_8888);
            sample.eraseColor(Color.TRANSPARENT);
            sample.setPixel(3,3,Color.BLUE);
            sample.setPixel(4,4,0x80ff0000);
            var options=new Options(format,95,background,192);
            Uri uri=null;
            try{
                EditorExport.flattenOwned(sample,options);
                uri=EditorExport.publish(context,sample,options,ignored->{});
                assertEquals(format.mime,resolver.getType(uri));
                try(var stream=resolver.openInputStream(uri)){
                    Bitmap saved=BitmapFactory.decodeStream(stream);
                    assertNotNull(saved);
                    try{
                        assertEquals(192,saved.getWidth());
                        assertEquals(120,saved.getHeight());
                        if(format==Format.JPEG){
                            int pixel=saved.getPixel(146,99);
                            assertEquals(255,Color.alpha(pixel));
                            assertTrue(Math.abs(Color.red(pixel)-Color.red(background))<=2);
                        }else{
                            assertEquals(Color.TRANSPARENT,saved.getPixel(146,99));
                            assertEquals(Color.BLUE,saved.getPixel(3,3));
                            assertEquals(0x80ff0000,saved.getPixel(4,4));
                        }
                    }finally{saved.recycle();}
                }
            }finally{
                sample.recycle();
                if(uri!=null)assertEquals(1,resolver.delete(uri,null,null));
            }
        }
    }

    @Test @SdkSuppress(minSdkVersion=29)
    public void accessLossBeforePublishRemovesOnlyPendingCopy()throws Exception{
        var context=app();
        var resolver=context.getContentResolver();
        var pending=new AtomicReference<Uri>();
        Bitmap image=Bitmap.createBitmap(42,37,Bitmap.Config.ARGB_8888);
        try{
            assertThrows(IOException.class,()->EditorExport.publish(context,image,
                    new Options(Format.PNG,100,Color.WHITE,42),uri->{
                        pending.set(uri);
                        try(var c=resolver.query(uri,new String[]{MediaStore.Images.Media.IS_PENDING},null,null,null)){
                            assertNotNull(c);
                            assertTrue(c.moveToFirst());
                            assertEquals(1,c.getInt(0));
                        }
                        throw new IOException("Synthetic access loss");
                    }));
            assertNotNull(pending.get());
            try(var c=resolver.query(pending.get(),new String[]{"_id"},null,null,null)){
                assertNotNull(c);
                assertEquals(0,c.getCount());
            }
        }finally{
            image.recycle();
            if(pending.get()!=null){
                String field=MediaStore.Images.Media.IS_PENDING;
                try(var c=resolver.query(pending.get(),new String[]{field},null,null,null)){
                    if(c!=null && c.moveToFirst() && c.getInt(0)==1)
                        resolver.delete(pending.get(),field+"=?",new String[]{"1"});
                }
            }
        }
    }
}
