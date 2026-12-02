package dev.picbranch.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ColorSpace;
import android.graphics.Matrix;
import com.bumptech.glide.Glide;
import com.bumptech.glide.Registry;
import com.bumptech.glide.load.ImageHeaderParserUtils;
import com.bumptech.glide.load.Option;
import com.bumptech.glide.load.Options;
import com.bumptech.glide.load.ResourceDecoder;
import com.bumptech.glide.load.engine.Resource;
import com.bumptech.glide.util.ByteBufferUtil;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;

/** Opt-in static image decoder. Keeps original encoded data on disk, including ICC and JPEG gain maps. */
final class NativePictureDecoder implements ResourceDecoder<InputStream,Bitmap> {
    static final int NATIVE=8, EXIF=1, HDR=2, WIDE=4, THUMB=16, SOFTWARE_SAMPLES=32;
    static final Option<Integer> MODE=Option.disk("dev.picbranch.decode.native.1",0,
            (key,value,digest)->{digest.update(key);digest.update(value.byteValue());});
    private final Context context;
    NativePictureDecoder(Context c){context=c.getApplicationContext();}
    static void install(Context c,Registry r) {
        NativePictureDecoder stream=new NativePictureDecoder(c);
        r.prepend(Registry.BUCKET_BITMAP,InputStream.class,Bitmap.class,stream);
        r.prepend(Registry.BUCKET_BITMAP,ByteBuffer.class,Bitmap.class,new ResourceDecoder<ByteBuffer,Bitmap>(){
            public boolean handles(ByteBuffer b,Options o){return (o.get(MODE)&NATIVE)!=0;}
            public Resource<Bitmap> decode(ByteBuffer b,int w,int h,Options o)throws IOException{
                return stream.decode(ByteBufferUtil.toStream(b.asReadOnlyBuffer()),w,h,o);
            }
        });
    }
    @Override public boolean handles(InputStream data,Options opts){return (opts.get(MODE)&NATIVE)!=0;}
    @Override public Resource<Bitmap> decode(InputStream data,int targetW,int targetH,Options opts)throws IOException{
        int mode=opts.get(MODE);
        InputStream in=data.markSupported()?data:new BufferedInputStream(data);
        int orientation=1;
        if((mode&EXIF)!=0){
            Glide g=Glide.get(context);
            orientation=ImageHeaderParserUtils.getOrientation(g.getRegistry().getImageHeaderParsers(),in,g.getArrayPool());
        }
        BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;
        in.mark(5*1024*1024);BitmapFactory.decodeStream(in,null,bounds);in.reset();
        if(bounds.outWidth<1 || bounds.outHeight<1)return null;
        boolean swap=orientation>=5 && orientation<=8;
        int w=swap?bounds.outHeight:bounds.outWidth,h=swap?bounds.outWidth:bounds.outHeight;
        boolean wide=(mode&WIDE)!=0 && bounds.outColorSpace!=null && bounds.outColorSpace.isWideGamut();
        double budget=Math.min(wide?3_000_000d:6_000_000d,Runtime.getRuntime().maxMemory()/(wide?96d:64d));
        BitmapFactory.Options decode=new BitmapFactory.Options();decode.inSampleSize=1;
        int maxW=Math.max(1,targetW),maxH=Math.max(1,targetH);
        boolean thumb=(mode&THUMB)!=0;
        if(thumb)budget=Math.min(budget,650_000);
        double ratio=thumb?Math.min(w/(double)maxW,h/(double)maxH):Math.max(w/(double)maxW,h/(double)maxH);
        while(decode.inSampleSize*2L<=ratio)decode.inSampleSize*=2;
        while((double)w*h/decode.inSampleSize/decode.inSampleSize>budget
                || Math.max(w,h)/(double)decode.inSampleSize>(thumb?1536:4096))decode.inSampleSize*=2;
        decode.inPreferredConfig=wide?Bitmap.Config.RGBA_F16:Bitmap.Config.ARGB_8888;
        if(wide){
            ColorSpace cs=bounds.outColorSpace;
            boolean representable=cs instanceof ColorSpace.Rgb && (android.os.Build.VERSION.SDK_INT>=34
                    || ((ColorSpace.Rgb)cs).getTransferParameters()!=null);
            decode.inPreferredColorSpace=representable?cs:ColorSpace.get(ColorSpace.Named.DISPLAY_P3);
        }else decode.inPreferredColorSpace=ColorSpace.get(ColorSpace.Named.SRGB);
        Bitmap raw=BitmapFactory.decodeStream(in,null,decode);
        if(raw==null)return null;
        // Some high-bit-depth codecs choose an extended float surface even for an sRGB request.
        if(!wide && (mode&HDR)==0 && raw.getColorSpace()!=null && !raw.getColorSpace().isSrgb()){
            Bitmap srgb=Bitmap.createBitmap(raw.getWidth(),raw.getHeight(),Bitmap.Config.ARGB_8888,raw.hasAlpha(),
                    ColorSpace.get(ColorSpace.Named.SRGB));
            new android.graphics.Canvas(srgb).drawBitmap(raw,null,new android.graphics.Rect(0,0,srgb.getWidth(),srgb.getHeight()),null);
            raw.recycle();raw=srgb;
        }
        Bitmap shown=orient(raw,orientation);
        if(shown!=raw)raw.recycle();
        int samples=(mode&SOFTWARE_SAMPLES)!=0?dev.picbranch.render.SoftwarePixels.prepare(shown):0;
        return new Resource<Bitmap>() {
            public Class<Bitmap> getResourceClass(){return Bitmap.class;}
            public Bitmap get(){return shown;}
            public int getSize(){return shown.getAllocationByteCount()+samples;}
            public void recycle(){if(samples!=0)dev.picbranch.render.SoftwarePixels.release(shown);shown.recycle();}
        };
    }
    private static Bitmap orient(Bitmap raw,int exif){
        if(exif<2 || exif>8)return raw;
        Matrix m=new Matrix();
        switch(exif){
            case 2:m.setScale(-1,1);break; case 3:m.setRotate(180);break; case 4:m.setScale(1,-1);break;
            case 5:m.setRotate(90);m.postScale(-1,1);break;case 6:m.setRotate(90);break;
            case 7:m.setRotate(270);m.postScale(-1,1);break;case 8:m.setRotate(270);break;
        }
        return Bitmap.createBitmap(raw,0,0,raw.getWidth(),raw.getHeight(),m,true);
    }
}
