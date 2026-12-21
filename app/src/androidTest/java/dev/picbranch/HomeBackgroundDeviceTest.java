package dev.picbranch;

import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.PixelCopy;
import android.view.inspector.WindowInspector;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.File;
import java.io.FileOutputStream;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import org.junit.Assume;
import org.junit.Test;
import static org.junit.Assert.*;

@SdkSuppress(minSdkVersion = 29)
public final class HomeBackgroundDeviceTest {
    @Test public void belowThumbnailLightTheme() throws Exception { checkCaption(true); }
    @Test public void belowThumbnailDarkTheme() throws Exception { checkCaption(false); }

    private void checkCaption(boolean light) throws Exception {
        var runner=(IsolatedRunner)InstrumentationRegistry.getInstrumentation();
        runner.requireDisplay();
        Context context=runner.getTargetContext();
        HomeBackground background=App.get(context).homeBackground();
        Assume.assumeFalse(background.hasImage());
        String previous=Appearance.mode(context);
        TextEffect previousEffect=TextEffect.current(context);
        File sample=photo(context,light?Color.BLACK:Color.WHITE);
        try{
            Appearance.mode(context,light?"light":"dark");
            TextEffect.save(context,TextEffect.DEFAULT);
            DeviceUi.foreground();
            try(var screen=ActivityScenario.launch(MainActivity.class)){
                ExplorerCaption[] current=new ExplorerCaption[1];
                screen.onActivity(a->{
                    assertEquals(light,Appearance.light(a));
                    ExplorerCaption caption=new ExplorerCaption(a,false,13,10);
                    current[0]=caption;
                    caption.setThumbnailInsets(false);
                    caption.bind(java.util.List.of(ExplorerDisplay.Field.NAME,ExplorerDisplay.Field.SIZE),"Screenshot_2026-12-21_16-30-17_very_long_caption.webp",field->ExplorerMetadata.Label.plain("2 MB"));
                    a.addContentView(caption,new ViewGroup.LayoutParams(500,-2));
                    background.select(Uri.fromFile(sample));
                });
                await("wallpaper installed",()->!background.busy() && background.hasImage()
                        && current[0].getHeight()>0 && !current[0].isLayoutRequested());
                screen.onActivity(a->{
                    ExplorerCaption caption=current[0];
                    float density=a.getResources().getDisplayMetrics().density;
                    for(int i=0;i<caption.getChildCount();i++){
                        TextView label=(TextView)caption.getChildAt(i);
                        int base=Appearance.color(a,label instanceof ThumbnailTitle?R.color.pb_text:R.color.pb_secondary);
                        int ink=Color.red(label.getCurrentTextColor());
                        assertTrue(light?ink<Color.red(base):ink>Color.red(base));
                        if(light){
                            assertEquals(Color.BLACK,label.getCurrentTextColor());
                            if(label.getVisibility()==View.VISIBLE)assertTightInk(label);
                        }else assertEquals(0xf0000000,label.getShadowColor());
                        assertEquals(light?0f:.50f,label.getShadowRadius()/density,.01f);
                        assertEquals(0f,label.getShadowDy(),0f);
                    }
                    assertEquals(0,captionAlpha(caption));
                    TextView title=(TextView)find(caption,v->v instanceof ThumbnailTitle);
                    caption.setThumbnailInsets(true);
                    caption.setTone(true,true,TextEffect.DEFAULT);
                    assertEquals(Color.WHITE,title.getCurrentTextColor());
                    assertEquals(android.graphics.Paint.Style.FILL,title.getPaint().getStyle());
                    assertEquals(1.25f,title.getShadowRadius()/density,.01f);
                    caption.setThumbnailInsets(false);
                    caption.setTone(false,false);
                    assertEquals(light?0f:.50f,title.getShadowRadius()/density,.01f);
                    TextEffect.save(context,TextEffect.DEFAULT.withMode(TextEffect.Mode.OUTLINE));
                    assertEquals(0f,title.getShadowRadius(),0f);
                    assertEquals(android.graphics.Paint.Style.FILL,title.getPaint().getStyle());
                    TextEffect.save(context,TextEffect.DEFAULT);
                    assertEquals(light?0f:.50f,title.getShadowRadius()/density,.01f);
                    background.reset();
                });
                await("wallpaper removed",()->!background.busy() && !background.hasImage());
                screen.onActivity(a->{
                    assertEquals(0,captionAlpha(current[0]));
                    TextView label=(TextView)current[0].getChildAt(0);
                    assertEquals(0f,label.getShadowRadius(),0f);
                    assertEquals(android.graphics.Paint.Style.FILL,label.getPaint().getStyle());
                });
            }
        }finally{
            await("import stopped",()->!background.busy());
            runner.runOnMainSync(()->{if(background.hasImage())background.reset();});
            await("cleanup",()->!background.busy());
            TextEffect.save(context,previousEffect);
            Appearance.mode(context,previous);
            sample.delete();
        }
    }

