package dev.picbranch.ui;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Gainmap;
import android.graphics.drawable.BitmapDrawable;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import androidx.test.core.app.ActivityScenario;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.DeviceUi;
import dev.picbranch.DisplayPrefsRule;
import dev.picbranch.core.*;
import dev.picbranch.index.Index;
import dev.picbranch.render.RenderOptions;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Assume;
import org.junit.Rule;
import org.junit.Test;
import static org.junit.Assert.*;

/** Tests the full Glide request and the window chosen by the visible reader, not just the decoder. */
@SdkSuppress(minSdkVersion=34)
public final class HdrWindowTest {
    @Rule public DisplayPrefsRule prefs=new DisplayPrefsRule();
    @Test public void gainMapReachesTheVisibleReaderAndRequestsHdrOnCapableScreen()throws Exception{
        Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();
        String key="hdr-window-"+UUID.randomUUID();
        Bitmap base=Bitmap.createBitmap(400,240,Bitmap.Config.ARGB_8888);
        Bitmap layer=Bitmap.createBitmap(100,60,Bitmap.Config.ARGB_8888);
        base.eraseColor(Color.rgb(120,130,100));layer.eraseColor(Color.LTGRAY);
        Gainmap g=new Gainmap(layer);g.setRatioMax(4,4,4);g.setDisplayRatioForFullHdr(4);base.setGainmap(g);
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();assertTrue(base.compress(Bitmap.CompressFormat.JPEG,92,bytes));
        base.recycle();layer.recycle();UiImageFixture.install(c,key,new AtomicReference<>(bytes.toByteArray()));
        new RenderOptions(c).set("hdr",true);
        try(Index index=new Index(c)){
            index.scan(key,new Source(){
                public String root(){return "";}
                public void list(String d,Sink sink,Cancel cancel)throws IOException{sink.accept(new Entry("gain","hdr.jpg","image/jpeg",false,bytes.size(),11));}
                public InputStream open(String id){throw new UnsupportedOperationException();}
                public void close(){}
            },()->{},()->{});
            DeviceUi.foreground();
            try(ActivityScenario<GalleryActivity> screen=ActivityScenario.launch(new Intent(c,GalleryActivity.class)
                    .putExtra("key",key).putExtra("label","HDR 夹具").putExtra("openId","gain").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))){
                boolean[] result={false,false,false};long until=SystemClock.elapsedRealtime()+8000;
                while(!result[2]&&SystemClock.elapsedRealtime()<until){
                    screen.onActivity(a->{result[0]=a.getDisplay().isHdr();ZoomImage image=find(a.getWindow().getDecorView());
                        result[1]=image!=null && image.getDrawable() instanceof BitmapDrawable &&
                                ((BitmapDrawable)image.getDrawable()).getBitmap().hasGainmap();
                        result[2]=result[1] && a.getWindow().getColorMode()==(result[0]?ActivityInfo.COLOR_MODE_HDR:ActivityInfo.COLOR_MODE_DEFAULT);});
                    SystemClock.sleep(35);
                }
                assertTrue("Visible bitmap still carries gain map",result[1]);assertTrue("Window follows HDR capability="+result[0],result[2]);
            }finally{index.clear(key);}
        }
    }
    private static ZoomImage find(View v){
        if(!v.isShown())return null;if(v instanceof ZoomImage)return (ZoomImage)v;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){
            ZoomImage image=find(g.getChildAt(i));if(image!=null)return image;
        }}return null;
    }
}
