package dev.picbranch.ui;

import android.content.Context;
import android.graphics.Bitmap;
import com.bumptech.glide.Glide;
import com.bumptech.glide.Priority;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.Options;
import com.bumptech.glide.load.data.DataFetcher;
import com.bumptech.glide.load.model.ModelLoader;
import com.bumptech.glide.load.model.ModelLoaderFactory;
import com.bumptech.glide.load.model.MultiModelLoaderFactory;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.File;
import java.io.FileInputStream;
import java.util.concurrent.atomic.AtomicReference;

public final class UiImageFixture {
    private UiImageFixture() {}
    public static void install(Context context,String key,AtomicReference<byte[]> bytes) {
        install(context,key,()->{
            byte[] data=bytes.get();
            if(data==null)throw new IOException("offline test fixture");
            return new ByteArrayInputStream(data);
        });
    }
    static void install(Context context,String key,File file){install(context,key,()->new FileInputStream(file));}
    interface Open { InputStream stream()throws IOException; }
    static void install(Context context,String key,Open open) {
        install(context,key,id->open.stream());
    }
    interface OpenPhoto { InputStream stream(String id)throws IOException; }
    static void install(Context context,String key,OpenPhoto open) {
        PhotoRequests.install(context);
        Glide.get(context).getRegistry().prepend(PhotoRequests.Photo.class,InputStream.class,
            new ModelLoaderFactory<PhotoRequests.Photo,InputStream>() {
                @Override public ModelLoader<PhotoRequests.Photo,InputStream> build(MultiModelLoaderFactory factory) {
                    return new ModelLoader<PhotoRequests.Photo,InputStream>() {
                        public boolean handles(PhotoRequests.Photo photo) { return key.equals(photo.key); }
                        public LoadData<InputStream> buildLoadData(PhotoRequests.Photo photo,int w,int h, Options options) {
                            return new LoadData<>(photo,new DataFetcher<InputStream>() {
                                InputStream active;
                                public void loadData(Priority p, DataCallback<? super InputStream> cb) {
                                    try{active=open.stream(photo.id);cb.onDataReady(active);}
                                    catch(IOException unavailable){cb.onLoadFailed(unavailable);}
                                }
                                public void cleanup() {if(active!=null)try{active.close();}catch(IOException ignored){}}
                                public void cancel() {}
                                public Class<InputStream> getDataClass() { return InputStream.class; }
                                public DataSource getDataSource() { return DataSource.REMOTE; }
                            });
                        }
                    };
                }
                public void teardown() {}
            });
    }
    public static byte[] png(int color,int width,int height) {
        Bitmap b = Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
        b.eraseColor(color);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        b.compress(Bitmap.CompressFormat.PNG,100,out); b.recycle();
        return out.toByteArray();
    }
}
