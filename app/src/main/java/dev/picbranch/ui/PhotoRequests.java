package dev.picbranch.ui;

import dev.picbranch.Diagnostics;

import android.content.Context;
import android.widget.ImageView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.Priority;
import com.bumptech.glide.Registry;
import com.bumptech.glide.RequestBuilder;
import com.bumptech.glide.RequestManager;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.EncodeStrategy;
import com.bumptech.glide.load.Options;
import com.bumptech.glide.load.data.DataFetcher;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.bitmap.DownsampleStrategy;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.bumptech.glide.load.model.ModelLoader;
import com.bumptech.glide.load.model.ModelLoaderFactory;
import com.bumptech.glide.load.model.MultiModelLoaderFactory;
import com.bumptech.glide.load.Key;

import dev.picbranch.App;
import dev.picbranch.Catalog;
import dev.picbranch.core.Entry;
import dev.picbranch.core.HomePhotoId;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;

/** A model has no address or credential in its diagnostic representation. */
final class PhotoRequests {
    static final int THUMB_SIZE = 256;
    // Glide can display Android's animated drawables, but has no resource encoder for them.
    private static final DiskCacheStrategy ENCODABLE_RESOURCE = new DiskCacheStrategy() {
        @Override public boolean isDataCacheable(DataSource source) { return false; }
        @Override public boolean decodeCachedData() { return false; }
        @Override public boolean decodeCachedResource() { return true; }
        @Override public boolean isResourceCacheable(boolean alternateKey, DataSource source, EncodeStrategy encoding) {
            return encoding != EncodeStrategy.NONE
                    && DiskCacheStrategy.RESOURCE.isResourceCacheable(alternateKey, source, encoding);
        }
    };

    static final class ThumbDecode extends DownsampleStrategy {
        static final ThumbDecode INSTANCE = new ThumbDecode();
        private ThumbDecode() {}
        @Override public float getScaleFactor(int w, int h, int targetW, int targetH) {
            float fill = CENTER_OUTSIDE.getScaleFactor(w,h,targetW,targetH);
            // A narrow panorama can have millions of pixels before the square crop.
            // Bound the intermediate long edge and let the final crop fill the tile.
            float cap = 4f * Math.max(targetW,targetH) / Math.max(w,h);
            return Math.min(1f,Math.min(fill,cap));
        }
        @Override public SampleSizeRounding getSampleSizeRounding(int w,int h,int tw,int th) {
            return SampleSizeRounding.QUALITY;
        }
    }
    private static boolean registered;
    private static PreviewVersions previews;
    private static dev.picbranch.PhotoEpochs epochs;
    private static dev.picbranch.render.RenderOptions rendering;

    static final class Photo implements Key {
        final String key, id, identity, signature;
        final long size, modified, changed, generation,epoch;
        Photo(String key, Entry entry, long generation) {
            this(key,entry.id,entry.size,entry.modified,entry.changed,generation,fileEpoch(key,entry.id));
        }
        Photo(String key, String id, long size, long modified, long generation) {
            this(key,id,size,modified,-1,generation,fileEpoch(key,id));
        }
        private static long fileEpoch(String key,String id){
            if(epochs==null)return 0;
            HomePhotoId photo=Catalog.homeFeed(key)?HomePhotoId.unpack(id):null;
            return photo==null?epochs.get(key,id):epochs.get(photo.source(),photo.id());
        }
        private Photo(String key,String id,long size,long modified,long changed,long generation,long epoch) {
            this.key = key;
            this.id = id;
            this.size = size;
            this.modified = modified;
            this.changed = changed;
            this.generation = generation;
            // Length-prefix opaque identifiers. A zero timestamp means the provider cannot version the file.
            String version = modified > 0 ? "m" + modified : "g" + generation;
            this.epoch=epoch;
            identity = key.length() + ":" + key + id.length() + ":" + id + ":" + size
                    + (changed>0?":c"+changed:"") + (epoch==0?"":":e"+epoch);
            this.signature = identity + ":" + version;
        }
        @Override public boolean equals(Object b) {
            return b instanceof Photo && signature.equals(((Photo) b).signature);
        }
        @Override public int hashCode() { return signature.hashCode(); }
        @Override public String toString() { return "PicBranch image"; }
        @Override public void updateDiskCacheKey(MessageDigest digest) {
            digest.update(signature.getBytes(Key.CHARSET));
        }
    }

