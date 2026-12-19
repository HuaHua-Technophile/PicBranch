package dev.picbranch.source;

import static dev.picbranch.AppLanguage.text;
import static org.junit.Assert.*;

import android.content.Intent;
import android.net.Uri;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.inspector.WindowInspector;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.App;
import dev.picbranch.DeviceUi;
import dev.picbranch.DisplayPrefsRule;
import dev.picbranch.IsolatedRunner;
import dev.picbranch.Prefs;
import dev.picbranch.R;
import dev.picbranch.index.Index;
import dev.picbranch.ui.GalleryActivity;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/** Opt in with tests/serve_delete_fixture.py and -e deleteFixture smb on the audit display. */
@RunWith(AndroidJUnit4.class)
@SdkSuppress(minSdkVersion=29)
public final class ReaderActionsDeviceTest {
    @Rule public final DisplayPrefsRule displayPrefs=new DisplayPrefsRule();
    private long deadline;

    @Test public void disposablePhotoActions() throws Exception {
        org.junit.Assume.assumeTrue("smb".equals(InstrumentationRegistry.getArguments().getString("deleteFixture")));
        IsolatedRunner runner=(IsolatedRunner)InstrumentationRegistry.getInstrumentation();
        App app=App.get(runner.getTargetContext());
        Prefs prefs=new Prefs(app);
        DisposableSmbProbe fixture=new DisposableSmbProbe(Files.readAllBytes(
                new File(app.getCacheDir(),"delete-fixture-token").toPath()));
        String renamed="new-"+fixture.id;
        String key=app.sources().addSmb("127.0.0.1",18447,fixture.share,"","","fixture",fixture.password);
        try(var source=fixture.connect(); Index index=new Index(app)){
            fixture.verifyExactFile(source);
            index.scan(key,source,()->{},()->{},2);
            assertEquals(0,app.catalog().position(key,fixture.id));
            assertFalse(prefs.marked(key,fixture.id));
            Intent launch=new Intent(app,GalleryActivity.class).putExtra("key",key)
                    .putExtra("label","Reader fixture").putExtra("openId",fixture.id)
                    .putExtra("fromExplorer",true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            deadline=SystemClock.elapsedRealtime()+2850;
            DeviceUi.foreground();
            try(ActivityScenario<GalleryActivity> screen=ActivityScenario.launch(launch)){
                await(screen,"open tools",a->{
                    View root=a.getWindow().getDecorView();
                    View image=find(root,v->v instanceof ImageView i && i.getDrawable()!=null
                            && fixture.id.contentEquals(i.getContentDescription()==null?"":i.getContentDescription()));
                    return a.hasWindowFocus() && image!=null && image.performClick();
                });
                await(screen,"source path instead of album alias",a->find(a.getWindow().getDecorView(),
                        v->v.isShown() && v instanceof TextView t && t.getText().toString()
                                .endsWith("127.0.0.1:18447/"+fixture.share))!=null);
                click(screen,R.string.pb_reader_mark);
                assertTrue(prefs.marked(key,fixture.id));
                var share=runner.captureReaderShare();
                click(screen,R.string.pb_reader_send);
                Intent send=share.get(Math.max(1,deadline-SystemClock.elapsedRealtime()),TimeUnit.MILLISECONDS)
                        .getParcelableExtra(Intent.EXTRA_INTENT);
                assertNotNull(send);
                assertEquals(Intent.ACTION_SEND,send.getAction());
                assertTrue(send.getType().startsWith("image/"));
                assertEquals(Intent.FLAG_GRANT_READ_URI_PERMISSION,send.getFlags() &
                        (Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION|
                         Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION|Intent.FLAG_GRANT_PREFIX_URI_PERMISSION));
                Uri uri=send.getParcelableExtra(Intent.EXTRA_STREAM);
                assertEquals("content",uri.getScheme());
                assertEquals(app.getPackageName()+".reader.share",uri.getAuthority());
                assertEquals(uri,send.getClipData().getItemAt(0).getUri());
                try(InputStream in=app.getContentResolver().openInputStream(uri)){verify(in,fixture.expected);}
                click(screen,R.string.pb_reader_delete);
                dialog(screen,fixture.id,false);
                fixture.verifyExactFile(source);
                click(screen,R.string.pb_reader_rename);
                await(screen,"rename",a->{
                    View window=dialogWindow(a);
                    EditText field=(EditText)find(window,v->v instanceof EditText);
                    if(field==null)return false;
                    assertEquals(fixture.id,field.getText().toString());
                    field.setShowSoftInputOnFocus(false);
                    field.setText(renamed);
                    return window.findViewById(android.R.id.button1).performClick();
                });
                await(screen,"new identity",a->prefs.marked(key,renamed)
                        && find(a.getWindow().getDecorView(),v->v instanceof TextView t
                        && renamed.contentEquals(t.getText()))!=null);
                assertFalse(prefs.marked(key,fixture.id));
                try(InputStream in=source.open(renamed)){verify(in,fixture.expected);}
                click(screen,R.string.pb_reader_delete);
                dialog(screen,renamed,true);
                while(prefs.marked(key,renamed) && SystemClock.elapsedRealtime()<deadline)SystemClock.sleep(15);
                assertFalse(prefs.marked(key,renamed));
            }
            fixture.verifyDeleted(source);
            assertEquals(-1,app.catalog().position(key,fixture.id));
            assertEquals(-1,app.catalog().position(key,renamed));
            index.clear(key);
        }finally{
            Arrays.fill(fixture.password,'\0');
            app.sources().forget(key);
        }
    }

    private static void verify(InputStream in,byte[] expected)throws Exception{
        assertNotNull(in);
        byte[] actual=new byte[expected.length];
        new java.io.DataInputStream(in).readFully(actual);
        assertEquals(-1,in.read());
        assertArrayEquals(expected,actual);
    }

    private static View dialogWindow(GalleryActivity a){
        for(View root:WindowInspector.getGlobalWindowViews()){
            if(root.hasWindowFocus() && root.getDisplay()!=null && root.getDisplay().getDisplayId()>0
                    && root.getDisplay().getDisplayId()==a.getWindowManager().getDefaultDisplay().getDisplayId()
                    && root.findViewById(android.R.id.button1)!=null)return root;
        }
        return null;
    }

    private void dialog(ActivityScenario<GalleryActivity> screen,String id,boolean confirm){
        await(screen,"delete confirmation",a->{
            View window=dialogWindow(a);
            if(window==null)return false;
            TextView message=window.findViewById(android.R.id.message);
            assertNotNull(message);
            assertTrue(message.getText().toString().contains(id));
            View button=window.findViewById(confirm?android.R.id.button1:android.R.id.button2);
            return button.performClick();
        });
    }

    private void click(ActivityScenario<GalleryActivity> screen,int label){
        await(screen,text(label),a->{
            if(!a.hasWindowFocus())return false;
            View action=find(a.getWindow().getDecorView(),v->v.isClickable() && (text(label).equals(v.getContentDescription())
                    || v instanceof TextView t && text(label).contentEquals(t.getText())));
            return action!=null && action.performClick();
        });
    }

    private void await(ActivityScenario<GalleryActivity> screen,String name,Predicate<GalleryActivity> action){
        boolean[] done={false};
        while(SystemClock.elapsedRealtime()<deadline){
            screen.onActivity(a->done[0]=action.test(a));
            if(done[0])return;
            SystemClock.sleep(15);
        }
        fail("Timed out: "+name);
    }

    private static View find(View root,Predicate<View> predicate){
        if(root==null || !root.isShown())return null;
        if(predicate.test(root))return root;
        if(root instanceof ViewGroup group)for(int i=0;i<group.getChildCount();i++){
            View result=find(group.getChildAt(i),predicate);
            if(result!=null)return result;
        }
        return null;
    }
}
