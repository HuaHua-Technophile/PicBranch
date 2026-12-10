package dev.picbranch;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Checkable;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import androidx.core.graphics.ColorUtils;
import java.util.function.IntConsumer;

/** A single choice with one accent plate shared by its touch targets. */
public final class SegmentedChoice extends ViewGroup {
    private static final int TRACK_RADIUS_DP=14,TRACK_GAP_DP=2;
    private final int target,trackInset,trackSide;
    private final int[] preferredWidths;
    private final GradientDrawable track;
    private final ToolbarRim toolbarRim;
    private final SelectionPlate selectionPlate;
    private final boolean touchRipple;
    private int columns=1,selected;
    private boolean singleRow,naturalWidth;

    public SegmentedChoice(Context context,IntConsumer onChoice,View... options){
        this(context,false,onChoice,options);
    }

    SegmentedChoice(Context context,boolean touchRipple,IntConsumer onChoice,View... options){
        super(context);
        this.touchRipple=touchRipple;
        if(options.length<2)throw new IllegalArgumentException("A segmented choice needs at least two options");
        preferredWidths=new int[options.length];
        target=dp(context,ChromeIconButton.TARGET_DP);
        trackInset=dp(context,4);
        trackSide=dp(context,1);
        track=GlassPane.surface(context,TRACK_RADIUS_DP,GlassPane.Layer.CONTROL);
        toolbarRim=toolbarOptions(options)?new ToolbarRim(context):null;
        if(toolbarRim!=null)track.setStroke(0,Color.TRANSPARENT);
        selectionPlate=SelectionPlate.insideTrack(this,trackSide,trackInset,TRACK_RADIUS_DP,TRACK_GAP_DP);
        setWillNotDraw(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        for(int i=0;i<options.length;i++){
            View option=options[i];
            int index=i;
            int start=option.getPaddingStart(),top=option.getPaddingTop();
            int end=option.getPaddingEnd(),bottom=option.getPaddingBottom();
            option.setBackground(touchRipple?selectionPlate.rippleBackground():null);
            option.setPaddingRelative(start,top,end,bottom);
            option.setDefaultFocusHighlightEnabled(false);
            option.setFocusable(true);
            option.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
            option.setOnClickListener(view->{
                if(!isEnabled() || !view.isEnabled() || selected==index){
                    if(view instanceof Checkable checkable)checkable.setChecked(selected==index);
                    return;
                }
                select(index,true);
                onChoice.accept(index);
            });
            option.setAccessibilityDelegate(new View.AccessibilityDelegate(){
                @Override public void onInitializeAccessibilityNodeInfo(View host,AccessibilityNodeInfo info){
                    super.onInitializeAccessibilityNodeInfo(host,info);
                    boolean chosen=index==selected;
                    info.setClassName(RadioButton.class.getName());
                    info.setCheckable(true);
                    info.setChecked(chosen);
                    info.setEnabled(SegmentedChoice.this.isEnabled() && host.isEnabled());
                    info.setCollectionItemInfo(AccessibilityNodeInfo.CollectionItemInfo.obtain(
                            index/columns,1,index%columns,1,false,chosen));
                }
            });
            addView(option,new LayoutParams(LayoutParams.WRAP_CONTENT,LayoutParams.WRAP_CONTENT));
            updateOption(i,i==selected);
        }
    }

    private static boolean toolbarOptions(View[] options){
        for(View option:options)if(!(option instanceof ChromeIconButton))return false;
        return true;
    }

    public View option(int index){return getChildAt(index);}

    public int selectedIndex(){return selected;}

    void singleRow(){singleRow=true;requestLayout();}

    /**
     * Report the natural width of a single row so the wrapping strip scrolls sideways instead of
     * squeezing every segment below its label.
     */
    void naturalWidth(){naturalWidth=true;requestLayout();}

    float toolbarSelectionPosition(){return selectionPlate.position(option(0),option(1),selected);}

    void drawToolbarSelection(int from,float position,float progress){
        if(!(option(from) instanceof ChromeIconButton previous) || !(option(selected) instanceof ChromeIconButton current))return;
        selectionPlate.handoff(option(0),option(1),position,current,progress);
        if(previous==current)return;
        int accent=Appearance.color(getContext(),R.color.pb_accent),text=Appearance.color(getContext(),R.color.pb_text);
        previous.segmentTint(ColorUtils.blendARGB(accent,text,progress));
        current.segmentTint(ColorUtils.blendARGB(text,accent,progress));
    }

    /** Reflect the owning screen's state without dispatching a user action. */
    public void select(int index,boolean animate){
        if(index<0 || index>=getChildCount())throw new IndexOutOfBoundsException(String.valueOf(index));
        if(selected==index)return;
        updateOption(selected,false);
        selected=index;
        updateOption(selected,true);
        selectionPlate.select(option(index),animate);
    }

    private void updateOption(int index,boolean chosen){
        View view=option(index);
        view.setSelected(chosen);
        if(view instanceof Checkable checkable)checkable.setChecked(chosen);
        if(view instanceof ChromeIconButton icon)icon.styleSegment(chosen?R.color.pb_accent:R.color.pb_text);
    }

    @Override protected void onMeasure(int widthSpec,int heightSpec){
        int count=getChildCount();
        int preferred=0;
        for(int i=0;i<count;i++){
            View child=getChildAt(i);
            int natural=target;
            if(!(child instanceof ChromeIconButton)){
                if(child instanceof android.widget.TextView label && label.getTag(R.id.pb_centered_label_padding)!=null)
                    natural=Math.max(target,SettingsIcons.naturalWidth(label));
                else{
                    child.measure(0,0);
                    natural=Math.max(target,child.getMeasuredWidth());
                }
            }
            preferredWidths[i]=natural;
            preferred+=natural;
        }
        int width=resolveSize(preferred,widthSpec);
        if(singleRow && naturalWidth)width=Math.max(width,preferred);
        columns=singleRow?count:Math.max(1,Math.min(count,width/target));
        int height=0;
        for(int start=0;start<count;start+=columns){
            int cells=Math.min(columns,count-start),rowHeight=target;
            int remaining=width;
            for(int cell=0;cell<cells;cell++)remaining-=preferredWidths[start+cell];
            for(int cell=0;cell<cells;cell++){
                View child=getChildAt(start+cell);
                int cellWidth=remaining>=0?preferredWidths[start+cell]+cellShare(remaining,cell,cells)
                        :cellShare(width,cell,cells);
                if(child instanceof ChromeIconButton icon)icon.fitSlot(cellWidth);
                child.measure(exact(cellWidth),0);
                rowHeight=Math.max(rowHeight,child.getMeasuredHeight());
            }
            for(int cell=0;cell<cells;cell++){
                View child=getChildAt(start+cell);
                if(child.getMeasuredHeight()!=rowHeight)
                    child.measure(exact(child.getMeasuredWidth()),exact(rowHeight));
            }
            height+=rowHeight;
        }
        setMeasuredDimension(width,resolveSize(height,heightSpec));
    }

    @Override protected void onLayout(boolean changed,int left,int top,int right,int bottom){
        int width=getWidth(),y=0;
        boolean rtl=getLayoutDirection()==LAYOUT_DIRECTION_RTL;
        for(int start=0;start<getChildCount();start+=columns){
            int cells=Math.min(columns,getChildCount()-start);
            int height=getChildAt(start).getMeasuredHeight();
            int low=0;
            for(int cell=0;cell<cells;cell++){
                View option=getChildAt(start+cell);
                int high=low+option.getMeasuredWidth();
                option.layout(rtl?width-high:low,y,rtl?width-low:high,y+height);
                low=high;
            }
            y+=height;
        }
        selectionPlate.layout(option(selected));
    }

    @Override protected void onSizeChanged(int width,int height,int oldWidth,int oldHeight){
        super.onSizeChanged(width,height,oldWidth,oldHeight);
        track.setBounds(trackSide,trackInset,width-trackSide,height-trackInset);
        if(toolbarRim!=null)toolbarRim.resize(trackSide,trackInset,width-trackSide,height-trackInset,track.getCornerRadius());
    }

    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        if(track.getBounds().isEmpty())return;
        track.draw(canvas);
        if(toolbarRim!=null)toolbarRim.draw(canvas);
        View active=option(selected);
        selectionPlate.draw(canvas,!touchRipple && isEnabled() && active.isEnabled()
                && active.getVisibility()==VISIBLE && active.isPressed());
        for(int i=0;i<getChildCount();i++){
            View child=option(i);
            if(isEnabled() && child.isEnabled() && child.isFocused() && !isInTouchMode())
                selectionPlate.drawFocus(canvas,child);
        }
    }