    private static final class Preview {
        final Photo photo;
        final String identity;
        Preview(Photo photo, String identity) { this.photo = photo; this.identity = identity; }
        @Override public String toString() { return "PicBranch cached preview"; }
    }

    private static final class Read implements DataFetcher<InputStream> {
        private final Photo photo;
        private final Catalog catalog;
        private volatile boolean canceled;
        private InputStream current;
        Read(Catalog catalog, Photo photo) { this.catalog = catalog; this.photo = photo; }

        @Override public void loadData(Priority priority, DataCallback<? super InputStream> callback) {
            try {
                if (canceled) { callback.onDataReady(null); return; }
                InputStream stream = catalog.open(photo.key, photo.id);
                synchronized (this) { current = stream; }
                if (canceled) {
                    cleanup();
                    callback.onDataReady(null);
                    return;
                }
                callback.onDataReady(stream);
            } catch (IOException | RuntimeException e) {
                if(!canceled)Diagnostics.log(Diagnostics.Event.IMAGE_READ_FAILED,e);
                callback.onLoadFailed(new IOException("Unable to read image source"));
            }
        }
        @Override public void cleanup() {
            InputStream stream;
            synchronized (this) { stream = current; current = null; }
            if (stream != null) try { stream.close(); } catch (IOException ignored) { }
        }
        // cancel() may run on Android's main thread. Never close an SMB handle there.
        @Override public void cancel() { canceled = true; }
        @Override public Class<InputStream> getDataClass() { return InputStream.class; }
        @Override public DataSource getDataSource() { return DataSource.REMOTE; }
    }

    static synchronized void install(Context context) {
        // An application recreated in the same VM owns a new catalog and new file versions.
        if (registered && epochs == App.get(context).epochs()) return;
        Catalog catalog = App.get(context).catalog();
        epochs=App.get(context).epochs();
        previews = new PreviewVersions(context.getApplicationContext());
        rendering=new dev.picbranch.render.RenderOptions(context);
        Registry registry = Glide.get(context).getRegistry();
        BoundedExifOrientation.install(registry);
        NativePictureDecoder.install(context, registry);
        registry.prepend(Photo.class, InputStream.class,
            new ModelLoaderFactory<Photo, InputStream>() {
                @Override public ModelLoader<Photo, InputStream> build(MultiModelLoaderFactory factory) {
                    return new ModelLoader<Photo, InputStream>() {
                        @Override public boolean handles(Photo photo) { return true; }
                        @Override public LoadData<InputStream> buildLoadData(Photo photo, int w, int h, Options options) {
                            return new LoadData<>(photo, new Read(catalog, photo));
                        }
                    };
                }
                @Override public void teardown() { }
            });
        registry.prepend(Preview.class, InputStream.class,
            new ModelLoaderFactory<Preview, InputStream>() {
                @Override public ModelLoader<Preview, InputStream> build(MultiModelLoaderFactory factory) {
                    return new ModelLoader<Preview, InputStream>() {
                        @Override public boolean handles(Preview preview) { return true; }
                        @Override public LoadData<InputStream> buildLoadData(Preview preview, int w, int h, Options options) {
                            Long previous = previews.find(preview.identity);
                            if (previous == null) return null;
                            Photo p = preview.photo;
                            Photo old = new Photo(p.key,p.id,p.size,p.modified,p.changed,previous,p.epoch);
                            return new LoadData<>(old, new DataFetcher<InputStream>() {
                                @Override public void loadData(Priority priority, DataCallback<? super InputStream> cb) { cb.onDataReady(null); }
                                @Override public void cleanup() {}
                                @Override public void cancel() {}
                                @Override public Class<InputStream> getDataClass() { return InputStream.class; }
                                @Override public DataSource getDataSource() { return DataSource.DATA_DISK_CACHE; }
                            });
                        }
                    };
                }
                @Override public void teardown() {}
            });
        registered = true;
    }

