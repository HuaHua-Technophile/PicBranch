package dev.picbranch;

import android.app.AlertDialog;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import dev.picbranch.SettingsSearchCatalog.Entry;
import dev.picbranch.SettingsSearchCatalog.Mode;
import dev.picbranch.SettingsSearchCatalog.Panel;
import dev.picbranch.render.RenderOptions;
import dev.picbranch.render.RenderSettings;
import dev.picbranch.ui.ReaderOptions;
import dev.picbranch.ui.ReaderSettings;
import java.util.ArrayList;
import java.util.List;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public final class SettingsCatalogNavigationTest {
    @Rule public final DisplayPrefsRule displayPrefs=new DisplayPrefsRule();

    @Test public void indexedSettingsResolveInBothDisplayModesAndEveryPanel()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            List<String> missing=new ArrayList<>();
            // Hiding the viewer caption editor must not break direct links in global Settings.
            screen.onActivity(host->new ReaderOptions(host).put("caption",false));
            for(Panel panel:Panel.values()){
                checkPanel(screen,panel,true,missing);
                if(panel==Panel.HOME || panel==Panel.EXPLORER)checkPanel(screen,panel,false,missing);
            }
            assertTrue("目标控件或前置条件无法定位："+missing,missing.isEmpty());
        }
    }

    private static void checkPanel(ActivityScenario<SettingsActivity> screen,Panel panel,boolean grid,List<String> missing){
        AlertDialog[] dialog={null};
        screen.onActivity(host->dialog[0]=open(host,panel,grid));
        try{
            boolean[] ready={false};
            long deadline=SystemClock.uptimeMillis()+5000;
            while(!ready[0] && SystemClock.uptimeMillis()<deadline){
                screen.onActivity(host->ready[0]=dialog[0].getWindow().getDecorView().isLaidOut());
                if(!ready[0])SystemClock.sleep(30);
            }
            assertTrue("无法打开 "+panel.title(),ready[0]);
            screen.onActivity(host->{
                SettingsSearchState state=new SettingsSearchState(host);
                View root=dialog[0].getWindow().getDecorView();
                for(Entry entry:new SettingsSearchCatalog().all()){
                    if(entry.panel()!=panel || entry.panelLink() || !state.available(entry))continue;
                    if(entry.mode()==Mode.GRID && !grid || entry.mode()==Mode.LIST && grid)continue;
                    String anchor=state.destination(entry,grid,state.describe(entry,grid));
                    if(!locatable(root,anchor))missing.add(entry.key()+" → "+anchor+(grid?" [网格]":" [列表]"));
                }
            });
        }finally{screen.onActivity(host->dialog[0].dismiss());}
    }

    private static AlertDialog open(SettingsActivity host,Panel panel,boolean grid){
        return switch(panel){
            case HOME -> HomeDisplayOptions.show(host,new Prefs(host),true,()->{},grid);
            case EXPLORER -> ExplorerDisplayOptions.show(host,true,null,grid);
            case READER -> ReaderSettings.show(host,new ReaderOptions(host),()->{});
            case RENDER -> RenderSettings.show(host,new RenderOptions(host),()->{});
            case ADJUSTMENTS -> SettingsActivity.showAdjustments(host,new Prefs(host),()->{},()->{});
        };
    }

    private static boolean locatable(View root,String label){
        return label!=null && (SettingsDestination.find(root,label)!=null || inRecycler(root,label));
    }

    private static boolean inRecycler(View view,String label){
        if(view.getVisibility()!=View.VISIBLE)return false;
        if(view instanceof DisplayFieldOptions<?> fields)return fields.settingPosition(label)!=RecyclerView.NO_POSITION;
        if(view instanceof ViewGroup group){
            for(int i=0;i<group.getChildCount();i++)if(inRecycler(group.getChildAt(i),label))return true;
        }
        return false;
    }
}
