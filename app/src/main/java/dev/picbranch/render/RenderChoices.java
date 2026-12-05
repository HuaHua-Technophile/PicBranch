package dev.picbranch.render;

import android.widget.LinearLayout;
import android.widget.RadioGroup;
import dev.picbranch.InlineChoice;
import java.util.List;
import java.util.function.Function;

/** Independent rendering options used by the original panel and settings search. */
public enum RenderChoices {
    FILTER("基础滤镜","filter",RenderOptions::filter,List.of("none","light","sharp"),
            "不用滤镜","减淡","减淡 + 锐化"),
    SAMPLING("缩放采样","sampling",RenderOptions::sampling,List.of("linear","cubic","lanczos"),
            "双线性","双三次","Lanczos 3");

    private final String title,key;
    private final Function<RenderOptions,String> read;
    private final List<String> codes;
    private final String[] labels;

    RenderChoices(String title,String key,Function<RenderOptions,String> read,List<String> codes,String... labels){
        this.title=title;
        this.key=key;
        this.read=read;
        this.codes=codes;
        this.labels=labels;
    }

    public static RenderChoices byTitle(String title){
        for(RenderChoices choice:values())if(choice.title.equals(title))return choice;
        return null;
    }

    public String title(){return title;}
    public String searchTerms(){return String.join(" ",labels);}
    public String label(RenderOptions options){return labels[selected(options)];}

    public RadioGroup addTo(LinearLayout parent,RenderOptions options,Runnable changed){
        return InlineChoice.addHorizontal(parent,title,labels,selected(options),null,index->{
            if(selected(options)!=index){
                options.set(key,codes.get(index));
                changed.run();
            }
        });
    }

    public void refresh(RadioGroup group,RenderOptions options){
        group.check(group.getChildAt(selected(options)).getId());
    }

    private int selected(RenderOptions options){return Math.max(0,codes.indexOf(read.apply(options)));}
}
