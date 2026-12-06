package dev.picbranch.render;

import static dev.picbranch.AppLanguage.text;

import android.widget.LinearLayout;
import android.widget.RadioGroup;
import dev.picbranch.InlineChoice;
import dev.picbranch.R;
import java.util.List;
import java.util.function.Function;

/** Independent rendering options used by the original panel and settings search. */
public enum RenderChoices {
    FILTER(R.string.pb_settings_base_filter,"filter",RenderOptions::filter,List.of("none","light","sharp"),
            R.string.pb_settings_no_filter,R.string.pb_settings_filter_lighten,R.string.pb_settings_filter_lighten_sharpen),
    SAMPLING(R.string.pb_settings_zoom_sampling,"sampling",RenderOptions::sampling,List.of("linear","cubic","lanczos"),
            R.string.pb_settings_bilinear,R.string.pb_settings_bicubic,R.string.pb_settings_lanczos);

    private final int titleId;
    private final String key;
    private final Function<RenderOptions,String> read;
    private final List<String> codes;
    private final int[] labels;

    RenderChoices(int titleId,String key,Function<RenderOptions,String> read,List<String> codes,int... labels){
        this.titleId=titleId;
        this.key=key;
        this.read=read;
        this.codes=codes;
        this.labels=labels;
    }

    public static RenderChoices byTitleId(int titleId){
        for(RenderChoices choice:values())if(choice.titleId==titleId)return choice;
        return null;
    }

    public int titleId(){return titleId;}
    public String title(){return text(titleId);}
    public String searchTerms(){return String.join(" ",localizedLabels());}
    public String label(RenderOptions options){return text(labels[selected(options)]);}

    public RadioGroup addTo(LinearLayout parent,RenderOptions options,Runnable changed){
        return InlineChoice.addHorizontal(parent,title(),localizedLabels(),selected(options),null,index->{
            if(selected(options)!=index){
                options.set(key,codes.get(index));
                changed.run();
            }
        });
    }

    private String[] localizedLabels(){
        return java.util.Arrays.stream(labels).mapToObj(id->text(id)).toArray(String[]::new);
    }

    public void refresh(RadioGroup group,RenderOptions options){
        group.check(group.getChildAt(selected(options)).getId());
    }

    private int selected(RenderOptions options){return Math.max(0,codes.indexOf(read.apply(options)));}
}
