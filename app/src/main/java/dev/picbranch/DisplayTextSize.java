package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.util.TypedValue;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.function.IntConsumer;

/** Five shared choices for the standard list typography. */
enum DisplayTextSize {
    NAME(R.string.pb_settings_name_font_size,15,12,14,15,18,22),
    DETAIL(R.string.pb_settings_detail_font_size,12,10,11,12,15,18);

    final int labelId;
    String label(){return text(labelId);}
    final int defaultSp;
    private final int[] presets;

    DisplayTextSize(int labelId,int defaultSp,int... presets){
        this.labelId=labelId;this.defaultSp=defaultSp;this.presets=presets;
    }

    int clamp(int size){return Math.max(presets[0],Math.min(presets[presets.length-1],size));}

    int homeSp(int base,DisplayDensity density,boolean grid,int columns){
        int adjustment=grid?(this==NAME?(columns>=3?-3:1):(columns>=3?-2:0)):0;
        return Math.max(9,grid?base+adjustment:density.textSp(base));
    }

    void addTo(LinearLayout body,int current,IntConsumer onChoose){
        int nearest=0;
        for(int i=1;i<presets.length;i++){
            if(Math.abs(presets[i]-current)<Math.abs(presets[nearest]-current))nearest=i;
        }
        // Older versions allowed intermediate values. Keep the exact value until a real selection.
        String legacy=presets[nearest]==current?null:text(R.string.pb_settings_font_base_current_suffix,current);
        var metrics=body.getResources().getDisplayMetrics();
        LinearLayout row=SettingsSlider.row(body.getContext(),label(),1,presets.length,nearest+1,
                step->text(R.string.pb_settings_font_base_current_suffix,presets[step-1]),true,
                step->Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,presets[step-1],metrics))+" px",
                legacy,step->onChoose.accept(presets[step-1]));
        row.setPadding(0,0,0,0);
        SettingsIcons.heading((TextView)row.getChildAt(0),R.drawable.ic_display_text_size);
        body.addView(row,-1,-2);
    }
}
