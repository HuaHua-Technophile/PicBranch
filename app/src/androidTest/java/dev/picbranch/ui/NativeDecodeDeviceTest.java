package dev.picbranch.ui;

import static org.junit.Assert.*;
import android.content.Context;
import android.graphics.*;
import android.media.ExifInterface;
import android.os.Bundle;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import com.bumptech.glide.load.Options;
import com.bumptech.glide.load.engine.Resource;
import java.io.*;
import java.nio.file.Files;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class NativeDecodeDeviceTest {
    private final Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
    private Resource<Bitmap> read(byte[] bytes,int mask)throws IOException{
        Options o=new Options();o.set(NativePictureDecoder.MODE,NativePictureDecoder.NATIVE|mask);
        return new NativePictureDecoder(context).decode(new ByteArrayInputStream(bytes),300,300,o);
    }
    private static byte[] encode(Bitmap b,Bitmap.CompressFormat format){
        ByteArrayOutputStream out=new ByteArrayOutputStream();assertTrue(b.compress(format,95,out));return out.toByteArray();
    }
    @Test public void realExifOrientationCanBeBypassed()throws Exception{
        File jpg=File.createTempFile("orientation",".jpg",context.getCacheDir());
        try{
            Bitmap b=Bitmap.createBitmap(64,32,Bitmap.Config.ARGB_8888);b.eraseColor(Color.BLUE);
            Files.write(jpg.toPath(),encode(b,Bitmap.CompressFormat.JPEG));b.recycle();
            ExifInterface exif=new ExifInterface(jpg.getPath());exif.setAttribute(ExifInterface.TAG_ORIENTATION,"6");exif.saveAttributes();
            byte[] data=Files.readAllBytes(jpg.toPath());
            Resource<Bitmap> turned=read(data,NativePictureDecoder.EXIF),raw=read(data,0);
            try{
                assertEquals(32,turned.get().getWidth());assertEquals(64,turned.get().getHeight());
                assertEquals(64,raw.get().getWidth());assertEquals(32,raw.get().getHeight());
                assertArrayEquals(new int[]{64,32},OriginalSize.measure(context,new ByteArrayInputStream(data),false));
                assertArrayEquals(new int[]{32,64},OriginalSize.measure(context,new ByteArrayInputStream(data),true));
            }finally{turned.recycle();raw.recycle();}
            Resource<Bitmap> cpu=read(data,NativePictureDecoder.SOFTWARE_SAMPLES);
            try{assertEquals("CPU 快照计入 Glide 的缓存预算",cpu.get().getAllocationByteCount()+64*32*4,cpu.getSize());}
            finally{cpu.recycle();}
        }finally{Files.deleteIfExists(jpg.toPath());}
    }
    @Test public void embeddedWideGamutIsPreservedOnlyWhenSelected()throws Exception{
        byte[] data;
        try(InputStream in=InstrumentationRegistry.getInstrumentation().getContext().getAssets().open("display-p3.png");
            ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buf=new byte[1024];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);data=out.toByteArray();
        }
        BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;
        BitmapFactory.decodeByteArray(data,0,data.length,bounds);
        Resource<Bitmap> wide=read(data,NativePictureDecoder.WIDE),sdr=read(data,0);
        String profiles="ICC bounds="+bounds.outColorSpace+" wide="+wide.get().getColorSpace()+" SDR="+sdr.get().getColorSpace();
        try{assertTrue(profiles,wide.get().getColorSpace().isWideGamut());assertTrue(profiles,sdr.get().getColorSpace().isSrgb());}
        finally{wide.recycle();sdr.recycle();}
    }
    @Test @SdkSuppress(minSdkVersion=34) public void compressedUltraHdrRetainsGainMap()throws Exception{
        Bitmap base=Bitmap.createBitmap(64,32,Bitmap.Config.ARGB_8888);base.eraseColor(Color.rgb(120,136,100));
        Bitmap gain=Bitmap.createBitmap(16,8,Bitmap.Config.ARGB_8888);gain.eraseColor(Color.LTGRAY);
        Gainmap map=new Gainmap(gain);map.setRatioMax(4,4,4);map.setDisplayRatioForFullHdr(4);
        base.setGainmap(map);byte[] data=encode(base,Bitmap.CompressFormat.JPEG);
        Resource<Bitmap> decoded=read(data,NativePictureDecoder.HDR);
        try{assertTrue("平台 JPEG 与解码链应保留 gain map",decoded.get().hasGainmap());}
        finally{decoded.recycle();base.recycle();gain.recycle();}
        Bundle result=new Bundle(); result.putString(android.app.Instrumentation.REPORT_KEY_STREAMRESULT,
                "\nUltra HDR JPEG gainmap preserved; display capability is checked separately.\n");
        InstrumentationRegistry.getInstrumentation().sendStatus(2,result);
    }
}