    // Inspect the fill and white edge separately. A shadow radius alone cannot prove readability.
    private static void assertTightInk(TextView label){
        Bitmap pixels=Bitmap.createBitmap(label.getWidth(),label.getHeight(),Bitmap.Config.ARGB_8888);
        try{
            label.draw(new android.graphics.Canvas(pixels));
            int black=0,white=0;
            int reach=(int)Math.ceil(label.getResources().getDisplayMetrics().density*.4f);
            for(int y=0;y<pixels.getHeight();y++)for(int x=0;x<pixels.getWidth();x++){
                int pixel=pixels.getPixel(x,y);
                if(pixel==Color.BLACK)black++;
                if(Color.alpha(pixel)<48 || Color.red(pixel)<192)continue;
                white++;
                boolean nearInk=false;
                for(int dy=-reach;dy<=reach && !nearInk;dy++)for(int dx=-reach;dx<=reach;dx++){
                    if(x+dx<0||y+dy<0||x+dx>=pixels.getWidth()||y+dy>=pixels.getHeight())continue;
                    int adjacent=pixels.getPixel(x+dx,y+dy);
                    // The filename fade attenuates ink and shadow together. Compare local coverage.
                    if(Color.alpha(adjacent)>=Math.min(100,Color.alpha(pixel)*3/4) && Color.red(adjacent)<160){nearInk=true;break;}
                }
                if(!nearInk)fail("White edge beyond ink at "+x+","+y+" of "+pixels.getWidth()+" alpha "+Color.alpha(pixel));
            }
            assertTrue("Missing black fill",black>0);
            assertTrue("Missing white silhouette",white>0);
        }finally{pixels.recycle();}
    }

    private static int captionAlpha(ExplorerCaption caption){
        Bitmap sample=Bitmap.createBitmap(caption.getWidth()+8,caption.getHeight(),Bitmap.Config.ARGB_8888);
        try{
            caption.draw(new android.graphics.Canvas(sample));
            assertEquals(0,sample.getPixel(sample.getWidth()-1,0));
            return Color.alpha(sample.getPixel(0,0));
        }finally{sample.recycle();}
    }