    @Override public void childDrawableStateChanged(View child){
        super.childDrawableStateChanged(child);
        invalidate();
    }

    @Override protected void onDetachedFromWindow(){
        selectionPlate.detach();
        super.onDetachedFromWindow();
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName(RadioGroup.class.getName());
        info.setCollectionInfo(AccessibilityNodeInfo.CollectionInfo.obtain(
                (getChildCount()+columns-1)/columns,columns,false,AccessibilityNodeInfo.CollectionInfo.SELECTION_MODE_SINGLE));
    }

    private static int cellShare(int width,int cell,int count){return width*(cell+1)/count-width*cell/count;}
    private static int dp(Context context,int value){return Math.round(value*context.getResources().getDisplayMetrics().density);}
    private static int exact(int size){return MeasureSpec.makeMeasureSpec(size,MeasureSpec.EXACTLY);}

    private static final class ToolbarRim {
        private final Paint border=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint highlight=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF borderBounds=new RectF(),highlightBounds=new RectF();
        private final float density,highlightInset;
        private final int highlightTint;
        private float borderCorner,highlightCorner;

        ToolbarRim(Context context){
            density=context.getResources().getDisplayMetrics().density;
            boolean light=Appearance.light(context);
            int ink=Appearance.color(context,R.color.pb_secondary);
            border.setStyle(Paint.Style.STROKE);
            border.setStrokeWidth(.55f*density);
            border.setColor(ColorUtils.setAlphaComponent(ink,light?104:120));
            highlight.setStyle(Paint.Style.STROKE);
            highlight.setStrokeWidth(.65f*density);
            highlightInset=1.3f*density;
            highlightTint=ColorUtils.setAlphaComponent(Color.WHITE,light?170:92);
        }

        void resize(int left,int top,int right,int bottom,float radius){
            float borderInset=border.getStrokeWidth()/2f;
            borderBounds.set(left,top,right,bottom);
            borderBounds.inset(borderInset,borderInset);
            borderCorner=Math.max(0,radius-borderInset);
            highlightBounds.set(left,top,right,bottom);
            highlightBounds.inset(highlightInset,highlightInset);
            highlightCorner=Math.max(0,radius-highlightInset);
            // The reflection fades down the sides before it can produce another outline.
            highlight.setShader(new LinearGradient(0,highlightBounds.top,0,highlightBounds.top+11*density,
                    highlightTint,0x00ffffff,Shader.TileMode.CLAMP));
        }

        void draw(Canvas canvas){
            if(!borderBounds.isEmpty())canvas.drawRoundRect(borderBounds,borderCorner,borderCorner,border);
            if(!highlightBounds.isEmpty())canvas.drawRoundRect(highlightBounds,highlightCorner,highlightCorner,highlight);
        }
    }
}
