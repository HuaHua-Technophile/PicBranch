package dev.picbranch;

import android.app.Instrumentation;
import android.app.UiAutomation;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.Intent;
import android.net.Uri;
import android.os.SystemClock;
import android.provider.DocumentsContract;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.ArrayList;
import java.util.List;
import org.junit.Assume;
import org.junit.Test;
import static org.junit.Assert.*;

/** The platform picker grants read access to the disposable fixture exactly as it does for a user. */
public class FixtureGrantTest {
    public static final String ID="primary:Download/PicBranchFixture2601/album";
    private static final String AUTHORITY="com.android.externalstorage.documents";
    private static boolean click(AccessibilityNodeInfo node) {
        while (node!=null) {
            if (node.isClickable() && node.isEnabled()) return node.performAction(AccessibilityNodeInfo.ACTION_CLICK);
            node=node.getParent();
        }
        return false;
    }
    private static boolean button(AccessibilityNodeInfo window, String... labels) {
        if (window==null) return false;
        for (String label:labels) {
            List<AccessibilityNodeInfo> nodes=window.findAccessibilityNodeInfosByText(label);
            for (AccessibilityNodeInfo n:nodes) {
                CharSequence description=n.getContentDescription();
                boolean matches=label.equalsIgnoreCase(String.valueOf(n.getText())) ||
                        (description!=null && (label.contentEquals(description)||description.toString().startsWith(label+"，")));
                if(matches && click(n))return true;
            }
        }
        return false;
    }
    @Test @androidx.test.filters.SdkSuppress(minSdkVersion=30)
    public void selectKnownFolderFromSystemPicker() throws Exception {
        Assume.assumeTrue("1".equals(InstrumentationRegistry.getArguments().getString("grantFixture")));
        Instrumentation ins=InstrumentationRegistry.getInstrumentation();
        DeviceUi.foreground();
        UiAutomation ui=ins.getUiAutomation();
        AccessibilityServiceInfo info=ui.getServiceInfo();
        int originalFlags=info.flags;
        info.flags|=AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS;
        ui.setServiceInfo(info);
        String label=ins.getTargetContext().getApplicationInfo().loadLabel(ins.getTargetContext().getPackageManager()).toString();
        Instrumentation.ActivityMonitor monitor=new Instrumentation.ActivityMonitor() {
            @Override public Instrumentation.ActivityResult onStartActivity(Intent i) {
                if(Intent.ACTION_OPEN_DOCUMENT_TREE.equals(i.getAction())) i.putExtra(DocumentsContract.EXTRA_INITIAL_URI,
                        DocumentsContract.buildDocumentUri(AUTHORITY,ID));
                return null;
            }
        };
        ins.addMonitor(monitor);
        try (ActivityScenario<MainActivity> home=ActivityScenario.launch(MainActivity.class)) {
            home.onActivity(a -> {
                assertEquals(DeviceUi.verifiedDisplay(),a.getDisplay().getDisplayId());
                assertEquals("dev.picbranch.audit",a.getPackageName());
                assertTrue(a.hasWindowFocus());
                ArrayList<View> found=new ArrayList<>();
                a.getWindow().getDecorView().findViewsWithText(found,"自定义相册",View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION);
                assertEquals(1,found.size()); assertTrue(found.get(0).performClick());
            });
            long until=SystemClock.elapsedRealtime()+15000;
            boolean added=false,opened=false,selected=false;
            Uri expected=DocumentsContract.buildTreeDocumentUri(AUTHORITY,ID);
            while(SystemClock.elapsedRealtime()<until) {
                if(ins.getTargetContext().getContentResolver().getPersistedUriPermissions().stream()
                    .anyMatch(p -> expected.equals(p.getUri()) && p.isReadPermission() &&
                            (!"1".equals(InstrumentationRegistry.getArguments().getString("writableFixture"))||p.isWritePermission()))) return;
                AccessibilityNodeInfo root=opened
                        ?DeviceUi.focusedWindow(ui,"com.android.documentsui","com.google.android.documentsui")
                        :DeviceUi.focusedWindow(ui,"dev.picbranch.audit");
                if(!added)added=button(root,"添加连接","添加");
                else if(!opened)opened=button(root,"选择本地文件夹");
                else if(root!=null){
                    if(!selected && !root.findAccessibilityNodeInfosByText("PicBranchFixture2601").isEmpty()
                            && !root.findAccessibilityNodeInfosByText("album").isEmpty())
                        selected=button(root,"使用此文件夹","使用此文件夹中的内容","选择此文件夹","Use this folder","使用此資料夾");
                    else if(selected && !label.isEmpty() && !root.findAccessibilityNodeInfosByText(label).isEmpty()
                            && !root.findAccessibilityNodeInfosByText("album").isEmpty())button(root,"允许","Allow","允許");
                }
                SystemClock.sleep(150);
            }
            fail("System picker did not grant the disposable album. Folder selected="+selected);
        } finally { ins.removeMonitor(monitor);info.flags=originalFlags;ui.setServiceInfo(info); }
    }
}
