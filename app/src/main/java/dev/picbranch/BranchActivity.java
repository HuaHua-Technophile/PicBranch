package dev.picbranch;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Bundle;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;
import androidx.annotation.RequiresApi;

/** Applies appearance and manages system back registration for a PicBranch window. */
public abstract class BranchActivity extends Activity {
    private Appearance.Preference preference;
    private WindowBack windowBack;

    protected enum BackPriority { NONE, PAGE, OVERLAY }

    protected final void setWindowBackPriority(BackPriority priority){
        if(Build.VERSION.SDK_INT<33 || isDestroyed())return;
        if(windowBack==null){
            if(priority==BackPriority.NONE)return;
            windowBack=new WindowBack(this);
        }
        windowBack.update(priority);
    }

    @RequiresApi(33)
    private static final class WindowBack {
        private final BranchActivity host;
        private final OnBackInvokedDispatcher dispatcher;
        private OnBackInvokedCallback callback;
        private BackPriority priority=BackPriority.NONE;

        WindowBack(BranchActivity host){
            this.host=host;
            dispatcher=host.getOnBackInvokedDispatcher();
        }

        void update(BackPriority next){
            if(priority==next)return;
            OnBackInvokedCallback previous=callback;
            callback=null;
            if(previous!=null)dispatcher.unregisterOnBackInvokedCallback(previous);
            priority=next;
            if(next!=BackPriority.NONE){
                // A gesture that began at the old priority cannot act on the new screen state.
                callback=new OnBackInvokedCallback(){
                    @Override public void onBackInvoked(){if(callback==this)host.onBackPressed();}
                };
                dispatcher.registerOnBackInvokedCallback(next==BackPriority.OVERLAY
                        ?OnBackInvokedDispatcher.PRIORITY_OVERLAY:OnBackInvokedDispatcher.PRIORITY_DEFAULT,callback);
            }
        }
    }

    @Override protected void attachBaseContext(Context base) {
        preference=Appearance.preference(base);
        if(preference.mode().equals("system")){
            super.attachBaseContext(base);
            return;
        }
        Configuration override=new Configuration();
        int ui=base.getResources().getConfiguration().uiMode;
        override.uiMode=(ui & ~Configuration.UI_MODE_NIGHT_MASK) |
                (preference.light()?Configuration.UI_MODE_NIGHT_NO:Configuration.UI_MODE_NIGHT_YES);
        super.attachBaseContext(base.createConfigurationContext(override));
    }

    @Override protected void onCreate(Bundle state){
        if(preference.gray())setTheme(R.style.BranchTheme_Gray);
        getTheme().applyStyle(Appearance.widgetStyle(preference.accent()),true);
        super.onCreate(state);
    }

    @Override protected void onResume(){
        super.onResume();
        if(!preference.equals(Appearance.preference(this)))recreate();
    }

    @Override protected void onDestroy(){
        if(Build.VERSION.SDK_INT>=33 && windowBack!=null)windowBack.update(BackPriority.NONE);
        super.onDestroy();
    }

    Appearance.Preference appearance(){return preference;}
    protected final int ink(int resource){return Appearance.color(this,resource);}
}
