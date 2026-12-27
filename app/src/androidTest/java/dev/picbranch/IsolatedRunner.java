package dev.picbranch;

import android.app.Activity;
import android.app.ActivityOptions;
import android.content.Context;
import android.content.Intent;
import android.hardware.display.DisplayManager;
import android.os.Bundle;
import android.os.IBinder;
import android.provider.MediaStore;
import android.view.Display;
import android.view.MotionEvent;
import android.view.View;
import androidx.test.runner.AndroidJUnitRunner;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry;
import androidx.test.runner.lifecycle.Stage;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;

/** The test APK must never fall back to an owner's package or the physical display. */
public final class IsolatedRunner extends AndroidJUnitRunner {
    private static final String TARGET = "dev.picbranch.audit";
    private int displayId;
    private ActivityResult pickerResult;
    private volatile java.util.concurrent.CompletableFuture<Intent> pendingShare;

    public java.util.concurrent.CompletableFuture<Intent> captureReaderShare(){
        requireDisplay();
        if(pendingShare!=null)throw new IllegalStateException("Capture already armed");
        return pendingShare=new java.util.concurrent.CompletableFuture<>();
    }

    @Override public void onCreate(Bundle arguments) {
        // Guard before AndroidJUnitRunner builds tests, including @Rule and @BeforeClass.
        if (!TARGET.equals(getTargetContext().getPackageName())
                || !(TARGET + ".test").equals(getContext().getPackageName())
                || arguments == null || !"scrcpy".equals(arguments.getString("virtualDisplayName"))
                || arguments.getString("class", "").trim().isEmpty()) {
            throw new IllegalStateException("Select test classes, the isolated APK and a verified scrcpy display");
        }
        displayId = Integer.parseInt(arguments.getString("virtualDisplayId", "-1"));
        requireDisplay();
        super.onCreate(arguments);
    }

    int requireDisplay() {
        DisplayManager manager = getTargetContext().getSystemService(DisplayManager.class);
        Display screen = manager.getDisplay(displayId);
        if (displayId <= Display.DEFAULT_DISPLAY || screen == null || !screen.isValid()
                || !"scrcpy".equals(screen.getName())) {
            throw new IllegalStateException("Verified scrcpy display unavailable");
        }
        return displayId;
    }

    private Bundle bound(Intent intent, Bundle original) {
        // This also covers AndroidX EmptyActivity / EmptyFloatingActivity during lifecycle tests.
        var component = intent.getComponent();
        if (component == null || !TARGET.equals(component.getPackageName())) {
            throw new IllegalStateException("External activities require a separate, verified fixture");
        }
        Bundle options = original == null ? new Bundle() : new Bundle(original);
        options.putAll(ActivityOptions.makeBasic().setLaunchDisplayId(requireDisplay()).toBundle());
        return options;
    }

    // ActivityScenario closes the preceding task, sometimes leaving only a test helper on
    // screen. On devices that restrict background launches, restore the isolated launcher
    // before starting the next scenario. Never change the system's background-start policy.
    @androidx.annotation.RequiresApi(28)
    @Override public Activity startActivitySync(Intent intent, Bundle options) {
        Bundle verified = bound(intent, options);
        AtomicBoolean foreground = new AtomicBoolean();
        runOnMainSync(() -> {
            for (Activity activity : ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)) {
                if (TARGET.equals(activity.getPackageName()) && !activity.isFinishing()
                        && activity.getWindowManager().getDefaultDisplay().getDisplayId() == requireDisplay()) {
                    foreground.set(true);
                }
            }
        });
        if (!foreground.get()) {
            try { DeviceUi.foreground(); }
            catch (IOException failure) { throw new IllegalStateException("Isolated launcher failed", failure); }
        }
        return super.startActivitySync(intent, verified);
    }

    @Override public ActivityResult execStartActivity(Context who, IBinder thread, IBinder token,
            Activity target, Intent intent, int requestCode) {
        return execStartActivity(who, thread, token, target, intent, requestCode, null);
    }

    @Override public ActivityResult execStartActivity(Context who, IBinder thread, IBinder token,
            Activity target, Intent intent, int requestCode, Bundle options) {
        var capture=pendingShare;
        if(capture!=null && (target instanceof dev.picbranch.ui.GalleryActivity
                || target instanceof MainActivity || target instanceof ExplorerActivity)
                && requestCode<0 && Intent.ACTION_CHOOSER.equals(intent.getAction())
                && target.hasWindowFocus() && TARGET.equals(target.getPackageName())
                && target.getWindowManager().getDefaultDisplay().getDisplayId()==requireDisplay()){
            pendingShare=null;
            capture.complete(intent);
            return null;
        }
        if (pickerResult != null && target instanceof SettingsActivity && requestCode >= 0
                && target.getWindow().getDecorView().hasWindowFocus()
                && target.getWindowManager().getDefaultDisplay().getDisplayId() == requireDisplay()
                && "image/*".equals(intent.getType()) && (MediaStore.ACTION_PICK_IMAGES.equals(intent.getAction())
                || Intent.ACTION_OPEN_DOCUMENT.equals(intent.getAction()))) {
            ActivityResult result = pickerResult;
            pickerResult = null;
            return result;
        }
        return super.execStartActivity(who, thread, token, target, intent, requestCode, bound(intent, options));
    }

    /** Return only the prepared fixture. Never start a system picker on the owner's display. */
    void pickImage(Intent result, View button) {
        requireDisplay();
        pickerResult = new ActivityResult(Activity.RESULT_OK, result);
        try {
            if (!button.performClick() || pickerResult != null) throw new AssertionError("Picker was not requested");
        } finally {
            pickerResult = null;
        }
    }

    @Override public ActivityResult execStartActivity(Context who, IBinder thread, IBinder token,
            String target, Intent intent, int requestCode, Bundle options) {
        return super.execStartActivity(who, thread, token, target, intent, requestCode, bound(intent, options));
    }

    @Override public void callActivityOnResume(Activity activity) {
        if (!TARGET.equals(activity.getPackageName())
                || activity.getWindowManager().getDefaultDisplay().getDisplayId() != requireDisplay()) {
            throw new IllegalStateException("Test activity resumed outside the verified display");
        }
        super.callActivityOnResume(activity);
    }

    @Override public void sendPointerSync(MotionEvent event) {
        // Screen coordinates in the gesture fixtures are relative to the scrcpy display.
        // Dispatch through the one focused activity, never through global input injection.
        runOnMainSync(() -> {
            Activity owner = null;
            int id = requireDisplay();
            for (Activity activity : ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)) {
                if (!TARGET.equals(activity.getPackageName()) || activity.isFinishing()
                        || activity.getWindowManager().getDefaultDisplay().getDisplayId() != id
                        || !activity.getWindow().getDecorView().hasWindowFocus()) continue;
                if (owner != null) throw new IllegalStateException("Ambiguous gesture target");
                owner = activity;
            }
            if (owner == null) throw new IllegalStateException("No focused fixture on the verified display");
            int[] origin = new int[2];
            owner.getWindow().getDecorView().getLocationOnScreen(origin);
            MotionEvent local = MotionEvent.obtain(event);
            try {
                local.offsetLocation(-origin[0], -origin[1]);
                // Start at the verified decor, as Android does, so the window callback
                // and the activity both see the gesture exactly once. No global injection.
                owner.getWindow().getDecorView().dispatchTouchEvent(local);
            } finally { local.recycle(); }
        });
    }
}
