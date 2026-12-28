package dev.picbranch;

import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.ParcelFileDescriptor;
import android.os.Build;
import android.app.UiAutomation;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import java.nio.charset.StandardCharsets;
import java.util.function.Predicate;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.IOException;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;

/** Start our public launcher before testing an internal Activity on OEMs that restrict background starts. */
public final class DeviceUi {
    private DeviceUi() {}

    public static View find(View root, Predicate<View> matches) {
        return find(root, matches, view -> true);
    }

    public static View findOrNull(View root, Predicate<View> matches) {
        return find(root, matches, view -> view != null);
    }

    public static View findShown(View root, Predicate<View> matches) {
        return find(root, matches, view -> view != null && view.isShown());
    }

    private static View find(View root, Predicate<View> matches, Predicate<View> visit) {
        if (!visit.test(root)) return null;
        if (matches.test(root)) return root;
        if (root instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = find(group.getChildAt(i), matches, visit);
                if (found != null) return found;
            }
        }
        return null;
    }

    public static int verifiedDisplay(){
        return ((IsolatedRunner)InstrumentationRegistry.getInstrumentation()).requireDisplay();
    }

    /** Never consult the globally active window, even when a device exposes only display 0. */
    @androidx.annotation.RequiresApi(30)
    public static AccessibilityNodeInfo focusedWindow(UiAutomation ui,String... owners){
        int display=verifiedDisplay();
        var windows=ui.getWindowsOnAllDisplays().get(display);
        if(windows==null)return null;
        AccessibilityNodeInfo result=null;
        for(var window:windows){
            if(!window.isFocused())continue;
            if(result!=null || window.getDisplayId()!=display ||
                    window.getType()!=AccessibilityWindowInfo.TYPE_APPLICATION)return null;
            var root=window.getRoot();
            if(root==null || root.getWindowId()!=window.getId() ||
                    !java.util.Arrays.asList(owners).contains(String.valueOf(root.getPackageName())))return null;
            result=root;
        }
        return result;
    }
    public static void foreground() throws IOException {
        // Existing UI regressions only use dedicated fixtures. Do not grant broad access
        // to the owner's photos or block unrelated assertions on the new permission sheet.
        var instrumentation=InstrumentationRegistry.getInstrumentation();
        int display=((IsolatedRunner)instrumentation).requireDisplay();
        Context target=instrumentation.getTargetContext();
        SharedPreferences launcher=target.getSharedPreferences("launcher",Context.MODE_PRIVATE);
        if(!launcher.getBoolean("libraryPrompted",false))
            launcher.edit().putBoolean("libraryPrompted",true).putBoolean("fixtureSuppressedPermission",true).commit();
        String launcherComponent=new ComponentName(target,MainActivity.class).flattenToShortString();
        int flags=Build.VERSION.SDK_INT>=31 ? UiAutomation.FLAG_DONT_USE_ACCESSIBILITY
                : UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES;
        ParcelFileDescriptor fd=instrumentation.getUiAutomation(flags)
                .executeShellCommand("am start -W --display "+display+" -n "+launcherComponent);
        try (ParcelFileDescriptor.AutoCloseInputStream result=new ParcelFileDescriptor.AutoCloseInputStream(fd)) {
            String output=launchOutput(result);
            if (!output.contains("Status: ok") || output.contains("Error") || output.contains("SecurityException"))
                throw new IOException("Launcher did not start on the verified display");
        }
    }

    static String launchOutput(InputStream reply) throws IOException {
        ByteArrayOutputStream output=new ByteArrayOutputStream();
        byte[] buffer=new byte[1024];
        for(int n;(n=reply.read(buffer))!=-1;){
            if(output.size()+n>65536)throw new IOException("Unexpected launch output");
            output.write(buffer,0,n);
        }
        return new String(output.toByteArray(),StandardCharsets.UTF_8);
    }
}
