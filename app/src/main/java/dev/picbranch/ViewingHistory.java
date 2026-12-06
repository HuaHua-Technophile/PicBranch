package dev.picbranch;

import android.content.Context;
import android.content.SharedPreferences;
import dev.picbranch.core.Entry;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONException;

/** Recent successfully displayed images, newest first, keyed by source and image ID. */
public final class ViewingHistory {
    private static final int LIMIT=100;
    record Visit(String source,String album,Entry picture,long generation,long time) {}
    private final SharedPreferences storage;
    private final ArrayList<Visit> visits=new ArrayList<>();

    ViewingHistory(Context context){
        storage=context.getSharedPreferences("viewing-history",Context.MODE_PRIVATE);
        try {
            JSONArray entries=new JSONArray(storage.getString("recent","[]"));
            for(int i=0;i<entries.length() && visits.size()<LIMIT;i++){
                JSONArray row=entries.optJSONArray(i);
                if(row==null)continue;
                try {
                    Entry picture=new Entry(row.getString(1),row.getString(2),row.optString(3,"image/*"),
                            false,row.getLong(4),row.getLong(5));
                    visits.add(new Visit(row.getString(0),row.getString(6),picture,row.getLong(7),row.getLong(8)));
                } catch(JSONException malformed) { /* Leave the remaining history readable. */ }
            }
        } catch(JSONException malformed) { /* A fresh history starts empty. */ }
    }

    synchronized List<Visit> recent(){return new ArrayList<>(visits);}
    synchronized boolean hasRecords(){return !visits.isEmpty();}

    synchronized int clear(){return clearBetween(Long.MIN_VALUE,Long.MAX_VALUE);}

    synchronized int clear(LocalDate from,LocalDate through,ZoneId zone){
        if(through.isBefore(from))throw new IllegalArgumentException("History end date precedes start date");
        long start=from.atStartOfDay(zone).toInstant().toEpochMilli();
        long end=through.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli();
        return clearBetween(start,end);
    }

    private int clearBetween(long start,long end){
        int before=visits.size();
        if(visits.removeIf(visit->visit.time()>=start && visit.time()<end))save();
        return before-visits.size();
    }

    public synchronized void record(String source,String album,Entry picture,long generation){
        visits.removeIf(v->v.source.equals(source) && v.picture.id.equals(picture.id));
        visits.add(0,new Visit(source,album,picture,generation,System.currentTimeMillis()));
        if(visits.size()>LIMIT)visits.remove(visits.size()-1);
        save();
    }
    synchronized void remove(String source,String id){
        if(visits.removeIf(v->v.source.equals(source) && v.picture.id.equals(id)))save();
    }
    synchronized void remove(String source,Set<String> ids){
        if(!ids.isEmpty() && visits.removeIf(v->v.source.equals(source) && ids.contains(v.picture.id)))save();
    }
    private void save(){
        JSONArray entries=new JSONArray();
        for(Visit v:visits){
            Entry e=v.picture;
            entries.put(new JSONArray().put(v.source).put(e.id).put(e.name).put(e.mime)
                    .put(e.size).put(e.modified).put(v.album).put(v.generation).put(v.time));
        }
        storage.edit().putString("recent",entries.toString()).apply();
    }
}
