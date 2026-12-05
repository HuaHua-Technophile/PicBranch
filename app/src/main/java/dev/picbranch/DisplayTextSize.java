package dev.picbranch;

import android.widget.LinearLayout;
import java.util.function.IntConsumer;

/** Five shared choices for the standard list typography. */
enum DisplayTextSize {
    NAME("名称字号",15,12,14,15,18,22),
    DETAIL("详情字号",12,10,11,12,15,18);

    final String label;
    final int defaultSp;
    private final int[] presets;

    DisplayTextSize(String label,int defaultSp,int... presets){
        this.label=label;this.defaultSp=defaultSp;this.presets=presets;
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
            labels[i]=presets[i]+" sp";
            if(presets[i]==current)selected=i;
        }
        var heading=DisplayChoiceRow.heading(body,selected<0?label+"（当前 "+current+" sp）":label,
                R.drawable.ic_display_text_size);
        DisplayChoiceRow.add(body,labels,selected,null,index->{
            heading.setText(label);
            onChoose.accept(presets[index]);
        });
    }
}
