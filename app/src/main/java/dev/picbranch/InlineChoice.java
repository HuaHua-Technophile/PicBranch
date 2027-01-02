package dev.picbranch;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import java.util.Arrays;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.Supplier;

/** Directly visible single choices with a wrapped layout or a single horizontal strip. */
public final class InlineChoice {
    private InlineChoice() {}
    private enum Layout { GRID, COMPACT_GRID, PALETTE, STRIP }

    public static RadioGroup add(LinearLayout body,String title,String[] labels,int selected,IntConsumer change){
        return add(body,title,labels,selected,null,change);
    }

    public static RadioGroup add(LinearLayout body,String title,String[] labels,int selected,
                                 IntFunction<Drawable> previews,IntConsumer change){
        return add(body,title,labels,selected,previews,change,Layout.GRID,null);
    }

    static RadioGroup addCompactGrid(LinearLayout body,String title,String[] labels,int selected){
        return add(body,title,labels,selected,null,null,Layout.COMPACT_GRID,null);
    }

    static RadioGroup addPalette(LinearLayout body,String[] labels,int selected,IntFunction<Drawable> swatches){
        return add(body,null,labels,selected,swatches,null,Layout.PALETTE,null);
    }

    public static RadioGroup addHorizontal(LinearLayout body,String title,String[] labels,int selected,
                                           IntFunction<Drawable> icons,IntConsumer change){
        return add(body,title,labels,selected,icons,change,Layout.STRIP,null);
    }

    static RadioGroup addHorizontal(LinearLayout body,String title,String[] labels,int selected,View action){
        return add(body,title,labels,selected,null,null,Layout.STRIP,action);
    }

