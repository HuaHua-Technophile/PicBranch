package dev.picbranch;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** Keeps the mode buttons and their live sample above the scrollable settings. */
final class DisplayModePanel extends LinearLayout {
    private final FrameLayout sample,controls;
    private final boolean compact;

    DisplayModePanel(Context context,boolean grid,Consumer<Boolean> onMode){
        super(context);
        setOrientation(VERTICAL);
        compact=context.getResources().getConfiguration().screenHeightDp<490;
        UiSpacing spacing=UiSpacing.get(context);
        LinearLayout header=new LinearLayout(context);
        header.setOrientation(compact?HORIZONTAL:VERTICAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        int side=spacing.px(context,DisplayChoiceRow.HORIZONTAL_INSET_DP);
        header.setPadding(side,0,side,spacing.px(context,8));
        addView(header,-1,-2);
        LinearLayout choices=new LinearLayout(context);
        choices.setOrientation(VERTICAL);
        header.addView(choices,new LayoutParams(compact?0:-1,-2,compact?1:0));
        DisplayChoiceRow.add(choices,new String[]{"缩略图","详细信息"},grid?0:1,null,i->onMode.accept(i==0),true);
        sample=new FrameLayout(context){
            @Override protected void onMeasure(int widthSpec,int heightSpec){
                if(compact){
                    int limit=dp(116);
                    if(MeasureSpec.getMode(heightSpec)!=MeasureSpec.UNSPECIFIED)limit=Math.min(limit,MeasureSpec.getSize(heightSpec));
                    heightSpec=MeasureSpec.makeMeasureSpec(limit,MeasureSpec.AT_MOST);
                }
                super.onMeasure(widthSpec,heightSpec);
            }
        };
        LayoutParams space=new LayoutParams(compact?0:-1,-2,compact?1:0);
        if(compact)space.setMarginStart(spacing.px(context,12));
        header.addView(sample,space);
        controls=new FrameLayout(context);
        addView(controls,new LayoutParams(-1,0,1));
    }

    boolean compact(){return compact;}

    void showSample(View view){
        sample.removeAllViews();
        sample.addView(view,new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER_HORIZONTAL));
    }

    void showControls(View view){
        controls.removeAllViews();
        controls.addView(view,-1,-1);
    }

    static void typography(LinearLayout body,DisplayFonts.Size fonts,IntConsumer title,IntConsumer detail){
        DisplayTextSize.NAME.addTo(body,fonts.title(),title);
        DisplayTextSize.DETAIL.addTo(body,fonts.detail(),detail);
        TextView note=new TextView(body.getContext());
        note.setText("选项为基准字号。实际大小见顶部示意。");
        note.setTextSize(12);
        note.setTextColor(Appearance.color(body.getContext(),R.color.pb_secondary));
        body.addView(note,-1,-2);
    }

    private int dp(int value){return Math.round(getResources().getDisplayMetrics().density*value);}
}
