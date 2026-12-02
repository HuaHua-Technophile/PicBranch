package dev.picbranch;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.BitmapDrawable;
import android.os.SystemClock;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import org.junit.Test;
import static org.junit.Assert.*;

public final class ShelfPresentationTest {
    @Test public void sectionSpansCardRatiosOverlayFieldsProgressAndRecycling() throws Exception {
        Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        String prefix="shelf-presentation-"+UUID.randomUUID();
        Context isolated=new ContextWrapper(context){
            @Override public Context getApplicationContext(){return this;}
            @Override public SharedPreferences getSharedPreferences(String name,int mode){
                return context.getSharedPreferences(prefix+name,mode);
            }
        };
        Prefs prefs=new Prefs(isolated);
        ReadingProgress progress=new ReadingProgress(isolated);
        LibraryShelf.Album system=new LibraryShelf.Album("media.a","Camera","external_primary / DCIM/Camera/",17,null,1);
        LibraryShelf.Album imported=new LibraryShelf.Album("smb.b","server/Photo/Camera","server/Photo/Camera",12,null,1);
        List<String> opened=new ArrayList<>();
        int[] menuCount={0};
        progress.record(imported.key,"photo",3,12);
        ShelfAlbums[] adapter={null};
        RecyclerView[] list={null};
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> lifecycle=ActivityScenario.launch(SettingsActivity.class)){
            lifecycle.onActivity(a->{
                list[0]=new RecyclerView(a);
                list[0].setItemAnimator(null);
                adapter[0]=new ShelfAlbums(a,prefs,progress,new ShelfAlbums.Actions(){
                    public void browse(LibraryShelf.Album album){opened.add(album.key);}
                    public void options(LibraryShelf.Album album,View anchor){menuCount[0]++;}
                    public void retry(){}
                });
                GridLayoutManager layout=new GridLayoutManager(a,2);
                layout.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup(){
                    public int getSpanSize(int position){return adapter[0].isAlbum(position)?1:layout.getSpanCount();}
                });
                list[0].setLayoutManager(layout);list[0].setAdapter(adapter[0]);
                a.setContentView(list[0]);
                adapter[0].configure(true);
                adapter[0].replace(Collections.singletonList(system),Collections.singletonList(imported),false,false);
            });
            waitUi(lifecycle,()->holder(list[0],3)!=null);
            lifecycle.onActivity(a->{
                ShelfAlbums.AlbumHolder card=holder(list[0],3);
                assertEquals(4,adapter[0].getItemCount());
                assertEquals("系统相册",((android.widget.TextView)list[0].findViewHolderForAdapterPosition(0).itemView).getText());
                assertEquals("自己导入的相册",((android.widget.TextView)list[0].findViewHolderForAdapterPosition(2).itemView).getText());
                assertTrue(((GridLayoutManager.LayoutParams)list[0].findViewHolderForAdapterPosition(2).itemView.getLayoutParams()).getSpanSize()==2);
                assertEquals("Camera",card.title.getText().toString());
                assertEquals(imported.location,card.location.getText().toString());
                assertEquals("12 张",card.count.getText().toString());
                assertEquals("上次 4 / 12",card.last.getText().toString());
                assertSame(card.itemView,card.fields.getParent());
                assertNull(card.fields.getBackground());
                assertTrue(card.title.getShadowRadius()>0);
                assertEquals(card.itemView.getWidth(),card.itemView.getHeight());
                assertTrue(card.itemView.performClick());
                prefs.setHomeShape(Prefs.HomeShape.PORTRAIT);
                prefs.setHomeShowLocation(false);prefs.setHomeShowCount(false);
                adapter[0].configure(true);
            });
            waitUi(lifecycle,()->{
                ShelfAlbums.AlbumHolder h=holder(list[0],3);
                return h!=null&&h.fields.getParent() instanceof FrameLayout&&h.itemView.getWidth()>0 &&
                        h.itemView.getHeight()==Math.round(h.itemView.getWidth()*1.5f);
            });
            lifecycle.onActivity(a->{
                ShelfAlbums.AlbumHolder card=holder(list[0],3);
                assertEquals(card.itemView.getHeight(),card.cover.getHeight());
                assertEquals(card.itemView.getWidth(),card.cover.getWidth());
                assertEquals(View.GONE,card.location.getVisibility());
                assertEquals(View.GONE,card.count.getVisibility());
                assertEquals(View.VISIBLE,card.title.getVisibility());
                assertEquals(View.VISIBLE,card.last.getVisibility());
                progress.setVisible(imported.key,false);adapter[0].changed(imported.key);
                prefs.setHomeShape(Prefs.HomeShape.CLASSIC);adapter[0].configure(true);
            });
            waitUi(lifecycle,()->{
                ShelfAlbums.AlbumHolder h=holder(list[0],3);
                return h!=null&&h.last.getVisibility()==View.GONE &&
                        h.itemView.getHeight()==Math.round(h.itemView.getWidth()*4f/3);
            });
            lifecycle.onActivity(a->{
                ImageView cover=holder(list[0],3).cover;
                Bitmap photo=Bitmap.createBitmap(120,60,Bitmap.Config.ARGB_8888);
                Canvas image=new Canvas(photo);image.drawColor(Color.RED);
                Paint ink=new Paint();ink.setColor(Color.GREEN);image.drawRect(0,14,120,46,ink);
                ink.setColor(Color.BLUE);image.drawRect(0,46,120,60,ink);
                Bitmap output=Bitmap.createBitmap(cover.getWidth(),cover.getHeight(),Bitmap.Config.ARGB_8888);
                try{
                    cover.setImageDrawable(new BitmapDrawable(a.getResources(),photo));
                    cover.setScaleType(ImageView.ScaleType.FIT_CENTER);
                    prefs.setHomeBackdropColor(0xff173b5f);
                    for(String fill:new String[]{"theme","custom","auto","blur"}){
                        prefs.setHomeBackdrop(fill);adapter[0].configure(true);
                        cover.draw(new Canvas(output));
                        int x=output.getWidth()/2;
                        int top=output.getPixel(x,2),bottom=output.getPixel(x,output.getHeight()-3);
                        switch(fill){
                            case "theme" -> assertEquals(a.getColor(R.color.pb_viewer),top);
                            case "custom" -> assertEquals(0xff173b5f,top);
                            case "auto" -> assertEquals(Color.GREEN,top);
                            case "blur" -> assertNotEquals(top,bottom);
                        }
                        assertEquals(Color.GREEN,output.getPixel(x,output.getHeight()/2));
                    }
                }finally{
                    cover.setImageDrawable(null);photo.recycle();output.recycle();
                }
                progress.setVisible(imported.key,true);
                prefs.setHomeShowLast(false);prefs.setHomeShowName(false);
                prefs.setHomeShowLocation(true);prefs.setHomeShowCount(true);
                ((GridLayoutManager)list[0].getLayoutManager()).setSpanCount(1);
                adapter[0].configure(false);
            });
            waitUi(lifecycle,()->holder(list[0],3)!=null&&!holder(list[0],3).tiled);
            lifecycle.onActivity(a->{
                ShelfAlbums.AlbumHolder row=holder(list[0],3);
                assertEquals(View.GONE,row.last.getVisibility());
                assertEquals(View.GONE,row.title.getVisibility());
                assertEquals(View.VISIBLE,row.location.getVisibility());
                assertEquals(View.VISIBLE,row.count.getVisibility());
                assertTrue(row.itemView.performClick());
                assertTrue(row.more.performClick());
                assertEquals(1,menuCount[0]);
                assertEquals(Arrays.asList(imported.key,imported.key),opened);
                List<LibraryShelf.Album> many=new ArrayList<>();
                for(int i=0;i<300;i++)many.add(new LibraryShelf.Album("media."+i,"夹具"+i,"fixture",1,null,1));
                adapter[0].replace(many,Collections.singletonList(imported),false,false);
                row.itemView.performClick();
                row.more.performClick();
                assertEquals("重绑前旧行不能再次打开",2,opened.size());
                assertEquals("重绑前旧行不能打开旧菜单",1,menuCount[0]);
            });
            waitUi(lifecycle,()->adapter[0].getItemCount()==303 && list[0].getChildCount()>0);
            lifecycle.onActivity(a->assertTrue("只创建可见窗内的行",list[0].getChildCount()<60));
        }finally{
            for(String key:new String[]{"display-preferences","image-rotations","album-reading"})
                context.deleteSharedPreferences(prefix+key);
        }
    }
    private static ShelfAlbums.AlbumHolder holder(RecyclerView list,int pos){
        RecyclerView.ViewHolder h=list.findViewHolderForAdapterPosition(pos);
        return h instanceof ShelfAlbums.AlbumHolder?(ShelfAlbums.AlbumHolder)h:null;
    }
    private static void waitUi(ActivityScenario<SettingsActivity> scenario,BooleanSupplier check) {
        long end=SystemClock.uptimeMillis()+5000;boolean[] done={false};
        while(SystemClock.uptimeMillis()<end){
            scenario.onActivity(a->done[0]=check.getAsBoolean());if(done[0])return;
            SystemClock.sleep(30);
        }
        fail("未呈现预期首页布局");
    }
}
