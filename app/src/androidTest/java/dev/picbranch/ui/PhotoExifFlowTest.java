package dev.picbranch.ui;

import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.provider.MediaStore;
import android.view.View;
import android.view.ViewGroup;
import android.view.inspector.WindowInspector;
import android.widget.EditText;
import android.widget.TextView;
import androidx.exifinterface.media.ExifInterface;
import androidx.test.core.app.ActivityScenario;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.App;
import dev.picbranch.Catalog;
import dev.picbranch.DeviceUi;
import dev.picbranch.DisplayPrefsRule;
import dev.picbranch.R;
import dev.picbranch.SelectionPlayback;
import dev.picbranch.core.*;
import dev.picbranch.index.Index;
import java.io.*;
import java.lang.reflect.Proxy;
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

    @Test public void editFromReaderAndVerifyCopy()throws Exception{
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        String key="exif."+UUID.randomUUID(),token=UUID.randomUUID().toString();
        byte[] png=UiImageFixture.png(0xff157850,480,320);
        Source source=new Source(){
            public String root(){return "";}
            public void list(String path,Sink sink,Cancel cancel)throws IOException{
                sink.accept(new Entry("sample.png","sample.png","image/png",false,png.length,0));
            }
            public InputStream open(String id){return new ByteArrayInputStream(png);}
            public void close(){}
        };
        UiImageFixture.install(app,key,()->source.open("sample.png"));
        Catalog catalog=App.get(app).catalog();
        var readers=Catalog.class.getDeclaredField("readers");
        readers.setAccessible(true);
        var pool=readers.get(catalog);
        var connector=pool.getClass().getDeclaredField("connector");
        connector.setAccessible(true);
        Object previous=connector.get(pool);
        var field=Catalog.class.getDeclaredField("states");
        field.setAccessible(true);
        @SuppressWarnings("unchecked")
        var states=(Map<String,Catalog.State>)field.get(catalog);
        DeviceUi.foreground();
        try(Index index=new Index(app)){
            index.scan(key,source,()->{},()->{});
            synchronized(catalog){states.put(key,SelectionPlayback.photoState(1,1));}
            connector.set(pool,Proxy.newProxyInstance(connector.getType().getClassLoader(),
                    new Class[]{connector.getType()},(proxy,method,args)->{
                        if(!key.equals(args[0]))throw new IOException();
                        return source;
                    }));
            Intent intent=new Intent(app,GalleryActivity.class).putExtra("key",key)
                    .putExtra("openId","sample.png").putExtra("fromExplorer",true)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try(var scenario=ActivityScenario.<GalleryActivity>launch(intent)){
                GalleryDeviceTest.waitFor(scenario,a->{
                    var img=GalleryDeviceTest.readerImage(a);
                    return a.hasWindowFocus() && img!=null && img.getDrawable()!=null && img.performClick();
                });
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
                    View save=root.findViewById(android.R.id.button1);
                    assertFalse(save.isEnabled());
                    artist.setText(token);
                    assertTrue(save.isEnabled());
                    assertTrue(save.performClick());
                    assertFalse(save.isEnabled());
                });
                GalleryDeviceTest.waitFor(scenario,a->a.hasWindowFocus() && dialog(a)==null);
                var resolver=app.getContentResolver();
                var collection=MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
                try(var rows=resolver.query(collection,new String[]{"_id"},
                        "owner_package_name=? AND _display_name LIKE ?",new String[]{
                                app.getPackageName(),"PicBranch_EXIF_%.png"},null)){
                    assertNotNull(rows);
                    while(rows.moveToNext()){
                        var uri=ContentUris.withAppendedId(collection,rows.getLong(0));
                        try(InputStream in=resolver.openInputStream(uri)){
                            if(!token.equals(new ExifInterface(in).getAttribute("Artist")))continue;
                        }
                        assertEquals(1,resolver.delete(uri,null,null));
                        assertFalse(PhotoExif.open(app,key,"sample.png").fields.containsKey("Artist"));
                        return;
                    }
                    fail("Missing exported EXIF copy");
                }
            }finally{
                connector.set(pool,previous);
                synchronized(catalog){states.remove(key);}
                index.clear(key);
            }
        }
    }
}
