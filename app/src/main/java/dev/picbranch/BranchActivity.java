package dev.picbranch;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Bundle;
import android.os.LocaleList;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;
import androidx.annotation.RequiresApi;

/** Applies appearance and manages system back registration for a PicBranch window. */
public abstract class BranchActivity extends Activity {
    private Appearance.Preference preference;
    private InterfaceFontSize interfaceFontSize;
    private float systemFontScale;
    private UiSpacing interfaceSpacing;
    private LocaleList legacyLocales;
    private WindowBack windowBack;
    private Prefs privacy;
    private boolean protectedWindow;
    private long foregroundEpoch;
    long foregroundEpoch(){return foregroundEpoch;}
    private final android.content.SharedPreferences.OnSharedPreferenceChangeListener privacyChanges=
            (store,key)->{if(key==null || "hideRecents".equals(key))applyRecentsPolicy();};
    private java.lang.ref.WeakReference<android.app.Dialog> temporary=new java.lang.ref.WeakReference<>(null);

    void trackTemporary(android.app.Dialog dialog){
        android.app.Dialog previous=temporary.get();
        if(previous!=null && previous!=dialog && previous.isShowing())previous.dismiss();
        temporary=new java.lang.ref.WeakReference<>(dialog);
    }

    private void applyRecentsPolicy(){
        boolean hide=privacy.hideRecents();
        if(Build.VERSION.SDK_INT>=33)setRecentsScreenshotEnabled(!hide);
        else if(hide && !protectedWindow){
            int flag=android.view.WindowManager.LayoutParams.FLAG_SECURE;
            if((getWindow().getAttributes().flags&flag)==0){
                getWindow().addFlags(flag);
                protectedWindow=true;
            }
        }else if(!hide && protectedWindow){
            getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
            protectedWindow=false;
        }
    }

    protected enum BackPriority { NONE, PAGE, OVERLAY }

    /** A warm Glide cache must not bypass a revoked folder grant on foreground return. */
    protected final boolean checkAlbumAccess(Catalog catalog,String key){
        if(catalog.canShowAlbum(key))return true;
        getWindow().getDecorView().setVisibility(android.view.View.INVISIBLE);
        android.widget.Toast.makeText(this,AppLanguage.text(R.string.pb_source_folder_permissions),android.widget.Toast.LENGTH_LONG).show();
        finish();
        return false;
    }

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
        interfaceFontSize=InterfaceFontSize.get(base);
        systemFontScale=readSystemFontScale(base);
        interfaceSpacing=UiSpacing.get(base);
        legacyLocales=AppLanguage.legacyOverride(base);
        boolean followsSystem=preference.mode().equals("system");
        if(followsSystem && interfaceFontSize==InterfaceFontSize.MEDIUM && legacyLocales.isEmpty()){
            super.attachBaseContext(base);
            return;
        }
        Configuration current=base.getResources().getConfiguration();
        Configuration override=new Configuration();
        if(!legacyLocales.isEmpty())override.setLocales(legacyLocales);
        if(!followsSystem){
            override.uiMode=(current.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) |
                    (preference.light()?Configuration.UI_MODE_NIGHT_NO:Configuration.UI_MODE_NIGHT_YES);
        }
        // Read only the app's unmodified system scale, including after recreation.
        if(interfaceFontSize!=InterfaceFontSize.MEDIUM)
            override.fontScale=interfaceFontSize.configurationScale(systemFontScale);
        super.attachBaseContext(base.createConfigurationContext(override));
    }

    @Override protected void onCreate(Bundle state){
        if(preference.gray())setTheme(R.style.BranchTheme_Gray);
        getTheme().applyStyle(Appearance.widgetStyle(preference.accent()),true);
        super.onCreate(state);
        privacy=new Prefs(this);
        privacy.listen(privacyChanges);
        applyRecentsPolicy();
    }

    @Override protected void onPause(){
        foregroundEpoch++;
        android.app.Dialog active=temporary.get();
        if(active!=null)active.dismiss();
        temporary.clear();
        super.onPause();
    }

    @Override protected void onResume(){
        super.onResume();
        boolean systemScaleChanged=interfaceFontSize!=InterfaceFontSize.MEDIUM && systemFontScale!=readSystemFontScale(this);
        if(!preference.equals(Appearance.preference(this)) || interfaceFontSize!=InterfaceFontSize.get(this)
                || systemScaleChanged || interfaceSpacing!=UiSpacing.get(this)
                || !legacyLocales.equals(AppLanguage.legacyOverride(this)))recreate();
    }

    private static float readSystemFontScale(Context context){
        return context.getApplicationContext().getResources().getConfiguration().fontScale;
    }

    @Override protected void onDestroy(){
        if(privacy!=null)privacy.unlisten(privacyChanges);
        if(Build.VERSION.SDK_INT>=33 && windowBack!=null)windowBack.update(BackPriority.NONE);
        super.onDestroy();
    }

    Appearance.Preference appearance(){return preference;}
    protected final int ink(int resource){return Appearance.color(this,resource);}
}
