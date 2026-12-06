package dev.picbranch.ui;

import android.app.Activity;
import android.widget.ImageView;
import com.bumptech.glide.Glide;
import dev.picbranch.core.Entry;

/** Home and gallery use the same model and 256px resource cache. */
public final class AlbumCover {
    private AlbumCover() {}
    public static void show(Activity activity, ImageView target, String source, Entry image, long generation) {
        show(activity,target,source,image,generation,true);
    }
    public static void show(Activity activity, ImageView target, String source, Entry image, long generation, boolean crop) {
        show(activity,target,source,image,generation,crop,1,1);
    }
    public static void show(Activity activity,ImageView target,String source,Entry image,long generation,
                            boolean crop,int ratioWidth,int ratioHeight) {
        PhotoRequests.install(activity);
        target.setScaleType(crop ? ImageView.ScaleType.CENTER_CROP : ImageView.ScaleType.FIT_CENTER);
        int scale=crop?PhotoRequests.THUMB_SIZE/Math.max(ratioWidth,ratioHeight):PhotoRequests.THUMB_SIZE;
        int width=crop?scale*ratioWidth:scale;
        int height=crop?scale*ratioHeight:scale;
        PhotoRequests.thumbnail(Glide.with(activity),new PhotoRequests.Photo(source,image,generation),crop,width,height).into(target);
    }

    public static void showList(Activity activity,ImageView target,String source,Entry image,long generation){
        PhotoRequests.install(activity);
        target.setScaleType(ImageView.ScaleType.CENTER_CROP);
        // Keep the source proportions in the cache. The view crops to the row's measured shape.
        PhotoRequests.listThumbnail(Glide.with(activity),new PhotoRequests.Photo(source,image,generation)).into(target);
    }
    public static void clear(Activity activity, ImageView target) {
        if (!activity.isDestroyed()) Glide.with(activity).clear(target);
    }
}