    static RequestBuilder<android.graphics.drawable.Drawable> thumbnail(RequestManager manager, Photo photo) {
        return thumbnail(manager,photo,true);
    }
    static RequestBuilder<android.graphics.drawable.Drawable> thumbnail(RequestManager manager, Photo photo, boolean crop) {
        return thumbnail(manager,photo,crop,THUMB_SIZE,THUMB_SIZE);
    }
    static RequestBuilder<android.graphics.drawable.Drawable> thumbnail(RequestManager manager, Photo photo,
            boolean crop,int width,int height) {
        return thumbnail(manager,photo,crop?ThumbnailForm.CROP:ThumbnailForm.FIT,width,height,true);
    }

    static RequestBuilder<android.graphics.drawable.Drawable> listThumbnail(RequestManager manager,Photo photo){
        return thumbnail(manager,photo,ThumbnailForm.ROW,THUMB_SIZE,THUMB_SIZE,true);
    }

    private enum ThumbnailForm {
        CROP(""),FIT(":fit"),ROW(":row");

        final String cacheSuffix;
        ThumbnailForm(String cacheSuffix){this.cacheSuffix=cacheSuffix;}

        RequestBuilder<android.graphics.drawable.Drawable> configure(RequestBuilder<android.graphics.drawable.Drawable> request){
            return switch(this){
                case CROP -> request.optionalCenterCrop().downsample(ThumbDecode.INSTANCE);
                case FIT -> request.optionalCenterInside();
                // Preserve the short edge of regular wide photos and bound very wide panoramas.
                case ROW -> request.dontTransform().downsample(ThumbDecode.INSTANCE);
            };
        }
    }

    private static RequestBuilder<android.graphics.drawable.Drawable> thumbnail(RequestManager manager,Photo photo,
            ThumbnailForm form,int width,int height,boolean reportFailure){
        RequestBuilder<android.graphics.drawable.Drawable> fresh = manager.load(photo).override(width,height)
            .diskCacheStrategy(ENCODABLE_RESOURCE).dontAnimate();
        fresh=form.configure(fresh);
        if(reportFailure)fresh=fresh.addListener(PREVIEW_ERRORS);
        boolean raw=rendering!=null && !rendering.exif();
        if(raw)fresh=fresh.set(NativePictureDecoder.MODE,NativePictureDecoder.NATIVE|NativePictureDecoder.THUMB);
        if (photo.modified > 0) return fresh;
        String identity=PreviewVersions.identity(photo,width,height,true)+form.cacheSuffix+(raw?":raw":"");
        RequestBuilder<android.graphics.drawable.Drawable> old=cached(manager,photo,identity,width,height,form);
        if(raw)old=old.set(NativePictureDecoder.MODE,NativePictureDecoder.NATIVE|NativePictureDecoder.THUMB);
        return fresh.thumbnail(old)
            .addListener(recordSuccess(identity,photo.generation));
    }

    // A cache-only probe in full() is allowed to miss, so only attach to actual thumbnail loads.
    private static final RequestListener<android.graphics.drawable.Drawable> PREVIEW_ERRORS =
            new RequestListener<android.graphics.drawable.Drawable>() {
                @Override public boolean onLoadFailed(GlideException err, Object model,
                        Target<android.graphics.drawable.Drawable> target, boolean first) {
                    Diagnostics.log(Diagnostics.Event.PREVIEW_FAILED);
                    return false;
                }
                @Override public boolean onResourceReady(android.graphics.drawable.Drawable d, Object model,
                        Target<android.graphics.drawable.Drawable> target, DataSource src, boolean first) {
                    return false;
                }
            };

    private static RequestBuilder<android.graphics.drawable.Drawable> cached(RequestManager manager, Photo photo,
            String identity,int w,int h,ThumbnailForm form){
        RequestBuilder<android.graphics.drawable.Drawable> request = manager.load(new Preview(photo,identity)).override(w,h)
            .diskCacheStrategy(ENCODABLE_RESOURCE).onlyRetrieveFromCache(true).dontAnimate();
        return form.configure(request);
    }
    private static RequestListener<android.graphics.drawable.Drawable> recordSuccess(String identity, long generation) {
        return new RequestListener<android.graphics.drawable.Drawable>() {
            @Override public boolean onLoadFailed(GlideException err, Object model, Target<android.graphics.drawable.Drawable> t, boolean first) {
                return false;
            }
            @Override public boolean onResourceReady(android.graphics.drawable.Drawable d, Object model,
                    Target<android.graphics.drawable.Drawable> t, DataSource src, boolean first) {
                previews.record(identity,generation);
                return false;
            }
        };
    }

