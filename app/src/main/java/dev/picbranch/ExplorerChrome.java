package dev.picbranch;

import android.animation.ValueAnimator;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.view.OneShotPreDrawListener;
import androidx.core.view.ViewCompat;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** Navigation and presentation controls for the current album directory. */
final class ExplorerChrome extends LinearLayout {
    record Model(List<String> crumbs,boolean listMode,String sortLabel,boolean descending,
                 boolean scanning,boolean scopeVisible,boolean traversing,boolean atAlbumRoot,
                 boolean pickingCover,String status,boolean includeVideos) {
        Model {
            crumbs=List.copyOf(crumbs);
        }
    }

    private final BranchActivity host;
    private final IntConsumer jump;
    private final GlassPane pane;
    private final TextView folderScope,traversalScope,status;
    private final ChromeIconButton backButton,layout,sort,refresh,searchButton;
    private final HorizontalScrollView toolbarScroll,pathScroll;
    private final LinearLayout path,scopes,coverActions;
    private final TopSearch search;
    private final UiSpacing spacing;
    private Model previous;
    private boolean compactSearch;

    ExplorerChrome(BranchActivity host,Runnable back,Runnable toggleLayout,Runnable sortOrder,Runnable refreshScan,
                   Runnable folders,Runnable traversal,Runnable reset,IntConsumer jump,Runnable displayOptions,
                   Runnable openSearch,Consumer<String> onQuery,Runnable closeSearch){
        super(host);
        this.host=host;
        this.jump=jump;
        spacing=UiSpacing.get(host);
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER_HORIZONTAL);
        setClipChildren(false);
        setClipToPadding(false);
        setPaddingRelative(space(8),space(4),space(8),0);

        pane=new GlassPane(host,18,GlassPane.Layer.MEDIA_CHROME);
        pane.setOrientation(VERTICAL);
        pane.setElevation(dp(3));
        addView(pane,new LayoutParams(-1,-2));

