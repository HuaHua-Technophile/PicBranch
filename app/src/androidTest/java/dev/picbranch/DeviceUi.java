package dev.picbranch;

import android.os.ParcelFileDescriptor;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.IOException;

/** Start our public launcher before testing an internal Activity on OEMs that restrict background starts. */
public final class DeviceUi {
    private DeviceUi() {}
    public static void foreground() throws IOException {
        // Existing UI regressions only use dedicated fixtures. Do not grant broad access
        // to the owner's photos or block unrelated assertions on the new permission sheet.
        android.content.SharedPreferences launcher=InstrumentationRegistry.getInstrumentation()
                .getTargetContext().getSharedPreferences("launcher",android.content.Context.MODE_PRIVATE);
        if(!launcher.getBoolean("libraryPrompted",false))
            launcher.edit().putBoolean("libraryPrompted",true).putBoolean("fixtureSuppressedPermission",true).commit();
        ParcelFileDescriptor fd=InstrumentationRegistry.getInstrumentation().getUiAutomation()
                .executeShellCommand("am start -W -n dev.picbranch/.MainActivity");
        try (ParcelFileDescriptor.AutoCloseInputStream result=new ParcelFileDescriptor.AutoCloseInputStream(fd)) {
            byte[] buffer=new byte[1024];
            while (result.read(buffer) >= 0) { /* Wait for launch completion. */ }
        }
    }
}
