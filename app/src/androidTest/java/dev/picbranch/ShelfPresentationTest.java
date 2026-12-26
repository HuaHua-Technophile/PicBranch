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
import android.util.TypedValue;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.view.ViewGroup;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.core.AlbumStats;
import dev.picbranch.core.Entry;
import dev.picbranch.source.Sources;
import dev.picbranch.ui.UiImageFixture;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import org.junit.Rule;
import org.junit.Test;
import static org.junit.Assert.*;

public final class ShelfPresentationTest {
    @Rule public final DisplayPrefsRule displayPrefs=new DisplayPrefsRule();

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
        prefs.setHomeShowLocation(true);
        ReadingProgress progress=new ReadingProgress(isolated);
        LibraryShelf.Album system=new LibraryShelf.Album("media.a","Camera","external_primary / DCIM/Camera/",17,null,1);
        String source="smb."+prefix;
        Sources sources=new Sources(isolated);
        isolated.getSharedPreferences("picture-sources",Context.MODE_PRIVATE).edit()
                .putString("local.phone","content://com.android.externalstorage.documents/tree/primary%3APictures")
                .putString("local.webdav","content://at.bitfire.davdroid.provider.webdav/tree/sample")
                .putString("local.cloud","content://other.example.provider/tree/sample").commit();
        assertEquals("本地文件夹",sources.importedTypeLabel("local.phone"));
        assertEquals("WebDAV",sources.importedTypeLabel("local.webdav"));
        assertNull(sources.importedTypeLabel("local.cloud"));
        assertNull(sources.importedTypeLabel(system.key));
        var picture=new Entry("photo","Cover.png","image/png",false,200,1_740_000_000_000L);
        UiImageFixture.install(context,source,new AtomicReference<>(UiImageFixture.png(Color.GREEN,100,60)));
        var stats=new AlbumStats(200,picture.modified,-1,-1,-1,-1,picture.modified);
        LibraryShelf.Album imported=new LibraryShelf.Album(source,"server/Photo/Camera","server/Photo/Camera",12,null,1);
        LibraryShelf.Album withCover=new LibraryShelf.Album(source,imported.name,imported.location,12,0,
                picture,1,1,null,stats,sources.importedTypeLabel(source));
        List<String> opened=new ArrayList<>();
        List<String> selected=new ArrayList<>();
        progress.record(imported.key,"photo",3,12);
        isolated.getSharedPreferences("album-reading",Context.MODE_PRIVATE).edit()
                .putBoolean("overlay."+imported.key,false).apply();
        ShelfAlbums[] adapter={null};
        RecyclerView[] list={null};
        GridThumbnailSpacing edges=new GridThumbnailSpacing();
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> lifecycle=ActivityScenario.launch(SettingsActivity.class)){
            lifecycle.onActivity(a->{
                list[0]=new RecyclerView(a);
                list[0].setItemAnimator(null);
                adapter[0]=new ShelfAlbums(a,prefs,progress,new ShelfAlbums.Actions(){
                    public void browse(LibraryShelf.Album album){opened.add(album.key);}
                    public void select(LibraryShelf.Album album){selected.add(album.key);}
                    public void retry(){}
                });
                GridLayoutManager layout=new GridLayoutManager(a,2);
                layout.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup(){
                    public int getSpanSize(int position){return adapter[0].isAlbum(position)?1:layout.getSpanCount();}
                });
                list[0].setLayoutManager(layout);list[0].setAdapter(adapter[0]);
                list[0].addItemDecoration(edges);
                edges.configure(list[0],prefs.homeThumbnailSpacing());
                a.setContentView(list[0]);
                adapter[0].configure(true);
                adapter[0].replace(Collections.singletonList(system),Collections.singletonList(imported),false,false);
            });
            waitUi(lifecycle,()->holder(list[0],0)!=null);
            lifecycle.onActivity(a->{
                assertEquals(1,adapter[0].getItemCount());
                assertEquals(system.key,holder(list[0],0).itemView.getTag());
                adapter[0].select(false);
            });
            waitUi(lifecycle,()->holder(list[0],0)!=null && imported.key.equals(holder(list[0],0).itemView.getTag()));
            lifecycle.onActivity(a->{
                ShelfAlbums.AlbumHolder card=holder(list[0],0);
                assertEquals(1,adapter[0].getItemCount());
                assertEquals(1,((GridLayoutManager.LayoutParams)card.itemView.getLayoutParams()).getSpanSize());
                assertEquals("Camera",card.title.getText().toString());
                assertEquals(imported.location,card.location.getText().toString());
                assertEquals("12张",card.count.getText().toString());
                assertSame(card.itemView,card.cover.getParent());
                assertSame(card.itemView,card.fields.getParent());
                assertSame(card.status,card.fields.getChildAt(0));
                assertEquals(View.GONE,card.status.getVisibility());
                assertSame(card.count,card.fields.getChildAt(1));
                assertSame(card.title,card.fields.getChildAt(2));
                assertSame(card.location,card.fields.getChildAt(3));
                assertNull(card.fields.getBackground());
                assertGridStyle(card,ThumbnailSpacing.STANDARD,16,12);
                assertEquals("无封面的相册名称采用普通文字",0f,card.title.getShadowRadius(),0f);
                assertEquals(card.itemView.getWidth(),card.itemView.getHeight());
                assertTrue(card.itemView.performClick());
                prefs.setHomeFieldOrder(List.of(Prefs.HomeField.LOCATION,Prefs.HomeField.NAME,Prefs.HomeField.COUNT));
                prefs.setHomeShape(ThumbnailRatio.PORTRAIT);
                prefs.setHomeDensity(DisplayDensity.ROOMY);
                prefs.setHomeThumbnailSpacing(ThumbnailSpacing.NONE);
                edges.configure(list[0],prefs.homeThumbnailSpacing());
                prefs.setHomeShowLocation(false);prefs.setHomeShowCount(false);
                prefs.setHomeShowLast(true);
                adapter[0].configure(true);
            });
            waitUi(lifecycle,()->{
                ShelfAlbums.AlbumHolder h=holder(list[0],0);
                return h!=null&&h.fields.getParent() instanceof FrameLayout&&h.itemView.getWidth()>0 &&
                        h.itemView.getHeight()==Math.round(h.itemView.getWidth()*1.5f);
            });
            lifecycle.onActivity(a->{
                ShelfAlbums.AlbumHolder card=holder(list[0],0);
                assertEquals(card.itemView.getHeight(),card.cover.getHeight());
                assertEquals(card.itemView.getWidth(),card.cover.getWidth());
                assertGridStyle(card,ThumbnailSpacing.NONE,16,12);
                assertSame(card.location,card.fields.getChildAt(1));
                assertSame(card.title,card.fields.getChildAt(2));
                assertEquals(View.GONE,card.location.getVisibility());
                assertEquals(View.GONE,card.count.getVisibility());
                assertEquals(View.VISIBLE,card.title.getVisibility());
                prefs.setHomeShowCount(true);
                adapter[0].configure(true);
            });
            waitUi(lifecycle,()->holder(list[0],0)!=null && "4/12张".contentEquals(holder(list[0],0).count.getText()));
            lifecycle.onActivity(a->{
                prefs.setHomeShowCount(false);
                prefs.setHomeShowLast(false);
                prefs.setHomeDensity(DisplayDensity.STANDARD);
                prefs.setHomeThumbnailSpacing(ThumbnailSpacing.STANDARD);
                edges.configure(list[0],prefs.homeThumbnailSpacing());
                prefs.setHomeShape(ThumbnailRatio.CLASSIC);adapter[0].configure(true);
            });
            waitUi(lifecycle,()->{
                ShelfAlbums.AlbumHolder h=holder(list[0],0);
                return h!=null&&h.count.getVisibility()==View.GONE &&
                        h.itemView.getHeight()==Math.round(h.itemView.getWidth()*4f/3);
            });
            lifecycle.onActivity(a->{
                ShelfAlbums.AlbumHolder card=holder(list[0],0);
                ImageView cover=card.cover;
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
                            case "theme" -> assertEquals(a.ink(R.color.pb_viewer),top);
                            case "custom" -> assertEquals(0xff173b5f,top);
                            case "auto" -> assertEquals(Color.GREEN,top);
                            case "blur" -> assertNotEquals(top,bottom);
                        }
                        assertEquals(Color.GREEN,output.getPixel(x,output.getHeight()/2));
                    }
                    prefs.setHomeBackdrop("transparent");adapter[0].configure(true);
                    cover.setImageDrawable(new BitmapDrawable(a.getResources(),photo));
                    int wallpaper=0xff9b6151;
                    output.eraseColor(wallpaper);
                    card.itemView.draw(new Canvas(output));
                    assertEquals("卡片与封面留白均透出背景",wallpaper,
                            output.getPixel(output.getWidth()/2,size(a,5)));
                    assertEquals(Color.GREEN,output.getPixel(output.getWidth()/2,output.getHeight()/2));
                    cover.setImageDrawable(null);
                    assertEquals(a.ink(R.color.pb_placeholder),
                            ((android.graphics.drawable.ColorDrawable)cover.getBackground()).getColor());
                }finally{
                    cover.setImageDrawable(null);photo.recycle();output.recycle();
                }
                prefs.setHomeShowLast(false,false);
                for(Prefs.HomeField field:Prefs.HomeField.values())prefs.setHomeShows(field,false,true);
                prefs.setHomeFieldOrder(false,Prefs.HomeField.orderFrom("SOURCE,COUNT,LOCATION,NAME,MODIFIED,RECENT"));
                prefs.setHomeDensity(DisplayDensity.COMPACT);
                ((GridLayoutManager)list[0].getLayoutManager()).setSpanCount(1);
                edges.configure(list[0],null);
                adapter[0].configure(false);
                adapter[0].replace(Collections.singletonList(system),Collections.singletonList(withCover),false,false);
            });
            waitUi(lifecycle,()->holder(list[0],0)!=null&&!holder(list[0],0).tiled && holder(list[0],0).cover.getDrawable()!=null);
            lifecycle.onActivity(a->{
                ShelfAlbums.AlbumHolder row=holder(list[0],0);
                ThemeDeviceTest.assertPanelLightweight(row.itemView);
                assertEquals(row.itemView.getResources().getDisplayMetrics().density,row.itemView.getElevation(),0f);
                ListRowThumbnail thumbnail=(ListRowThumbnail)((ViewGroup)row.itemView).getChildAt(0);
                assertSame(row.cover,thumbnail.getChildAt(0));
                assertEquals(0,thumbnail.getLeft());
                assertEquals(row.itemView.getHeight(),thumbnail.getHeight());
                assertEquals(ImageView.ScaleType.CENTER_CROP,row.cover.getScaleType());
                int square=size(a,DisplayDensity.COMPACT.squareDp);
                assertEquals(square,row.cover.getWidth());
                assertEquals(Math.max(square,row.fields.getHeight()),row.cover.getHeight());
                assertEquals(UiSpacing.pxFor(a,DisplayDensity.COMPACT.labelGapDp),row.fields.getPaddingStart());
                assertSize(row.title,14);assertSize(row.count,11);
                assertEquals(List.of("SMB 共享","12张",imported.location,"Camera"),visibleFields(row).subList(0,4));
                assertTrue(visibleFields(row).get(4).startsWith("修改 "));
                assertTrue(visibleFields(row).get(5).startsWith("最新影像 "));
                String details=row.itemView.getContentDescription().toString();
                assertTrue(details.contains("SMB 共享"));
                assertTrue(details.contains("最新影像 "));
                assertTrue(details.contains("修改 "));
                prefs.setHomeFonts(false,new DisplayFonts.Size(18,15));
                prefs.setHomeShowLast(false,true);
                prefs.setHomeShows(Prefs.HomeField.COUNT,false,false);
                adapter[0].configure(false);
            });
            waitUi(lifecycle,()->holder(list[0],0)!=null&&styled(holder(list[0],0).title,17));
            lifecycle.onActivity(a->{
                ShelfAlbums.AlbumHolder row=holder(list[0],0);
                assertSize(row.count,14);
                assertEquals(View.GONE,row.count.getVisibility());
                assertEquals(List.of("SMB 共享",imported.location,"Camera"),visibleFields(row).subList(0,3));
                adapter[0].select(true);
            });
            waitUi(lifecycle,()->holder(list[0],0)!=null && system.key.equals(holder(list[0],0).itemView.getTag()));
            lifecycle.onActivity(a->{
                ShelfAlbums.AlbumHolder row=holder(list[0],0);
                String details=row.itemView.getContentDescription().toString();
                assertFalse(details.contains("系统相册"));
                assertFalse(details.contains("SMB 共享"));
                assertEquals(List.of(system.location,"Camera"),visibleFields(row));
                progress.record(system.key,"photo",0,17);
                adapter[0].configure(false);
            });
            waitUi(lifecycle,()->holder(list[0],0)!=null && system.key.equals(holder(list[0],0).itemView.getTag()));
            lifecycle.onActivity(a->{
                assertEquals(List.of(system.location,"Camera"),visibleFields(holder(list[0],0)));
                prefs.setHomeShows(Prefs.HomeField.COUNT,false,true);
                adapter[0].configure(false);
            });
            waitUi(lifecycle,()->holder(list[0],0)!=null && "1/17张".contentEquals(holder(list[0],0).count.getText()));
            lifecycle.onActivity(a->{
                assertEquals(List.of("1/17张",system.location,"Camera"),visibleFields(holder(list[0],0)));
                adapter[0].select(false);
                prefs.setHomeDensity(DisplayDensity.ROOMY);
                prefs.setHomeFonts(false,new DisplayFonts.Size(15,12));
                prefs.setHomeShows(Prefs.HomeField.NAME,false,false);
                prefs.setHomeShowLast(false,false);
                prefs.setHomeShows(Prefs.HomeField.COUNT,false,true);
                adapter[0].configure(false);
            });
            waitUi(lifecycle,()->holder(list[0],0)!=null && imported.key.equals(holder(list[0],0).itemView.getTag())
                    && holder(list[0],0).cover.getWidth()==size(context,DisplayDensity.ROOMY.squareDp));
            lifecycle.onActivity(a->{
                ShelfAlbums.AlbumHolder row=holder(list[0],0);
                assertEquals(View.GONE,row.title.getVisibility());
                assertEquals(View.VISIBLE,row.location.getVisibility());
                assertEquals(View.VISIBLE,row.count.getVisibility());
                assertEquals(UiSpacing.pxFor(a,DisplayDensity.ROOMY.labelGapDp),row.fields.getPaddingStart());
                assertSize(row.title,17);assertSize(row.count,14);
                assertTrue(row.itemView.performClick());
                assertTrue(row.itemView.performLongClick());
                assertEquals(List.of(imported.key),selected);
                assertEquals(Arrays.asList(imported.key,imported.key),opened);
                List<LibraryShelf.Album> many=new ArrayList<>();
                for(int i=0;i<300;i++)many.add(new LibraryShelf.Album("media."+i,"夹具"+i,"fixture",1,null,1));
                adapter[0].replace(Collections.singletonList(system),many,false,false);
                row.itemView.performClick();
                assertFalse(row.itemView.performLongClick());
                assertEquals("重绑前旧行不能再次打开",2,opened.size());
                assertEquals("重绑前旧行不能选择旧画册",1,selected.size());
            });
            waitUi(lifecycle,()->adapter[0].getItemCount()==300 && list[0].getChildCount()>0);
            lifecycle.onActivity(a->assertTrue("只创建可见窗内的行",list[0].getChildCount()<60));
        }finally{
            for(String key:new String[]{"display-preferences","image-rotations","album-reading","picture-sources"})
                context.deleteSharedPreferences(prefix+key);
        }
    }

    private static List<String> visibleFields(ShelfAlbums.AlbumHolder row){
        List<String> result=new ArrayList<>();
        for(int i=0;i<row.fields.getChildCount();i++){
            var text=(android.widget.TextView)row.fields.getChildAt(i);
            if(text.getVisibility()==View.VISIBLE){
                if(!row.tiled)assertEquals(0f,text.getShadowRadius(),0f);
                result.add(text.getText().toString());
            }
        }
        return result;
    }

    private static void assertGridStyle(ShelfAlbums.AlbumHolder card,ThumbnailSpacing spacing,int titleSp,int detailSp){
        var layout=(RecyclerView.LayoutParams)card.itemView.getLayoutParams();
        View tile=card.itemView;
        float density=tile.getResources().getDisplayMetrics().density;
        assertEquals(spacing==ThumbnailSpacing.NONE?0f:density,tile.getElevation(),0f);
        assertEquals(0,layout.getMarginStart()+layout.getMarginEnd());
        int gap=spacing==ThumbnailSpacing.NONE?1:
                Math.max(1,Math.round(density*UiSpacing.get(tile.getContext()).scaledDp(spacing.gapDp)));
        assertEquals(gap,layout.topMargin+layout.bottomMargin);
        RecyclerView parent=(RecyclerView)tile.getParent();
        int outer=spacing==ThumbnailSpacing.NONE?0:gap;
        if(parent.getLayoutDirection()==View.LAYOUT_DIRECTION_RTL)
            assertEquals(outer,parent.getWidth()-parent.getPaddingRight()-tile.getRight());
        else assertEquals(outer,tile.getLeft()-parent.getPaddingLeft());
        assertSize(card.title,titleSp);assertSize(card.count,detailSp);
    }

    private static void assertSize(android.widget.TextView view,int sp){
        assertEquals(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,sp,view.getResources().getDisplayMetrics()),
                view.getTextSize(),.5f);
    }

    private static boolean styled(android.widget.TextView view,int sp){
        return Math.abs(view.getTextSize()-TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,sp,
                view.getResources().getDisplayMetrics()))<.5f;
    }
    private static int size(Context c,int dp){return Math.round(c.getResources().getDisplayMetrics().density*dp);}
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
