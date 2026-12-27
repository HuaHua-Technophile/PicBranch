package dev.picbranch.ui;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import android.util.Size;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/** Publish new rendered pixels only. EXIF-only edits use a separate in-place writer. */
final class EditorExport {
    private EditorExport(){}

    enum Format {
        // libjpeg-turbo's JPEG_MAX_DIMENSION is below the 16-bit field limit.
        JPEG("image/jpeg",".jpg",65500), PNG("image/png",".png",Integer.MAX_VALUE),
        WEBP("image/webp",".webp",16383);

        final String mime,suffix;
        final int maxEdge;
        Format(String mime,String suffix,int maxEdge){
            this.mime=mime;this.suffix=suffix;this.maxEdge=maxEdge;
        }
        Bitmap.CompressFormat encoder()throws IOException{
            if(this==JPEG)return Bitmap.CompressFormat.JPEG;
            if(this==PNG)return Bitmap.CompressFormat.PNG;
            if(Build.VERSION.SDK_INT>=30)return Bitmap.CompressFormat.WEBP_LOSSLESS;
            throw new IOException();
        }
    }

    record Options(Format format,int quality,int background,int edge){}
    record Choice(int edge,Size result){}
    interface Check {void verify(Uri pendingCopy) throws IOException;}

    static List<Choice> sizes(int width,int height,List<EditorOp> ops,Format format){
        int low=1,high=Math.max(width,height);
        while(low<high){
            int n=low+(high-low+1)/2;
            Size decoded=EditorSource.dimensions(width,height,n);
            if((long)decoded.getWidth()*decoded.getHeight()<=EditorSource.MAX_PIXELS
                    && fits(output(decoded,ops),format))low=n;
            else high=n-1;
        }
        ArrayList<Choice> choices=new ArrayList<>();
        for(int n:new int[]{low,4096,2560,1920,1280,720}){
            if(n>low || !choices.isEmpty() && n==choices.get(choices.size()-1).edge())continue;
            Size result=output(EditorSource.dimensions(width,height,n),ops);
            if(fits(result,format) && choices.stream().noneMatch(item->item.result().equals(result)))
                choices.add(new Choice(n,result));
        }
        return choices;
    }

    private static boolean fits(Size size,Format format){
        return Math.max(size.getWidth(),size.getHeight())<=format.maxEdge;
    }

    private static Size output(Size size,List<EditorOp> ops){
        for(EditorOp op:ops)size=op.outputSize(size);
        return size;
    }

    // The worker owns this export buffer. Composite without a second full-resolution bitmap.
    static void flattenOwned(Bitmap image,Options options){
        if(options.format()==Format.JPEG && image.hasAlpha()){
            new Canvas(image).drawColor(options.background(),PorterDuff.Mode.DST_OVER);
            image.setHasAlpha(false);
        }
    }

    static Uri publish(Context context,Bitmap image,boolean png,int quality) throws IOException {
        return publish(context,image,new Options(png?Format.PNG:Format.JPEG,quality,Color.WHITE,0),ignored->{});
    }

    static Uri publish(Context context,Bitmap image,Options options,Check access) throws IOException {
        var resolver=context.getContentResolver();
        Format format=options.format();
        var encoder=format.encoder();
        if(!fits(new Size(image.getWidth(),image.getHeight()),format))throw new IOException();
        if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
        ContentValues values=new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME,"PicBranch_"+System.currentTimeMillis()+format.suffix);
        values.put(MediaStore.Images.Media.MIME_TYPE,format.mime);
        if(Build.VERSION.SDK_INT>=29){
            values.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/PicBranch");
            values.put(MediaStore.Images.Media.IS_PENDING,1);
        }
        Uri uri=resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);
        if(uri==null)throw new IOException();
        boolean done=false;
        try {
            try(OutputStream out=resolver.openOutputStream(uri,"w")){
                if(out==null || !image.compress(encoder,options.quality(),out))throw new IOException();
            }
            if(Build.VERSION.SDK_INT>=29){
                BitmapFactory.Options bounds=new BitmapFactory.Options();
                bounds.inJustDecodeBounds=true;
                try(var stream=resolver.openInputStream(uri)){
                    if(stream==null)throw new IOException();
                    BitmapFactory.decodeStream(stream,null,bounds);
                }
                if(bounds.outWidth!=image.getWidth() || bounds.outHeight!=image.getHeight()
                        || !format.mime.equals(bounds.outMimeType))throw new IOException();
                if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
                access.verify(uri);
                values.clear();
                values.put(MediaStore.Images.Media.IS_PENDING,0);
                if(resolver.update(uri,values,null,null)!=1)throw new IOException();
            }
            done=true;
            return uri;
        } finally {
            // Never remove a row already published by a provider despite an ambiguous update.
            if(!done){
                if(Build.VERSION.SDK_INT>=29)resolver.delete(uri,MediaStore.Images.Media.IS_PENDING+"=?",new String[]{"1"});
                else resolver.delete(uri,null,null);
            }
        }
    }
}
