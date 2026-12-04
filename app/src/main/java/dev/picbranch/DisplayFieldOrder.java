package dev.picbranch;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.StringJoiner;

final class DisplayFieldOrder {
    private DisplayFieldOrder(){}

    static <F extends Enum<F>> List<F> decode(List<F> defaults,String saved){
        LinkedHashSet<F> order=new LinkedHashSet<>();
        for(String name:saved.split(",")){
            for(F field:defaults)if(field.name().equals(name))order.add(field);
        }
        order.addAll(defaults);
        return new ArrayList<>(order);
    }

    static <F extends Enum<F>> String encode(List<F> order){
        StringJoiner value=new StringJoiner(",");
        for(F field:order)value.add(field.name());
        return value.toString();
    }
}
