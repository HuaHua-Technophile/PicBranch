package dev.picbranch.ui;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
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

    static EditorSource read(InputStream stream) throws IOException {
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        byte[] buf=new byte[65536];
        for(int n;(n=stream.read(buf))!=-1;){
            if(n==0 || bytes.size()+n>64*1024*1024 || Thread.currentThread().isInterrupted())throw new IOException();
            bytes.write(buf,0,n);
        }
        return new EditorSource(bytes.toByteArray());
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

    Bitmap decode(Context context,int edge) throws Exception {
        float scale=Math.min(1f,(float)edge/Math.max(width,height));
        int w=Math.max(1,Math.round(width*scale)),h=Math.max(1,Math.round(height*scale));
        if((long)w*h>32_000_000L)throw new IOException();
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
        for(EditorOp op:ops){
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            Bitmap next=op.apply(owned);
            if(next==null)throw new IOException();
            if(next!=owned)owned.recycle();
            if(!next.isMutable() || next.getConfig()!=Bitmap.Config.ARGB_8888){
                owned=next.copy(Bitmap.Config.ARGB_8888,true);
                next.recycle();
            }else owned=next;
        }
        return owned;
    }

    static Uri publish(Context context,Bitmap image,boolean png,int quality) throws IOException {
        var resolver=context.getContentResolver();
        ContentValues values=new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME,"PicBranch_"+System.currentTimeMillis()+(png?".png":".jpg"));
        values.put(MediaStore.Images.Media.MIME_TYPE,png?"image/png":"image/jpeg");
        if(Build.VERSION.SDK_INT>=29){
            values.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/PicBranch");
            values.put(MediaStore.Images.Media.IS_PENDING,1);
        }
        Uri uri=resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);
        if(uri==null)throw new IOException();
        boolean done=false;
        try {
            try(OutputStream out=resolver.openOutputStream(uri,"w")){
                if(out==null || !image.compress(png?Bitmap.CompressFormat.PNG:Bitmap.CompressFormat.JPEG,quality,out))
                    throw new IOException();
            }
            if(Build.VERSION.SDK_INT>=29){
                values.clear();
                values.put(MediaStore.Images.Media.IS_PENDING,0);
                if(resolver.update(uri,values,null,null)!=1)throw new IOException();
            }
            done=true;
            return uri;
        } finally {
            if(!done)resolver.delete(uri,null,null);
        }
    }
}
