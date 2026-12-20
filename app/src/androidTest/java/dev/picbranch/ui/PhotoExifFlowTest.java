package dev.picbranch.ui;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.provider.MediaStore;
import android.view.inspector.WindowInspector;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import androidx.exifinterface.media.ExifInterface;
import androidx.test.core.app.ActivityScenario;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.App;
import dev.picbranch.DeviceUi;
import dev.picbranch.DisplayPrefsRule;
import dev.picbranch.R;
import dev.picbranch.source.ExifFixture;
import dev.picbranch.source.Sources;
import java.io.*;
import java.util.Map;
import java.util.UUID;
import org.junit.Rule;
import org.junit.Test;
import static org.junit.Assert.*;

@SdkSuppress(minSdkVersion=30)
public class PhotoExifFlowTest {
    @Rule public DisplayPrefsRule isolation=new DisplayPrefsRule();

    private static View find(View view,String label){
        if(!view.isShown())return null;
        if(label.equals(view.getContentDescription()) ||
                view instanceof TextView t && label.contentEquals(t.getText()))return view;
        if(view instanceof ViewGroup g)for(int i=0;i<g.getChildCount();i++){
            View result=find(g.getChildAt(i),label);
            if(result!=null)return result;
        }
        return null;
    }

    private static View dialog(GalleryActivity a){
        for(View root:WindowInspector.getGlobalWindowViews()){
            if(root.getDisplay()!=null && root.getDisplay().getDisplayId()==a.getDisplay().getDisplayId()
                    && root.hasWindowFocus() && root.findViewById(android.R.id.button1)!=null)return root;
        }
        return null;
    }

    private static final class Sample implements AutoCloseable {
        final Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        final ContentResolver resolver=app.getContentResolver();
        final String directory="Pictures/PicBranch-Exif-"+UUID.randomUUID()+"/";
        byte[] original=UiImageFixture.png(0xff157850,480,320);
        String targetName="target.png";
        final byte[] other=UiImageFixture.png(0xff3080ff,360,240);
        Uri target,neighbor;
        String key;

        void prepare()throws Exception{
            assertNotEquals("Isolated reader needs media access",Sources.LibraryAccess.NONE,
                    App.get(app).sources().libraryAccess());
            target=insert(targetName,original);
            neighbor=insert("neighbor.png",other);
            key=ExifFixture.albumKey(resolver,directory);
            verifyPair();
            assertArrayEquals(original,read(target));
        }

        private Uri insert(String name,byte[] data)throws IOException{
            ContentValues values=new ContentValues();
            values.put("_display_name",name);
            values.put("relative_path",directory);
            values.put("mime_type",name.endsWith(".jpg")?"image/jpeg":name.endsWith(".webp")?"image/webp":"image/png");
            values.put("is_pending",1);
            Uri uri=resolver.insert(MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),values);
            assertNotNull(uri);
            boolean published=false;
            try{
                try(OutputStream out=resolver.openOutputStream(uri)){assertNotNull(out);out.write(data);}
                values.clear();
                values.put("is_pending",0);
                assertEquals(1,resolver.update(uri,values,null,null));
                published=true;
                return uri;
            }finally{if(!published)resolver.delete(uri,null,null);}
        }

        byte[] read(Uri uri)throws IOException{
            try(InputStream in=resolver.openInputStream(uri)){
                assertNotNull(in);
                ByteArrayOutputStream data=new ByteArrayOutputStream();
                byte[] block=new byte[4096];
                for(int n;(n=in.read(block))!=-1;)data.write(block,0,n);
                return data.toByteArray();
            }
        }

        void verifyPair()throws IOException{
            assertEquals(key,ExifFixture.albumKey(resolver,directory));
            try(var media=App.get(app).sources().media(key)){
                assertEquals(2,media.count());
                assertEquals(targetName,media.lookup(target.toString()).name);
                assertEquals("neighbor.png",media.lookup(neighbor.toString()).name);
            }
            assertArrayEquals(other,read(neighbor));
        }

