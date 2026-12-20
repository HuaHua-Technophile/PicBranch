package dev.picbranch;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Each bookmark contains a stable source-native ID and its last displayed ordinal. */
public final class ReadingProgress {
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
        synchronized(records){Mark mark=get(key);if(mark!=null && id.equals(mark.id))clear(key);}
    }
    void renamed(String key,String oldId,String newId){
        if(oldId.equals(newId))return;
        synchronized(records){
            Mark mark=get(key);
            if(mark!=null && oldId.equals(mark.id))
                record(key,newId,mark.position,mark.total,mark.folder,mark.direct);
        }
    }
    void relocate(String key,String oldId,String newId,String destination){
        synchronized(records){
            Mark mark=get(key);
            if(mark!=null && oldId.equals(mark.id))
                record(key,newId,mark.position,mark.total,mark.folder==null && !mark.direct?null:destination,mark.direct);
        }
    }
    void forgetIfRemoved(String key,Set<String> photos,Set<String> folders){
        synchronized(records){
            Mark mark=get(key);
            if(mark!=null && (photos.contains(mark.id) || mark.folder!=null && folders.contains(mark.folder)))clear(key);
        }
    }
}
