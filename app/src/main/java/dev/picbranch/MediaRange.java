package dev.picbranch;

import dev.picbranch.core.Entry;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.function.IntFunction;
import java.util.function.Predicate;

/** A provisional change. The real selection stays untouched until the pointer is released. */
final class MediaRange {
    private final int anchor;
    private final String identity;
    private final boolean add;
    private List<Entry> changes=List.of();
    private int end;

    MediaRange(int anchor,Entry entry,boolean selected){
        this.anchor=end=anchor;
        identity=entry.id;
        add=!selected;
    }

    static boolean eligible(Entry entry){
        return entry!=null && (entry.isImage() || entry.isVideo());
    }

    // Positions exclude timeline headings. A gap, file or folder breaks the whole range.
    boolean move(int target,IntFunction<Entry> visible,Predicate<Entry> selected){
        var next=new ArrayList<Entry>();
        var seen=new HashSet<String>();
        for(int i=anchor;;i+=Integer.compare(target,anchor)){
            Entry item=visible.apply(i);
            if(!eligible(item) || !seen.add(item.id) || i==anchor && !identity.equals(item.id)){
                changes=List.of();
                return false;
            }
            if(selected.test(item)!=add)next.add(item);
            if(i==target)break;
        }
        end=target;
        changes=next;
        return true;
    }

    int end(){return end;}
    List<Entry> changes(){return changes;}
    boolean preview(Entry entry,boolean selected){
        if(!eligible(entry))return selected;
        for(Entry change:changes)if(change.id.equals(entry.id))return add;
        return selected;
    }
}
