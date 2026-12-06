package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.content.Context;
import android.os.Parcelable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** Keeps the mode buttons and their live sample above the scrollable settings. */
final class DisplayModePanel extends LinearLayout {
    private final FrameLayout sample,controls;
    private final LinearLayout header;
    private final RadioGroup modes;
    private final boolean compact,shortWindow;
    private final int minimumPinnedHeight;
    private DisplayFieldOptions<?> fields;
    private boolean editingHeader,scrollingHeader;

    DisplayModePanel(Context context,boolean grid,Consumer<Boolean> onMode){
        super(context);
        setOrientation(VERTICAL);
        var configuration=context.getResources().getConfiguration();
        compact=configuration.screenHeightDp<490;
        shortWindow=configuration.screenHeightDp>0 && configuration.screenHeightDp<370;
        minimumPinnedHeight=Math.round(250*getResources().getDisplayMetrics().density);
        boolean sideBySide=compact&&configuration.screenWidthDp>=420;
        UiSpacing spacing=UiSpacing.get(context);
        header=new LinearLayout(context);
        header.setOrientation(sideBySide?HORIZONTAL:VERTICAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        int side=spacing.px(context,DisplayChoiceRow.HORIZONTAL_INSET_DP);
        header.setPadding(0,0,0,spacing.px(context,8));
        addView(header,-1,-2);
        LinearLayout choices=new LinearLayout(context);
        choices.setOrientation(VERTICAL);
        header.addView(choices,new LayoutParams(sideBySide?0:-1,-2,sideBySide?1:0));
        choices.setPaddingRelative(side,0,sideBySide?0:side,spacing.px(context,4));
        modes=DisplayChoiceRow.add(choices,new String[]{text(R.string.pb_settings_thumbnails),text(R.string.pb_settings_details)},grid?0:1,null,
                i->{if(!editingHeader)onMode.accept(i==0);},true);
        SettingsIcons.centeredAction((TextView)modes.getChildAt(0),R.drawable.ic_home_grid);
        SettingsIcons.centeredAction((TextView)modes.getChildAt(1),R.drawable.ic_home_list);
        sample=new FrameLayout(context);
        LayoutParams space=new LayoutParams(sideBySide?0:-1,-2,sideBySide?1:0);
        if(sideBySide){
            space.setMarginStart(spacing.px(context,12));
            space.setMarginEnd(side);
        }
        header.addView(sample,space);
        controls=new FrameLayout(context);
        addView(controls,new LayoutParams(-1,0,1));
    }

    boolean compact(){return compact;}

    void selectGrid(boolean grid){
        editingHeader=true;
        try{modes.check(modes.getChildAt(grid?0:1).getId());}
        finally{editingHeader=false;}
    }

    @Override protected void onMeasure(int widthSpec,int heightSpec){
        boolean tight=shortWindow || MeasureSpec.getMode(heightSpec)!=MeasureSpec.UNSPECIFIED
                && MeasureSpec.getSize(heightSpec)<minimumPinnedHeight;
        if(fields!=null && tight!=scrollingHeader){
            scrollingHeader=tight;
            if(tight){
                removeView(header);
                fields.leadingContent(header);
            }else{
                fields.leadingContent(null);
                addView(header,0,new LayoutParams(-1,-2));
            }
        }
        super.onMeasure(widthSpec,heightSpec);
    }

    void showSample(View view){
        sample.removeAllViews();
        sample.addView(view,new FrameLayout.LayoutParams(-2,-2,Gravity.CENTER_HORIZONTAL));
        UiFonts.styleInserted(view);
    }

    void showControls(DisplayFieldOptions<?> view){
        if(scrollingHeader)fields.leadingContent(null);
        controls.removeAllViews();
        fields=view;
        if(scrollingHeader)fields.leadingContent(header);
        controls.addView(view,-1,-1);
    }

    Parcelable saveScroll(){return fields.getLayoutManager().onSaveInstanceState();}

    void restoreScroll(Parcelable state){
        if(state!=null)fields.getLayoutManager().onRestoreInstanceState(state);
    }

    static void typography(LinearLayout body,DisplayFonts.Size fonts,IntConsumer title,IntConsumer detail){
        DisplayTextSize.NAME.addTo(body,fonts.title(),title);
        DisplayTextSize.DETAIL.addTo(body,fonts.detail(),detail);
        TextView note=new TextView(body.getContext());
        note.setText(text(R.string.pb_settings_display_font_hint));
        note.setTextSize(12);
        note.setTextColor(Appearance.color(body.getContext(),R.color.pb_secondary));
        body.addView(note,-1,-2);
    }

}
