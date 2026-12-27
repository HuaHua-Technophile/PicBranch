package dev.picbranch.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.os.Build;
import androidx.exifinterface.media.ExifInterface;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import dev.picbranch.App;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.List;

/** Keep a bounded snapshot so disconnected or replaced sources never change the export. */
final class EditorSource {
    private final byte[] data;
    final int width,height;
    final FrameTools.Info info;

    static EditorSource open(Context context,String key,String id) throws IOException {
        try(InputStream stream=App.get(context).catalog().open(key,id)){
            return read(stream);
        }
    }

    private static final int MAX_BYTES=64*1024*1024;
    static final int MAX_PIXELS=32_000_000;

    static EditorSource read(InputStream stream) throws IOException {
        // Read into the owned buffer. Avoid a second 64 MiB copy at the limit.
        byte[] bytes=new byte[65536];
        int length=0;
        while(true){
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            if(length==bytes.length){
                int next=stream.read();
                if(next<0)break;
                if(length==MAX_BYTES)throw new IOException();
                bytes=java.util.Arrays.copyOf(bytes,Math.min(MAX_BYTES,length*2));
                bytes[length++]=(byte)next;
            }
            int n=stream.read(bytes,length,Math.min(65536,bytes.length-length));
            if(n<0)break;
            if(n==0)throw new IOException();
            length+=n;
        }
        return new EditorSource(length==bytes.length?bytes:java.util.Arrays.copyOf(bytes,length));
    }

    private EditorSource(byte[] data) throws IOException {
        this.data=data;
        BitmapFactory.Options bounds=new BitmapFactory.Options();
        bounds.inJustDecodeBounds=true;
        BitmapFactory.decodeByteArray(data,0,data.length,bounds);
        int w=bounds.outWidth,h=bounds.outHeight;
        if(w<=0 || h<=0 || (long)w*h>250_000_000L)throw new IOException();
        FrameTools.Info metadata=FrameTools.Info.EMPTY;
        try {
            ExifInterface exif=new ExifInterface(new ByteArrayInputStream(data));
            if(exif.getRotationDegrees()%180!=0){int tmp=w;w=h;h=tmp;}
            metadata=FrameTools.Info.read(exif);
        } catch(IOException | RuntimeException ignored){ /* Optional camera metadata. */ }
        width=w;height=h;info=metadata;
    }

    static android.util.Size dimensions(int width,int height,int edge){
        if(edge<=0)throw new IllegalArgumentException();
        double scale=Math.min(1d,(double)edge/Math.max(width,height));
        return new android.util.Size(Math.max(1,(int)Math.round(width*scale)),
                Math.max(1,(int)Math.round(height*scale)));
    }

    Bitmap decode(Context context,int edge) throws Exception {
        var size=dimensions(width,height,edge);
        int w=size.getWidth(),h=size.getHeight();
        if((long)w*h>MAX_PIXELS)throw new IOException();
        if(Build.VERSION.SDK_INT>=28){
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(ByteBuffer.wrap(data)),(decoder,header,source)->{
                decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                decoder.setMutableRequired(true);decoder.setTargetColorSpace(android.graphics.ColorSpace.get(android.graphics.ColorSpace.Named.SRGB));
                decoder.setTargetSize(w,h);
            });
        }
        var glide=Glide.with(context.getApplicationContext());
        var task=glide.asBitmap().load(data).skipMemoryCache(true).diskCacheStrategy(DiskCacheStrategy.NONE)
                .disallowHardwareConfig().fitCenter().submit(w,h);
        try {return task.get().copy(Bitmap.Config.ARGB_8888,true);}
        finally {glide.clear(task);}
    }

    static Bitmap render(Bitmap owned,List<EditorOp> ops) throws IOException {
        if(owned==null)throw new IOException();
        try{
            for(EditorOp op:ops){
                if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
                Bitmap next=op.apply(owned);
                if(next==null)throw new IOException();
                if(next!=owned)owned.recycle();
                owned=next;
                if(!owned.isMutable() || owned.getConfig()!=Bitmap.Config.ARGB_8888){
                    Bitmap mutable=owned.copy(Bitmap.Config.ARGB_8888,true);
                    if(mutable==null)throw new IOException();
                    owned.recycle();
                    owned=mutable;
                }
            }
            Bitmap result=owned;
            owned=null;
            return result;
        }finally{if(owned!=null)owned.recycle();}
    }
}
