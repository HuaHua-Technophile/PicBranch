package dev.picbranch.ui;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import java.io.IOException;
import java.io.OutputStream;

/** Publish rendered pixels as a new image. EXIF-only changes use a separate in-place writer. */
final class EditorExport {
    private EditorExport(){}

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
