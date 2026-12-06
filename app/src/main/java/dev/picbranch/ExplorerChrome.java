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
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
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
    private final TextView status;
    private final ChromeIconButton backButton,scope,layout,sort,display,refresh,searchButton,more,searchCancel;
    private final HorizontalScrollView pathScroll;
    private final ActionRow toolbar;
    private final LinearLayout path,coverActions;
    private final TopSearch search;
    private final FrameLayout searchFooter;
    private final UiSpacing spacing;
    private Model previous;
    private PopupMenu overflow;
    private int toolbarSlots=Integer.MAX_VALUE;
    private boolean compactSearch;

    ExplorerChrome(BranchActivity host,Runnable back,Runnable toggleLayout,Runnable sortOrder,Runnable refreshScan,
                   Runnable toggleScope,Runnable reset,IntConsumer jump,Runnable displayOptions,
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
        toolbar=new ActionRow();
        toolbar.setPaddingRelative(space(4),0,space(4),0);
        backButton=new ChromeIconButton(host,R.drawable.ic_explorer_back,AppLanguage.text(R.string.pb_action_back),back);
        scope=new ChromeIconButton(host,R.drawable.ic_explorer_traversal,AppLanguage.text(R.string.pb_explorer_traverse_images),toggleScope);
        scope.setId(R.id.pb_explorer_scope);
        scope.setVisibility(GONE);
        searchButton=new ChromeIconButton(host,R.drawable.ic_search,AppLanguage.text(R.string.pb_action_search),openSearch);
        layout=new ChromeIconButton(host,R.drawable.ic_home_list,AppLanguage.text(R.string.pb_explorer_switch_list),toggleLayout);
        sort=new ChromeIconButton(host,R.drawable.ic_home_sort,AppLanguage.text(R.string.pb_action_sort),sortOrder);
        refresh=new ChromeIconButton(host,R.drawable.ic_explorer_refresh,AppLanguage.text(R.string.pb_action_refresh),refreshScan);
        display=new ChromeIconButton(host,R.drawable.ic_home_display,
                AppLanguage.text(R.string.pb_settings_display_action),displayOptions);
        more=new ChromeIconButton(host,R.drawable.ic_explorer_more,AppLanguage.text(R.string.pb_action_more),this::showOverflow);
        more.setId(R.id.pb_explorer_toolbar_more);
        more.setVisibility(GONE);
        int target=dp(ChromeIconButton.TARGET_DP);
        for(ChromeIconButton action:new ChromeIconButton[]{backButton,scope,searchButton,layout,sort,display,refresh,more})
            toolbar.addView(action,new ViewGroup.LayoutParams(target,target));
        controls.addView(toolbar,new FrameLayout.LayoutParams(-1,-2));
        search=new TopSearch(host,onQuery,closeSearch);
        search.setPaddingRelative(space(4),0,space(4),0);
        search.setVisibility(GONE);
        searchCancel=new ChromeIconButton(host,R.drawable.ic_explorer_close,AppLanguage.text(R.string.pb_explorer_cancel_scan),refreshScan);
        searchCancel.setVisibility(GONE);
        search.addView(searchCancel,target,target);
        controls.addView(search,new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER_VERTICAL));
        pane.addView(controls,new LayoutParams(-1,-2));
        searchFooter=new FrameLayout(host);
        searchFooter.setPaddingRelative(space(4),0,space(4),0);
        searchFooter.setVisibility(GONE);
        pane.addView(searchFooter,new LayoutParams(-1,-2));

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

        coverActions=new LinearLayout(host);
        coverActions.setGravity(Gravity.CENTER_VERTICAL);
        coverActions.setPaddingRelative(space(16),0,space(9),0);
        TextView coverTitle=label(16,R.color.pb_text);
        coverTitle.setText(AppLanguage.text(R.string.pb_action_choose_cover));
        coverTitle.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        ViewCompat.setAccessibilityHeading(coverTitle,true);
        coverActions.addView(coverTitle,new LayoutParams(0,-2,1));
        TextView resetCover=action(AppLanguage.text(R.string.pb_action_reset),reset);
        resetCover.setTextColor(host.ink(R.color.pb_accent));
        resetCover.setBackground(pathRipple());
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
        scope.setVisibility(!compactSearch && model.scopeVisible()?VISIBLE:GONE);
        coverActions.setVisibility(!compactSearch && model.pickingCover()?VISIBLE:GONE);
        status.setVisibility(!compactSearch && !model.status().isEmpty()?VISIBLE:GONE);
    }

    @Override protected void onMeasure(int width,int height){
        if(MeasureSpec.getMode(width)!=MeasureSpec.UNSPECIFIED){
            int available=MeasureSpec.getSize(width);
            int gutter=space(available>=dp(380)?14:available>=dp(320)?8:4);
            if(getPaddingStart()!=gutter)setPaddingRelative(gutter,space(4),gutter,0);
            int paneWidth=Math.max(0,Math.min(dp(560),available-2*gutter));
            pane.getLayoutParams().width=paneWidth;
            int slots=toolbar.slots(paneWidth-pane.getPaddingLeft()-pane.getPaddingRight());
            if(toolbarSlots!=slots){
                toolbarSlots=slots;
                if(overflow!=null)overflow.dismiss();
                updateActions(previous);
            }
            int searchWidth=paneWidth-pane.getPaddingLeft()-pane.getPaddingRight()
                    -search.getPaddingLeft()-search.getPaddingRight();
            placeSearchCancel(searchWidth);
        }
        super.onMeasure(width,height);
    }

    void render(Model model) {
        Model before=previous;
        if(model.equals(before))return;
        previous=model;
        if(before==null || model.listMode()!=before.listMode()){
            layout.setImageResource(model.listMode()?R.drawable.ic_home_grid:R.drawable.ic_home_list);
            describe(layout,model.listMode()?AppLanguage.text(R.string.pb_explorer_switch_grid):AppLanguage.text(R.string.pb_explorer_switch_list));
        }
        if(before==null || model.descending()!=before.descending() || !model.sortLabel().equals(before.sortLabel()))
            describe(sort,AppLanguage.text(R.string.pb_explorer_sort_description,model.sortLabel(),AppLanguage.text(model.descending()?R.string.pb_sort_descending:R.string.pb_sort_ascending)));
        if(before==null || model.scanning()!=before.scanning()){
            refresh.setImageResource(model.scanning()?R.drawable.ic_explorer_close:R.drawable.ic_explorer_refresh);
            describe(refresh,model.scanning()?AppLanguage.text(R.string.pb_explorer_cancel_scan):AppLanguage.text(R.string.pb_action_refresh));
            updateSearchCancel(model.scanning());
        }
        if(before==null || model.traversing()!=before.traversing()){
            scope.setSelected(model.traversing());
            scope.setImageResource(model.traversing()?R.drawable.ic_home_folder:R.drawable.ic_explorer_traversal);
            scope.style(model.traversing(),model.traversing()?R.color.pb_accent:R.color.pb_text);
        }
        if(before==null || model.atAlbumRoot()!=before.atAlbumRoot() || model.traversing()!=before.traversing()
                || model.includeVideos()!=before.includeVideos()){
            String title=model.includeVideos()?AppLanguage.text(R.string.pb_explorer_traverse_media):AppLanguage.text(R.string.pb_explorer_traverse_images);
            int scopeAction=model.atAlbumRoot()
                    ? (model.includeVideos()?R.string.pb_explorer_scope_album_media:R.string.pb_explorer_scope_album_images)
                    : (model.includeVideos()?R.string.pb_explorer_scope_subtree_media:R.string.pb_explorer_scope_subtree_images);
            scope.setContentDescription(AppLanguage.text(model.traversing()?R.string.pb_explorer_exit_traversal:scopeAction));
            scope.setTooltipText(model.traversing()?AppLanguage.text(R.string.pb_explorer_group_folders):title);
            ViewCompat.setStateDescription(scope,model.traversing()?title:AppLanguage.text(R.string.pb_explorer_group_folders));
        }
        if(before==null || !model.crumbs().equals(before.crumbs()))
            renderPath(model, before!=null);
        if(path.getChildCount()>0)
            path.getChildAt(path.getChildCount()-1).setClickable(model.traversing());
        if(before==null || !model.status().equals(before.status())){
            status.setText(model.status());
        }
        updateAuxiliaryVisibility(model);
        updateActions(model);
    }

    private void updateActions(Model model){
        boolean scoped=model!=null && model.scopeVisible();
        boolean scanning=model!=null && model.scanning();
        boolean compact=toolbarSlots<(scoped?7:6);
        // Keep Back, scope, Search and Cancel ahead of any space reserved for secondary actions.
        int optional=toolbarSlots-3-(scoped?1:0)-(scanning?1:0);
        View focused=toolbar.findFocus();
        boolean changed=visible(layout,!compact || optional>=1);
        changed|=visible(sort,!compact || optional>=2);
        changed|=visible(display,!compact);
        changed|=visible(refresh,!compact || scanning);
        changed|=visible(more,compact);
        if(changed && overflow!=null)overflow.dismiss();
        if(focused!=null && focused.getVisibility()==GONE && !toolbar.isInTouchMode())
            (compact?more:display).requestFocus();
    }

    private void updateSearchCancel(boolean scanning){
        boolean restoreFocus=!scanning && searchCancel.hasFocus() && !search.isInTouchMode();
        visible(searchCancel,scanning);
        updateSearchFooter();
        if(restoreFocus)search.findViewById(R.id.pb_search_input).requestFocus();
    }

    private void placeSearchCancel(int available){
        int target=dp(ChromeIconButton.TARGET_DP);
        // Keep a full slot for the query next to Back, Clear, Cancel and the optional scope.
        int inlineSlots=scope.getVisibility()==VISIBLE?5:4;
        boolean separate=available<inlineSlots*target;
        ViewGroup parent=separate?searchFooter:search;
        if(searchCancel.getParent()==parent)return;
        boolean restoreFocus=searchCancel.hasFocus() && !searchCancel.isInTouchMode();
        ((ViewGroup)searchCancel.getParent()).removeView(searchCancel);
        if(separate)searchFooter.addView(searchCancel,new FrameLayout.LayoutParams(target,target,Gravity.END));
        else search.addView(searchCancel,target,target);
        updateSearchFooter();
        if(restoreFocus)searchCancel.requestFocus();
    }

    private void updateSearchFooter(){
        visible(searchFooter,searchCancel.getParent()==searchFooter && search.getVisibility()==VISIBLE
                && searchCancel.getVisibility()==VISIBLE);
    }

    private static boolean visible(View view,boolean show){
        int visibility=show?VISIBLE:GONE;
        if(view.getVisibility()==visibility)return false;
        view.setVisibility(visibility);
        return true;
    }

    private void showOverflow(){
        if(overflow!=null)return;
        PopupMenu menu=new PopupMenu(host,more,Gravity.END);
        for(ChromeIconButton button:new ChromeIconButton[]{layout,sort,display,refresh}){
            if(button.getVisibility()!=GONE)continue;
            menu.getMenu().add(button.getContentDescription()).setOnMenuItemClickListener(item->button.performClick());
        }
        overflow=menu;
        menu.setOnDismissListener(popup->{if(overflow==popup)overflow=null;});
        menu.show();
    }

    void openSearch(String hint,String query,boolean focus){
        if(overflow!=null)overflow.dismiss();
        if(scope.getParent()==toolbar){
            int target=dp(ChromeIconButton.TARGET_DP);
            toolbar.removeView(scope);
            int cancelIndex=search.indexOfChild(searchCancel);
            search.addView(scope,cancelIndex<0?search.getChildCount():cancelIndex,new LinearLayout.LayoutParams(target,target));
        }
        toolbar.setVisibility(GONE);
        search.open(hint,query,focus);
        updateSearchFooter();
    }
    void closeSearch(){
        boolean restoreFocus=(search.hasFocus() || searchCancel.hasFocus()) && !search.isInTouchMode();
        boolean restoreScope=restoreFocus && scope.hasFocus();
        boolean restoreCancel=restoreFocus && searchCancel.hasFocus() && refresh.getVisibility()==VISIBLE;
        search.close();
        updateSearchFooter();
        if(scope.getParent()==search){
            int target=dp(ChromeIconButton.TARGET_DP);
            search.removeView(scope);
            toolbar.addView(scope,1,new ViewGroup.LayoutParams(target,target));
        }
        toolbar.setVisibility(VISIBLE);
        if(restoreScope)scope.requestFocus();
        else if(restoreCancel)refresh.requestFocus();
        else if(restoreFocus)searchButton.requestFocus();
    }
    String query(){return search.query();}

    @Override protected void onDetachedFromWindow(){
        if(overflow!=null)overflow.dismiss();
        super.onDetachedFromWindow();
    }

    /** Distributes the visible actions evenly, wrapping if an unusually small window needs it. */
    private final class ActionRow extends ViewGroup {
        private final int target=dp(ChromeIconButton.TARGET_DP);
        private final int rowHeight=dp(56);
        private int columns,count,contentWidth;

        ActionRow(){super(host);}

        int slots(int width){return Math.max(1,(width-getPaddingLeft()-getPaddingRight())/target);}

        @Override protected void onMeasure(int widthSpec,int heightSpec){
            int width=MeasureSpec.getSize(widthSpec);
            contentWidth=Math.max(target,width-getPaddingLeft()-getPaddingRight());
            columns=slots(width);
            count=0;
            for(int i=0;i<getChildCount();i++)if(getChildAt(i).getVisibility()!=GONE)count++;
            int position=0;
            for(int i=0;i<getChildCount();i++){
                View child=getChildAt(i);
                if(child.getVisibility()==GONE)continue;
                int size=edge(position,1)-edge(position,0);
                child.measure(MeasureSpec.makeMeasureSpec(size,MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(target,MeasureSpec.EXACTLY));
                position++;
            }
            int rows=(count+columns-1)/columns;
            setMeasuredDimension(resolveSize(width,widthSpec),resolveSize(rowHeight*rows,heightSpec));
        }

        @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
            int position=0;
            for(int i=0;i<getChildCount();i++){
                View child=getChildAt(i);
                if(child.getVisibility()==GONE)continue;
                int start=edge(position,0),end=edge(position,1);
                int left=getLayoutDirection()==LAYOUT_DIRECTION_RTL?getWidth()-getPaddingRight()-end:getPaddingLeft()+start;
                int top=position/columns*rowHeight+(rowHeight-target)/2;
                child.layout(left,top,left+end-start,top+target);
                position++;
            }
        }

        private int edge(int position,int after){
            int inRow=position%columns;
            int rowSize=Math.min(columns,count-position+inRow);
            return (inRow+after)*contentWidth/rowSize;
        }
    }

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
            crumb.setContentDescription(AppLanguage.text(current?R.string.pb_explorer_path_here:R.string.pb_explorer_path_back,folder));
            crumb.setTextColor(host.ink(R.color.pb_text));
            crumb.setTypeface(Typeface.DEFAULT,current?Typeface.BOLD:Typeface.NORMAL);
            crumb.setBackground(pathRipple());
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
        EffectText view=new EffectText(host){
            @Override public CharSequence getAccessibilityClassName(){return Button.class.getName();}
        };
        view.setText(text);
        view.setTextSize(14);
        view.setTextColor(host.ink(R.color.pb_text));
        view.setEffectSurface(EffectText.Surface.GLASS);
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
        EffectText view=new EffectText(host);
        view.setTextSize(size);
        view.setTextColor(host.ink(color));
        view.setEffectSurface(EffectText.Surface.GLASS);
        return view;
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
