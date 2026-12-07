package dev.picbranch;

import android.app.Activity;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import androidx.core.view.ViewCompat;
import java.util.function.IntConsumer;

/** Shared library background and glass chrome for the tabs and the reader's settings entry. */
final class LibraryFrame extends FrameLayout {
    static final int CONTENT_GUTTER_DP=12;
    private static final int MARK_DP=25;
    final FrameLayout content,chrome;
    final GlassPane header;
    final LinearLayout actions;
    final HorizontalScrollView toolbarScroll;
    private final FrameLayout headerHost;
    private final GlassPane.Scene scene;
    private final ImageView mark;
    private final EffectText title;
    private final UiSpacing spacing;
    private boolean searching;
    private boolean fullWidthContent;
    private boolean albumPage;
    private int actionSlots;
    private int headerContentWidth;

    LibraryFrame(Activity host,String heading) {
        this(host,heading,null);
    }

    LibraryFrame(Activity host,String heading,IntConsumer swipePage) {
        super(host);
        spacing=UiSpacing.get(host);
        setBackgroundColor(Appearance.color(host,R.color.pb_background));
        setOnApplyWindowInsetsListener((v,in)->{
            v.setPadding(in.getSystemWindowInsetLeft(),in.getSystemWindowInsetTop(),
                    in.getSystemWindowInsetRight(),in.getSystemWindowInsetBottom());
            return in;
        });
        FrameLayout viewport=new FrameLayout(host);
        viewport.setClipChildren(false);
        addView(viewport,-1,-1);
        scene=new GlassPane.Scene(host);
        viewport.addView(scene,-1,-1);
        content=swipePage==null?new CappedFrame():new SwipeContent(swipePage);
        content.setPadding(space(CONTENT_GUTTER_DP),0,space(CONTENT_GUTTER_DP),0);
        scene.addView(content,new LayoutParams(-1,-1,Gravity.TOP|Gravity.CENTER_HORIZONTAL));
        chrome=new CappedFrame();
        int screenWidth=getResources().getConfiguration().screenWidthDp;
        int chromeGutter=space(screenWidth>=380?15:8);
        chrome.setPadding(chromeGutter,0,chromeGutter,0);
        // The inset sets the bar position. Its elevation shadow can extend into the gutter.
        chrome.setClipToPadding(false);
        chrome.setClipChildren(false);
        viewport.addView(chrome,new LayoutParams(-1,-1,Gravity.TOP|Gravity.CENTER_HORIZONTAL));

        headerHost=new FrameLayout(host);
        headerHost.setClipToPadding(false);
        headerHost.setClipChildren(false);
        viewport.addView(headerHost,new LayoutParams(-1,-2,Gravity.TOP));

        header=new GlassPane(host,16);
        header.backdrop(scene);
        header.flushEdges(true);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setMinimumHeight(dp(48));
        header.setPadding(space(9),0,space(6),0);
        header.setElevation(dp(3));
        actions=new ActionStrip(host);
        toolbarScroll=new HorizontalScrollView(host);
        toolbarScroll.setHorizontalScrollBarEnabled(false);
        toolbarScroll.addView(actions,-2,-2);
        header.addView(toolbarScroll,-1,-2);
        mark=new ImageView(host);
        mark.setImageResource(R.drawable.ic_branch);
        mark.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        actions.addView(mark,new LinearLayout.LayoutParams(dp(MARK_DP),dp(MARK_DP)));
        title=new EffectText(host);
        title.setText(heading);
        title.setTextColor(Appearance.color(host,R.color.pb_text));
        title.setEffectSurface(EffectText.Surface.GLASS);
        title.setTextSize(20);
        title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        title.setSingleLine(true);
        title.setEllipsize(null);
        title.setFadingEdgeLength(dp(12));
        LinearLayout.LayoutParams brand=new LinearLayout.LayoutParams(0,-2,1);
        actions.addView(title,brand);
        ViewCompat.setAccessibilityHeading(title,true);
        headerHost.addView(header,new LayoutParams(-1,-2,Gravity.TOP));
        updateBrand();
    }
    void title(String heading,int slots){
        title(heading,slots,false);
    }

    void title(String heading,int slots,boolean albumPage){
        this.albumPage=albumPage;
        title.setText(heading);
        actionSlots=slots;
        updateBrand();
    }

