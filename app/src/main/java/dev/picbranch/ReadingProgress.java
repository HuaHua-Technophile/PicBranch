package dev.picbranch;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Set;
import dev.picbranch.core.HomePhotoId;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Each bookmark contains a stable source-native ID and its last displayed ordinal. */
public final class ReadingProgress {
    private static final java.util.List<String> FEEDS=java.util.List.of(Catalog.CUSTOM_FEED,Catalog.FAVORITES,Catalog.SYSTEM_FEED);
    public static final class Mark {
        public final String id,folder;
        public final int position,total;
        public final boolean direct;
        Mark(String id,int position,int total,String folder,boolean direct){
            this.id=id;this.position=position;this.total=total;this.folder=folder;this.direct=direct;
        }
        public String label(int albumCount){
            int displayedTotal=folder==null && !direct && albumCount>position?albumCount:total;
            return AppLanguage.text(R.string.pb_reading_progress,position+1,displayedTotal);
        }
    }
    private final SharedPreferences records;
    public ReadingProgress(Context context){
        records=context.getApplicationContext().getSharedPreferences("album-reading",Context.MODE_PRIVATE);
    }
    public Mark get(String key){
        String data=records.getString("last."+key,null);
        if(data==null)return null;
        try {
            JSONArray values=new JSONArray(data);
            int position=values.getInt(1),total=values.getInt(2);
            String folder=values.isNull(3)?null:values.getString(3);
            return total>0 && position>=0 && position<total
                    ?new Mark(values.getString(0),position,total,folder,values.optBoolean(4,false)):null;
        } catch(JSONException malformed){return null;}
    }
    public void record(String key,String imageId,int position,int total){
        record(key,imageId,position,total,null);
    }
    public void record(String key,String imageId,int position,int total,String folder){
        record(key,imageId,position,total,folder,false);
    }
    public void record(String key,String imageId,int position,int total,String folder,boolean direct){
        if(key==null || imageId==null || position<0 || position>=total)return;
        JSONArray values=new JSONArray().put(imageId).put(position).put(total);
        if(folder!=null || direct)values.put(folder==null?JSONObject.NULL:folder);
        if(direct)values.put(true);
        String data=values.toString();
        String name="last."+key;
        synchronized(records){if(!data.equals(records.getString(name,null))) records.edit().putString(name,data).apply();}
    }
    public void clear(String key){records.edit().remove("last."+key).apply();}
    void forgetIfCurrent(String key,String id){
        forgetIfRemoved(key,Set.of(id),Set.of());
    }
    void renamed(String key,String oldId,String newId){
        if(oldId.equals(newId))return;
        synchronized(records){
            Mark mark=get(key);
            if(mark!=null && oldId.equals(mark.id))
                record(key,newId,mark.position,mark.total,mark.folder,mark.direct);
            renameFeedMarks(key,oldId,key,newId,false);
        }
    }
    /** Only call for sources with verified path IDs, never opaque provider IDs. */
    void renamedFolder(String key,String from,String to){
        if(from.isEmpty() || from.equals(to))return;
        synchronized(records){
            Mark mark=get(key);
            if(mark!=null && mark.id.startsWith(from+"/")){
                String scope=mark.folder;
                if(scope!=null && (scope.equals(from) || scope.startsWith(from+"/")))
                    scope=to+scope.substring(from.length());
                record(key,to+mark.id.substring(from.length()),mark.position,mark.total,scope,mark.direct);
            }
            renameFeedMarks(key,from,key,to,true);
        }
    }

    private void renameFeedMarks(String key,String from,String target,String to,boolean directory){
        for(String feed:FEEDS){
            Mark mark=get(feed);
            HomePhotoId photo=mark==null?null:HomePhotoId.unpack(mark.id);
            if(photo==null || !photo.source().equals(key))continue;
            if(directory?!photo.id().startsWith(from+"/"):!photo.id().equals(from))continue;
            String next=new HomePhotoId(target,to+photo.id().substring(from.length())).packed();
            record(feed,next,mark.position,mark.total,mark.folder,mark.direct);
        }
    }

    void relocate(String key,String oldId,String newId,String destination){
        synchronized(records){
            Mark mark=get(key);
            if(mark!=null && oldId.equals(mark.id))
                record(key,newId,mark.position,mark.total,mark.folder==null && !mark.direct?null:destination,mark.direct);
            if(!oldId.equals(newId))renameFeedMarks(key,oldId,key,newId,false);
        }
    }

    /** MediaStore keeps the URI on move, but its containing album and packed feed identity change. */
    void relocateMedia(String from,String target,String id){
        if(from.equals(target))return;
        synchronized(records){
            // A position in the old album cannot describe the target album's reading progress.
            Mark previous=get(from);
            if(previous!=null && id.equals(previous.id))clear(from);
            renameFeedMarks(from,id,target,id,false);
        }
    }
    void forgetIfRemoved(String key,Set<String> photos,Set<String> folders){
        synchronized(records){
            Mark mark=get(key);
            if(mark!=null && (photos.contains(mark.id) || mark.folder!=null && folders.contains(mark.folder)))clear(key);
            for(String feed:FEEDS){
                Mark current=get(feed);
                HomePhotoId photo=current==null?null:HomePhotoId.unpack(current.id);
                if(photo!=null && key.equals(photo.source()) && photos.contains(photo.id()))clear(feed);
            }
        }
    }
}