    static RadioButton segment(Context context,String label){
        RadioButton option=new RadioButton(context);
        option.setButtonDrawable((Drawable)null);
        option.setText(label);
        int accent=Appearance.color(context,R.color.pb_accent);
        option.setTextColor(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},
                new int[]{android.R.attr.state_pressed},new int[0]},
                new int[]{accent,accent,Appearance.color(context,R.color.pb_text)}));
        option.setTextSize(13);
        option.setGravity(Gravity.CENTER);
        option.setMinWidth(0);
        option.setMinimumWidth(0);
        int side=UiSpacing.pxFor(context,6),vertical=UiSpacing.pxFor(context,4);
        option.setPaddingRelative(side,vertical,side,vertical);
        return option;
    }

    static SegmentedChoice addSegmentedStrip(LinearLayout body,String title,String[] labels,int selected,IntConsumer change){
        return addSegmentedStrip(body,title,labels,selected,null,change);
    }

    /** A single row of segments; {@code icons} holds one resource per label, 0 for none. */
    static SegmentedChoice addSegmentedStrip(LinearLayout body,String title,String[] labels,int selected,
                                             int[] icons,IntConsumer change){
        Context context=body.getContext();
        RadioButton[] options=new RadioButton[labels.length];
        for(int i=0;i<labels.length;i++){
            RadioButton option=segment(context,labels[i]);
            option.setSingleLine(true);
            // The icon is decoration only: the label keeps the semantics and the spoken name.
            if(icons!=null && i<icons.length && icons[i]!=0)SettingsIcons.compactCenteredAction(option,icons[i]);
            option.setContentDescription(AppLanguage.text(R.string.pb_settings_control_desc,title,labels[i]));
            options[i]=option;
        }
        SegmentedChoice group=new SegmentedChoice(context,change,options);
        group.singleRow();
        group.naturalWidth();
        group.select(selected,false);
        addStrip(body,title,group,null,()->group.option(group.selectedIndex()));
        return group;
    }

    private static RadioGroup add(LinearLayout body,String title,String[] labels,int selected,
                                  IntFunction<Drawable> previews,IntConsumer change,Layout layout,View action){
        return add(body,title,labels,selected,previews,change,layout,action,0);
    }

    static RadioGroup addIllustrated(LinearLayout body,String title,int icon,String[] labels,int selected,
                                     IntFunction<Drawable> previews,IntConsumer change){
        return add(body,title,labels,selected,previews,change,Layout.GRID,null,icon);
    }

    private static RadioGroup add(LinearLayout body,String title,String[] labels,int selected,
                                  IntFunction<Drawable> previews,IntConsumer change,Layout layout,View action,int icon){
        boolean singleRow=layout==Layout.STRIP;
        if(title!=null && !singleRow)DisplayChoiceRow.heading(body,title,icon);
        Context context=body.getContext();
        ChoiceGrid group=new ChoiceGrid(context,layout);
        int horizontal=UiSpacing.pxFor(context,layout==Layout.COMPACT_GRID?2:action!=null?3:6);
        int vertical=UiSpacing.pxFor(context,5);
        int[] ids=new int[labels.length];
        for(int i=0;i<labels.length;i++){
            RadioButton option=DisplayChoiceRow.animatedChoice(context,true);
            ids[i]=View.generateViewId();
            option.setId(ids[i]);
            option.setText(labels[i]);
            if(singleRow)option.setSingleLine(true);
            if(title!=null)option.setContentDescription(AppLanguage.text(R.string.pb_settings_control_desc,title,labels[i]));
            option.setPadding(horizontal,vertical,horizontal,vertical);
            if(previews!=null){
                option.setCompoundDrawablePadding(UiSpacing.pxFor(context,4));
                Drawable preview=previews.apply(i);
                if(singleRow)option.setCompoundDrawablesRelativeWithIntrinsicBounds(preview,null,null,null);
                else option.setCompoundDrawablesWithIntrinsicBounds(null,preview,null,null);
            }
            option.setAccessibilityDelegate(group.cellAccessibility);
            group.addView(option,new RadioGroup.LayoutParams(-2,-2));
        }
        if(selected>=0 && selected<ids.length)group.check(ids[selected]);
        if(change!=null)group.setOnCheckedChangeListener((view,id)->{
            for(int i=0;i<ids.length;i++)if(ids[i]==id){change.accept(i);return;}
        });
        if(singleRow)addStrip(body,title,group,action,()->group.findViewById(group.getCheckedRadioButtonId()));
        else body.addView(group,-1,-2);
        return group;
    }

    private static void addStrip(LinearLayout body,String title,View group,View action,Supplier<View> selection){
        Context context=body.getContext();
        LinearLayout strip=new LinearLayout(context);
        strip.setOrientation(LinearLayout.HORIZONTAL);
        strip.setGravity(Gravity.CENTER_VERTICAL);
        if(title!=null){
            TextView heading=DisplayChoiceRow.heading(strip,title);
            heading.setSingleLine(true);
            heading.setPadding(0,0,0,0);
            ((LinearLayout.LayoutParams)heading.getLayoutParams()).setMarginEnd(UiSpacing.pxFor(context,8));
        }
        strip.addView(group,new LinearLayout.LayoutParams(0,-2,1));
        HorizontalScrollView scroll=new HorizontalScrollView(context);
        scroll.setFillViewport(true);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.addView(strip,-2,-2);
        scroll.addOnLayoutChangeListener((view,left,top,right,bottom,oldLeft,oldTop,oldRight,oldBottom)->{
            // A narrower split-screen viewport can hide the selected value after rotation or resize.
            if(scroll.getWidth()==0 || right-left==oldRight-oldLeft)return;
            View selected=selection.get();
            if(selected!=null){
                int offset=Math.min(group.getLeft()+selected.getLeft(),
                        Math.max(scroll.getScrollX(),group.getLeft()+selected.getRight()-scroll.getWidth()));
                scroll.scrollTo(offset,0);
            }
        });
        if(action==null){
            body.addView(scroll,-1,-2);
        }else{
            LinearLayout row=new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.addView(scroll,new LinearLayout.LayoutParams(0,-2,1));
            LinearLayout.LayoutParams position=new LinearLayout.LayoutParams(-2,-2);
            position.setMarginStart(UiSpacing.pxFor(context,4));
            row.addView(action,position);
            body.addView(row,-1,-2);
        }
    }

    private static final class ChoiceGrid extends AnimatedRadioGroup {
        private static final int COMPACT_COLUMNS=4;
        private final int gap,target,wrappedColumnLimit;
        private final boolean singleRow,compactGrid;
        private final int[] compactWidths=new int[COMPACT_COLUMNS];
        private int columns=1;
        private int cellWidth;
        private boolean useCompactWidths;
        private int[] stripWidths=new int[0];
        private final View.AccessibilityDelegate cellAccessibility=new View.AccessibilityDelegate(){
            @Override public void onInitializeAccessibilityNodeInfo(View host,AccessibilityNodeInfo info){
                super.onInitializeAccessibilityNodeInfo(host,info);
                int index=indexOfChild(host);
                if(index>=0)info.setCollectionItemInfo(AccessibilityNodeInfo.CollectionItemInfo.obtain(
                        index/columns,1,index%columns,1,false,((RadioButton)host).isChecked()));
            }
        };

        ChoiceGrid(Context context,Layout layout){
            super(context,layout==Layout.STRIP?2:0);
            singleRow=layout==Layout.STRIP;
            compactGrid=layout==Layout.COMPACT_GRID;
            wrappedColumnLimit=layout==Layout.PALETTE || compactGrid?COMPACT_COLUMNS:3;
            if(singleRow)setOrientation(HORIZONTAL);
            gap=UiSpacing.pxFor(context,singleRow || compactGrid?4:6);
            target=dp(context,48);
        }

        @Override protected void onMeasure(int widthSpec,int heightSpec){
            // The strip's first unbounded measure asks for its intrinsic width, not the viewport hint.
            int width=singleRow && MeasureSpec.getMode(widthSpec)==MeasureSpec.UNSPECIFIED?0:MeasureSpec.getSize(widthSpec);
            int count=getChildCount();
            int preferred=target;
            int stripMinimum=0;
            if(compactGrid)Arrays.fill(compactWidths,target);
            if(singleRow && stripWidths.length!=count)stripWidths=new int[count];
            for(int i=0;i<count;i++){
                RadioButton option=(RadioButton)getChildAt(i);
                int content=(int)Math.ceil(option.getPaint().measureText(option.getText().toString()));
                int padding=SettingsIcons.horizontalPadding(option);
                if(singleRow){
                    Drawable icon=option.getCompoundDrawablesRelative()[0];
                    if(icon!=null)content+=icon.getBounds().width()+option.getCompoundDrawablePadding();
                    stripWidths[i]=Math.max(target,content+padding);
                    stripMinimum+=stripWidths[i];
                }else{
                    Drawable preview=option.getCompoundDrawables()[1];
                    if(preview!=null)content=Math.max(content,preview.getIntrinsicWidth());
                    preferred=Math.max(preferred,content+padding);
                    if(compactGrid){
                        int column=i%COMPACT_COLUMNS;
                        compactWidths[column]=Math.max(compactWidths[column],content+padding);
                    }
                }
            }
            if(singleRow){
                columns=Math.max(1,count);
                stripMinimum+=(columns-1)*gap;
                width=Math.max(width,stripMinimum);
                int extra=width-stripMinimum;
                for(int i=0;i<count;i++)stripWidths[i]+=extra/columns+(i<extra%columns?1:0);
            }else{
                columns=Math.max(1,Math.min(count,(width+gap)/(preferred+gap)));
                if(compactGrid){
                    int reachableColumns=(width+gap)/(target+gap);
                    columns=Math.max(columns,Math.min(Math.min(count,3),reachableColumns));
                    useCompactWidths=columns<COMPACT_COLUMNS && count>=COMPACT_COLUMNS && fitCompactColumns(width);
                    if(useCompactWidths)columns=COMPACT_COLUMNS;
                }
                // A two-line caption is shorter than an extra row of diagrams.
                if((count==3 || count==4) && !compactGrid){
                    int desired=count==3?3:2;
                    int cell=(width-(desired-1)*gap)/desired;
                    if(columns<desired && cell>=target && diagramsFit(cell))columns=desired;
                }
                if(count==4 && columns==3)columns=2;
                if(count>4)columns=Math.min(columns,wrappedColumnLimit);
                cellWidth=Math.max(0,(width-(columns-1)*gap)/columns);
            }
            int total=0;
            for(int start=0;start<count;start+=columns){
                int end=Math.min(start+columns,count),height=target;
                for(int i=start;i<end;i++){
                    View child=getChildAt(i);
                    child.measure(exact(widthAt(i)),MeasureSpec.makeMeasureSpec(0,MeasureSpec.UNSPECIFIED));
                    height=Math.max(height,child.getMeasuredHeight());
                }
                for(int i=start;i<end;i++){
                    View child=getChildAt(i);
                    if(child.getMeasuredHeight()!=height)child.measure(exact(widthAt(i)),exact(height));
                }
                total+=height+(start==0?0:gap);
            }
            setMeasuredDimension(width,resolveSize(total,heightSpec));
        }

        private boolean diagramsFit(int width){
            var breaks=java.text.BreakIterator.getLineInstance(AppLanguage.locale());
            for(int i=0;i<getChildCount();i++){
                RadioButton option=(RadioButton)getChildAt(i);
                Drawable preview=option.getCompoundDrawables()[1];
                int available=width-SettingsIcons.horizontalPadding(option);
                if(preview==null || preview.getIntrinsicWidth()>available)return false;
                // Probe text only. A speculative child measure can leave a stale layout in View's measure cache.
                String label=option.getText().toString();
                var paint=option.getPaint();
                if(paint.measureText(label)<=available)continue;
                breaks.setText(label);
                int end=paint.breakText(label,true,available,null);
                int split=breaks.preceding(Math.min(end+1,label.length()));
                if(split<=0 || paint.measureText(label,split,label.length())>available)return false;
            }
            return true;
        }

        @Override protected void onLayout(boolean changed,int left,int top,int right,int bottom){
            int x=0,y=0;
            boolean rtl=getLayoutDirection()==LAYOUT_DIRECTION_RTL;
            for(int i=0;i<getChildCount();i++){
                View child=getChildAt(i);
                int width=widthAt(i),height=child.getMeasuredHeight();
                int start=rtl?getWidth()-x-width:x;
                child.layout(start,y,start+width,y+height);
                if((i+1)%columns==0){x=0;y+=height+gap;}
                else x+=width+gap;
            }
            layoutSelection();
        }

        private boolean fitCompactColumns(int width){
            int extra=width-(COMPACT_COLUMNS-1)*gap;
            for(int minimum:compactWidths)extra-=minimum;
            if(extra<0)return false;
            for(int column=0;column<COMPACT_COLUMNS;column++)
                compactWidths[column]+=extra/COMPACT_COLUMNS+(column<extra%COMPACT_COLUMNS?1:0);
            return true;
        }

        private int widthAt(int index){
            if(singleRow)return stripWidths[index];
            if(useCompactWidths)return compactWidths[index%COMPACT_COLUMNS];
            return cellWidth;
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
