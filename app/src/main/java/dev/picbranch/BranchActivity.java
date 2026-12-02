package dev.picbranch;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.os.Bundle;

/** Applies the app's appearance to the window and to native widgets before inflation. */
public abstract class BranchActivity extends Activity {
    private Appearance.Preference preference;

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

    Appearance.Preference appearance(){return preference;}
    protected final int ink(int resource){return Appearance.color(this,resource);}
}
