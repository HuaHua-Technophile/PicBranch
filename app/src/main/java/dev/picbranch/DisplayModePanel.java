package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.content.Context;
import android.os.Parcelable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** Pins the mode switch above the editors and their live sample below them. */
final class DisplayModePanel extends LinearLayout {
    private final FrameLayout sample,controls;
    private final LinearLayout header;
    private final SegmentedChoice modes;
    private final boolean compact,shortWindow;
    private final int minimumPinnedHeight;
    private DisplayFieldOptions<?> fields;
    private boolean scrollingEnds;

    DisplayModePanel(Context context,boolean grid,Consumer<Boolean> onMode){
        super(context);
        setOrientation(VERTICAL);
        var configuration=context.getResources().getConfiguration();
        compact=configuration.screenHeightDp<490;
        shortWindow=configuration.screenHeightDp>0 && configuration.screenHeightDp<370;
        minimumPinnedHeight=Math.round((compact?270:360)*getResources().getDisplayMetrics().density);
        UiSpacing spacing=UiSpacing.get(context);
        header=new LinearLayout(context);
        header.setOrientation(VERTICAL);
        int side=spacing.px(context,DisplayChoiceRow.HORIZONTAL_INSET_DP);
        header.setPaddingRelative(side,0,side,spacing.px(context,7));
        addView(header,-1,-2);
        var thumbnails=InlineChoice.segment(context,text(R.string.pb_settings_thumbnails));
        var details=InlineChoice.segment(context,text(R.string.pb_settings_details));
        SettingsIcons.centeredAction(thumbnails,R.drawable.ic_home_grid);
        SettingsIcons.centeredAction(details,R.drawable.ic_home_list);
        modes=new SegmentedChoice(context,true,i->onMode.accept(i==0),thumbnails,details);
        modes.select(grid?0:1,false);
        header.addView(modes,-1,-2);
        sample=new FrameLayout(context);
        sample.setPaddingRelative(side,spacing.px(context,5),side,0);
        controls=new FrameLayout(context);
        addView(controls,new LayoutParams(-1,0,1));
        addView(sample,-1,-2);
    }

    boolean compact(){return compact;}

    void selectGrid(boolean grid){
        modes.select(grid?0:1,false);
    }

    @Override protected void onMeasure(int widthSpec,int heightSpec){
        boolean tight=shortWindow || MeasureSpec.getMode(heightSpec)!=MeasureSpec.UNSPECIFIED
                && MeasureSpec.getSize(heightSpec)<minimumPinnedHeight;
        if(fields!=null && tight!=scrollingEnds){
            scrollingEnds=tight;
            if(tight){
                removeView(header);
                removeView(sample);
                fields.scrollContent(header,sample);
            }else{
                fields.scrollContent(null,null);
                addView(header,0,new LayoutParams(-1,-2));
                addView(sample,-1,-2);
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
        if(scrollingEnds)fields.scrollContent(null,null);
        controls.removeAllViews();
        fields=view;
        if(scrollingEnds)fields.scrollContent(header,sample);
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
