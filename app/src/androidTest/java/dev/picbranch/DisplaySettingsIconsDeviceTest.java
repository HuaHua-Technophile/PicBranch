package dev.picbranch;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioButton;
import android.widget.Switch;
import android.widget.TextView;
import androidx.core.view.ViewCompat;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import java.util.List;
import java.util.function.Predicate;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class DisplaySettingsIconsDeviceTest {
    private static final List<String> GRID=List.of(DisplayChoiceRow.GRID_COLUMNS,
            DisplayChoiceRow.GRID_RATIO,DisplayChoiceRow.GRID_SPACING);
    private static final List<String> LIST=List.of("列表显示密度");
    private static final List<String> TYPOGRAPHY=List.of(DisplayTextSize.NAME.label,DisplayTextSize.DETAIL.label);

    @Rule public final DisplayPrefsRule displayPrefs=new DisplayPrefsRule();

    @Test public void homeAndExplorerKeepSemanticIconsAndPreviewsInBothModes()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            for(boolean grid:new boolean[]{true,false}){
                Bitmap[] icons=checkPanel(screen,true,grid,null);
                try{checkPanel(screen,false,grid,icons);}
                finally{recycle(icons);}
            }
        }
    }

    private static Bitmap[] checkPanel(ActivityScenario<SettingsActivity> screen,boolean home,boolean grid,Bitmap[] original){
        List<String> modeTitles=grid?GRID:LIST;
        AlertDialog[] dialog={null};
        Bitmap[] icons=original==null?new Bitmap[modeTitles.size()+TYPOGRAPHY.size()]:null;
        screen.onActivity(host->dialog[0]=home?HomeDisplayOptions.show(host,new Prefs(host),true,()->{},grid)
                :ExplorerDisplayOptions.show(host,true,null,grid));
        try{
            awaitHeader(screen,dialog[0],modeTitles.get(0));
            screen.onActivity(host->{
                View root=dialog[0].getWindow().getDecorView();
                RadioButton selected=(RadioButton)SettingsDestination.find(root,grid?"缩略图":"详细信息");
                assertNotNull(selected);
                assertTrue(selected.isChecked());
                assertNotNull(find(root,view->view instanceof DisplaySample && view.isLaidOut()));

                int index=0;
                for(String title:modeTitles)verifySharedIcon(root,title,index++,original,icons);
                for(String title:TYPOGRAPHY)verifySharedIcon(root,title,index++,original,icons);
                headingIcon(root,home?"画册展示字段":"展示字段");
                if(home && grid)headingIcon(root,"封面显示方式");
                if(!home){
                    checkSwitch(root,"画册显示视频");
                    if(grid)checkSwitch(root,"文字叠在缩略图上");
                }
                if(grid){
                    checkIllustratedChoice(root,"2 列");
                    checkIllustratedChoice(root,"1:1");
                    checkIllustratedChoice(root,ThumbnailSpacing.NONE.label);
                    assertNull(SettingsDestination.find(root,LIST.get(0)));
                }else{
                    checkIllustratedChoice(root,DisplayDensity.STANDARD.label);
                    assertNull(SettingsDestination.find(root,GRID.get(0)));
                }
            });
            return icons;
        }catch(RuntimeException | Error failure){
            recycle(icons);
            throw failure;
        }finally{screen.onActivity(host->dialog[0].dismiss());}
    }

    private static void verifySharedIcon(View root,String title,int index,Bitmap[] original,Bitmap[] result){
        Drawable icon=headingIcon(root,title);
        Bitmap image=Bitmap.createBitmap(icon.getBounds().width(),icon.getBounds().height(),Bitmap.Config.ARGB_8888);
        icon.draw(new Canvas(image));
        if(original==null){result[index]=image;return;}
        try{assertTrue("首页和资源管理器使用同一图标 "+title,image.sameAs(original[index]));}
        finally{image.recycle();}
    }

    private static Drawable headingIcon(View root,String title){
        View match=SettingsDestination.find(root,title);
        assertTrue("保留文本标题 "+title,match instanceof TextView);
        TextView label=(TextView)match;
        assertTrue("标题仍有无障碍标题语义 "+title,ViewCompat.isAccessibilityHeading(label));
        assertFalse("装饰图标不增加可点击项 "+title,label.isClickable());
        return startIcon(label,title);
    }

    private static Drawable startIcon(TextView label,String title){
        Drawable icon=label.getCompoundDrawablesRelative()[0];
        assertNotNull("设置项首侧图标 "+title,icon);
        int size=Math.round(16*label.getResources().getDisplayMetrics().density);
        assertEquals(size,icon.getBounds().width());
        assertEquals(size,icon.getBounds().height());
        assertNull("装饰图标不重复播报 "+title,label.getContentDescription());
        return icon;
    }

    private static void checkSwitch(View root,String title){
        View match=SettingsDestination.find(root,title);
        assertTrue("保留可操作开关 "+title,match instanceof Switch && match.isClickable());
        startIcon((Switch)match,title);
    }

    private static void checkIllustratedChoice(View root,String name){
        View match=SettingsDestination.find(root,name);
        assertTrue("保留可操作选项 "+name,match instanceof RadioButton && match.isClickable());
        assertNotNull("保留选项原来的示意图 "+name,((RadioButton)match).getCompoundDrawables()[1]);
    }

    private static void awaitHeader(ActivityScenario<SettingsActivity> screen,AlertDialog dialog,String title){
        boolean[] ready={false};
        long deadline=SystemClock.uptimeMillis()+5000;
        while(!ready[0] && SystemClock.uptimeMillis()<deadline){
            screen.onActivity(host->{
                View header=SettingsDestination.find(dialog.getWindow().getDecorView(),title);
                ready[0]=header!=null && header.isLaidOut();
            });
            if(!ready[0])SystemClock.sleep(30);
        }
        assertTrue("设置区已布局 "+title,ready[0]);
    }

    private static View find(View view,Predicate<View> condition){
        if(view.getVisibility()!=View.VISIBLE)return null;
        if(condition.test(view))return view;
        if(view instanceof ViewGroup group){
            for(int i=0;i<group.getChildCount();i++){
                View match=find(group.getChildAt(i),condition);
                if(match!=null)return match;
            }
        }
        return null;
    }

    private static void recycle(Bitmap[] images){
        if(images==null)return;
        for(Bitmap image:images)if(image!=null)image.recycle();
    }
}