    @Test @SdkSuppress(minSdkVersion=31)
    public void bothFloatingBarsSampleWallpaperChanges() throws Exception {
        Instrumentation ins=InstrumentationRegistry.getInstrumentation();
        Context context=ins.getTargetContext();
        HomeBackground background=App.get(context).homeBackground();
        Assume.assumeFalse("Keep the device's existing background",background.hasImage());
        File red=photo(context,Color.RED),blue=photo(context,Color.BLUE);
        DeviceUi.foreground();
        Intent intent=new Intent(context,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try(ActivityScenario<MainActivity> screen=ActivityScenario.launch(intent)){
            for(File color:new File[]{red,blue}){
                screen.onActivity(activity->background.select(Uri.fromFile(color)));
                await("wallpaper replaced",()->!background.busy() && hasColor(homeView(),color==red));
                assertBarColor(screen,color==red,true);
                assertBarColor(screen,color==red,false);
            }
        }finally{
            await("pending import",()->!background.busy());
            ins.runOnMainSync(()->{if(background.hasImage())background.reset();});
            await("cleanup",()->!background.busy());
            red.delete();blue.delete();
        }
    }

    private static void assertBarColor(ActivityScenario<MainActivity> screen,boolean red,boolean top) throws Exception {
        int resultColor=Color.TRANSPARENT;
        for(int attempt=0;attempt<10;attempt++){
            Bitmap one=Bitmap.createBitmap(1,1,Bitmap.Config.ARGB_8888);
            CountDownLatch ready=new CountDownLatch(1);
            int[] result={PixelCopy.ERROR_UNKNOWN};
            try{
                screen.onActivity(activity->{
                    LibraryFrame frame=(LibraryFrame)find(activity.getWindow().getDecorView(),view->view instanceof LibraryFrame);
                    View bar=top?frame.header:find(frame.chrome,view->view instanceof HomeNavigation);
                    assertNotNull(bar);
                    int[] position=new int[2];
                    bar.getLocationInWindow(position);
                    int x=position[0]+Math.round(bar.getWidth()*(top?.49f:.75f));
                    int y=position[1]+bar.getHeight()/2;
                    PixelCopy.request(activity.getWindow(),new Rect(x,y,x+1,y+1),one,status->{
                        result[0]=status;ready.countDown();
                    },new Handler(Looper.getMainLooper()));
                });
                assertTrue(ready.await(3,TimeUnit.SECONDS));
                if(result[0]==PixelCopy.SUCCESS){
                    resultColor=one.getPixel(0,0);
                    int tint=Color.red(resultColor)-Color.blue(resultColor);
                    if(red?tint>45:tint< -45)return;
                }
            }finally{one.recycle();}
            SystemClock.sleep(90);
        }
        fail((top?"顶栏":"底栏")+"未更新背景色 "+Integer.toHexString(resultColor));
    }

    @Test public void settingsImportsReplacesAndResetsThePersistedHomeBackground() throws Exception {
        Instrumentation ins = InstrumentationRegistry.getInstrumentation();
        Context context = ins.getTargetContext();
        HomeBackground background = App.get(context).homeBackground();
        Assume.assumeFalse("Keep the device's existing background", background.hasImage());
        File red = photo(context, Color.RED);
        File blue = photo(context, Color.BLUE);
        File corrupt = File.createTempFile("background-corrupt-", ".png", context.getCacheDir());
        DeviceUi.foreground();
        Intent homeIntent = new Intent(context, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        Intent settingsIntent = new Intent(context, SettingsActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            try (ActivityScenario<SettingsActivity> settings = ActivityScenario.launch(settingsIntent)) {
                settings.onActivity(a -> {
                    View root = a.getWindow().getDecorView();
                    assertNotNull(text(root,"自定义背景"));
                    assertFalse(root.findViewById(R.id.pb_wallpaper_preview).isShown());
                });
                importFromPicker(ins, settings, red, "选择图片", true);
                settings.recreate();
                await("red preview after recreation", () -> hasColor(backgroundPreview(settingsRoot()),true));
                importFromPicker(ins, settings, blue, "更换图片", false);
            }
            assertTrue(red.delete());
            assertTrue(blue.delete());
            assertTrue("a fresh store reads the persisted copy", new HomeBackground(context).hasImage());
            DeviceUi.foreground();
            try (ActivityScenario<MainActivity> home = ActivityScenario.launch(homeIntent)) {
                await("imported file on home", () -> hasColor(homeView(), false));
                home.onActivity(a -> background.select(Uri.fromFile(corrupt)));
                await("invalid image rejected", () -> !background.busy());
                await("previous image retained", () -> hasColor(homeView(), false));
            }
            DeviceUi.foreground();
            try (ActivityScenario<SettingsActivity> settings = ActivityScenario.launch(settingsIntent)) {
                await("reset action", () -> text(settingsRoot(),SettingsDefaults.label())!=null);
                settings.onActivity(a -> assertTrue(text(a.getWindow().getDecorView(),SettingsDefaults.label()).performClick()));
                await("default background", () -> !background.hasImage() && !background.busy());
                assertFalse(new HomeBackground(context).hasImage());
                settings.onActivity(a -> {
                    View root=a.getWindow().getDecorView();
                    assertFalse(root.findViewById(R.id.pb_wallpaper_preview).isShown());
                    assertNull(text(root,SettingsDefaults.label()));
                });
            }
            DeviceUi.foreground();
            try (ActivityScenario<MainActivity> home = ActivityScenario.launch(homeIntent)) {
                home.onActivity(a -> {
                    ImageView view = a.findViewById(R.id.pb_home_background);
                    assertNull(view.getDrawable());
                });
            }
        } finally {
            await("pending import", () -> !background.busy());
            ins.runOnMainSync(() -> { if (background.hasImage()) background.reset(); });
            await("cleanup", () -> !background.busy());
            red.delete();
            blue.delete();
            corrupt.delete();
        }
    }

    private static void importFromPicker(Instrumentation ins, ActivityScenario<SettingsActivity> settings,
                                         File file, String label, boolean red) throws Exception {
        Intent result = new Intent().setData(Uri.fromFile(file));
        await(label, () -> text(settingsRoot(),label)!=null);
        settings.onActivity(a -> ((IsolatedRunner)ins).pickImage(result,text(a.getWindow().getDecorView(),label)));
        await("selected preview", () -> hasColor(backgroundPreview(settingsRoot()),red));
    }

    private static File photo(Context context, int color) throws Exception {
        File file = File.createTempFile("background-fixture-", ".png", context.getCacheDir());
        Bitmap bitmap = Bitmap.createBitmap(120, 90, Bitmap.Config.ARGB_8888);
        bitmap.eraseColor(color);
        try (FileOutputStream output = new FileOutputStream(file)) {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output));
        } finally {
            bitmap.recycle();
        }
        return file;
    }

