package dev.picbranch;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import dev.picbranch.render.RenderOptions;
import dev.picbranch.render.RenderSettings;

/** Full-screen entry from the reader, using the same chrome and settings content as the library tab. */
public final class SettingsActivity extends BranchActivity {
    private SettingsPanel settings;

    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        Appearance.systemBars(this,false);
        LibraryFrame frame=new LibraryFrame(this,"设置");
        Button back=new Button(this,null,android.R.attr.borderlessButtonStyle);
        back.setText("‹");back.setTextSize(28);back.setTextColor(ink(R.color.pb_accent));
        back.setPadding(0,0,0,0);back.setContentDescription("返回");
        back.setOnClickListener(v->finish());
        int target=Math.round(48*getResources().getDisplayMetrics().density);
        frame.header.addView(back,0,new LinearLayout.LayoutParams(target,target));
        settings=new SettingsPanel(this,state,()->{});
        settings.insets(frame.topInset(),0);
        frame.content.addView(settings,-1,-1);
        frame.header.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->settings.insets(frame.topInset(),0));
        setContentView(frame);
    }

    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);
        settings.save(out);
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        settings.activityResult(request,result,data);
    }
    @Override protected void onDestroy(){
        if(settings!=null)settings.dispose();
        super.onDestroy();
    }

    /** Both the viewer and Settings edit the same global colors. */
    public static AlertDialog showAdjustments(Activity activity,Prefs prefs,Runnable changed,Runnable onDismiss){
        return RenderSettings.showAdjustments(activity,new RenderOptions(activity),changed,onDismiss);
    }
}