    static void full(RequestManager manager, Photo photo, ImageView target, int width, int height,
                     com.bumptech.glide.request.RequestListener<android.graphics.drawable.Drawable> listener) {
        int[] size = displaySize(width, height, Runtime.getRuntime().maxMemory());
        dev.picbranch.render.RenderOptions config=new dev.picbranch.render.RenderOptions(target.getContext());
        RequestBuilder<android.graphics.drawable.Drawable> fresh=fullRequest(manager,photo,size,config).listener(listener);
        boolean nativeMode=nativeMode(config);
        RequestBuilder<android.graphics.drawable.Drawable> warm = thumbnail(manager,photo,ThumbnailForm.CROP,THUMB_SIZE,THUMB_SIZE,false).onlyRetrieveFromCache(true);
        if (photo.modified <= 0) {
            String identity = PreviewVersions.identity(photo,size[0],size[1],false)+(nativeMode?config.decodeKey():"");
            RequestBuilder<android.graphics.drawable.Drawable> historic=cached(manager,photo,identity,size[0],size[1],ThumbnailForm.FIT);
            if(nativeMode)historic=historic.dontTransform().set(NativePictureDecoder.MODE,nativeFlags(config)).diskCacheStrategy(DiskCacheStrategy.DATA);
            if(config.legacyPixels())historic=historic.disallowHardwareConfig();
            warm=historic.thumbnail(warm);
            fresh=fresh.addListener(recordSuccess(identity,photo.generation));
        }
        fresh.thumbnail(warm).into(target);
    }

    static Target<android.graphics.drawable.Drawable> preloadFull(RequestManager manager,Photo photo,Context context,int[] size){
        return fullRequest(manager,photo,size,new dev.picbranch.render.RenderOptions(context))
                .priority(Priority.LOW).preload();
    }

    private static boolean nativeMode(dev.picbranch.render.RenderOptions config){
        return !config.exif() || config.hdr() && android.os.Build.VERSION.SDK_INT>=34 || config.wide() || config.legacyPixels();
    }

    private static int nativeFlags(dev.picbranch.render.RenderOptions config){
        return NativePictureDecoder.NATIVE|(config.exif()?NativePictureDecoder.EXIF:0)
                |(config.hdr()?NativePictureDecoder.HDR:0)|(config.wide()?NativePictureDecoder.WIDE:0)
                |(config.legacyPixels()?NativePictureDecoder.SOFTWARE_SAMPLES:0);
    }

    private static RequestBuilder<android.graphics.drawable.Drawable> fullRequest(RequestManager manager,Photo photo,int[] size,
            dev.picbranch.render.RenderOptions config){
        RequestBuilder<android.graphics.drawable.Drawable> fresh = manager.load(photo).override(size[0], size[1]).optionalCenterInside()
            .diskCacheStrategy(ENCODABLE_RESOURCE).dontAnimate();
        if(nativeMode(config))fresh=fresh.dontTransform().set(NativePictureDecoder.MODE,nativeFlags(config)).diskCacheStrategy(DiskCacheStrategy.DATA);
        if(config.legacyPixels())fresh=fresh.disallowHardwareConfig();
        return fresh;
    }

    static int[] displaySize(int width, int height, long heapBytes) {
        width = Math.max(1, width);
        height = Math.max(1, height);
        double availablePixels = Math.min(6_000_000d, Math.max(250_000d, heapBytes / 64d));
        double scale = Math.min(2d, Math.min(3072d / Math.max(width, height),
            Math.sqrt(availablePixels / ((double) width * height))));
        return new int[]{Math.max(1, (int)(width * scale)), Math.max(1, (int)(height * scale))};
    }
}
