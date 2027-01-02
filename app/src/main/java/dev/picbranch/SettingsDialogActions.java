package dev.picbranch;

import android.app.AlertDialog;
import android.content.Context;
import android.text.Layout;
import android.text.TextPaint;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Space;
import java.util.ArrayList;
import java.util.List;

/** Fits native dialog buttons in one row and fades labels that exceed their slots. */
final class SettingsDialogActions extends ViewGroup {
    private record Action(Button button,float letterSpacing,int textAlignment) {}

    private static final float TIGHTER_LETTER_SPACING=.05f;
    private final List<Action> actions=new ArrayList<>(3);
    private final boolean hasReset;
    private final int[] normalLabels,compactLabels,preferred;
    private final int touch,side,compactSide,gap,buttonSide,fade;
    private final TextPaint measuringPaint=new TextPaint();
    private int rowInset,rowGap,rowWidth,minimumHeight;

    static void apply(Context context,AlertDialog dialog){
        UiSpacing spacing=UiSpacing.get(context);
        View title=frameworkView(dialog,"title_template");
        if(title!=null){
            title.setPaddingRelative(title.getPaddingStart(),spacing.px(context,4),
                    title.getPaddingEnd(),spacing.px(context,1));
        }
        if(frameworkView(dialog,"titleDividerNoCustom") instanceof Space divider && divider.getVisibility()==VISIBLE){
            ViewGroup.LayoutParams params=divider.getLayoutParams();
            params.height=spacing.px(context,2);
            divider.setLayoutParams(params);
        }

        Button reset=shown(dialog.getButton(AlertDialog.BUTTON_NEUTRAL));
        List<Button> actions=new ArrayList<>(2);
        Button cancel=shown(dialog.getButton(AlertDialog.BUTTON_NEGATIVE));
        Button confirm=shown(dialog.getButton(AlertDialog.BUTTON_POSITIVE));
        if(cancel!=null)actions.add(cancel);
        if(confirm!=null)actions.add(confirm);
        Button first=reset!=null?reset:actions.isEmpty()?null:actions.get(0);
        if(first==null || !(first.getParent() instanceof ViewGroup original)
                || original instanceof SettingsDialogActions || !(original.getParent() instanceof ViewGroup parent))return;
        for(Button action:actions)if(action.getParent()!=original)return;

        View focused=original.findFocus();
        int index=parent.indexOfChild(original);
        ViewGroup.LayoutParams position=original.getLayoutParams();
        int id=original.getId();
        if(reset!=null)original.removeView(reset);
        for(Button action:actions)original.removeView(action);
        parent.removeViewAt(index);
        SettingsDialogActions replacement=new SettingsDialogActions(context,spacing,reset,actions);
        if(id!=View.NO_ID)replacement.setId(id);
        replacement.setLayoutDirection(original.getLayoutDirection());
        parent.addView(replacement,index,position);
        if(focused!=null && focused.getParent()==replacement)focused.requestFocus();
    }

    private SettingsDialogActions(Context context,UiSpacing spacing,Button reset,List<Button> actions){
        super(context);
        hasReset=reset!=null;
        float density=context.getResources().getDisplayMetrics().density;
        touch=Math.round(48*density);
        fade=Math.round(12*density);
        side=spacing.px(context,8);
        compactSide=spacing.px(context,3);
        gap=spacing.px(context,4);
        buttonSide=spacing.px(context,6);
        if(reset!=null)addAction(reset);
        for(Button action:actions)addAction(action);
        int count=this.actions.size();
        normalLabels=new int[count];
        compactLabels=new int[count];
        preferred=new int[count];
    }

    private void addAction(Button button){
        button.setMinWidth(touch);
        button.setMinHeight(touch);
        button.setMinimumWidth(touch);
        button.setMinimumHeight(touch);
        button.setSingleLine(true);
        button.setEllipsize(null);
        actions.add(new Action(button,button.getLetterSpacing(),button.getTextAlignment()));
        addView(button,new LayoutParams(LayoutParams.WRAP_CONTENT,LayoutParams.WRAP_CONTENT));
    }

