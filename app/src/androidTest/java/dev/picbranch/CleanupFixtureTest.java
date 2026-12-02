package dev.picbranch;

import android.content.Context;
import android.net.Uri;
import android.provider.DocumentsContract;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.index.Index;
import java.io.File;
import org.junit.Assume;
import org.junit.Test;
import static org.junit.Assert.*;

/** Remove only the locations created by the acceptance runner, leaving other sources intact. */
public class CleanupFixtureTest {
    @Test public void forgetAcceptanceLocations() throws Exception {
        Assume.assumeTrue("1".equals(InstrumentationRegistry.getArguments().getString("cleanupFixture")));
        Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();
        App app=App.get(c);
        Uri uri=DocumentsContract.buildTreeDocumentUri("com.android.externalstorage.documents",FixtureGrantTest.ID);
        try (Index index=new Index(c)) {
            boolean granted=c.getContentResolver().getPersistedUriPermissions().stream()
                    .anyMatch(p->uri.equals(p.getUri()) && p.isReadPermission());
            if(granted) {
                String local=app.sources().addLocal(uri);
                app.sources().forget(local); index.clear(local);
            }
            String network=app.sources().addSmb("127.0.0.1",18445,"GALLERY","album","","fixture","local-fixture".toCharArray());
            app.sources().forget(network); index.clear(network);
        }
        File token=new File(c.getCacheDir(),"smb-fixture-token");
        assertTrue(!token.exists() || token.delete());
        android.content.SharedPreferences launcher=c.getSharedPreferences("launcher",Context.MODE_PRIVATE);
        if(launcher.getBoolean("fixtureSuppressedPermission",false))
            assertTrue(launcher.edit().remove("fixtureSuppressedPermission").remove("libraryPrompted").commit());
    }
}
