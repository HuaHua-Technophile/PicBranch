package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.accessibility.AccessibilityManager;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.animation.LinearInterpolator;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.RecyclerView;

final class HomeNavigation extends GlassPane {
    static final int SYSTEM=0, CUSTOM=1, PLAYLISTS=2, HISTORY=3, SETTINGS=4;
    private static final int TAB_MOTION_MS=240, LABEL_DELAY_MS=32;
    private static final int LABELED_ITEM_HEIGHT_DP=56, ICON_ITEM_HEIGHT_DP=48;
    private static final PathInterpolator EASE=new PathInterpolator(.22f,.72f,.24f,1f);
    private static final int[] LABELS={R.string.pb_home_system,R.string.pb_home_custom,R.string.pb_playlist_title,R.string.pb_home_history,R.string.pb_home_settings};
    private static final int[] CAPTIONS={R.string.pb_dock_system,R.string.pb_dock_custom,R.string.pb_playlist_title,
            R.string.pb_home_history,R.string.pb_dock_settings};
    private static final int[] PAGES={SYSTEM,CUSTOM,PLAYLISTS,HISTORY,SETTINGS};
    private static final int[] ICONS={R.drawable.ic_home_photos,R.drawable.ic_home_folder,
            R.drawable.ic_playlist,R.drawable.ic_home_recent,R.drawable.ic_home_settings};
    private final DockItem[] items=new DockItem[LABELS.length];
    private final View selection;
    private final LinearLayout row;
    private final Prefs prefs;
    private final SharedPreferences.OnSharedPreferenceChangeListener labelsChanged=(store,key)->{
        if(key==null || Prefs.HOME_NAVIGATION_LABELS.equals(key))refreshLabels();
    };
    private final UiSpacing spacing;
    private final int selectionInset;
    private int itemMinimumHeight;
    private int selectedIndex=-1;
    private ValueAnimator selectionMotion, visibilityMotion;
    private float selectionTargetX, selectionTargetWidth;
    private boolean shown=true;
    private int scrollDistance;

