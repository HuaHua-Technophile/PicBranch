package dev.picbranch;

import android.os.Bundle;
import dev.picbranch.core.Entry;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.HashSet;
import java.util.Objects;
import java.util.function.BiFunction;

/** A bounded checkpoint for ordinary selection, never for a pending file operation. */
final class ExplorerSelectionState {
    private static final int MAX_ITEMS=64, MAX_CHARS=16000;
    private static final String STATE="explorer.selection";
    private final List<String> fields;
    private final long[] stamps;

    private ExplorerSelectionState(List<String> fields,long[] stamps){
        this.fields=fields;
        this.stamps=stamps;
    }

    static void save(Bundle out,String source,String parent,String query,boolean flat,boolean videos,
                     Collection<Entry> selected){
        if(selected.isEmpty() || selected.size()>MAX_ITEMS)return;
        ArrayList<String> fields=new ArrayList<>();
        long[] stamps=new long[selected.size()*5];
        int chars=0,i=0;
        for(Entry entry:selected){
            if(entry.name==null || entry.id==null || (chars+=entry.name.length()+entry.id.length())>MAX_CHARS)return;
            fields.add(entry.id);
            fields.add(entry.name);
            stamps[i++]=entry.directory?1:0;
            stamps[i++]=entry.size;
            stamps[i++]=entry.modified;
            stamps[i++]=entry.changed;
            stamps[i++]=entry.created;
        }
        Bundle state=new Bundle();
        state.putString("source",source);
        state.putString("parent",parent);
        state.putString("query",query);
        state.putBoolean("flat",flat);
        state.putBoolean("videos",videos);
        state.putStringArrayList("fields",fields);
        state.putLongArray("stamps",stamps);
        out.putBundle(STATE,state);
    }

    static ExplorerSelectionState read(Bundle saved,String source,String parent,String query,boolean flat,boolean videos){
        Bundle state=saved.getBundle(STATE);
        if(state==null || !Objects.equals(source,state.getString("source"))
                || !Objects.equals(parent,state.getString("parent")) || !Objects.equals(query,state.getString("query"))
                || flat!=state.getBoolean("flat") || videos!=state.getBoolean("videos"))return null;
        var fields=state.getStringArrayList("fields");
        long[] stamps=state.getLongArray("stamps");
        if(fields==null || stamps==null || fields.isEmpty() || fields.size()>MAX_ITEMS*2 ||
                fields.size()%2!=0 || stamps.length!=fields.size()/2*5)return null;
        int chars=0;
        var seen=new HashSet<String>();
        for(int i=0;i<fields.size();i+=2){
            String id=fields.get(i),name=fields.get(i+1);
            if(id==null || id.isEmpty() || name==null || (chars+=id.length()+name.length())>MAX_CHARS
                    || !seen.add(id))return null;
        }
        return new ExplorerSelectionState(fields,stamps);
    }

    // A missing, replaced or retyped item invalidates the batch. Do not silently
    // turn a user's intended multi-file action into a smaller action.
    List<Entry> resolve(BiFunction<String,Boolean,Entry> lookup){
        ArrayList<Entry> ordered=new ArrayList<>();
        for(int i=0;i<fields.size();i+=2){
            String id=fields.get(i);
            int offset=i/2*5;
            boolean folder=stamps[offset]!=0;
            Entry item=lookup.apply(id,folder);
            if(item==null || !item.id.equals(id) || item.directory!=folder || !fields.get(i+1).equals(item.name)
                    || item.size!=stamps[offset+1] || item.modified!=stamps[offset+2]
                    || item.changed!=stamps[offset+3] || item.created!=stamps[offset+4])
                return List.of();
            ordered.add(item);
        }
        return ordered;
    }
}