        FrameLayout controls=new FrameLayout(host);
        controls.setMinimumHeight(dp(56));
        LinearLayout toolbar=new LinearLayout(host);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setMinimumHeight(dp(56));
        toolbar.setPaddingRelative(space(4),0,space(4),0);
        backButton=new ChromeIconButton(host,R.drawable.ic_explorer_back,"返回",back);
        searchButton=new ChromeIconButton(host,R.drawable.ic_search,"搜索",openSearch);
        layout=new ChromeIconButton(host,R.drawable.ic_home_list,"切换为文件列表",toggleLayout);
        sort=new ChromeIconButton(host,R.drawable.ic_home_sort,"排序",sortOrder);
        refresh=new ChromeIconButton(host,R.drawable.ic_explorer_refresh,"刷新",refreshScan);
        ChromeIconButton display=new ChromeIconButton(host,R.drawable.ic_home_display,ExplorerDisplayOptions.TITLE,displayOptions);
        int target=dp(ChromeIconButton.TARGET_DP);
        for(ChromeIconButton action:new ChromeIconButton[]{backButton,searchButton,layout,sort,refresh,display})
            toolbar.addView(action,new LinearLayout.LayoutParams(target,target,1));
        toolbarScroll=new HorizontalScrollView(host){
            @Override public boolean shouldDelayChildPressedState(){return toolbar.getWidth()>getWidth();}
        };
        toolbarScroll.setFillViewport(true);
        toolbarScroll.setFocusable(false);
        toolbarScroll.setHorizontalScrollBarEnabled(false);
        toolbarScroll.setHorizontalFadingEdgeEnabled(true);
        toolbarScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        toolbarScroll.addView(toolbar,new HorizontalScrollView.LayoutParams(-2,-2));
        controls.addView(toolbarScroll,new FrameLayout.LayoutParams(-1,-2));
        search=new TopSearch(host,onQuery,closeSearch);
        search.setPaddingRelative(space(4),0,space(4),0);
        search.setVisibility(GONE);
        controls.addView(search,new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER_VERTICAL));
        pane.addView(controls,new LayoutParams(-1,-2));

        pathScroll=new HorizontalScrollView(host);
        pathScroll.setVisibility(GONE);
        pathScroll.setHorizontalScrollBarEnabled(false);
        pathScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        pathScroll.setClipToPadding(false);
        pathScroll.setPaddingRelative(space(12),0,space(12),0);
        path=new LinearLayout(host);
        path.setGravity(Gravity.CENTER_VERTICAL);
        pathScroll.addView(path,new HorizontalScrollView.LayoutParams(-2,-2));
        pane.addView(pathScroll,new LayoutParams(-1,-2));

        scopes=new LinearLayout(host);
        scopes.setGravity(Gravity.CENTER_VERTICAL);
        scopes.setBackground(GlassPane.surface(host,14,GlassPane.Layer.CONTROL));
        scopes.setPadding(space(3),space(3),space(3),space(3));
        LayoutParams switchSpace=new LayoutParams(-1,-2);
        switchSpace.setMargins(space(12),space(4),space(12),0);
        pane.addView(scopes,switchSpace);
        folderScope=action("按文件夹",folders);
        traversalScope=action("遍历图片",traversal);
        scopes.addView(folderScope,new LayoutParams(0,-2,1));
        scopes.addView(traversalScope,new LayoutParams(0,-2,1));

        coverActions=new LinearLayout(host);
        coverActions.setGravity(Gravity.CENTER_VERTICAL);
        coverActions.setPaddingRelative(space(16),0,space(9),0);
        TextView coverTitle=label(16,R.color.pb_text);
        coverTitle.setText("选择封面");
        coverTitle.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        ViewCompat.setAccessibilityHeading(coverTitle,true);
        coverActions.addView(coverTitle,new LayoutParams(0,-2,1));
        TextView resetCover=action("恢复默认",reset);
        resetCover.setTextColor(host.ink(R.color.pb_accent));
        resetCover.setBackground(ripple(false));
        coverActions.addView(resetCover,-2,-2);
        pane.addView(coverActions,-1,-2);

        status=label(12,R.color.pb_text);
        status.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        status.setSingleLine(true);
        status.setEllipsize(TextUtils.TruncateAt.END);
        status.setPaddingRelative(space(16),space(5),space(16),space(8));
        pane.addView(status,new LayoutParams(-1,-2));
    }

    void backdrop(GlassPane.Scene scene){pane.backdrop(scene);}

    void compactSearch(boolean compact){
        if(compactSearch==compact)return;
        compactSearch=compact;
        if(previous!=null)updateAuxiliaryVisibility(previous);
    }

    private void updateAuxiliaryVisibility(Model model){
        boolean showPath=!compactSearch && model.crumbs().size()>1;
        if(showPath && pathScroll.getVisibility()!=VISIBLE)scrollToCurrentPath();
        pathScroll.setVisibility(showPath?VISIBLE:GONE);
        scopes.setVisibility(!compactSearch && model.scopeVisible()?VISIBLE:GONE);
        coverActions.setVisibility(!compactSearch && model.pickingCover()?VISIBLE:GONE);
        status.setVisibility(!compactSearch && !model.status().isEmpty()?VISIBLE:GONE);
    }

    @Override protected void onMeasure(int width,int height){
        if(MeasureSpec.getMode(width)!=MeasureSpec.UNSPECIFIED){
            int available=MeasureSpec.getSize(width);
            int gutter=space(available>=dp(380)?14:available>=dp(320)?8:4);
            if(getPaddingStart()!=gutter)setPaddingRelative(gutter,space(4),gutter,0);
            pane.getLayoutParams().width=Math.max(0,Math.min(dp(560),available-2*gutter));
        }
        super.onMeasure(width,height);
    }

    void render(Model model) {
        Model before=previous;
        if(model.equals(before))return;
        previous=model;
        if(before==null || model.listMode()!=before.listMode()){
            layout.setImageResource(model.listMode()?R.drawable.ic_home_grid:R.drawable.ic_home_list);
            describe(layout,model.listMode()?"切换为缩略图":"切换为文件列表");
        }
        if(before==null || model.descending()!=before.descending() || !model.sortLabel().equals(before.sortLabel()))
            describe(sort,"排序方式，"+model.sortLabel()+"，"+(model.descending()?"倒序":"正序"));
        if(before==null || model.scanning()!=before.scanning()){
            refresh.setImageResource(model.scanning()?R.drawable.ic_explorer_close:R.drawable.ic_explorer_refresh);
            describe(refresh,model.scanning()?"取消扫描":"刷新");
        }
        if(before==null || model.traversing()!=before.traversing()){
            select(folderScope,!model.traversing());
            select(traversalScope,model.traversing());
            folderScope.setContentDescription(model.traversing()?"返回文件夹展示":"按文件夹");
            if(before!=null){
                View oldScope=model.traversing()?folderScope:traversalScope;
                oldScope.animate().cancel();
                oldScope.setAlpha(1f);
                emphasize(model.traversing()?traversalScope:folderScope);
            }
        }
        if(before==null || model.atAlbumRoot()!=before.atAlbumRoot() || model.traversing()!=before.traversing()
                || model.includeVideos()!=before.includeVideos()){
            String title=model.includeVideos()?"遍历媒体":"遍历图片";
            traversalScope.setText(title);
            String scope=model.atAlbumRoot()?"查看整册的":"查看此文件夹及其子文件夹的";
            traversalScope.setContentDescription(model.traversing()?title:scope+(model.includeVideos()?"图片和视频":"图片"));
        }
        if(before==null || !model.crumbs().equals(before.crumbs()))
            renderPath(model, before!=null);
        if(path.getChildCount()>0)
            path.getChildAt(path.getChildCount()-1).setClickable(model.traversing());
        if(before==null || !model.status().equals(before.status())){
            status.setText(model.status());
        }
        updateAuxiliaryVisibility(model);
    }

    void openSearch(String hint,String query,boolean focus){
        toolbarScroll.setVisibility(GONE);
        search.open(hint,query,focus);
    }
    void closeSearch(){
        boolean restoreFocus=search.hasFocus() && !search.isInTouchMode();
        search.close();
        toolbarScroll.setVisibility(VISIBLE);
        if(restoreFocus)searchButton.requestFocus();
    }
    String query(){return search.query();}

    private void renderPath(Model model,boolean transition){
        boolean restoreFocus=path.hasFocus();
        path.removeAllViews();
        int count=model.crumbs().size();
        if(count<=1){
            if(restoreFocus)backButton.requestFocus();
            return;
        }
        for(int i=0;i<count;i++){
            if(i>0){
                TextView divider=label(16,R.color.pb_text);
                divider.setText("/");
                divider.setGravity(Gravity.CENTER);
                divider.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
                path.addView(divider,space(14),-2);
            }
            int target=i;
            String folder=model.crumbs().get(i);
            boolean current=i==count-1;
            TextView crumb=action(folder,()->jump.accept(target));
            crumb.setSingleLine(true);
            crumb.setMaxWidth(dp(192));
            crumb.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            crumb.setTooltipText(folder);
            crumb.setContentDescription(current?"当前位置，"+folder:"返回 "+folder);
            crumb.setTextColor(host.ink(R.color.pb_text));
            crumb.setTypeface(Typeface.DEFAULT,current?Typeface.BOLD:Typeface.NORMAL);
            crumb.setBackground(pathRipple());
            crumb.setShadowLayer(dp(1),0,0,Appearance.light(host)?0xbfffffff:0xc2000000);
            path.addView(crumb,new LayoutParams(-2,-2));
            if(current){
                if(restoreFocus)crumb.requestFocus();
                if(transition)emphasize(crumb);
            }
        }
        if(pathScroll.getVisibility()==VISIBLE)scrollToCurrentPath();
    }

    private void scrollToCurrentPath(){
        OneShotPreDrawListener.add(pathScroll,
                ()->pathScroll.scrollTo(getLayoutDirection()==LAYOUT_DIRECTION_RTL?0:path.getWidth(),0));
    }

    private void select(TextView action,boolean selected){
        action.setSelected(selected);
        action.setTypeface(Typeface.DEFAULT,selected?Typeface.BOLD:Typeface.NORMAL);
        action.setBackground(ripple(selected));
    }

    private static void emphasize(View control){
        if(!ValueAnimator.areAnimatorsEnabled())return;
        control.setAlpha(.72f);
        control.animate().alpha(1f).setDuration(140).start();
    }

    private static void describe(View button,String label){
        button.setContentDescription(label);
        button.setTooltipText(label);
    }

    private TextView action(String text,Runnable click){
        Button view=new Button(host,null,android.R.attr.borderlessButtonStyle);
        view.setText(text);
        view.setTextSize(14);
        view.setTextColor(host.ink(R.color.pb_text));
        view.setAllCaps(false);
        view.setGravity(Gravity.CENTER);
        view.setMinHeight(dp(48));
        view.setMinWidth(dp(48));
        view.setMinimumHeight(dp(48));
        view.setMinimumWidth(dp(48));
        view.setPaddingRelative(space(10),space(6),space(10),space(6));
        view.setMaxLines(2);
        view.setFocusable(true);
        view.setOnClickListener(v->click.run());
        return view;
    }

    private TextView label(int size,int color){
        TextView view=new TextView(host);
        view.setTextSize(size);
        view.setTextColor(host.ink(color));
        return view;
    }

    private RippleDrawable ripple(boolean selected){
        return new RippleDrawable(ColorStateList.valueOf(host.ink(R.color.pb_ripple)),
                selected?GlassPane.surface(host,10,GlassPane.Layer.SELECTED):null,surface(Color.WHITE));
    }

    private RippleDrawable pathRipple(){
        return new RippleDrawable(ColorStateList.valueOf(host.ink(R.color.pb_ripple)),
                surface(Color.TRANSPARENT),surface(Color.WHITE));
    }

    private GradientDrawable surface(int tone){
        GradientDrawable shape=new GradientDrawable();
        shape.setColor(tone);
        shape.setCornerRadius(dp(10));
        return shape;
    }

    private int dp(int size){return Math.round(size*getResources().getDisplayMetrics().density);}
    private int space(int size){return spacing.px(getContext(),size);}
}