    HomeNavigation(MainActivity host){
        super(host,18,Layer.DOCK);
        prefs=new Prefs(host);
        spacing=UiSpacing.get(host);
        selectionInset=space(2);
        setElevation(dp(3));
        setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout controls=new FrameLayout(host);
        addView(controls,-1,-2);
        selection=new View(host);
        selection.setId(R.id.pb_dock_selection);
        selection.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        selection.setVisibility(INVISIBLE);
        selection.setPivotX(0);selection.setPivotY(0);
        int accent=Appearance.color(host,R.color.pb_accent);
        int paper=Appearance.color(host,R.color.pb_surface);
        GradientDrawable plate=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{
                ColorUtils.setAlphaComponent(ColorUtils.blendARGB(accent,paper,.43f),88),
                ColorUtils.setAlphaComponent(accent,58),
                ColorUtils.setAlphaComponent(ColorUtils.blendARGB(accent,paper,.19f),88)
        });
        plate.setCornerRadius(dp(14));
        plate.setStroke(dp(1),ColorUtils.setAlphaComponent(paper,105));
        selection.setBackground(plate);
        FrameLayout.LayoutParams glass=new FrameLayout.LayoutParams(dp(80),dp(LABELED_ITEM_HEIGHT_DP-4),Gravity.TOP|Gravity.START);
        glass.topMargin=selectionInset;
        controls.addView(selection,glass);
        row=new LinearLayout(host);
        row.setGravity(Gravity.CENTER_VERTICAL);
        controls.addView(row,new FrameLayout.LayoutParams(-1,-2));
        Runnable[] actions={()->host.selectTab(SYSTEM),()->host.selectTab(CUSTOM),
                ()->host.selectTab(PLAYLISTS),()->host.selectTab(HISTORY),()->host.selectTab(SETTINGS)};
        for(int i=0;i<items.length;i++){
            items[i]=new DockItem(host,i,actions[i]);
            if(PAGES[i]==PLAYLISTS)items[i].setId(R.id.pb_playlist_tab);
            row.addView(items[i],new LayoutParams(0,-2,1));
        }
        refreshLabels();
    }
    void refreshLabels(){
        boolean visible=prefs.homeNavigationLabels();
        int itemHeightDp=visible?LABELED_ITEM_HEIGHT_DP:ICON_ITEM_HEIGHT_DP;
        itemMinimumHeight=dp(itemHeightDp);
        int vertical=space(visible?4:2);
        setPadding(space(5),vertical,space(5),vertical);
        // The plate shares the row's FrameLayout and must fit inside the compact measured height.
        FrameLayout.LayoutParams plate=(FrameLayout.LayoutParams)selection.getLayoutParams();
        int plateHeight=dp(itemHeightDp-4);
        if(plate.height!=plateHeight){
            plate.height=plateHeight;
            selection.setLayoutParams(plate);
        }
        for(DockItem item:items)item.showLabel(visible,itemMinimumHeight);
    }
    int minimumDockHeight(){return itemMinimumHeight+getPaddingTop()+getPaddingBottom();}
    @Override protected void onAttachedToWindow(){
        super.onAttachedToWindow();
        prefs.listen(labelsChanged);
        refreshLabels();
    }
    @Override protected void onMeasure(int widthSpec,int heightSpec){
        int mode=MeasureSpec.getMode(widthSpec);
        int width=MeasureSpec.getSize(widthSpec);
        if(mode!=MeasureSpec.EXACTLY){
            int cap=dp(340);
            int minimum=dp(48*items.length)+getPaddingLeft()+getPaddingRight();
            width=mode==MeasureSpec.AT_MOST
                    ?Math.min(width,Math.min(cap,Math.max(minimum,Math.round(width*.94f))))
                    :cap;
        }
        super.onMeasure(MeasureSpec.makeMeasureSpec(width,MeasureSpec.EXACTLY),heightSpec);
    }
    void select(int page){
        int next=-1;
        for(int i=0;i<PAGES.length;i++)if(PAGES[i]==page){next=i;break;}
        if(next<0 || next==selectedIndex)return;
        boolean animate=selectedIndex>=0 && isLaidOut() && dockAnimationEnabled();
        if(selectedIndex>=0)items[selectedIndex].highlight(false,animate);
        selectedIndex=next;
        items[selectedIndex].highlight(true,animate);
        positionSelection(animate,false);
    }
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
        super.onLayout(changed,l,t,r,b);
        positionSelection(false,!changed);
        if(changed && !shown && visibilityMotion==null)setTranslationY(hiddenOffset());
    }
    @Override protected void onDetachedFromWindow(){
        prefs.unlisten(labelsChanged);
        positionSelection(false,false);
        cancelVisibilityMotion();
        settleVisibility();
        for(int i=0;i<items.length;i++)items[i].highlight(i==selectedIndex,false);
        super.onDetachedFromWindow();
    }
    private void positionSelection(boolean animate,boolean keepMotion){
        if(selectedIndex<0 || selection.getWidth()==0 || selection.getHeight()==0 || row.getWidth()==0){
            cancelSelectionMotion();
            return;
        }
        DockItem target=items[selectedIndex];
        float left=row.getLeft()+target.getLeft()+selectionInset-selection.getLeft();
        float width=target.getWidth()-space(4);
        float height=row.getHeight()-space(4);
        selection.setScaleY(height/selection.getHeight());
        // A mirrored layout changes the plate's origin. Only tab changes start a new animation.
        if(keepMotion && selectionMotion!=null && left==selectionTargetX && width==selectionTargetWidth)return;
        cancelSelectionMotion();
        selectionTargetX=left;
        selectionTargetWidth=width;
        if(!animate || !dockAnimationEnabled() || selection.getVisibility()!=VISIBLE){
            selection.setVisibility(VISIBLE);
            placeSelection(left,width);
            return;
        }
        float from=selection.getTranslationX();
        float fromWidth=selection.getWidth()*selection.getScaleX();
        float stretch=Math.min(dp(8),Math.abs(left-from)*.08f);
        ValueAnimator motion=ValueAnimator.ofFloat(0f,1f);
        selectionMotion=motion;
        motion.setDuration(TAB_MOTION_MS);
        motion.setInterpolator(EASE);
        motion.addUpdateListener(animation->{
            float progress=(float)animation.getAnimatedValue();
            float extend=stretch*(float)Math.sin(progress*Math.PI);
            placeSelection(from+(left-from)*progress-extend/2f,
                    fromWidth+(width-fromWidth)*progress+extend);
        });
        motion.addListener(new AnimatorListenerAdapter(){
            @Override public void onAnimationEnd(Animator ended){
                if(selectionMotion==ended)selectionMotion=null;
            }
        });
        motion.start();
    }
    private boolean dockAnimationEnabled(){
        return shown && isAttachedToWindow() && isShown() && ValueAnimator.areAnimatorsEnabled();
    }
    private void placeSelection(float left,float width){
        selection.setTranslationX(left);
        selection.setScaleX(width/selection.getWidth());
    }
    private void cancelSelectionMotion(){
        ValueAnimator previous=selectionMotion;
        selectionMotion=null;
        if(previous!=null)previous.cancel();
    }
    static int adjacent(int page,int step){
        for(int i=0;i<PAGES.length;i++)if(PAGES[i]==page){
            int next=i+step;
            return next>=0 && next<PAGES.length?PAGES[next]:page;
        }
        return page;
    }
    void scroll(RecyclerView list,int dy){
        if(list.getScrollState()!=RecyclerView.SCROLL_STATE_IDLE || !list.canScrollVertically(-1))
            scroll((View)list,dy);
    }
    void scroll(View page,int dy){
        AccessibilityManager accessibility=getContext().getSystemService(AccessibilityManager.class);
        if(!page.canScrollVertically(-1) || accessibility!=null && accessibility.isTouchExplorationEnabled()){
            reveal();
            return;
        }
        if(dy==0)return;
        scrollDistance=Integer.signum(dy)==Integer.signum(scrollDistance)?scrollDistance+dy:dy;
        if(scrollDistance>dp(18)){visibility(false);scrollDistance=0;}
        if(scrollDistance<-dp(12))reveal();
    }
    void reveal(){scrollDistance=0;visibility(true);}
    private void visibility(boolean visible){
        if(shown==visible)return;
        shown=visible;
        cancelVisibilityMotion();
        if(visible)setVisibility(View.VISIBLE);
        setImportantForAccessibility(visible?IMPORTANT_FOR_ACCESSIBILITY_AUTO:IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        setEnabled(visible);
        for(DockItem item:items)item.setInteractive(visible);
        if(!isLaidOut() || !isAttachedToWindow() || !ValueAnimator.areAnimatorsEnabled()){
            settleVisibility();
            return;
        }
        float startY=getTranslationY(),startAlpha=getAlpha();
        float endY=visible?0:hiddenOffset();
        float rebound=visible?Math.min(dp(3),Math.max(0,startY)*.10f):0;
        ValueAnimator motion=ValueAnimator.ofFloat(0,1);
        visibilityMotion=motion;
        motion.setDuration(visible?TAB_MOTION_MS:165);
        motion.setInterpolator(new LinearInterpolator());
        motion.addUpdateListener(value->{
            float fraction=value.getAnimatedFraction();
            float eased=visible?EASE.getInterpolation(fraction):1-EASE.getInterpolation(1-fraction);
            setTranslationY(mix(startY,endY,eased)-rebound*pulse(fraction));
            setAlpha(mix(startAlpha,visible?1:0,eased));
            invalidate();
        });
        motion.addListener(new AnimatorListenerAdapter(){
            @Override public void onAnimationEnd(Animator ended){
                if(visibilityMotion!=ended)return;
                visibilityMotion=null;
                settleVisibility();
            }
        });
        motion.start();
    }
    private void cancelVisibilityMotion(){
        ValueAnimator previous=visibilityMotion;
        visibilityMotion=null;
        if(previous!=null)previous.cancel();
    }
    private void settleVisibility(){
        setTranslationY(shown?0:hiddenOffset());
        setAlpha(shown?1:0);
        setVisibility(shown?VISIBLE:INVISIBLE);
    }
    private int hiddenOffset(){return getHeight()+dp(14);}
    private static float mix(float from,float to,float progress){return from+(to-from)*progress;}
    private static float pulse(float progress){return (float)Math.sin(Math.PI*progress);}
    private int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
    private int space(int value){return spacing.px(getContext(),value);}

    private final class DockItem extends LinearLayout {
        private final ImageView icon;
        private final TextView label;
        private ValueAnimator emphasis;
        private float captionAlpha=1;
        DockItem(Context context,int index,Runnable action){
            super(context);
            setOrientation(VERTICAL);
            setGravity(Gravity.CENTER);
            setPadding(space(2),space(3),space(2),space(3));
            setFocusable(true);
            setDefaultFocusHighlightEnabled(false);
            setContentDescription(text(LABELS[index]));
            setOnClickListener(v->{if(shown)action.run();});
            icon=new ImageView(context);
            icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            icon.setImageResource(ICONS[index]);
            icon.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            addView(icon,dp(28),dp(28));
            EffectText caption=new EffectText(context);
            caption.setEffectSurface(EffectText.Surface.GLASS);
            label=caption;
            label.setText(CAPTIONS[index]);
            label.setGravity(Gravity.CENTER);
            label.setTextSize(11);
            label.setMaxLines(1);
            label.setEllipsize(android.text.TextUtils.TruncateAt.END);
            label.setAutoSizeTextTypeUniformWithConfiguration(9,11,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            label.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            LayoutParams labelSpace=new LayoutParams(-1,-2);
            labelSpace.topMargin=space(3);
            addView(label,labelSpace);
            highlight(false,false);
        }
        @Override protected void drawableStateChanged(){
            super.drawableStateChanged();
            if(label==null)return;
            icon.setAlpha(isPressed()?.78f:1);
            updateCaptionAlpha();
            int flags=label.getPaintFlags();
            label.setPaintFlags(isFocused()?flags|Paint.UNDERLINE_TEXT_FLAG:flags&~Paint.UNDERLINE_TEXT_FLAG);
        }
        private void updateCaptionAlpha(){label.setAlpha(captionAlpha*(isPressed()?.78f:1));}
        void highlight(boolean selected,boolean animate){
            stopEmphasis();
            setSelected(selected);
            int tint=Appearance.color(getContext(),selected?R.color.pb_accent:R.color.pb_text);
            if(!animate){
                settleEmphasis(tint);
                return;
            }
            ColorStateList currentTint=icon.getImageTintList();
            int iconColor=currentTint==null?tint:currentTint.getDefaultColor(),labelColor=label.getCurrentTextColor();
            float iconY=icon.getTranslationY(),iconScale=icon.getScaleX();
            float labelY=label.getTranslationY(),labelAlpha=captionAlpha;
            ValueAnimator motion=ValueAnimator.ofFloat(0,TAB_MOTION_MS);
            emphasis=motion;
            motion.setDuration(TAB_MOTION_MS);
            motion.setInterpolator(new LinearInterpolator());
            motion.addUpdateListener(value->{
                float elapsed=(float)value.getAnimatedValue();
                float iconStep=elapsed/TAB_MOTION_MS;
                float labelStep=Math.max(0,(elapsed-LABEL_DELAY_MS)/(TAB_MOTION_MS-LABEL_DELAY_MS));
                float iconProgress=EASE.getInterpolation(iconStep),labelProgress=EASE.getInterpolation(labelStep);
                float iconAccent=pulse(iconStep),labelAccent=pulse(labelStep);
                float scale=mix(iconScale,1,iconProgress)+(selected?.09f:-.035f)*iconAccent;
                icon.setScaleX(scale);
                icon.setScaleY(scale);
                icon.setTranslationY(mix(iconY,0,iconProgress)+(selected?-dp(3):dp(1))*iconAccent);
                icon.setImageTintList(ColorStateList.valueOf(ColorUtils.blendARGB(iconColor,tint,iconProgress)));
                label.setTranslationY(mix(labelY,0,labelProgress)+(selected?-dp(1):0)*labelAccent);
                captionAlpha=mix(labelAlpha,1,labelProgress)-.09f*labelAccent;
                updateCaptionAlpha();
                label.setTextColor(ColorUtils.blendARGB(labelColor,tint,labelProgress));
            });
            motion.addListener(new AnimatorListenerAdapter(){
                @Override public void onAnimationEnd(Animator ended){
                    if(emphasis!=ended)return;
                    emphasis=null;
                    settleEmphasis(tint);
                }
            });
            motion.start();
        }
        private void stopEmphasis(){
            ValueAnimator previous=emphasis;
            emphasis=null;
            if(previous!=null)previous.cancel();
        }
        private void settleEmphasis(int tint){
            icon.setScaleX(1);
            icon.setScaleY(1);
            icon.setTranslationY(0);
            icon.setImageTintList(ColorStateList.valueOf(tint));
            label.setTranslationY(0);
            captionAlpha=1;
            updateCaptionAlpha();
            label.setTextColor(tint);
        }
        void setInteractive(boolean interactive){
            setEnabled(interactive);
            setClickable(interactive);
            setFocusable(interactive);
        }
        void showLabel(boolean visible,int minimumHeight){
            if(getMinimumHeight()!=minimumHeight)setMinimumHeight(minimumHeight);
            label.setVisibility(visible?VISIBLE:GONE);
            // The underlined text is otherwise the keyboard-focus indicator.
            setDefaultFocusHighlightEnabled(!visible);
        }
        @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){
            super.onInitializeAccessibilityNodeInfo(info);
            info.setClassName("android.widget.Button");
        }
    }
}
