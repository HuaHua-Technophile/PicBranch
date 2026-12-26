package dev.picbranch;

import android.content.Context;
import android.content.SharedPreferences;
import dev.picbranch.core.Entry;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONException;

/** Recent successfully displayed images, newest first, keyed by source and image ID. */
public final class ViewingHistory {
    private static final int LIMIT=100;
    record Visit(String source,String album,Entry picture,long generation,long time) {}
    record TimeRange(long start,long end) {
        static final TimeRange ALL=new TimeRange(Long.MIN_VALUE,Long.MAX_VALUE);

        static TimeRange days(LocalDate from,LocalDate through,ZoneId zone){
            if(through.isBefore(from))throw new IllegalArgumentException("History end date precedes start date");
            return new TimeRange(from.atStartOfDay(zone).toInstant().toEpochMilli(),
                    through.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli());
        }

        boolean includes(long time){return this==ALL || time>=start && time<end;}
    }

    static final class ClearPlan {
        private final TimeRange range;
        private final List<Visit> snapshot;
        private final int removing;

        private ClearPlan(TimeRange range,List<Visit> visits){
            this.range=range;
            snapshot=List.copyOf(visits);
            int count=0;
            for(Visit visit:snapshot)if(range.includes(visit.time()))count++;
            removing=count;
        }

        int removing(){return removing;}
        int keeping(){return snapshot.size()-removing;}
    }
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
                            false,row.getLong(4),row.getLong(5),null,null,-1,-1,row.optLong(9,-1));
                    String source=row.getString(0);
                    if(source.startsWith("media."))picture=picture.asSystemMedia();
                    visits.add(new Visit(source,row.getString(6),picture,row.getLong(7),row.getLong(8)));
                } catch(JSONException malformed) { /* Leave the remaining history readable. */ }
            }
        } catch(JSONException malformed) { /* A fresh history starts empty. */ }
    }

    synchronized List<Visit> recent(){return new ArrayList<>(visits);}
    synchronized boolean hasRecords(){return !visits.isEmpty();}

    synchronized int clear(){return clearBetween(TimeRange.ALL);}

    synchronized int clear(LocalDate from,LocalDate through,ZoneId zone){
        return clearBetween(TimeRange.days(from,through,zone));
    }

    synchronized ClearPlan previewClear(){return new ClearPlan(TimeRange.ALL,visits);}

    synchronized ClearPlan previewClear(LocalDate from,LocalDate through,ZoneId zone){
        return new ClearPlan(TimeRange.days(from,through,zone),visits);
    }

    /** A stale plan must be displayed again before it can clear a newer set of visits. */
    synchronized OptionalInt clear(ClearPlan plan){
        if(!visits.equals(plan.snapshot))return OptionalInt.empty();
        return OptionalInt.of(clearBetween(plan.range));
    }

    private int clearBetween(TimeRange range){
        int before=visits.size();
        if(visits.removeIf(visit->range.includes(visit.time())))save();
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
    synchronized void relocate(String source,String oldId,String newId){
        relocate(source,oldId,newId,null);
    }
    synchronized void relocate(String source,String oldId,String newId,String newName){
        relocate(source,oldId,source,newId,newName,null);
    }
    synchronized void relocateMedia(String source,String target,String id,String name,String album){
        relocate(source,id,target,id,name,album);
    }
    private void relocate(String source,String oldId,String target,String newId,String newName,String album){
        if(source.equals(target) && oldId.equals(newId) && newName==null)return;
        if(visits.stream().noneMatch(v->v.source.equals(source) && v.picture.id.equals(oldId)))return;
        boolean changed=false;
        boolean present=false;
        for(int i=0;i<visits.size();){
            Visit visit=visits.get(i);
            boolean original=visit.source.equals(source) && visit.picture.id.equals(oldId);
            boolean destination=visit.source.equals(target) && visit.picture.id.equals(newId);
            if(original || destination){
                if(present){visits.remove(i);changed=true;continue;}
                present=true;
                if(original || newName!=null){
                    Entry updated=newName==null?visit.picture.withIdentity(newId):visit.picture.renamed(newId,newName);
                    if(album!=null)updated=updated.inDirectory(null,album).asSystemMedia();
                    visits.set(i,new Visit(target,album==null?visit.album:album,updated,visit.generation,visit.time));
                    changed=true;
                }
            }
            i++;
        }
        if(changed)save();
    }
    synchronized void renamedFolder(String key,String from,String to){
        if(from.isEmpty() || from.equals(to))return;
        boolean changed=false;
        Set<String> seen=new java.util.HashSet<>();
        for(int i=0;i<visits.size();){
            Visit v=visits.get(i);
            if(v.source.equals(key)){
                String id=v.picture.id;
                if(id.startsWith(from+"/")){
                    id=to+id.substring(from.length());
                    visits.set(i,new Visit(key,v.album,v.picture.withIdentity(id),v.generation,v.time));
                    changed=true;
                }
                if(!seen.add(id)){visits.remove(i);changed=true;continue;}
            }
            i++;
        }
        if(changed)save();
    }

    private void save(){
        JSONArray entries=new JSONArray();
        for(Visit v:visits){
            Entry e=v.picture;
            entries.put(new JSONArray().put(v.source).put(e.id).put(e.name).put(e.mime)
                    .put(e.size).put(e.modified).put(v.album).put(v.generation).put(v.time).put(e.changed));
        }
        storage.edit().putString("recent",entries.toString()).apply();
    }
}
