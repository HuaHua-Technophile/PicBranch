package dev.picbranch.ui;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.os.SystemClock;
import android.widget.ImageView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import com.bumptech.glide.Glide;
import dev.picbranch.DeviceUi;
import dev.picbranch.SettingsActivity;
import dev.picbranch.core.Entry;
import java.io.ByteArrayOutputStream;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Test;
import static org.junit.Assert.*;

public class AlbumCoverDeviceTest {
    @Test public void completeAndCroppedCoverKeepSeparateOfflineRenditions() throws Exception {
        String key="shelf-cover."+UUID.randomUUID();
        Bitmap source=Bitmap.createBitmap(512,128,Bitmap.Config.ARGB_8888);
        android.graphics.Canvas canvas=new android.graphics.Canvas(source);
        canvas.drawColor(Color.GREEN);
        android.graphics.Paint paint=new android.graphics.Paint();
        paint.setColor(Color.RED);canvas.drawRect(0,0,96,128,paint);
        paint.setColor(Color.BLUE);canvas.drawRect(416,0,512,128,paint);
        ByteArrayOutputStream png=new ByteArrayOutputStream();
        assertTrue(source.compress(Bitmap.CompressFormat.PNG,100,png));source.recycle();
        AtomicReference<byte[]> bytes=new AtomicReference<>(png.toByteArray());
        Entry entry=new Entry("a/彩条.png","彩条.png","image/png",false,png.size(),-1);
        UiImageFixture.install(InstrumentationRegistry.getInstrumentation().getTargetContext(),key,bytes);
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            ImageView[] target={null};
            for(int generation=1;generation<=2;generation++){
                if(generation==2)bytes.set(null);
                for(int[] ratio:new int[][]{{1,1},{2,3},{3,4},{0,0}}){
                    final int epoch=generation;
                    boolean crop=ratio[0]!=0;
                    screen.onActivity(a->{
                        if(target[0]!=null)AlbumCover.clear(a,target[0]);
                        Glide.get(a).clearMemory();
                        target[0]=new ImageView(a);
                        a.setContentView(target[0]);
                        if(crop)AlbumCover.show(a,target[0],key,entry,epoch,true,ratio[0],ratio[1]);
                        else AlbumCover.show(a,target[0],key,entry,epoch,false);
                    });
                    long end=SystemClock.uptimeMillis()+6500;
                    boolean[] ready={false};
                    while(!ready[0]&&SystemClock.uptimeMillis()<end){
                        screen.onActivity(a->{
                            if(!(target[0].getDrawable() instanceof BitmapDrawable))return;
                            Bitmap b=((BitmapDrawable)target[0].getDrawable()).getBitmap();
                            assertEquals(crop?ImageView.ScaleType.CENTER_CROP:ImageView.ScaleType.FIT_CENTER,target[0].getScaleType());
                            assertEquals(crop?256/ratio[1]*ratio[0]:256,b.getWidth());
                            assertEquals(crop?256/ratio[1]*ratio[1]:64,b.getHeight());
                            Bitmap copy=b.copy(Bitmap.Config.ARGB_8888,false);
                            try{
                                assertEquals(crop?Color.GREEN:Color.RED,copy.getPixel(8,copy.getHeight()/2));
                                assertEquals(crop?Color.GREEN:Color.BLUE,copy.getPixel(copy.getWidth()-9,copy.getHeight()/2));
                            }finally{copy.recycle();}
                            ready[0]=true;
                        });
                        if(!ready[0])SystemClock.sleep(36);
                    }
                    assertTrue("未呈现封面，crop="+crop+" generation="+generation,ready[0]);
                }
            }
            screen.onActivity(a->AlbumCover.clear(a,target[0]));
        }
    }
}
