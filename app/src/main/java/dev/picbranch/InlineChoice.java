package dev.picbranch;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

/** A small set of directly visible single choices that wraps to fit the available space. */
public final class InlineChoice {
    private InlineChoice() {}

    public static RadioGroup add(LinearLayout body,String title,String[] labels,int selected,IntConsumer change){
        return add(body,title,labels,selected,null,change);
    }

    public static RadioGroup add(LinearLayout body,String title,String[] labels,int selected,
                                 IntFunction<Drawable> previews,IntConsumer change){
        if(title!=null)DisplayChoiceRow.heading(body,title);
        Context context=body.getContext();
        ChoiceGrid group=new ChoiceGrid(context);
        int[] ids=new int[labels.length];
        for(int i=0;i<labels.length;i++){
            RadioButton option=DisplayChoiceRow.choice(context,true);
            ids[i]=View.generateViewId();
            option.setId(ids[i]);
            option.setText(labels[i]);
            if(title!=null)option.setContentDescription(title+"，"+labels[i]);
            option.setPadding(dp(context,6),dp(context,5),dp(context,6),dp(context,5));
            if(previews!=null){
                option.setCompoundDrawablePadding(dp(context,4));
                option.setCompoundDrawablesWithIntrinsicBounds(null,previews.apply(i),null,null);
            }
            option.setAccessibilityDelegate(group.cellAccessibility);
            group.addView(option,new RadioGroup.LayoutParams(-2,-2));
        }
        if(selected>=0 && selected<ids.length)group.check(ids[selected]);
        if(change!=null)group.setOnCheckedChangeListener((view,id)->{
            for(int i=0;i<ids.length;i++)if(ids[i]==id){change.accept(i);return;}
        });
        body.addView(group,-1,-2);
        return group;
    }

    private static final class ChoiceGrid extends RadioGroup {
        private final int gap,target;
        private int columns=1;
        private int cellWidth;
        private final View.AccessibilityDelegate cellAccessibility=new View.AccessibilityDelegate(){
            @Override public void onInitializeAccessibilityNodeInfo(View host,AccessibilityNodeInfo info){
                super.onInitializeAccessibilityNodeInfo(host,info);
                int index=indexOfChild(host);
                if(index>=0)info.setCollectionItemInfo(AccessibilityNodeInfo.CollectionItemInfo.obtain(
                        index/columns,1,index%columns,1,false,((RadioButton)host).isChecked()));
            }
        };

        ChoiceGrid(Context context){
            super(context);
            gap=dp(context,6);
            target=dp(context,48);
        }

        @Override protected void onMeasure(int widthSpec,int heightSpec){
            int width=MeasureSpec.getSize(widthSpec);
            int count=getChildCount();
            int preferred=target;
            for(int i=0;i<count;i++){
                RadioButton option=(RadioButton)getChildAt(i);
                Drawable image=option.getCompoundDrawables()[1];
                int content=(int)Math.ceil(option.getPaint().measureText(option.getText().toString()));
                if(image!=null)content=Math.max(content,image.getIntrinsicWidth());
                preferred=Math.max(preferred,content+option.getPaddingLeft()+option.getPaddingRight());
            }
            columns=Math.max(1,Math.min(count,(width+gap)/(preferred+gap)));
            if(count==4 && columns==3)columns=2;
            if(count>4)columns=Math.min(columns,3);
            cellWidth=Math.max(0,(width-(columns-1)*gap)/columns);
            int total=0;
            for(int start=0;start<count;start+=columns){
                int end=Math.min(start+columns,count),height=target;
                for(int i=start;i<end;i++){
                    View child=getChildAt(i);
                    child.measure(exact(cellWidth),MeasureSpec.makeMeasureSpec(0,MeasureSpec.UNSPECIFIED));
                    height=Math.max(height,child.getMeasuredHeight());
                }
                for(int i=start;i<end;i++){
                    View child=getChildAt(i);
                    if(child.getMeasuredHeight()!=height)child.measure(exact(cellWidth),exact(height));
                }
                total+=height+(start==0?0:gap);
            }
            setMeasuredDimension(width,resolveSize(total,heightSpec));
        }

        @Override protected void onLayout(boolean changed,int left,int top,int right,int bottom){
            int y=0;
            boolean rtl=getLayoutDirection()==LAYOUT_DIRECTION_RTL;
            for(int i=0;i<getChildCount();i++){
                View child=getChildAt(i);
                int x=(i%columns)*(cellWidth+gap),h=child.getMeasuredHeight();
                if(rtl)x=getWidth()-x-cellWidth;
                child.layout(x,y,x+cellWidth,y+h);
                if((i+1)%columns==0)y+=h+gap;
            }
        }

        @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){
            super.onInitializeAccessibilityNodeInfo(info);
            int rows=(getChildCount()+columns-1)/columns;
            info.setCollectionInfo(AccessibilityNodeInfo.CollectionInfo.obtain(rows,columns,false,
                    AccessibilityNodeInfo.CollectionInfo.SELECTION_MODE_SINGLE));
        }

        private static int exact(int size){return MeasureSpec.makeMeasureSpec(size,MeasureSpec.EXACTLY);}
    }

    private static int dp(Context context,int value){
        return Math.round(context.getResources().getDisplayMetrics().density*value);
    }
}