    @Override protected void onMeasure(int widthSpec,int heightSpec){
        int count=actions.size();
        int total=measureLabels(normalLabels,buttonSide,false);
        int desired=total+2*side+(count-1)*gap;
        int width=MeasureSpec.getMode(widthSpec)==MeasureSpec.UNSPECIFIED?desired:MeasureSpec.getSize(widthSpec);
        boolean compact=width<desired;
        rowInset=compact?Math.min(compactSide,Math.max(0,(width-count*touch)/2)):side;
        rowGap=compact?0:gap;
        int inset=compact?compactSide:buttonSide;
        int available=width-2*rowInset-(count-1)*rowGap;
        if(compact)total=measureLabels(normalLabels,inset,false);
        boolean tighten=total>available;
        if(tighten)total=measureLabels(compactLabels,inset,true);

        int remaining=available,extraWanted=total-count*touch;
        rowWidth=(count-1)*rowGap;
        minimumHeight=0;
        for(int i=0;i<count;i++){
            int childrenLeft=count-i;
            int wanted=preferred[i]-touch;
            int slot=preferred[i];
            if(total>available){
                if(available<count*touch)slot=remaining/childrenLeft;
                else if(extraWanted>0)slot=touch+(int)((long)(remaining-childrenLeft*touch)*wanted/extraWanted);
            }
            int buttonInset=Math.min(inset,slot/4);
            boolean compactText=tighten && normalLabels[i]+2*buttonInset>slot;
            boolean overflows=(compactText?compactLabels[i]:normalLabels[i])+2*buttonInset>slot;
            Action action=actions.get(i);
            measureAction(action,slot,buttonInset,compactText,overflows);
            rowWidth+=slot;
            minimumHeight=Math.max(minimumHeight,action.button().getMeasuredHeight());
            remaining-=slot;
            extraWanted-=wanted;
        }
        setMeasuredDimension(width,resolveSize(minimumHeight,heightSpec));
    }

    private int measureLabels(int[] labels,int inset,boolean tighten){
        int width=0;
        for(int i=0;i<actions.size();i++){
            Action action=actions.get(i);
            Button button=action.button();
            measuringPaint.set(button.getPaint());
            measuringPaint.setLetterSpacing(letterSpacing(action,tighten));
            CharSequence label=button.getText();
            var transformation=button.getTransformationMethod();
            if(transformation!=null)label=transformation.getTransformation(label,button);
            int iconInsets=button.getCompoundPaddingLeft()+button.getCompoundPaddingRight()
                    -button.getPaddingLeft()-button.getPaddingRight();
            labels[i]=(int)Math.ceil(Layout.getDesiredWidth(label,measuringPaint))+iconInsets;
            preferred[i]=Math.max(touch,labels[i]+2*inset);
            width+=preferred[i];
        }
        return width;
    }

    private static float letterSpacing(Action action,boolean tighten){
        return action.letterSpacing()-(tighten?TIGHTER_LETTER_SPACING:0f);
    }

    private void measureAction(Action action,int width,int inset,boolean tighten,boolean overflows){
        Button button=action.button();
        if(button.getPaddingStart()!=inset || button.getPaddingEnd()!=inset
                || button.getPaddingTop()!=0 || button.getPaddingBottom()!=0)button.setPaddingRelative(inset,0,inset,0);
        float spacing=letterSpacing(action,tighten);
        if(button.getLetterSpacing()!=spacing)button.setLetterSpacing(spacing);
        int alignment=overflows?View.TEXT_ALIGNMENT_TEXT_START:action.textAlignment();
        if(button.getTextAlignment()!=alignment)button.setTextAlignment(alignment);
        if(button.isHorizontalFadingEdgeEnabled()!=overflows)button.setHorizontalFadingEdgeEnabled(overflows);
        if(overflows){
            int length=Math.min(fade,Math.max(1,(width-2*inset)/4));
            if(button.getHorizontalFadingEdgeLength()!=length)button.setFadingEdgeLength(length);
        }
        button.measure(MeasureSpec.makeMeasureSpec(width,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(0,MeasureSpec.UNSPECIFIED));
    }

    // AlertDialog reserves the footer's minimum height before it measures the scrollable body.
    @Override public int getMinimumHeight(){return minimumHeight;}

    @Override protected void onLayout(boolean changed,int left,int top,int right,int bottom){
        int endStart=getWidth()-rowInset-rowWidth;
        for(int i=0;i<actions.size();i++){
            Button button=actions.get(i).button();
            int x=i==0 && hasReset?rowInset:endStart;
            layoutButton(button,x,(getHeight()-button.getMeasuredHeight())/2);
            endStart+=button.getMeasuredWidth()+rowGap;
        }
    }

    private void layoutButton(Button button,int start,int top){
        int width=button.getMeasuredWidth();
        int left=getLayoutDirection()==View.LAYOUT_DIRECTION_RTL?getWidth()-start-width:start;
        button.layout(left,top,left+width,top+button.getMeasuredHeight());
    }

    private static Button shown(Button value){return value!=null && value.getVisibility()==View.VISIBLE?value:null;}

    private static View frameworkView(AlertDialog dialog,String name){
        int id=dialog.getContext().getResources().getIdentifier(name,"id","android");
        return id==0?null:dialog.findViewById(id);
    }
}
