package dev.picbranch;

import android.app.AlertDialog;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Space;
import java.util.ArrayList;
import java.util.List;

/** Measures settings actions together while retaining the buttons supplied by AlertDialog. */
final class SettingsDialogActions extends ViewGroup {
    private final Button reset;
    private final List<Button> actions;
    private final int horizontalGap,rowGap;
    private int actionsWidth,actionsHeight,minimumHeight;
    private boolean separateReset;

    static void apply(Context context,AlertDialog dialog){
        UiSpacing spacing=UiSpacing.get(context);
        View title=frameworkView(dialog,"title_template");
        if(title!=null){
            title.setPaddingRelative(title.getPaddingStart(),spacing.px(context,6),
                    title.getPaddingEnd(),spacing.px(context,2));
        }
        if(frameworkView(dialog,"titleDividerNoCustom") instanceof Space divider && divider.getVisibility()==VISIBLE){
            ViewGroup.LayoutParams params=divider.getLayoutParams();
            params.height=spacing.px(context,3);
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
        this.reset=reset;
        this.actions=actions;
        horizontalGap=spacing.px(context,4);
        // The 48 dp touch targets provide the vertical space in the denser presets.
        boolean roomy=spacing==UiSpacing.ROOMY;
        rowGap=roomy?horizontalGap:0;
        int side=spacing.px(context,8),vertical=roomy?spacing.px(context,2):0;
        setPaddingRelative(side,vertical,side,vertical);
        if(reset!=null)addAction(reset,spacing);
        for(Button action:actions)addAction(action,spacing);
    }

    private void addAction(Button button,UiSpacing spacing){
        Context context=getContext();
        int touch=Math.round(48*context.getResources().getDisplayMetrics().density);
        int side=spacing.px(context,6),vertical=spacing.px(context,2);
        button.setMinWidth(touch);
        button.setMinHeight(touch);
        button.setMinimumWidth(touch);
        button.setMinimumHeight(touch);
        button.setPaddingRelative(side,vertical,side,vertical);
        button.setSingleLine(false);
        button.setEllipsize(null);
        addView(button,new LayoutParams(LayoutParams.WRAP_CONTENT,LayoutParams.WRAP_CONTENT));
    }

    @Override protected void onMeasure(int widthSpec,int heightSpec){
        int width=MeasureSpec.getSize(widthSpec);
        int available=Math.max(0,width-getPaddingLeft()-getPaddingRight());
        measureActions(available,MeasureSpec.AT_MOST);
        if(actionsWidth>available && actions.size()>1){
            int share=Math.max(0,(available-horizontalGap*(actions.size()-1))/actions.size());
            measureActions(share,MeasureSpec.EXACTLY);
        }
        int resetHeight=0;
        separateReset=false;
        if(reset!=null){
            measureButton(reset,available,MeasureSpec.AT_MOST);
            resetHeight=reset.getMeasuredHeight();
            separateReset=!actions.isEmpty() && reset.getMeasuredWidth()+horizontalGap+actionsWidth>available;
        }
        minimumHeight=getPaddingTop()+getPaddingBottom()+(separateReset
                ?resetHeight+rowGap+actionsHeight:Math.max(resetHeight,actionsHeight));
        setMeasuredDimension(resolveSize(width,widthSpec),resolveSize(minimumHeight,heightSpec));
    }

    private void measureActions(int width,int mode){
        actionsWidth=horizontalGap*Math.max(0,actions.size()-1);
        actionsHeight=0;
        for(Button action:actions){
            measureButton(action,width,mode);
            actionsWidth+=action.getMeasuredWidth();
            actionsHeight=Math.max(actionsHeight,action.getMeasuredHeight());
        }
    }

    private static void measureButton(Button button,int width,int mode){
        button.measure(MeasureSpec.makeMeasureSpec(width,mode),MeasureSpec.makeMeasureSpec(0,MeasureSpec.UNSPECIFIED));
    }

    // AlertDialog reserves the footer's minimum height before it measures the scrollable body.
    @Override public int getMinimumHeight(){return minimumHeight;}

    @Override protected void onLayout(boolean changed,int left,int top,int right,int bottom){
        int y=getPaddingTop();
        int height=actionsHeight;
        if(reset!=null){
            int resetHeight=reset.getMeasuredHeight();
            height=Math.max(resetHeight,actionsHeight);
            layoutButton(reset,getPaddingStart(),y+(separateReset?0:(height-resetHeight)/2));
            if(separateReset){
                y+=resetHeight+rowGap;
                height=actionsHeight;
            }
        }
        int x=getWidth()-getPaddingEnd()-actionsWidth;
        for(Button action:actions){
            layoutButton(action,x,y+(height-action.getMeasuredHeight())/2);
            x+=action.getMeasuredWidth()+horizontalGap;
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
