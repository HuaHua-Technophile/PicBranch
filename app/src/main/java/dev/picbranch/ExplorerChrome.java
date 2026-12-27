package dev.picbranch;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.view.animation.PathInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.graphics.ColorUtils;
import androidx.core.view.ViewCompat;
import androidx.core.view.OneShotPreDrawListener;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** Navigation and presentation controls for the current album directory. */
final class ExplorerChrome extends LinearLayout {
    private static final int OPEN_MS=300,CLOSE_MS=225;
    private static final PathInterpolator HANDOFF_EASE=new PathInterpolator(.24f,.65f,.25f,1f);
    record Model(List<String> crumbs,boolean listMode,String sortLabel,boolean descending,
                 boolean scanning,boolean scopeVisible,boolean traversing,boolean atAlbumRoot,
                 boolean pickingCover,String count,boolean includeVideos,int scanLabel,int scanGlyph) {
        Model {
            crumbs=List.copyOf(crumbs);
        }

        Model(List<String> crumbs,boolean listMode,String sortLabel,boolean descending,
                boolean scanning,boolean scopeVisible,boolean traversing,boolean atAlbumRoot,
                boolean pickingCover,String count,boolean includeVideos){
            this(crumbs,listMode,sortLabel,descending,scanning,scopeVisible,traversing,atAlbumRoot,
                    pickingCover,count,includeVideos,0,0);
        }
    }

    private final BranchActivity host;
    private final IntConsumer jump;
    private final GlassPane pane;
    private final TextView count,scanStatus,scopeHelp;
    private final android.content.SharedPreferences scopeTips;
    private boolean scopeHelpSeen,scopeHelpOffered;
    private final ChromeIconButton backButton,folders,scope,grid,list,sort,refresh,searchButton,searchCancel;
    private final SegmentedChoice scopeModes,viewModes;
    private final ActionRow toolbar;
    private final AlbumToolbarMotion albumToolbar;
    private final ModeControls controls;
    private final LinearLayout path,metadata,coverActions;
    private final PathScroll address;
    private final TopSearch search;
    private final FrameLayout searchFooter;
    private final SelectionBar selectionBar;
    private final ChromeIconButton selectionStart;
    private final UiSpacing spacing;
    private Model previous;
    private TextView currentPath;
    private boolean compactSearch,searchOpen,selecting;
    private View albumContent;
    private ValueAnimator handoff;
    private float albumProgress=1;
    private boolean returning,interactionBlocked;

    ExplorerChrome(BranchActivity host,Runnable back,Consumer<Boolean> selectLayout,Runnable sortOrder,Runnable refreshScan,
                   Consumer<Boolean> selectScope,Runnable reset,IntConsumer jump,Runnable displayOptions,
                   Runnable openSearch,Consumer<String> onQuery,Runnable closeSearch,
                   Runnable startSelection,Runnable exitSelection){
        super(host);
        this.host=host;
        this.jump=jump;
        scopeTips=host.getSharedPreferences("browse-tips",android.content.Context.MODE_PRIVATE);
        scopeHelpSeen=scopeTips.getBoolean("scope-example",false);
        spacing=UiSpacing.get(host);
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER_HORIZONTAL);
        setClipChildren(false);
        setClipToPadding(false);
        setPadding(0,space(4),0,0);

        pane=new GlassPane(host,FloatingToolbar.RADIUS_DP);
        pane.setOrientation(VERTICAL);
        pane.setElevation(dp(2));
        addView(pane,new LayoutParams(-1,-2));

