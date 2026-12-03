package dev.picbranch;

import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.ParcelFileDescriptor;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.IOException;

/** Start our public launcher before testing an internal Activity on OEMs that restrict background starts. */
public final class DeviceUi {
    private DeviceUi() {}
    public static void foreground() throws IOException {
        // Existing UI regressions only use dedicated fixtures. Do not grant broad access
        // to the owner's photos or block unrelated assertions on the new permission sheet.
        var instrumentation=InstrumentationRegistry.getInstrumentation();
        Context target=instrumentation.getTargetContext();
        SharedPreferences launcher=target.getSharedPreferences("launcher",Context.MODE_PRIVATE);
        if(!launcher.getBoolean("libraryPrompted",false))
            launcher.edit().putBoolean("libraryPrompted",true).putBoolean("fixtureSuppressedPermission",true).commit();
        String launcherComponent=new ComponentName(target,MainActivity.class).flattenToShortString();
        ParcelFileDescriptor fd=instrumentation.getUiAutomation()
                .executeShellCommand("am start -W -n "+launcherComponent);
        try (ParcelFileDescriptor.AutoCloseInputStream result=new ParcelFileDescriptor.AutoCloseInputStream(fd)) {
            byte[] buffer=new byte[1024];
            while (result.read(buffer) >= 0) { /* Wait for launch completion. */ }
        }
    }
}
