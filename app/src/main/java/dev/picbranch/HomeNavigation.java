package dev.picbranch;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.accessibility.AccessibilityManager;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;

final class HomeNavigation extends GlassPane {
    static final int SYSTEM=0, CUSTOM=1, HISTORY=3;
    private static final String[] LABELS={"系统相册","自定义相册","看图历史","设置"};
    private static final int[] PAGES={SYSTEM,CUSTOM,HISTORY,-1};
    private static final int[] ICONS={R.drawable.ic_home_photos,R.drawable.ic_home_folder,
            R.drawable.ic_home_recent,R.drawable.ic_home_settings};
    private final DockItem[] items=new DockItem[LABELS.length];
    private boolean shown=true;
    private int scrollDistance;

    HomeNavigation(MainActivity host){
        super(host,26);
        setPadding(dp(4),dp(4),dp(4),dp(4));
        setGravity(Gravity.CENTER_VERTICAL);
        setElevation(dp(9));
        Runnable[] actions={()->host.selectTab(SYSTEM),()->host.selectTab(CUSTOM),
                ()->host.selectTab(HISTORY),host::openSettings};
        for(int i=0;i<items.length;i++){
            items[i]=new DockItem(host,i,actions[i]);
            addView(items[i],new LayoutParams(0,-2,1));
        }
    }
    void select(int page){
        for(int i=0;i<items.length;i++)items[i].highlight(PAGES[i]==page);
    }
    void scroll(RecyclerView list,int dy){
        AccessibilityManager accessibility=getContext().getSystemService(AccessibilityManager.class);
        if(!list.canScrollVertically(-1) || accessibility!=null && accessibility.isTouchExplorationEnabled()){
            reveal();
            return;
        }
        if(dy==0 || list.getScrollState()==RecyclerView.SCROLL_STATE_IDLE)return;
        scrollDistance=Integer.signum(dy)==Integer.signum(scrollDistance)?scrollDistance+dy:dy;
        if(scrollDistance>dp(18)){visibility(false);scrollDistance=0;}
        if(scrollDistance<-dp(12))reveal();
    }
    void reveal(){scrollDistance=0;visibility(true);}
    private void visibility(boolean visible){
        if(shown==visible)return;
        shown=visible;
        animate().cancel();
        if(visible)setVisibility(View.VISIBLE);
        setImportantForAccessibility(visible?IMPORTANT_FOR_ACCESSIBILITY_AUTO:IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        setEnabled(visible);
        animate().translationY(visible?0:getHeight()+dp(18)).alpha(visible?1f:0f)
                .setDuration(visible?220:180).setUpdateListener(animation->invalidate()).withEndAction(()->{
                    if(!shown)setVisibility(View.INVISIBLE);
                }).start();
    }
    private int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}

    private final class DockItem extends LinearLayout {
        private final ImageView icon;
        private final TextView label;
        DockItem(Context context,int index,Runnable action){
            super(context);
            setOrientation(VERTICAL);
            setGravity(Gravity.CENTER);
            setMinimumHeight(dp(56));
            setPadding(dp(2),dp(3),dp(2),dp(3));
            setFocusable(true);
            setContentDescription(LABELS[index]);
            setOnClickListener(v->action.run());
            icon=new ImageView(context);
            icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            icon.setImageResource(ICONS[index]);
            int pad=dp(index==0 || index==2?4:5);
            icon.setPadding(pad,pad,pad,pad);
            addView(icon,dp(36),dp(30));
            label=new TextView(context);
            label.setText(LABELS[index]);
            label.setGravity(Gravity.CENTER);
            label.setTextSize(10);
            label.setMaxLines(2);
            label.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            addView(label,-1,-2);
            highlight(false);
        }
        void highlight(boolean selected){
            setSelected(selected);
            int tint=Appearance.color(getContext(),selected?R.color.pb_accent:R.color.pb_secondary);
            label.setTextColor(tint);
            icon.setImageTintList(ColorStateList.valueOf(tint));
            GradientDrawable fill=new GradientDrawable();
            fill.setCornerRadius(dp(13));
            fill.setColor(selected?Appearance.color(getContext(),R.color.pb_soft):0);
            icon.setBackground(fill);
            GradientDrawable mask=new GradientDrawable();
            mask.setColor(0xffffffff);mask.setCornerRadius(dp(18));
            setBackground(new RippleDrawable(ColorStateList.valueOf(
                    Appearance.color(getContext(),R.color.pb_ripple)),null,mask));
        }
        @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){
            super.onInitializeAccessibilityNodeInfo(info);
            info.setClassName("android.widget.Button");
        }
    }
}