        controls=new ModeControls();
        toolbar=new ActionRow();
        toolbar.setId(R.id.pb_explorer_toolbar);
        backButton=new ChromeIconButton(host,R.drawable.ic_explorer_back,AppLanguage.text(R.string.pb_action_back),back);
        folders=new ChromeIconButton(host,R.drawable.ic_home_folder,AppLanguage.text(R.string.pb_explorer_group_folders),()->selectScope.accept(false));
        folders.setId(R.id.pb_explorer_folder_mode);
        scope=new ChromeIconButton(host,R.drawable.ic_explorer_traversal,AppLanguage.text(R.string.pb_explorer_traverse_images),()->selectScope.accept(true));
        scope.setId(R.id.pb_explorer_scope);
        scope.setOnLongClickListener(v->{showScopeHelp();return true;});
        ViewCompat.replaceAccessibilityAction(scope,
                androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_LONG_CLICK,
                AppLanguage.text(R.string.pb_visual_scope_help),(view,args)->{showScopeHelp();return true;});
        scopeModes=new SegmentedChoice(host,index->{
            if(index==0)scopeHelpOffered=true;
            selectScope.accept(index==0);
        },scope,folders);
        scopeModes.singleRow();
        scopeModes.setVisibility(GONE);
        searchButton=new ChromeIconButton(host,R.drawable.ic_search,AppLanguage.text(R.string.pb_action_search),openSearch);
        searchButton.setId(R.id.pb_toolbar_search);
        grid=new ChromeIconButton(host,R.drawable.ic_home_grid,AppLanguage.text(R.string.pb_settings_thumbnails),()->selectLayout.accept(false));
        list=new ChromeIconButton(host,R.drawable.ic_home_list,AppLanguage.text(R.string.pb_settings_details),()->selectLayout.accept(true));
        grid.setId(R.id.pb_explorer_grid_mode);
        list.setId(R.id.pb_explorer_list_mode);
        viewModes=new SegmentedChoice(host,index->selectLayout.accept(index==1),grid,list);
        viewModes.singleRow();
        sort=new ChromeIconButton(host,R.drawable.ic_home_sort,AppLanguage.text(R.string.pb_action_sort),sortOrder);
        sort.setId(R.id.pb_explorer_sort);
        refresh=new ChromeIconButton(host,R.drawable.ic_explorer_refresh,AppLanguage.text(R.string.pb_action_refresh),refreshScan);
        refresh.setId(R.id.pb_explorer_refresh);
        ChromeIconButton display=new ChromeIconButton(host,R.drawable.ic_home_display,
                AppLanguage.text(R.string.pb_settings_display_action),displayOptions);
        display.setId(R.id.pb_explorer_display);
        selectionStart=new ChromeIconButton(host,R.drawable.ic_multiselect,
                AppLanguage.text(R.string.pb_action_multiselect),startSelection);
        selectionStart.setId(R.id.pb_selection_start);
        selectionStart.setVisibility(GONE);
        int target=dp(ChromeIconButton.TARGET_DP);
        for(View action:new View[]{backButton,scopeModes,viewModes,sort,display,refresh,selectionStart,searchButton})
            toolbar.addView(action,new ViewGroup.LayoutParams(target,target));
        albumToolbar=new AlbumToolbarMotion(toolbar,
                new AlbumToolbarMotion.Actions(scopeModes,viewModes,sort,display,selectionStart,refresh),backButton);
        controls.addView(toolbar,new FrameLayout.LayoutParams(-1,-2));
        search=new TopSearch(host,onQuery,closeSearch);
        search.enableDates(true);
        search.setPaddingRelative(space(4),0,space(4),0);
        search.setVisibility(GONE);
        searchCancel=new ChromeIconButton(host,R.drawable.ic_explorer_close,AppLanguage.text(R.string.pb_explorer_cancel_scan),refreshScan);
        searchCancel.setVisibility(GONE);
        search.addView(searchCancel,target,target);
        controls.addView(search,new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER_VERTICAL));
        selectionBar=new SelectionBar(host,exitSelection);
        selectionBar.setVisibility(GONE);
        controls.addView(selectionBar,new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER_VERTICAL));
        pane.addView(controls,new LayoutParams(-1,-2));
        searchFooter=new FrameLayout(host);
        searchFooter.setPaddingRelative(space(4),0,space(4),0);
        searchFooter.setVisibility(GONE);
        pane.addView(searchFooter,new LayoutParams(-1,-2));

        metadata=new LinearLayout(host);
        metadata.setGravity(Gravity.CENTER_VERTICAL);
        metadata.setPaddingRelative(space(5),0,space(2),0);
        address=new PathScroll();
        address.setId(R.id.pb_explorer_path_scroll);
        address.setHorizontalScrollBarEnabled(true);
        address.setScrollBarStyle(SCROLLBARS_INSIDE_OVERLAY);
        path=new LinearLayout(host);
        path.setGravity(Gravity.CENTER_VERTICAL);
        path.setPaddingRelative(space(2),0,space(2),0);
        address.addView(path,new FrameLayout.LayoutParams(-2,-2));
        metadata.addView(address,new LayoutParams(0,-2,1));
        count=label(12,R.color.pb_secondary);
        count.setId(R.id.pb_explorer_count);
        count.setSingleLine(true);
        count.setEllipsize(TextUtils.TruncateAt.END);
        count.setPaddingRelative(space(5),0,space(6),0);
        metadata.addView(count,-2,-2);
        pane.addView(metadata,new LayoutParams(-1,-2));

        scanStatus=label(12,R.color.pb_secondary);
        scanStatus.setId(R.id.pb_visual_explorer_scan);
        scanStatus.setSingleLine(false);
        scanStatus.setPaddingRelative(space(8),space(2),space(8),space(4));
        scanStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        scanStatus.setVisibility(GONE);
        pane.addView(scanStatus,new LayoutParams(-1,-2));

        scopeHelp=new Button(host,null,android.R.attr.borderlessButtonStyle);
        scopeHelp.setId(R.id.pb_visual_scope_help);
        scopeHelp.setTextSize(12);
        scopeHelp.setAllCaps(false);
        scopeHelp.setMinHeight(dp(48));
        scopeHelp.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        scopeHelp.setTextColor(Appearance.color(host,R.color.pb_accent));
        scopeHelp.setText(AppLanguage.text(R.string.pb_visual_scope_help));
        BrowseVisual.icon(scopeHelp,R.drawable.ic_explorer_traversal);
        scopeHelp.setOnClickListener(v->showScopeHelp());
        scopeHelp.setVisibility(GONE);
        pane.addView(scopeHelp,new LayoutParams(-1,-2));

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

    }

    void backdrop(GlassPane.Scene scene){pane.backdrop(scene);}

    void albumContent(View content){albumContent=content;}

    void enterAlbum(AlbumToolbarMotion.Snapshot actions){
        controls.motion.finish();
        if(!ValueAnimator.areAnimatorsEnabled())return;
        albumToolbar.begin(actions);
        drawAlbumProgress(0);
        OneShotPreDrawListener.add(this,()->{
            if(!returning && albumProgress==0 && handoff==null)animateAlbumTo(1,null);
        });
    }

    void leaveAlbum(Runnable done){
        if(returning)return;
        controls.motion.finish();
        returning=true;
        if(!isLaidOut() || !ValueAnimator.areAnimatorsEnabled()){done.run();return;}
        animateAlbumTo(0,done);
    }

    boolean blocksAlbumTouches(){return returning || albumProgress<1;}

    void settleAlbum(){
        cancelHandoff();
        drawAlbumProgress(1);
    }

    private void cancelHandoff(){
        ValueAnimator previous=handoff;
        handoff=null;
        if(previous!=null)previous.cancel();
    }

    private void animateAlbumTo(float target,Runnable done){
        cancelHandoff();
        ValueAnimator animation=ValueAnimator.ofFloat(albumProgress,target);
        animation.setDuration(Math.round(Math.abs(albumProgress-target)*(target==1?OPEN_MS:CLOSE_MS)));
        animation.setInterpolator(new LinearInterpolator());
        animation.addUpdateListener(frame->drawAlbumProgress((float)frame.getAnimatedValue()));
        animation.addListener(new AnimatorListenerAdapter(){
            @Override public void onAnimationEnd(Animator finished){
                if(handoff!=finished)return;
                handoff=null;
                if(done!=null)done.run();
            }
        });
        handoff=animation;
        animation.start();
    }

    private void drawAlbumProgress(float progress){
        albumProgress=progress;
        albumToolbar.draw(progress);
        float reveal=HANDOFF_EASE.getInterpolation(progress);
        metadata.setAlpha(reveal);
        metadata.setTranslationY(-dp(8)*(1-reveal));
        if(albumContent!=null){
            albumContent.setAlpha(reveal);
            albumContent.setTranslationY(dp(8)*(1-reveal));
        }
        boolean blocked=blocksAlbumTouches();
        if(blocked!=interactionBlocked){
            interactionBlocked=blocked;
            int importance=blocked?IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS:IMPORTANT_FOR_ACCESSIBILITY_AUTO;
            toolbar.setImportantForAccessibility(importance);
            metadata.setImportantForAccessibility(importance);
            if(albumContent!=null)albumContent.setImportantForAccessibility(importance);
        }
        revealAlbumPath(reveal);
    }

    private void revealAlbumPath(float reveal){
        int row=controls.getHeight();
        pane.revealHeight(reveal>=1 || row==0?-1:row+Math.round((pane.getHeight()-row)*reveal));
    }

    @Override protected void onLayout(boolean changed,int left,int top,int right,int bottom){
        super.onLayout(changed,left,top,right,bottom);
        albumToolbar.layout();
        if(albumProgress<1)albumToolbar.draw(albumProgress);
        revealAlbumPath(HANDOFF_EASE.getInterpolation(albumProgress));
    }

    @Override protected void onDetachedFromWindow(){
        cancelHandoff();
        albumToolbar.detach();
        super.onDetachedFromWindow();
    }

    void compactSearch(boolean compact){
        if(compactSearch==compact)return;
        compactSearch=compact;
        if(previous!=null)updateAuxiliaryVisibility(previous);
    }

    void selectionActions(List<SelectionBar.Action> actions){selectionBar.showActions(actions);}

    private void updateAuxiliaryVisibility(Model model){
        visible(metadata,!compactSearch && (!model.crumbs().isEmpty() || !model.count().isEmpty()));
        visible(scanStatus,model.scanLabel()!=0 && !selecting);
        visible(scopeHelp,model.traversing() && model.scopeVisible() && scopeHelpOffered && !scopeHelpSeen && !model.pickingCover() && !searchOpen && !selecting);
        visible(scopeModes,!compactSearch && model.scopeVisible());
        coverActions.setVisibility(!compactSearch && model.pickingCover()?VISIBLE:GONE);
        if(!searchOpen)restoreSelectionStart();
        visible(selectionStart,!model.pickingCover() && !selecting);
        updateSearchFooter();
    }

    void selection(boolean active,int selected,boolean available){
        albumToolbar.selectionAvailable(available,albumProgress);
        if(active!=selecting && !blocksAlbumTouches())controls.motion.capture(active?1:-1);
        if(active)selectionBar.showCount(selected);
        if(selecting==active)return;
        boolean moveFocus=!isInTouchMode() && (active?selectionStart.hasFocus():selectionBar.hasFocus());
        selecting=active;
        if(searchOpen){
            if(active)search.close();
            else search.setVisibility(VISIBLE);
        }
        visible(toolbar,!searchOpen && !selecting);
        visible(selectionBar,selecting);
        if(previous!=null)updateAuxiliaryVisibility(previous);
        if(search.getVisibility()==VISIBLE)placeSearchActions(pane.getWidth());
        if(moveFocus){
            if(active)selectionBar.findViewById(R.id.pb_selection_exit).requestFocus();
            else if(selectionStart.isEnabled())selectionStart.requestFocus();
        }
    }

    private final class ModeControls extends FrameLayout {
        private final ToolbarContentMotion motion=ToolbarContentMotion.row(this);

        ModeControls(){super(host);}

        @Override protected void dispatchDraw(Canvas canvas){
            motion.draw(canvas,super::dispatchDraw);
        }

        @Override public boolean onInterceptTouchEvent(MotionEvent event){
            return motion.intercept(event) || super.onInterceptTouchEvent(event);
        }

        @Override public boolean onTouchEvent(MotionEvent event){
            return motion.consume(event) || super.onTouchEvent(event);
        }

        @Override protected void onDetachedFromWindow(){
            motion.finish();
            super.onDetachedFromWindow();
        }
    }

    private void restoreSelectionStart(){
        if(selectionStart.getParent()==toolbar)return;
        ((ViewGroup)selectionStart.getParent()).removeView(selectionStart);
        int target=dp(ChromeIconButton.TARGET_DP);
        toolbar.addView(selectionStart,toolbar.indexOfChild(searchButton),new ViewGroup.LayoutParams(target,target));
    }

    @Override protected void onMeasure(int width,int height){
        if(MeasureSpec.getMode(width)!=MeasureSpec.UNSPECIFIED){
            int available=MeasureSpec.getSize(width);
            int paneWidth=FloatingToolbar.width(this,available,FloatingToolbar.gutter(this,available,spacing));
            pane.getLayoutParams().width=paneWidth;
            FloatingToolbar.insetActions(toolbar,available,spacing);
            int content=paneWidth-pane.getPaddingLeft()-pane.getPaddingRight();
            placeSearchActions(paneWidth);
            int pathWidth=content-metadata.getPaddingLeft()-metadata.getPaddingRight();
            int countWidth=Math.max(0,Math.min(dp(168),pathWidth*53/100));
            if(count.getMaxWidth()!=countWidth)count.setMaxWidth(countWidth);
        }
        super.onMeasure(width,height);
    }

    void render(Model model) {
        Model before=previous;
        if(model.equals(before))return;
        previous=model;
        if(before==null || model.listMode()!=before.listMode()){
            viewModes.select(model.listMode()?1:0,before!=null);
            describe(grid,AppLanguage.text(model.listMode()?R.string.pb_explorer_switch_grid:R.string.pb_settings_thumbnails));
            describe(list,AppLanguage.text(model.listMode()?R.string.pb_settings_details:R.string.pb_explorer_switch_list));
        }
        if(before==null || model.descending()!=before.descending() || !model.sortLabel().equals(before.sortLabel())){
            sort.setImageResource(model.descending()?R.drawable.ic_home_sort:R.drawable.ic_sort_ascending);
            describe(sort,AppLanguage.text(R.string.pb_explorer_sort_description,model.sortLabel(),AppLanguage.text(model.descending()?R.string.pb_sort_descending:R.string.pb_sort_ascending)));
        }
        if(before==null || model.scanning()!=before.scanning()){
            refresh.setImageResource(model.scanning()?R.drawable.ic_explorer_close:R.drawable.ic_explorer_refresh);
            describe(refresh,model.scanning()?AppLanguage.text(R.string.pb_explorer_cancel_scan):AppLanguage.text(R.string.pb_action_refresh));
            refresh.style(false,model.scanning()?R.color.pb_accent:R.color.pb_text);
            updateSearchCancel(model.scanning());
        }
        if(before==null || model.traversing()!=before.traversing()){
            scopeModes.select(model.traversing()?0:1,before!=null);
            describe(folders,AppLanguage.text(model.traversing()?R.string.pb_explorer_exit_traversal:R.string.pb_explorer_group_folders));
        }
        if(before==null || model.atAlbumRoot()!=before.atAlbumRoot() || model.traversing()!=before.traversing()
                || model.includeVideos()!=before.includeVideos()){
            String title=model.includeVideos()?AppLanguage.text(R.string.pb_explorer_traverse_media):AppLanguage.text(R.string.pb_explorer_traverse_images);
            int scopeAction=model.atAlbumRoot()
                    ? (model.includeVideos()?R.string.pb_explorer_scope_album_media:R.string.pb_explorer_scope_album_images)
                    : (model.includeVideos()?R.string.pb_explorer_scope_subtree_media:R.string.pb_explorer_scope_subtree_images);
            scope.setContentDescription(model.traversing()?title:AppLanguage.text(scopeAction));
            scope.setTooltipText(title);
        }
        boolean pathChanged=before==null || !model.crumbs().equals(before.crumbs());
        if(pathChanged)renderPath(model.crumbs(),before==null || model.crumbs().size()>before.crumbs().size());
        if(pathChanged || model.traversing()!=before.traversing())updateCurrentPath(model);
        if(before==null || !model.count().equals(before.count())){
            count.setText(model.count());
            count.setTooltipText(model.count());
        }
        if(before==null || model.scanLabel()!=before.scanLabel() || model.scanGlyph()!=before.scanGlyph()){
            scanStatus.setText(model.scanLabel()==0?"":AppLanguage.text(model.scanLabel()));
            BrowseVisual.icon(scanStatus,model.scanLabel()==0?0:model.scanGlyph());
        }
        updateAuxiliaryVisibility(model);
    }

    private void showScopeHelp(){
        Model model=previous;
        if(model==null || !model.scopeVisible() || host.isFinishing() || host.isDestroyed())return;
        scopeHelpSeen=true;
        scopeTips.edit().putBoolean("scope-example",true).apply();
        updateAuxiliaryVisibility(model);
        AlbumPresentation.show(host,Appearance.dialog(host)
                .setTitle(AppLanguage.text(R.string.pb_visual_scope_help))
                .setView(BrowseVisual.scopeExample(host,model.traversing(),model.atAlbumRoot()).scroll())
                .setPositiveButton(AppLanguage.text(R.string.pb_action_close),null));
    }

    private void updateSearchCancel(boolean scanning){
        boolean restoreFocus=!scanning && searchCancel.hasFocus() && !search.isInTouchMode();
        visible(searchCancel,scanning);
        updateSearchFooter();
        if(restoreFocus)search.findViewById(R.id.pb_search_input).requestFocus();
    }

    private void placeSearchActions(int paneWidth){
        if(search.getVisibility()!=VISIBLE)return;
        int available=paneWidth-pane.getPaddingLeft()-pane.getPaddingRight()
                -search.getPaddingLeft()-search.getPaddingRight();
        int target=dp(ChromeIconButton.TARGET_DP);
        boolean showScope=scopeModes.getVisibility()==VISIBLE;
        boolean scanning=searchCancel.getVisibility()==VISIBLE;
        // Keep Back, Clear and the query usable even with the IME and scan controls visible.
        boolean showSelection=selectionStart.getVisibility()==VISIBLE;
        int required=search.requiredSlots();
        boolean inlineSelection=showSelection && available>=(required+1)*target;
        int reserved=required+(inlineSelection?1:0);
        boolean inlineScope=showScope && available>=(reserved+2+(scanning?1:0))*target;
        boolean inlineCancel=available>=(reserved+(inlineScope?2:0)+1)*target;
        boolean footerSelection=showSelection && !inlineSelection;
        int footerSlots=(showScope && !inlineScope?2:0)+(scanning && !inlineCancel?1:0)+(footerSelection?1:0);
        int footerWidth=Math.max(0,paneWidth-pane.getPaddingLeft()-pane.getPaddingRight()
                -searchFooter.getPaddingLeft()-searchFooter.getPaddingRight());
        int footerCell=footerSlots==0?target:Math.min(target,footerWidth/footerSlots);
        View focus=moveSearchControl(scopeModes,inlineScope,2*(inlineScope?target:footerCell),Gravity.START);
        int cancelWidth=inlineCancel?target:footerCell;
        searchCancel.fitSlot(cancelWidth);
        View cancelFocus=moveSearchControl(searchCancel,inlineCancel,cancelWidth,Gravity.END);
        if(!inlineCancel){
            FrameLayout.LayoutParams params=(FrameLayout.LayoutParams)searchCancel.getLayoutParams();
            params.setMarginEnd(footerSelection?footerCell:0);
            params.resolveLayoutDirection(getLayoutDirection());
        }
        if(showSelection){
            int cell=inlineSelection?target:footerCell;
            selectionStart.fitSlot(cell);
            View selectionFocus=moveSearchControl(selectionStart,inlineSelection,cell,Gravity.END);
            if(selectionFocus!=null)focus=selectionFocus;
        }
        updateSearchFooter();
        if(focus!=null && focus.isShown())focus.requestFocus();
        else if(cancelFocus!=null && cancelFocus.isShown())cancelFocus.requestFocus();
    }

    private View moveSearchControl(View control,boolean inline,int width,int footerGravity){
        ViewGroup parent=inline?search:searchFooter;
        if(control.getParent()==parent){
            control.getLayoutParams().width=width;
            return null;
        }
        View focus=search.isInTouchMode()?null:control.findFocus();
        ((ViewGroup)control.getParent()).removeView(control);
        int target=dp(ChromeIconButton.TARGET_DP);
        if(inline){
            int beforeCancel=control==scopeModes?search.indexOfChild(searchCancel):-1;
            search.addView(control,beforeCancel<0?search.getChildCount():beforeCancel,new LinearLayout.LayoutParams(width,target));
        }else searchFooter.addView(control,new FrameLayout.LayoutParams(width,target,footerGravity));
        return focus;
    }

    private void updateSearchFooter(){
        visible(searchFooter,search.getVisibility()==VISIBLE
                && (inSearchFooter(scopeModes) || inSearchFooter(searchCancel) || inSearchFooter(selectionStart)));
    }

    private boolean inSearchFooter(View control){
        return control.getParent()==searchFooter && control.getVisibility()==VISIBLE;
    }

    private static boolean visible(View view,boolean show){
        int visibility=show?VISIBLE:GONE;
        if(view.getVisibility()==visibility)return false;
        view.setVisibility(visibility);
        return true;
    }

    void openSearch(String hint,String query,boolean focus){
        if(returning)return;
        controls.motion.finish();
        if(albumProgress<1)settleAlbum();
        searchOpen=true;
        toolbar.setVisibility(GONE);
        search.open(hint,query,focus);
        if(previous!=null)updateAuxiliaryVisibility(previous);
        placeSearchActions(pane.getWidth());
    }
    void closeSearch(){
        controls.motion.finish();
        boolean restoreFocus=(search.hasFocus() || searchFooter.hasFocus()) && !search.isInTouchMode();
        View scopeFocus=restoreFocus?scopeModes.findFocus():null;
        boolean restoreCancel=restoreFocus && searchCancel.hasFocus();
        searchOpen=false;
        search.close();
        if(scopeModes.getParent()!=toolbar){
            int target=dp(ChromeIconButton.TARGET_DP);
            ((ViewGroup)scopeModes.getParent()).removeView(scopeModes);
            toolbar.addView(scopeModes,1,new ViewGroup.LayoutParams(2*target,target));
        }
        if(previous!=null)updateAuxiliaryVisibility(previous);
        visible(toolbar,!selecting);
        if(scopeFocus!=null && scopeModes.getVisibility()==VISIBLE)scopeFocus.requestFocus();
        else if(restoreCancel)refresh.requestFocus();
        else if(restoreFocus)searchButton.requestFocus();
    }
    String query(){return search.query();}

    /** The browsing buttons share the row while each mode group keeps its two adjacent cells. */
    private final class ActionRow extends ViewGroup {
        private static final int FULL_SLOT=5,BACK_SLOT=4;
        private final int target=dp(ChromeIconButton.TARGET_DP);
        private int rowWidth;
        private int gap,backInset,backWeight;

        ActionRow(){super(host);setClipToPadding(false);}

        @Override protected void onMeasure(int widthSpec,int heightSpec){
            backWeight=MeasureSpec.getSize(widthSpec)<dp(340)?FULL_SLOT:BACK_SLOT;
            int count=0,slots=0;
            for(int i=0;i<getChildCount();i++){
                View child=getChildAt(i);
                if(child.getVisibility()==GONE)continue;
                count++;
                if(child!=searchButton)slots+=slotWeight(child);
            }
            int width=MeasureSpec.getSize(widthSpec);
            int padding=getPaddingLeft()+getPaddingRight();
            int available=Math.max(0,width-padding);
            int searchWidth=searchButton.getVisibility()==GONE?0:FloatingToolbar.searchWidth(available,target);
            int room=available-searchWidth,gaps=Math.max(0,count-1);
            int preferred=target*slots/FULL_SLOT;
            gap=FloatingToolbar.gap(room,preferred,gaps,space(3));
            int actionsWidth=Math.min(room-gaps*gap,preferred);
            rowWidth=actionsWidth+searchWidth+gaps*gap;
            backInset=Math.min(space(4),getPaddingStart());
            int used=0;
            for(int i=0;i<getChildCount();i++){
                View child=getChildAt(i);
                if(child.getVisibility()==GONE)continue;
                int buttonWidth=searchWidth;
                if(child!=searchButton){
                    int next=used+slotWeight(child);
                    buttonWidth=actionsWidth*next/slots-actionsWidth*used/slots;
                    used=next;
                }
                if(child==backButton)buttonWidth+=backInset;
                if(child instanceof ChromeIconButton icon)icon.fitSlot(buttonWidth);
                child.measure(MeasureSpec.makeMeasureSpec(buttonWidth,MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(target,MeasureSpec.EXACTLY));
            }
            setMeasuredDimension(width,resolveSize(target,heightSpec));
        }

        @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
            boolean rtl=getLayoutDirection()==LAYOUT_DIRECTION_RTL;
            int start=Math.max(0,getWidth()-getPaddingLeft()-getPaddingRight()-rowWidth);
            for(int i=0;i<getChildCount();i++){
                View child=getChildAt(i);
                if(child.getVisibility()==GONE)continue;
                int width=child.getMeasuredWidth();
                int slot=child==backButton?-backInset:start;
                int left=rtl?getWidth()-getPaddingRight()-slot-width:getPaddingLeft()+slot;
                child.layout(left,0,left+width,target);
                start+=width+gap-(child==backButton?backInset:0);
            }
        }

        private int slotWeight(View child){return child==backButton?backWeight:FULL_SLOT*FloatingToolbar.span(child);}
    }

    private void renderPath(List<String> crumbs,boolean alignCurrent){
        boolean restoreFocus=path.hasFocus() && !isInTouchMode();
        currentPath=null;
        path.removeAllViews();
        for(int i=0;i<crumbs.size();i++){
            if(i>0){
                ImageView divider=new ImageView(host);
                divider.setImageResource(R.drawable.ic_explorer_path_separator);
                divider.setImageTintList(ColorStateList.valueOf(host.ink(R.color.pb_secondary)));
                divider.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
                path.addView(divider,dp(12),dp(12));
            }
            int index=i;
            String name=crumbs.get(i);
            TextView segment=action(name,()->jump.accept(index));
            segment.setSingleLine(true);
            segment.setGravity(Gravity.CENTER);
            segment.setPaddingRelative(space(7),0,space(7),0);
            segment.setTooltipText(name);
            segment.setContentDescription(AppLanguage.text(R.string.pb_explorer_path_back,name));
            segment.setBackground(pathRipple());
            if(i==crumbs.size()-1){
                currentPath=segment;
                segment.setId(R.id.pb_explorer_path_current);
                segment.setTextColor(host.ink(R.color.pb_accent));
                segment.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
                segment.setContentDescription(AppLanguage.text(R.string.pb_explorer_path_here,name));
                ViewCompat.setAccessibilityHeading(segment,true);
            }
            path.addView(segment,-2,-2);
        }
        if(restoreFocus)backButton.requestFocus();
        if(alignCurrent)address.alignCurrent=true;
    }

    private void updateCurrentPath(Model model){
        if(currentPath==null)return;
        boolean traversing=model.traversing();
        int index=model.crumbs().size()-1;
        currentPath.setOnClickListener(traversing?view->jump.accept(index):null);
        currentPath.setClickable(traversing);
        currentPath.setFocusable(traversing);
        int accent=ColorUtils.setAlphaComponent(host.ink(R.color.pb_accent),24);
        GradientDrawable highlight=surface(accent);
        currentPath.setBackground(new InsetDrawable(traversing?pathRipple(highlight):highlight,0,dp(7),0,dp(7)));
        currentPath.setPaddingRelative(space(7),0,space(7),0);
    }

    private final class PathScroll extends HorizontalScrollView{
        private int previousRange;
        private boolean alignCurrent;

        PathScroll(){super(host);}

        @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
            boolean rtl=getLayoutDirection()==LAYOUT_DIRECTION_RTL;
            boolean atEnd=getScrollX()==(rtl?0:previousRange);
            super.onLayout(changed,l,t,r,b);
            if(getWidth()<=0)return;
            int range=Math.max(0,path.getWidth()-getWidth());
            if(alignCurrent || atEnd && range!=previousRange)scrollTo(rtl?0:range,0);
            previousRange=range;
            alignCurrent=false;
        }
    }

    private static void describe(View button,String label){
        button.setContentDescription(label);
        button.setTooltipText(label);
    }

    private TextView action(String text,Runnable click){
        EffectText view=new EffectText(host){
            @Override public CharSequence getAccessibilityClassName(){return isClickable()?Button.class.getName():super.getAccessibilityClassName();}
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
        return pathRipple(surface(Color.TRANSPARENT));
    }

    private RippleDrawable pathRipple(GradientDrawable fill){
        return new RippleDrawable(ColorStateList.valueOf(host.ink(R.color.pb_ripple)),
                fill,surface(Color.WHITE));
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
