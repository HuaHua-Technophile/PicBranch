package dev.picbranch;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import dev.picbranch.render.RenderOptions;
import dev.picbranch.render.RenderSettings;

/** Full-screen entry from the reader, using the same chrome and settings content as the library tab. */
public final class SettingsActivity extends BranchActivity {
    private SettingsPanel settings;
    private LibraryFrame frame;
    private Button back;
    private ImageButton searchButton;
    private TopSearch topSearch;
    private SearchBack searchBack;
    private boolean searching;

    @android.annotation.TargetApi(33)
    private static final class SearchBack {
        private final android.window.OnBackInvokedDispatcher dispatcher;
        private final android.window.OnBackInvokedCallback callback;
        SearchBack(SettingsActivity activity){
            dispatcher=activity.getOnBackInvokedDispatcher();
            callback=activity::closeSearch;
        }
        void enable(boolean value){
            if(value)dispatcher.registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_OVERLAY,callback);
            else dispatcher.unregisterOnBackInvokedCallback(callback);
        }
    }

    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        Appearance.systemBars(this,false);
        frame=new LibraryFrame(this,"设置");
        back=new Button(this,null,android.R.attr.borderlessButtonStyle);
        back.setText("‹");back.setTextSize(28);back.setTextColor(ink(R.color.pb_accent));
        back.setPadding(0,0,0,0);back.setContentDescription("返回");
        back.setOnClickListener(v->finish());
        int target=Math.round(48*getResources().getDisplayMetrics().density);
        frame.header.addView(back,0,new LinearLayout.LayoutParams(target,target));
        searchButton=new ImageButton(this,null,android.R.attr.borderlessButtonStyle);
        searchButton.setScaleType(ImageView.ScaleType.CENTER);
        searchButton.setImageResource(R.drawable.ic_search);
        searchButton.setImageTintList(ColorStateList.valueOf(ink(R.color.pb_text)));
        searchButton.setContentDescription("搜索");
        searchButton.setTooltipText("搜索");
        searchButton.setOnClickListener(v->openSearch("",true));
        frame.header.addView(searchButton,new LinearLayout.LayoutParams(target,target));
        frame.title("设置",2);
        settings=new SettingsPanel(this,state,()->{});
        topSearch=new TopSearch(this,settings::search,this::closeSearch);
        frame.header.addView(topSearch,new LinearLayout.LayoutParams(0,target,1));
        topSearch.setVisibility(View.GONE);
        if(Build.VERSION.SDK_INT>=33)searchBack=new SearchBack(this);
        settings.insets(frame.topInset(),0);
        frame.content.addView(settings,-1,-1);
        frame.header.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->settings.insets(frame.topInset(),0));
        setContentView(frame);
        if(state!=null && state.containsKey("search"))openSearch(state.getString("search",""),false);
    }

    private void openSearch(String query,boolean focus){
        searching=true;
        frame.searching(true);
        back.setVisibility(View.GONE);
        searchButton.setVisibility(View.GONE);
        if(searchBack!=null)searchBack.enable(true);
        topSearch.open("搜索设置",query,focus);
    }

    private void closeSearch(){
        if(!searching)return;
        boolean restoreFocus=topSearch.hasFocus() && !topSearch.isInTouchMode();
        searching=false;
        topSearch.close();
        settings.search("");
        frame.searching(false);
        back.setVisibility(View.VISIBLE);
        searchButton.setVisibility(View.VISIBLE);
        if(restoreFocus)searchButton.requestFocus();
        if(searchBack!=null)searchBack.enable(false);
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
        if(searching && searchBack!=null)searchBack.enable(false);
        if(settings!=null)settings.dispose();
        super.onDestroy();
    }

    /** Both the viewer and Settings edit the same global colors. */
    public static AlertDialog showAdjustments(Activity activity,Prefs prefs,Runnable changed,Runnable onDismiss){
        return RenderSettings.showAdjustments(activity,new RenderOptions(activity),changed,onDismiss);
    }
}
