package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.widget.ImageView;
import android.widget.Toast;
import com.bumptech.glide.Glide;
import com.bumptech.glide.RequestManager;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.bitmap.DownsampleStrategy;
import com.bumptech.glide.request.FutureTarget;
import com.bumptech.glide.signature.ObjectKey;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** Owns the imported copy and publishes changes to the foreground screens on the main thread. */
final class HomeBackground {
    private static final int MAX_EDGE = 2048;
    private final Context app;
    private final File file;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Set<Runnable> listeners = new LinkedHashSet<>();
    private boolean hasImage,busy,resetPending;
    private long revision;

    HomeBackground(Context app) {
        this.app = app;
        file = new File(app.getFilesDir(), "home-background.webp");
        hasImage = file.isFile();
    }

    boolean hasImage() { return hasImage; }
    boolean busy() { return busy; }

    void listen(Runnable listener) { listeners.add(listener); }
    void unlisten(Runnable listener) { listeners.remove(listener); }

    void show(ImageView view) {
        RequestManager requests = Glide.with(view);
        if (hasImage) {
            requests.load(file).signature(new ObjectKey(revision))
                    .diskCacheStrategy(DiskCacheStrategy.NONE).dontTransform()
                    .downsample(DownsampleStrategy.CENTER_INSIDE).into(view);
        } else {
            requests.clear(view);
            view.setImageDrawable(null);
        }
    }

    void select(Uri uri) {
        save(uri, text(R.string.pb_settings_background_import_failed));
    }

    void reset() {
        if(busy){resetPending=true;return;}
        if(hasImage)save(null,text(R.string.pb_settings_background_reset_failed));
    }

    private void save(Uri uri, String error) {
        if (busy) return;
        busy = true;
        publish();
        io.execute(() -> {
            boolean saved = false;
            try {
                if (uri == null) Files.deleteIfExists(file.toPath());
                else importImage(uri);
                saved = true;
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            } catch (IOException | ExecutionException | TimeoutException | RuntimeException failure) {
                // Leave the previous selection available if decoding or writing fails.
            }
            boolean success = saved;
            main.post(() -> {
                busy = false;
                if (success) {
                    hasImage = uri != null;
                    revision++;
                } else {
                    Toast.makeText(app, error, Toast.LENGTH_LONG).show();
                }
                if(resetPending){
                    resetPending=false;
                    if(hasImage){reset();return;}
                }
                publish();
            });
        });
    }

    private void importImage(Uri uri) throws IOException, InterruptedException, ExecutionException, TimeoutException {
        RequestManager requests = Glide.with(app);
        FutureTarget<Bitmap> target = requests.asBitmap().load(uri).downsample(DownsampleStrategy.AT_MOST)
                .dontTransform().disallowHardwareConfig().diskCacheStrategy(DiskCacheStrategy.NONE)
                .skipMemoryCache(true).submit(MAX_EDGE, MAX_EDGE);
        File staging = new File(file.getParentFile(), "home-background.tmp");
        try {
            Bitmap image = target.get(60, TimeUnit.SECONDS);
            Bitmap.CompressFormat format = Build.VERSION.SDK_INT >= 30
                    ? Bitmap.CompressFormat.WEBP_LOSSY : Bitmap.CompressFormat.WEBP;
            try (FileOutputStream output = new FileOutputStream(staging)) {
                if (!image.compress(format, 88, output)) throw new IOException("Cannot encode background");
                output.getFD().sync();
            }
            Files.move(staging.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            requests.clear(target);
            Files.deleteIfExists(staging.toPath());
        }
    }

    private void publish() {
        for (Runnable listener : listeners) listener.run();
    }
}
