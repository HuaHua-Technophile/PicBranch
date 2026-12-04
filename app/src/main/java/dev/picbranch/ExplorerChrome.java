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
import android.widget.ImageButton;
import android.widget.ImageView;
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
    private final TextView folderScope,traversalScope,status;
    private final ImageButton backButton,layout,sort,refresh,searchButton;
    private final HorizontalScrollView pathScroll;
    private final LinearLayout toolbar,path,scopes,coverActions;
    private final TopSearch search;
    private Model previous;

    ExplorerChrome(BranchActivity host,Runnable back,Runnable toggleLayout,Runnable sortOrder,Runnable refreshScan,
                   Runnable folders,Runnable traversal,Runnable reset,IntConsumer jump,Runnable displayOptions,
                   Runnable openSearch,Consumer<String> onQuery,Runnable closeSearch){
        super(host);
        this.host=host;
        this.jump=jump;
        setOrientation(VERTICAL);
        setBackgroundColor(host.ink(R.color.pb_surface));

        FrameLayout controls=new FrameLayout(host);
        controls.setMinimumHeight(dp(56));
        toolbar=new LinearLayout(host);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setMinimumHeight(dp(56));
        toolbar.setPaddingRelative(dp(8),0,dp(8),0);
        backButton=icon(R.drawable.ic_explorer_back,"返回",back);
        toolbar.addView(backButton,dp(48),dp(48));
        toolbar.addView(new View(host),new LayoutParams(0,0,1));
        searchButton=icon(R.drawable.ic_search,"搜索",openSearch);
        toolbar.addView(searchButton,dp(48),dp(48));
        layout=icon(R.drawable.ic_home_list,"切换为文件列表",toggleLayout);
        sort=icon(R.drawable.ic_home_sort,"排序",sortOrder);
        refresh=icon(R.drawable.ic_explorer_refresh,"刷新",refreshScan);
        toolbar.addView(layout,dp(48),dp(48));
        toolbar.addView(sort,dp(48),dp(48));
        toolbar.addView(refresh,dp(48),dp(48));
        toolbar.addView(icon(R.drawable.ic_home_display,ExplorerDisplayOptions.TITLE,displayOptions),dp(48),dp(48));
        controls.addView(toolbar,new FrameLayout.LayoutParams(-1,-2));
        search=new TopSearch(host,onQuery,closeSearch);
        search.setVisibility(GONE);
        controls.addView(search,new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER_VERTICAL));
        addView(controls,new LayoutParams(-1,-2));

        pathScroll=new HorizontalScrollView(host);
        pathScroll.setVisibility(GONE);
        pathScroll.setHorizontalScrollBarEnabled(false);
        pathScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        pathScroll.setClipToPadding(false);
        pathScroll.setPaddingRelative(dp(12),0,dp(12),0);
        path=new LinearLayout(host);
        path.setGravity(Gravity.CENTER_VERTICAL);
        pathScroll.addView(path,new HorizontalScrollView.LayoutParams(-2,-2));
        addView(pathScroll,new LayoutParams(-1,-2));

        scopes=new LinearLayout(host);
        scopes.setGravity(Gravity.CENTER_VERTICAL);
        scopes.setBackground(surface(host.ink(R.color.pb_background),14,true));
        scopes.setPadding(dp(3),dp(3),dp(3),dp(3));
        LayoutParams switchSpace=new LayoutParams(-1,-2);
        switchSpace.setMargins(dp(12),dp(4),dp(12),0);
        addView(scopes,switchSpace);
        folderScope=action("按文件夹",folders);
        traversalScope=action("遍历图片",traversal);
        scopes.addView(folderScope,new LayoutParams(0,-2,1));
        scopes.addView(traversalScope,new LayoutParams(0,-2,1));

        coverActions=new LinearLayout(host);
        coverActions.setGravity(Gravity.CENTER_VERTICAL);
        coverActions.setPaddingRelative(dp(16),0,dp(9),0);
        TextView coverTitle=label(16,R.color.pb_text);
        coverTitle.setText("选择封面");
        coverTitle.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        ViewCompat.setAccessibilityHeading(coverTitle,true);
        coverActions.addView(coverTitle,new LayoutParams(0,-2,1));
        TextView resetCover=action("恢复默认",reset);
        resetCover.setTextColor(host.ink(R.color.pb_accent));
        resetCover.setBackground(ripple(Color.TRANSPARENT,10,false));
        coverActions.addView(resetCover,-2,-2);
        addView(coverActions,-1,-2);

        status=label(12,R.color.pb_secondary);
        status.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        status.setPaddingRelative(dp(16),dp(7),dp(16),dp(8));
        addView(status,new LayoutParams(-1,-2));
        View divider=new View(host);
        divider.setBackgroundColor(host.ink(R.color.pb_divider));
        divider.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        addView(divider,new LayoutParams(-1,dp(1)));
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
        if(before==null || model.scopeVisible()!=before.scopeVisible())
            scopes.setVisibility(model.scopeVisible()?VISIBLE:GONE);
        if(before==null || model.pickingCover()!=before.pickingCover())
            coverActions.setVisibility(model.pickingCover()?VISIBLE:GONE);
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
            String scope=model.atAlbumRoot()?"查看画册所有子目录的":"查看此文件夹及其子文件夹的";
            traversalScope.setContentDescription(model.traversing()?title:scope+(model.includeVideos()?"图片和视频":"图片"));
        }
        if(before==null || !model.crumbs().equals(before.crumbs()))
            renderPath(model, before!=null);
        if(path.getChildCount()>0)
            path.getChildAt(path.getChildCount()-1).setClickable(model.traversing());
        if(before==null || !model.status().equals(before.status())){
            status.setText(model.status());
            status.setVisibility(model.status().isEmpty()?GONE:VISIBLE);
        }
    }

    void openSearch(String hint,String query,boolean focus){
        toolbar.setVisibility(GONE);
        search.open(hint,query,focus);
    }
    void closeSearch(){
        boolean restoreFocus=search.hasFocus() && !search.isInTouchMode();
        search.close();
        toolbar.setVisibility(VISIBLE);
        if(restoreFocus)searchButton.requestFocus();
    }
    String query(){return search.query();}

    private void renderPath(Model model,boolean transition){
        boolean restoreFocus=path.hasFocus();
        path.removeAllViews();
        int count=model.crumbs().size();
        pathScroll.setVisibility(count>1?VISIBLE:GONE);
        if(count<=1){
            if(restoreFocus)backButton.requestFocus();
            return;
        }
        for(int i=0;i<count;i++){
            if(i>0){
                TextView divider=label(16,R.color.pb_secondary);
                divider.setText("/");
                divider.setGravity(Gravity.CENTER);
                divider.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
                path.addView(divider,dp(14),-2);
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
            crumb.setTextColor(host.ink(current?R.color.pb_text:R.color.pb_secondary));
            crumb.setTypeface(Typeface.DEFAULT,current?Typeface.BOLD:Typeface.NORMAL);
            crumb.setBackground(ripple(Color.TRANSPARENT,10,false));
            path.addView(crumb,new LayoutParams(-2,-2));
            if(current){
                if(restoreFocus)crumb.requestFocus();
                if(transition)emphasize(crumb);
            }
        }
        OneShotPreDrawListener.add(pathScroll,
                ()->pathScroll.scrollTo(getLayoutDirection()==LAYOUT_DIRECTION_RTL?0:path.getWidth(),0));
    }

    private void select(TextView action,boolean selected){
        action.setSelected(selected);
        action.setTypeface(Typeface.DEFAULT,selected?Typeface.BOLD:Typeface.NORMAL);
        action.setBackground(ripple(selected?host.ink(R.color.pb_soft):Color.TRANSPARENT,10,selected));
    }

    private static void emphasize(View control){
        if(!ValueAnimator.areAnimatorsEnabled())return;
        control.setAlpha(.72f);
        control.animate().alpha(1f).setDuration(140).start();
    }

    private ImageButton icon(int resource,String name,Runnable action){
        ImageButton button=new ImageButton(host);
        button.setPadding(dp(12),dp(12),dp(12),dp(12));
        button.setScaleType(ImageView.ScaleType.FIT_CENTER);
        button.setImageResource(resource);
        button.setImageTintList(ColorStateList.valueOf(host.ink(R.color.pb_accent)));
        button.setBackground(ripple(Color.TRANSPARENT,12,false));
        button.setFocusable(true);
        button.setOnClickListener(v->action.run());
        describe(button,name);
        return button;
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
        view.setPaddingRelative(dp(10),dp(6),dp(10),dp(6));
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

    private RippleDrawable ripple(int tone,int radius,boolean border){
        return new RippleDrawable(ColorStateList.valueOf(host.ink(R.color.pb_ripple)),
                surface(tone,radius,border),surface(Color.WHITE,radius,false));
    }

    private GradientDrawable surface(int tone,int radius,boolean border){
        GradientDrawable shape=new GradientDrawable();
        shape.setColor(tone);
        shape.setCornerRadius(dp(radius));
        if(border)shape.setStroke(dp(1),host.ink(R.color.pb_divider));
        return shape;
    }

    private int dp(int size){return Math.round(size*getResources().getDisplayMetrics().density);}
}
