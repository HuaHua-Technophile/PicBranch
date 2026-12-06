package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.widget.LinearLayout;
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
        int selected=-1;
        String[] labels=new String[presets.length];
        for(int i=0;i<presets.length;i++){
            labels[i]=text(R.string.pb_settings_font_base_current_suffix,presets[i]);
            if(presets[i]==current)selected=i;
        }
        var heading=DisplayChoiceRow.panelHeading(body,selected<0?text(R.string.pb_settings_current_font_size,label(),current):label(),
                R.drawable.ic_display_text_size);
        if(selected<0)heading.setContentDescription(label());
        DisplayChoiceRow.add(body,labels,selected,null,index->{
            heading.setText(label());
            heading.setContentDescription(null);
            onChoose.accept(presets[index]);
        });
    }
}