    void searching(boolean value){
        searching=value;
        if(value)toolbarScroll.scrollTo(0,0);
        updateBrand();
    }

    void contentFullWidth(boolean fullWidth){
        if(fullWidthContent==fullWidth)return;
        fullWidthContent=fullWidth;
        int gutter=fullWidth?0:space(CONTENT_GUTTER_DP);
        content.setPadding(gutter,0,gutter,0);
    }
    private void updateBrand(){
        int actionGaps=albumPage?space(3)*Math.max(0,actionSlots-3):0;
        int available=headerContentWidth-dp(ChromeIconButton.TARGET_DP)*actionSlots-actionGaps;
        float captionWidth=title.getPaint().measureText(title.getText().toString())+space(3);
        boolean showMark=!searching && (albumPage?available>=dp(MARK_DP):
                getResources().getConfiguration().screenWidthDp>=350 && available>=captionWidth+dp(MARK_DP)+space(8));
        int titleSpace=available-(showMark?dp(MARK_DP)+space(8):0);
        boolean showTitle=!searching && titleSpace>=Math.min(dp(26),captionWidth);
        title.setVisibility(searching?GONE:showTitle?VISIBLE:INVISIBLE);
        title.setHorizontalFadingEdgeEnabled(showTitle && titleSpace<captionWidth);
        mark.setVisibility(showMark?VISIBLE:GONE);
        LinearLayout.LayoutParams brand=(LinearLayout.LayoutParams)title.getLayoutParams();
        int gap=showMark&&showTitle?space(8):0;
        if(brand.getMarginStart()!=gap){
            brand.setMarginStart(gap);
            title.setLayoutParams(brand);
        }
    }
    void addDock(HomeNavigation dock){
        LayoutParams bottom=new LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        bottom.setMargins(space(4),0,space(4),space(8));
        dock.backdrop(scene);
        chrome.addView(dock,bottom);
    }
    int topInset(){return Math.max(spacing.px(getContext(),48,16),header.getHeight()+space(16));}

    int bottomInset(HomeNavigation dock){return Math.max(dock.minimumDockHeight(),dock.getHeight())+space(13);}

    @Override protected void onMeasure(int widthSpec,int heightSpec){
        int available=MeasureSpec.getSize(widthSpec)-getPaddingLeft()-getPaddingRight();
        boolean wide=available>=dp(380);
        int floatingGutter=space(wide?15:8);
        int start=space(wide?9:7),end=space(wide?6:4);
        if(albumPage && !searching){
            int insetBudget=Math.max(0,available-4*dp(ChromeIconButton.TARGET_DP)-Math.max(0,actionSlots-4)*dp(32));
            start=Math.min(start,(insetBudget+1)/2);
            end=Math.min(end,insetBudget-start);
        }
        if(chrome.getPaddingLeft()!=floatingGutter)chrome.setPadding(floatingGutter,0,floatingGutter,0);
        if(header.getPaddingStart()!=start || header.getPaddingEnd()!=end)
            header.setPaddingRelative(start,0,end,0);
        int nextWidth=Math.max(0,available-start-end);
        if(headerContentWidth!=nextWidth){
            headerContentWidth=nextWidth;
            updateBrand();
        }
        super.onMeasure(widthSpec,heightSpec);
    }

    /** Gives both album tabs the same mode cells, and scrolls when the row cannot fit. */
    private final class ActionStrip extends LinearLayout {
        private final int target=dp(ChromeIconButton.TARGET_DP);
        private final int minimum=dp(32);

        ActionStrip(Activity host){
            super(host);
            setGravity(Gravity.CENTER_VERTICAL);
        }

        @Override protected void onMeasure(int widthSpec,int heightSpec){
            int width=searching?headerContentWidth:fitActions(headerContentWidth);
            super.onMeasure(MeasureSpec.makeMeasureSpec(width,MeasureSpec.EXACTLY),heightSpec);
        }

