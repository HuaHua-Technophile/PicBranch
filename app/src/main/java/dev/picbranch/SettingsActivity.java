package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import dev.picbranch.render.RenderOptions;
import dev.picbranch.render.RenderSettings;

/** Full-screen entry from the reader, using the same chrome and settings content as the library tab. */
public final class SettingsActivity extends BranchActivity {
    private static final String TEXT_EFFECT_SECTION="dev.picbranch.settings.textEffect";
    private SettingsPanel settings;
    private LibraryFrame frame;
    private ImageButton back;
    private ImageButton searchButton;
    private TopSearch topSearch;
    private boolean searching;

    static void openTextEffect(Activity host){
        host.startActivity(new Intent(host,SettingsActivity.class).putExtra(TEXT_EFFECT_SECTION,true));
    }

    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        Appearance.systemBars(this,false);
        frame=new LibraryFrame(this,text(R.string.pb_home_settings));
        ChromeIconButton returnButton=new ChromeIconButton(this,R.drawable.ic_explorer_back,text(R.string.pb_action_back),this::finish);
        returnButton.style(false,R.color.pb_accent);
        back=returnButton;
        int target=Math.round(ChromeIconButton.TARGET_DP*getResources().getDisplayMetrics().density);
        frame.actions.addView(back,0,new LinearLayout.LayoutParams(target,target));
        searchButton=new ChromeIconButton(this,R.drawable.ic_search,text(R.string.pb_action_search),()->openSearch("",true));
        frame.actions.addView(searchButton,new LinearLayout.LayoutParams(target,target));
        frame.title(text(R.string.pb_home_settings),false);
        settings=new SettingsPanel(this,state,()->{});
        topSearch=new TopSearch(this,settings::search,this::closeSearch);
        frame.actions.addView(topSearch,new LinearLayout.LayoutParams(0,target,1));
        topSearch.setVisibility(View.GONE);
        settings.insets(frame.topInset(),0);
        frame.content.addView(settings,-1,-1);
        frame.header.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->settings.insets(frame.topInset(),0));
        setContentView(frame);
        if(state!=null && state.containsKey("search"))openSearch(state.getString("search",""),false);
        if(state==null && getIntent().getBooleanExtra(TEXT_EFFECT_SECTION,false))settings.revealTextEffect();
    }

    private void openSearch(String query,boolean focus){
        searching=true;
        frame.contextual(true);
        back.setVisibility(View.GONE);
        searchButton.setVisibility(View.GONE);
        setWindowBackPriority(BackPriority.OVERLAY);
        topSearch.open(text(R.string.pb_home_search_settings),query,focus);
    }

    private void closeSearch(){
        if(!searching)return;
        boolean restoreFocus=topSearch.hasFocus() && !topSearch.isInTouchMode();
        searching=false;
        topSearch.close();
        settings.search("");
        frame.contextual(false);
        back.setVisibility(View.VISIBLE);
        searchButton.setVisibility(View.VISIBLE);
        if(restoreFocus)searchButton.requestFocus();
        setWindowBackPriority(BackPriority.NONE);
    }

    @Override public void onBackPressed(){
        if(searching)closeSearch();
        else super.onBackPressed();
    }
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);
        if(searching)out.putString("search",topSearch.query());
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