    private static boolean hasColor(View view, boolean red) {
        if (!(view instanceof ImageView image) || !(image.getDrawable() instanceof BitmapDrawable drawable)) return false;
        Bitmap bitmap = drawable.getBitmap();
        int color = bitmap.getPixel(bitmap.getWidth()/2, bitmap.getHeight()/2);
        return red ? Color.red(color)>200 && Color.blue(color)<40 : Color.blue(color)>200 && Color.red(color)<40;
    }

    private static View homeView() {
        for (View root : WindowInspector.getGlobalWindowViews()) {
            View image = root.findViewById(R.id.pb_home_background);
            if (image != null && image.isShown()) return image;
        }
        return null;
    }

    private static View settingsRoot() {
        for (View root : WindowInspector.getGlobalWindowViews())
            if (root.isShown() && backgroundPreview(root)!=null) return root;
        return null;
    }

    private static View backgroundPreview(View root) {
        return root==null ? null : root.findViewById(R.id.pb_wallpaper_preview);
    }

    private static View text(View root, String label) {
        return find(root, v -> v.isShown() && v instanceof TextView t && label.contentEquals(t.getText()));
    }

    private static View find(View root, Predicate<View> predicate) {
        if (root == null || predicate.test(root)) return root;
        if (root instanceof ViewGroup group) {
            for (int i=0;i<group.getChildCount();i++) {
                View match = find(group.getChildAt(i), predicate);
                if (match != null) return match;
            }
        }
        return null;
    }

    private static void await(String step, BooleanSupplier done) {
        Instrumentation ins = InstrumentationRegistry.getInstrumentation();
        long deadline = SystemClock.uptimeMillis()+8000;
        boolean[] ready = {false};
        while (SystemClock.uptimeMillis()<deadline) {
            ins.runOnMainSync(() -> ready[0]=done.getAsBoolean());
            if (ready[0]) return;
            SystemClock.sleep(40);
        }
        fail("未完成 "+step);
    }
}
