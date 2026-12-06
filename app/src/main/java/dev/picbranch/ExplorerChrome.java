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
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;
import androidx.core.view.ViewCompat;
import java.util.ArrayList;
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
    private final ChromeIconButton backButton,folders,scope,grid,list,sort,display,refresh,searchButton,more,searchCancel;
    private final SegmentedChoice scopeModes,viewModes;
    private final ActionRow toolbar;
    private final LinearLayout path,coverActions;
    private final TopSearch search;
    private final FrameLayout searchFooter;
    private final UiSpacing spacing;
    private Model previous;
    private PopupMenu overflow,ancestors;
    private TextView parentPath;
    private ChromeIconButton earlierFolders;
    private int toolbarSlots=Integer.MAX_VALUE;
    private boolean compactSearch;

    ExplorerChrome(BranchActivity host,Runnable back,Consumer<Boolean> selectLayout,Runnable sortOrder,Runnable refreshScan,
                   Consumer<Boolean> selectScope,Runnable reset,IntConsumer jump,Runnable displayOptions,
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
        controls.setMinimumHeight(dp(52));
        toolbar=new ActionRow();
        toolbar.setPaddingRelative(space(1),0,space(1),0);
        backButton=new ChromeIconButton(host,R.drawable.ic_explorer_back,AppLanguage.text(R.string.pb_action_back),back);
        folders=new ChromeIconButton(host,R.drawable.ic_home_folder,AppLanguage.text(R.string.pb_explorer_group_folders),()->selectScope.accept(false));
        folders.setId(R.id.pb_explorer_folder_mode);
        scope=new ChromeIconButton(host,R.drawable.ic_explorer_traversal,AppLanguage.text(R.string.pb_explorer_traverse_images),()->selectScope.accept(true));
        scope.setId(R.id.pb_explorer_scope);
        scopeModes=new SegmentedChoice(host,index->selectScope.accept(index==1),folders,scope);
        scopeModes.setVisibility(GONE);
        searchButton=new ChromeIconButton(host,R.drawable.ic_search,AppLanguage.text(R.string.pb_action_search),openSearch);
        grid=new ChromeIconButton(host,R.drawable.ic_home_grid,AppLanguage.text(R.string.pb_settings_thumbnails),()->selectLayout.accept(false));
        list=new ChromeIconButton(host,R.drawable.ic_home_list,AppLanguage.text(R.string.pb_settings_details),()->selectLayout.accept(true));
        grid.setId(R.id.pb_explorer_grid_mode);
        list.setId(R.id.pb_explorer_list_mode);
        viewModes=new SegmentedChoice(host,index->selectLayout.accept(index==1),grid,list);
        sort=new ChromeIconButton(host,R.drawable.ic_home_sort,AppLanguage.text(R.string.pb_action_sort),sortOrder);
        refresh=new ChromeIconButton(host,R.drawable.ic_explorer_refresh,AppLanguage.text(R.string.pb_action_refresh),refreshScan);
        display=new ChromeIconButton(host,R.drawable.ic_home_display,
                AppLanguage.text(R.string.pb_settings_display_action),displayOptions);
        more=new ChromeIconButton(host,R.drawable.ic_explorer_more,AppLanguage.text(R.string.pb_action_more),this::showOverflow);
        more.setId(R.id.pb_explorer_toolbar_more);
        more.setVisibility(GONE);
        int target=dp(ChromeIconButton.TARGET_DP);
        for(View action:new View[]{backButton,scopeModes,viewModes,searchButton,display,sort,refresh,more})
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

        path=new LinearLayout(host);
        path.setVisibility(GONE);
        path.setGravity(Gravity.CENTER_VERTICAL);
        path.setPaddingRelative(space(8),0,space(8),0);
        pane.addView(path,new LayoutParams(-1,-2));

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
        if(!showPath && ancestors!=null)ancestors.dismiss();
        path.setVisibility(showPath?VISIBLE:GONE);
        visible(scopeModes,!compactSearch && model.scopeVisible());
        coverActions.setVisibility(!compactSearch && model.pickingCover()?VISIBLE:GONE);
        status.setVisibility(!compactSearch && !model.status().isEmpty()?VISIBLE:GONE);
        updateSearchFooter();
    }

    @Override protected void onMeasure(int width,int height){
        if(MeasureSpec.getMode(width)!=MeasureSpec.UNSPECIFIED){
            int available=MeasureSpec.getSize(width);
            int gutter=space(available>=dp(360)?8:available>=dp(300)?6:4);
            if(getPaddingStart()!=gutter)setPaddingRelative(gutter,space(4),gutter,0);
            int paneWidth=Math.max(0,Math.min(dp(560),available-2*gutter));
            pane.getLayoutParams().width=paneWidth;
            int slots=toolbar.slots(paneWidth-pane.getPaddingLeft()-pane.getPaddingRight());
            if(toolbarSlots!=slots){
                toolbarSlots=slots;
                if(overflow!=null)overflow.dismiss();
                updateActions(previous);
            }
            placeSearchActions(paneWidth);
            if(parentPath!=null){
                int pathWidth=paneWidth-pane.getPaddingLeft()-pane.getPaddingRight()-path.getPaddingLeft()-path.getPaddingRight();
                if(earlierFolders!=null)pathWidth-=dp(ChromeIconButton.TARGET_DP);
                int parentWidth=Math.max(dp(ChromeIconButton.TARGET_DP),pathWidth/3);
                if(parentPath.getMaxWidth()!=parentWidth)parentPath.setMaxWidth(parentWidth);
            }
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
        if(before==null || model.descending()!=before.descending() || !model.sortLabel().equals(before.sortLabel()))
            describe(sort,AppLanguage.text(R.string.pb_explorer_sort_description,model.sortLabel(),AppLanguage.text(model.descending()?R.string.pb_sort_descending:R.string.pb_sort_ascending)));
        if(before==null || model.scanning()!=before.scanning()){
            refresh.setImageResource(model.scanning()?R.drawable.ic_explorer_close:R.drawable.ic_explorer_refresh);
            describe(refresh,model.scanning()?AppLanguage.text(R.string.pb_explorer_cancel_scan):AppLanguage.text(R.string.pb_action_refresh));
            updateSearchCancel(model.scanning());
        }
        if(before==null || model.traversing()!=before.traversing()){
            scopeModes.select(model.traversing()?1:0,before!=null);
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
        if(pathChanged || model.traversing()!=before.traversing())renderPath(model,pathChanged && before!=null);
        if(before==null || !model.status().equals(before.status())){
            status.setText(model.status());
        }
        updateAuxiliaryVisibility(model);
        updateActions(model);
    }

    private void updateActions(Model model){
        boolean scoped=model!=null && model.scopeVisible();
        boolean scanning=model!=null && model.scanning();
        int primary=scoped?6:4;
        boolean compact=toolbarSlots<primary+3;
        // The two choices, Search, Back and an active scan's Cancel stay directly available.
        int optional=toolbarSlots-primary-1-(scanning?1:0);
        View focused=toolbar.findFocus();
        boolean changed=visible(display,!compact || optional>=1);
        changed|=visible(sort,!compact || optional>=2);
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

    private void placeSearchActions(int paneWidth){
        if(search.getVisibility()!=VISIBLE)return;
        int available=paneWidth-pane.getPaddingLeft()-pane.getPaddingRight()
                -search.getPaddingLeft()-search.getPaddingRight();
        int target=dp(ChromeIconButton.TARGET_DP);
        boolean showScope=scopeModes.getVisibility()==VISIBLE;
        boolean scanning=searchCancel.getVisibility()==VISIBLE;
        // Back, Clear and the query each keep a slot before the browsing controls are added.
        boolean inlineScope=showScope && available>=(scanning?6:5)*target;
        boolean inlineCancel=available>=(inlineScope?6:4)*target;
        View focus=moveSearchControl(scopeModes,inlineScope,2*target,Gravity.START);
        View cancelFocus=moveSearchControl(searchCancel,inlineCancel,target,Gravity.END);
        updateSearchFooter();
        if(focus!=null && focus.isShown())focus.requestFocus();
        else if(cancelFocus!=null && cancelFocus.isShown())cancelFocus.requestFocus();
    }

    private View moveSearchControl(View control,boolean inline,int width,int footerGravity){
        ViewGroup parent=inline?search:searchFooter;
        if(control.getParent()==parent)return null;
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
                && (inSearchFooter(scopeModes) || inSearchFooter(searchCancel)));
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

    private void showOverflow(){
        if(overflow!=null)return;
        PopupMenu menu=new PopupMenu(host,more,Gravity.END);
        for(ChromeIconButton button:new ChromeIconButton[]{display,sort,refresh}){
            if(button.getVisibility()!=GONE)continue;
            menu.getMenu().add(button.getContentDescription()).setOnMenuItemClickListener(item->button.performClick());
        }
        overflow=menu;
        menu.setOnDismissListener(popup->{if(overflow==popup)overflow=null;});
        menu.show();
    }

    void openSearch(String hint,String query,boolean focus){
        if(overflow!=null)overflow.dismiss();
        toolbar.setVisibility(GONE);
        search.open(hint,query,focus);
        placeSearchActions(pane.getWidth());
    }
    void closeSearch(){
        boolean restoreFocus=(search.hasFocus() || searchFooter.hasFocus()) && !search.isInTouchMode();
        View scopeFocus=restoreFocus?scopeModes.findFocus():null;
        boolean restoreCancel=restoreFocus && searchCancel.hasFocus() && refresh.getVisibility()==VISIBLE;
        search.close();
        if(scopeModes.getParent()!=toolbar){
            int target=dp(ChromeIconButton.TARGET_DP);
            ((ViewGroup)scopeModes.getParent()).removeView(scopeModes);
            toolbar.addView(scopeModes,1,new ViewGroup.LayoutParams(2*target,target));
        }
        updateSearchFooter();
        toolbar.setVisibility(VISIBLE);
        if(scopeFocus!=null && scopeModes.getVisibility()==VISIBLE)scopeFocus.requestFocus();
        else if(restoreCancel)refresh.requestFocus();
        else if(restoreFocus)searchButton.requestFocus();
    }
    String query(){return search.query();}

    @Override protected void onDetachedFromWindow(){
        if(overflow!=null)overflow.dismiss();
        if(ancestors!=null)ancestors.dismiss();
        super.onDetachedFromWindow();
    }

    /** Moves complete choices onto their own row when the primary toolbar does not fit. */
    private final class ActionRow extends ViewGroup {
        private final int target=dp(ChromeIconButton.TARGET_DP);
        private final int rowHeight=dp(52);
        private final List<List<View>> rows=new ArrayList<>();
        private int contentWidth;

        ActionRow(){super(host);}

        int slots(int width){return Math.max(1,(width-getPaddingLeft()-getPaddingRight())/target);}

        @Override protected void onMeasure(int widthSpec,int heightSpec){
            int width=MeasureSpec.getSize(widthSpec);
            contentWidth=Math.max(0,width-getPaddingLeft()-getPaddingRight());
            int columns=slots(width);
            rows.clear();
            boolean separateModes=scopeModes.getParent()==this && scopeModes.getVisibility()==VISIBLE && columns<6;
            List<View> line=new ArrayList<>();
            for(int i=0;i<getChildCount();i++){
                View child=getChildAt(i);
                if(child.getVisibility()==GONE || separateModes && isModeGroup(child))continue;
                line=append(line,child,columns);
            }
            if(separateModes){
                if(!line.isEmpty())rows.add(line);
                line=append(new ArrayList<>(),scopeModes,columns);
                line=append(line,viewModes,columns);
            }
            if(!line.isEmpty())rows.add(line);
            int touchSpec=MeasureSpec.makeMeasureSpec(target,MeasureSpec.EXACTLY);
            for(List<View> row:rows){
                for(View child:row)child.measure(MeasureSpec.makeMeasureSpec(span(child)*target,MeasureSpec.EXACTLY),touchSpec);
            }
            setMeasuredDimension(resolveSize(width,widthSpec),resolveSize(rowHeight*rows.size(),heightSpec));
        }

        @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
            boolean rtl=getLayoutDirection()==LAYOUT_DIRECTION_RTL;
            for(int index=0;index<rows.size();index++){
                List<View> line=rows.get(index);
                int spare=Math.max(0,contentWidth-widthInSlots(line)*target);
                int start=index==0 || line.contains(viewModes)?spare/2:spare;
                int top=index*rowHeight+(rowHeight-target)/2;
                for(View child:line){
                    int width=child.getMeasuredWidth();
                    int left=rtl?getWidth()-getPaddingRight()-start-width:getPaddingLeft()+start;
                    child.layout(left,top,left+width,top+target);
                    start+=width;
                }
            }
        }

        private List<View> append(List<View> row,View child,int columns){
            if(!row.isEmpty() && widthInSlots(row)+span(child)>columns){
                rows.add(row);
                row=new ArrayList<>();
            }
            row.add(child);
            return row;
        }

        private int widthInSlots(List<View> row){
            int width=0;
            for(View child:row)width+=span(child);
            return width;
        }

        private int span(View child){return isModeGroup(child)?2:1;}
        private boolean isModeGroup(View child){return child==scopeModes || child==viewModes;}
    }

    private void renderPath(Model model,boolean transition){
        boolean restoreFocus=path.hasFocus();
        if(ancestors!=null)ancestors.dismiss();
        parentPath=null;
        earlierFolders=null;
        path.removeAllViews();
        int count=model.crumbs().size();
        if(count<=1){
            if(restoreFocus)backButton.requestFocus();
            return;
        }
        int currentIndex=count-1,parentIndex=count-2;
        if(parentIndex>0){
            earlierFolders=new ChromeIconButton(host,R.drawable.ic_explorer_more,
                    AppLanguage.text(R.string.pb_explorer_path_ancestors),()->showAncestors(model.crumbs(),parentIndex));
            earlierFolders.setRotation(90f);
            earlierFolders.setId(R.id.pb_explorer_path_ancestors);
            int target=dp(ChromeIconButton.TARGET_DP);
            path.addView(earlierFolders,target,target);
        }
        String parent=model.crumbs().get(parentIndex);
        parentPath=action(parent,()->jump.accept(parentIndex));
        parentPath.setSingleLine(true);
        parentPath.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        parentPath.setTooltipText(parent);
        parentPath.setPaddingRelative(space(6),0,space(4),0);
        parentPath.setContentDescription(AppLanguage.text(R.string.pb_explorer_path_back,parent));
        parentPath.setBackground(pathRipple());
        path.addView(parentPath,-2,-2);

        ImageView divider=new ImageView(host);
        divider.setImageResource(R.drawable.ic_explorer_path_separator);
        divider.setImageTintList(ColorStateList.valueOf(host.ink(R.color.pb_secondary)));
        divider.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        path.addView(divider,dp(16),dp(16));

        String name=model.crumbs().get(currentIndex);
        TextView current=model.traversing()?action(name,()->jump.accept(currentIndex)):label(15,R.color.pb_text);
        current.setId(R.id.pb_explorer_path_current);
        current.setText(name);
        current.setTextSize(15);
        current.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        current.setMinHeight(dp(48));
        current.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        current.setPaddingRelative(space(4),space(4),space(4),space(4));
        current.setMaxLines(2);
        current.setEllipsize(TextUtils.TruncateAt.END);
        current.setContentDescription(AppLanguage.text(R.string.pb_explorer_path_here,name));
        current.setTooltipText(name);
        if(model.traversing())current.setBackground(pathRipple());
        else{
            current.setFocusable(false);
            ViewCompat.setAccessibilityHeading(current,true);
        }
        path.addView(current,new LayoutParams(0,-2,1));
        if(restoreFocus)parentPath.requestFocus();
        if(transition)emphasize(current);
    }

    private void showAncestors(List<String> crumbs,int parentIndex){
        if(ancestors!=null)return;
        PopupMenu menu=new PopupMenu(host,earlierFolders,Gravity.START);
        for(int i=0;i<parentIndex;i++){
            int target=i;
            menu.getMenu().add(crumbs.get(i)).setOnMenuItemClickListener(item->{
                jump.accept(target);
                return true;
            });
        }
        ancestors=menu;
        menu.setOnDismissListener(popup->{if(ancestors==popup)ancestors=null;});
        menu.show();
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
