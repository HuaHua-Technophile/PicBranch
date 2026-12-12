package dev.picbranch;

import android.app.Activity;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import java.util.List;
import java.util.function.IntConsumer;

/** Shared library background and glass chrome for the tabs and the reader's settings entry. */
final class LibraryFrame extends FrameLayout {
    static final int CONTENT_GUTTER_DP=12;
    private static final int MARK_DP=25;
    final FrameLayout content,chrome;
    final GlassPane header;
    final LinearLayout actions;
    private final GlassPane.Scene scene;
    private final ImageView mark;
    private final EffectText title;
    private final UiSpacing spacing;
    private ChromeIconButton selectionEntry;
    private FrameLayout selectionRow;
    private boolean selectionEntryVisible;
    private boolean contextual;
    private boolean fullWidthContent;
    private boolean albumPage;

    LibraryFrame(Activity host,String heading) {
        this(host,heading,null);
    }

    LibraryFrame(Activity host,String heading,IntConsumer swipePage) {
        super(host);
        spacing=UiSpacing.get(host);
        setBackgroundColor(Appearance.color(host,R.color.pb_background));
        ViewCompat.setOnApplyWindowInsetsListener(this,(v,in)->{
            Insets safe=in.getInsets(WindowInsetsCompat.Type.systemBars()|WindowInsetsCompat.Type.displayCutout());
            int bottom=Math.max(safe.bottom,in.getInsets(WindowInsetsCompat.Type.ime()).bottom);
            v.setPadding(safe.left,safe.top,safe.right,bottom);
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

        header=new GlassPane(host,FloatingToolbar.RADIUS_DP);
        header.backdrop(scene);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setMinimumHeight(dp(48));
        header.setPadding(space(9),0,space(6),0);
        header.setElevation(dp(2));
        actions=new ActionStrip(host);
        header.addView(actions,-1,-2);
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
        title.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams brand=new LinearLayout.LayoutParams(0,-2,1);
        actions.addView(title,brand);
        ViewCompat.setAccessibilityHeading(title,true);
        LayoutParams top=new LayoutParams(-1,-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL);
        top.topMargin=headerOffset();
        chrome.addView(header,top);
    }

    void title(String heading,boolean albumPage){
        this.albumPage=albumPage;
        title.setText(heading);
        actions.requestLayout();
    }

    void contextual(boolean value){
        contextual=value;
        actions.requestLayout();
    }

    void selectionEntry(ChromeIconButton button){
        selectionEntry=button;
        selectionRow=new FrameLayout(getContext());
        selectionRow.setVisibility(GONE);
        header.setOrientation(LinearLayout.VERTICAL);
        header.addView(selectionRow,-1,-2);
        actions.addView(button,dp(ChromeIconButton.TARGET_DP),dp(ChromeIconButton.TARGET_DP));
        button.setVisibility(GONE);
    }

    void showSelectionEntry(boolean visible){
        selectionEntryVisible=visible;
        selectionEntry.setVisibility(visible?VISIBLE:GONE);
        selectionRow.setVisibility(visible && selectionEntry.getParent()==selectionRow?VISIBLE:GONE);
    }

    void contentFullWidth(boolean fullWidth){
        if(fullWidthContent==fullWidth)return;
        fullWidthContent=fullWidth;
        int gutter=fullWidth?0:space(CONTENT_GUTTER_DP);
        content.setPadding(gutter,0,gutter,0);
    }
    private void updateBrand(int available){
        float captionWidth=title.getPaint().measureText(title.getText().toString())+space(3);
        boolean showMark=!contextual && (albumPage?available>=dp(MARK_DP):
                getResources().getConfiguration().screenWidthDp>=350 && available>=captionWidth+dp(MARK_DP)+space(8));
        int titleSpace=available-(showMark?dp(MARK_DP)+space(8):0);
        boolean showTitle=!contextual && titleSpace>=Math.min(dp(26),captionWidth);
        title.setVisibility(contextual?GONE:showTitle?VISIBLE:INVISIBLE);
        mark.setVisibility(showMark?VISIBLE:GONE);
        LinearLayout.LayoutParams brand=(LinearLayout.LayoutParams)title.getLayoutParams();
        int gap=showMark&&showTitle?space(8):0;
        if(brand.getMarginStart()!=gap){
            brand.setMarginStart(gap);
            title.setLayoutParams(brand);
        }
    }

    List<View> branding(){return List.of(mark,title);}
    void addDock(HomeNavigation dock){
        LayoutParams bottom=new LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        bottom.setMargins(space(4),0,space(4),space(8));
        dock.backdrop(scene);
        chrome.addView(dock,bottom);
    }
    private int headerOffset(){return space(4);}

    int topInset(){return headerOffset()+Math.max(dp(48),header.getHeight())+space(12);}

    int bottomInset(HomeNavigation dock){return Math.max(dock.minimumDockHeight(),dock.getHeight())+space(13);}

    @Override protected void onMeasure(int widthSpec,int heightSpec){
        int available=Math.max(0,MeasureSpec.getSize(widthSpec)-getPaddingLeft()-getPaddingRight());
        int floatingGutter=FloatingToolbar.gutter(this,available,spacing);
        if(chrome.getPaddingLeft()!=floatingGutter)chrome.setPadding(floatingGutter,0,floatingGutter,0);
        FloatingToolbar.insetActions(header,available,spacing);
        int toolbarWidth=FloatingToolbar.width(this,available,floatingGutter);
        header.getLayoutParams().width=toolbarWidth;
        if(selectionEntryVisible)
            placeSelectionEntry(toolbarWidth-header.getPaddingLeft()-header.getPaddingRight());
        super.onMeasure(widthSpec,heightSpec);
    }

    private void placeSelectionEntry(int available){
        int target=dp(ChromeIconButton.TARGET_DP);
        // Keep the existing toolbar slots at their fitted widths on both album tabs.
        int search=FloatingToolbar.searchWidth(available,target);
        int wide=8*target+6*space(3)+search;
        boolean separate=!contextual && available<wide;
        ViewGroup destination=separate?selectionRow:actions;
        boolean restoreFocus=selectionEntry.hasFocus() && !isInTouchMode();
        selectionRow.setVisibility(separate?VISIBLE:GONE);
        if(selectionEntry.getParent()!=destination){
            ((ViewGroup)selectionEntry.getParent()).removeView(selectionEntry);
            selectionEntry.fitSlot(target);
            if(separate)selectionRow.addView(selectionEntry,new FrameLayout.LayoutParams(target,target,Gravity.END));
            else actions.addView(selectionEntry,target,target);
            if(restoreFocus)selectionEntry.requestFocus();
        }
    }

    /** Keeps every action in a single fitted row, with the remaining width used for the title. */
    private final class ActionStrip extends LinearLayout {
        private final int target=dp(ChromeIconButton.TARGET_DP);

        ActionStrip(Activity host){
            super(host);
            setGravity(Gravity.CENTER_VERTICAL);
        }

        @Override protected void onMeasure(int widthSpec,int heightSpec){
            int available=MeasureSpec.getSize(widthSpec);
            updateBrand(contextual?0:fitActions(available));
            super.onMeasure(widthSpec,heightSpec);
        }

        private int fitActions(int available){
            int count=0,slots=0,searchWidth=0;
            for(int i=0;i<getChildCount();i++){
                View child=getChildAt(i);
                if(!isAction(child))continue;
                count++;
                if(child.getId()==R.id.pb_toolbar_search)searchWidth=FloatingToolbar.searchWidth(available,target);
                else slots+=FloatingToolbar.span(child);
            }
            int gaps=Math.max(0,count-1);
            int room=available-searchWidth;
            int gap=FloatingToolbar.gap(room,target*slots,gaps,albumPage?space(3):0);
            int width=Math.min(slots*target,room-gaps*gap);
            int used=0;
            for(int i=0;i<getChildCount();i++){
                View child=getChildAt(i);
                if(!isAction(child))continue;
                var params=(LinearLayout.LayoutParams)child.getLayoutParams();
                params.setMarginStart(used==0?0:gap);
                // The strip adjusts these margins during measure, after the child resolved its direction.
                params.resolveLayoutDirection(getLayoutDirection());
                if(child.getId()==R.id.pb_toolbar_search)params.width=searchWidth;
                else{
                    int next=used+FloatingToolbar.span(child);
                    params.width=width*next/slots-width*used/slots;
                    used=next;
                }
                if(child instanceof ChromeIconButton icon)icon.fitSlot(params.width);
            }
            return room-width-gaps*gap;
        }

        private boolean isAction(View view){
            return view.getVisibility()!=GONE && (view instanceof ChromeIconButton || view instanceof SegmentedChoice);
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
