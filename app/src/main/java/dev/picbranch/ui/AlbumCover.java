package dev.picbranch.ui;

import android.app.Activity;
import android.graphics.drawable.Drawable;
import android.widget.ImageView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.RequestBuilder;
import com.bumptech.glide.RequestManager;
import dev.picbranch.core.Entry;
import dev.picbranch.index.Index.FolderPreview;
import java.util.ArrayList;
import java.util.HashSet;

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
    public static void showFolder(Activity activity,ImageView target,String source,FolderPreview preview,long generation,
                                  boolean row,int ratioWidth,int ratioHeight){
        PhotoRequests.install(activity);
        target.setScaleType(ImageView.ScaleType.CENTER_CROP);
        RequestManager manager=Glide.with(activity);
        int scale=PhotoRequests.THUMB_SIZE/Math.max(ratioWidth,ratioHeight);
        int width=scale*ratioWidth,height=scale*ratioHeight;
        ArrayList<Entry> candidates=new ArrayList<>(3);
        HashSet<String> ids=new HashSet<>();
        for(Entry image:new Entry[]{preview.selected(),preview.automatic(),preview.alternate()})
            if(image!=null && ids.add(image.id))candidates.add(image);
        RequestBuilder<Drawable> fallback=null;
        for(int i=candidates.size()-1;i>=0;i--){
            RequestBuilder<Drawable> request=folderRequest(manager,source,candidates.get(i),generation,row,width,height);
            fallback=fallback==null?request:request.error(fallback);
        }
        if(fallback!=null)fallback.into(target);
    }

    private static RequestBuilder<Drawable> folderRequest(RequestManager manager,String source,Entry image,long generation,
                                                          boolean row,int width,int height){
        PhotoRequests.Photo photo=new PhotoRequests.Photo(source,image,generation);
        return row?PhotoRequests.listThumbnail(manager,photo):PhotoRequests.thumbnail(manager,photo,true,width,height);
    }

    public static void clear(Activity activity, ImageView target) {
        if (!activity.isDestroyed()) Glide.with(activity).clear(target);
    }
}