        @Override public void close(){
            // Only use item URIs returned by the inserts from this individual test.
            try{if(target!=null)assertEquals(1,resolver.delete(target,null,null));}
            finally{if(neighbor!=null)assertEquals(1,resolver.delete(neighbor,null,null));}
        }
    }

    private static void edit(ActivityScenario<GalleryActivity> scenario,String token,boolean save){
        GalleryDeviceTest.waitFor(scenario,a->{
            View info=find(a.getWindow().getDecorView(),a.getString(R.string.pb_reader_exif_info));
            return info!=null && info.performClick();
        });
        GalleryDeviceTest.waitFor(scenario,a->{
            View root=dialog(a);
            View edit=root==null?null:find(root,a.getString(R.string.pb_exif_edit));
            return edit!=null && edit.performClick();
        });
        scenario.onActivity(a->{
            View root=dialog(a);
            View title=find(root,a.getString(R.string.pb_exif_artist));
            EditText artist=root.findViewById(title.getLabelFor());
            artist.setShowSoftInputOnFocus(false);
            TextView action=root.findViewById(android.R.id.button1);
            assertEquals(a.getString(R.string.pb_exif_save),action.getText().toString());
            assertFalse(action.isEnabled());
            artist.setText(token);
            assertTrue(action.isEnabled());
            if(save){
                assertTrue(action.performClick());
                assertFalse(action.isEnabled());
            }else assertTrue(root.findViewById(android.R.id.button2).performClick());
        });
        GalleryDeviceTest.waitFor(scenario,a->a.hasWindowFocus() && dialog(a)==null);
    }

    @Test public void cancelThenSaveOnSameMediaItem()throws Exception{
        try(Sample sample=new Sample()){
            sample.prepare();
            String token=UUID.randomUUID().toString();
            DeviceUi.foreground();
            Intent intent=new Intent(sample.app,GalleryActivity.class).putExtra("key",sample.key)
                    .putExtra("openId",sample.target.toString()).putExtra("fromExplorer",true)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try(var scenario=ActivityScenario.<GalleryActivity>launch(intent)){
                GalleryDeviceTest.waitFor(scenario,a->{
                    var img=GalleryDeviceTest.readerImage(a);
                    return a.hasWindowFocus() && img!=null && img.getDrawable()!=null && img.performClick();
                });
                edit(scenario,"cancelled",false);
                assertArrayEquals(sample.original,sample.read(sample.target));
                sample.verifyPair();
                edit(scenario,token,true);
                sample.verifyPair();
                byte[] saved=sample.read(sample.target);
                assertEquals(token,new ExifInterface(new ByteArrayInputStream(saved)).getAttribute("Artist"));
                var before=BitmapFactory.decodeByteArray(sample.original,0,sample.original.length);
                var after=BitmapFactory.decodeByteArray(saved,0,saved.length);
                assertNotNull(before);
                assertNotNull(after);
                assertTrue(before.sameAs(after));
                assertEquals(token,PhotoExif.open(sample.app,sample.key,sample.target.toString()).fields.get("Artist"));
            }
        }
    }

    @SuppressWarnings("deprecation")
    @Test public void existingCameraFieldsSurviveTwoSaves()throws Exception{
        for(String suffix:new String[]{"jpg","webp","png"}){
            try(Sample sample=new Sample()){
                sample.targetName="target."+suffix;
                var format=suffix.equals("jpg")?android.graphics.Bitmap.CompressFormat.JPEG:
                        suffix.equals("png")?android.graphics.Bitmap.CompressFormat.PNG:android.graphics.Bitmap.CompressFormat.WEBP;
                var fixture=File.createTempFile("camera-","."+suffix,sample.app.getCacheDir());
                try{
                    try(var out=new FileOutputStream(fixture)){
                        var pixels=BitmapFactory.decodeByteArray(sample.original,0,sample.original.length);
                        assertTrue(pixels.compress(format,95,out));
                    }
                    var meta=new ExifInterface(fixture);
                    meta.setAttribute("Make","Example camera");
                    meta.setAttribute("Model","Demo 1");
                    meta.setAttribute("Artist","First");
                    meta.setAttribute("Orientation","6");
                    meta.setAttribute("DateTimeOriginal","2025:12:31 23:59:59");
                    meta.setAttribute("ExposureTime","0.01");
                    meta.setLatLong(12.25,-42.5);
                    meta.saveAttributes();
                    sample.original=java.nio.file.Files.readAllBytes(fixture.toPath());
                }finally{java.nio.file.Files.deleteIfExists(fixture.toPath());}
                sample.prepare();
                String id=sample.target.toString();
                var initial=PhotoExif.open(sample.app,sample.key,id);
                initial.saveOriginal(sample.app,Map.of("Artist","A longer photographer name","DateTimeOriginal","2026:01:01 00:00:00"));
                var revised=PhotoExif.open(sample.app,sample.key,id);
                assertEquals("A longer photographer name",revised.fields.get("Artist"));
                revised.saveOriginal(sample.app,Map.of("Artist",""));
                sample.verifyPair();
                var saved=sample.read(sample.target);
                var meta=new ExifInterface(new ByteArrayInputStream(saved));
                assertNull(meta.getAttribute("Artist"));
                assertEquals("2026:01:01 00:00:00",meta.getAttribute("DateTimeOriginal"));
                assertEquals("Example camera",meta.getAttribute("Make"));
                assertEquals("6",meta.getAttribute("Orientation"));
                assertArrayEquals(new double[]{12.25,-42.5},meta.getLatLong(),0.00001);
                assertTrue(BitmapFactory.decodeByteArray(sample.original,0,sample.original.length)
                        .sameAs(BitmapFactory.decodeByteArray(saved,0,saved.length)));
            }
        }
    }

    @Test public void replacedOriginalRejectsStaleEdits()throws Exception{
        try(Sample sample=new Sample()){
            sample.prepare();
            PhotoExif snapshot=PhotoExif.open(sample.app,sample.key,sample.target.toString());
            byte[] replacement=UiImageFixture.png(0xff734029,480,320);
            try(OutputStream out=sample.resolver.openOutputStream(sample.target,"wt")){
                assertNotNull(out);
                out.write(replacement);
            }
            assertArrayEquals(replacement,sample.read(sample.target));
            assertThrows(IOException.class,()->snapshot.saveOriginal(sample.app,Map.of("Artist","stale")));
            assertArrayEquals(replacement,sample.read(sample.target));
            sample.verifyPair();
        }
    }
}