        private int fitActions(int available){
            int groups=0,groupWidth=0,direct=0;
            for(int i=0;i<getChildCount();i++){
                View child=getChildAt(i);
                if(!isAction(child))continue;
                if(child instanceof SegmentedChoice group){
                    groups++;
                    groupWidth+=target*group.getChildCount();
                }else direct++;
            }
            int gaps=Math.max(0,groups+direct-1);
            int minWidth=groupWidth+direct*(albumPage?minimum:target);
            int width=Math.max(available,minWidth);
            int gap=albumPage && gaps>0?Math.min(space(3),(width-minWidth)/gaps):0;
            int directWidth=Math.min(direct*target,width-groupWidth-gaps*gap);
            int seen=0,usedDirect=0;
            for(int i=0;i<getChildCount();i++){
                View child=getChildAt(i);
                if(!isAction(child))continue;
                var params=(LinearLayout.LayoutParams)child.getLayoutParams();
                params.setMarginStart(seen++==0?0:gap);
                // The strip adjusts these margins during measure, after the child resolved its direction.
                params.resolveLayoutDirection(getLayoutDirection());
                if(child instanceof SegmentedChoice group){
                    params.width=target*group.getChildCount();
                }else{
                    params.width=directWidth*(usedDirect+1)/direct-directWidth*usedDirect/direct;
                    usedDirect++;
                    if(child instanceof ChromeIconButton icon)icon.fitSlot(params.width);
                }
            }
            return width;
        }

        private boolean isAction(View view){
            return view!=mark && view!=title && view.getVisibility()!=GONE && view.getLayoutParams().width>0;
        }
    }

    private class CappedFrame extends FrameLayout {
        CappedFrame(){super(LibraryFrame.this.getContext());}
        @Override protected void onMeasure(int width,int height){
            int available=MeasureSpec.getSize(width);
            if(this!=content || !fullWidthContent)available=Math.min(available,dp(720));
            super.onMeasure(MeasureSpec.makeMeasureSpec(available,MeasureSpec.EXACTLY),height);
        }
    }

    /** Recognizes a horizontal gesture without animating or mounting pages during the drag. */
    private final class SwipeContent extends CappedFrame {
        private final IntConsumer swipePage;
        private final int touchSlop=ViewConfiguration.get(getContext()).getScaledTouchSlop();
        private final int claimDistance=Math.max(touchSlop*2,dp(24));
        private final int switchDistance=Math.max(claimDistance*2,dp(64));
        private final int edgeInset=dp(24);
        private float downX,downY;
        private boolean eligible,horizontal;

        SwipeContent(IntConsumer swipePage){this.swipePage=swipePage;}

        @Override public boolean onInterceptTouchEvent(MotionEvent event){
            switch(event.getActionMasked()){
                case MotionEvent.ACTION_DOWN -> {
                    downX=event.getX();downY=event.getY();
                    eligible=downX>=edgeInset && downX<=getWidth()-edgeInset;
                    horizontal=false;
                }
                case MotionEvent.ACTION_MOVE -> {return claimHorizontal(event);}
                case MotionEvent.ACTION_POINTER_DOWN,MotionEvent.ACTION_CANCEL,MotionEvent.ACTION_UP -> eligible=false;
                default -> { }
            }
            return super.onInterceptTouchEvent(event);
        }

        @Override public boolean onTouchEvent(MotionEvent event){
            switch(event.getActionMasked()){
                case MotionEvent.ACTION_DOWN -> {return eligible || super.onTouchEvent(event);}
                case MotionEvent.ACTION_MOVE -> claimHorizontal(event);
                case MotionEvent.ACTION_UP -> {
                    float dx=event.getX()-downX,dy=event.getY()-downY;
                    boolean switched=eligible && horizontal && Math.abs(dx)>=switchDistance && Math.abs(dx)>Math.abs(dy)*1.5f;
                    eligible=horizontal=false;
                    if(switched){
                        int direction=dx<0?1:-1;
                        swipePage.accept(getLayoutDirection()==View.LAYOUT_DIRECTION_RTL?-direction:direction);
                    }
                }
                case MotionEvent.ACTION_POINTER_DOWN,MotionEvent.ACTION_CANCEL -> eligible=horizontal=false;
                default -> { }
            }
            return true;
        }

        private boolean claimHorizontal(MotionEvent event){
            if(!eligible || event.getPointerCount()!=1)return false;
            if(horizontal)return true;
            float dx=Math.abs(event.getX()-downX),dy=Math.abs(event.getY()-downY);
            if(dy>touchSlop && dy>=dx){eligible=false;return false;}
            horizontal=dx>=claimDistance && dx>dy*1.5f;
            return horizontal;
        }
    }
    private int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
    private int space(int value){return spacing.px(getContext(),value);}
}
