package dev.picbranch;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;

/** Each bookmark contains a stable source-native ID and its last displayed ordinal. */
public final class ReadingProgress {
    public static final class Mark {
        public final String id;
        public final int position,total;
        Mark(String id,int position,int total){this.id=id;this.position=position;this.total=total;}
        public String label(){return "上次 "+(position+1)+" / "+total;}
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
            return total>0 && position>=0 && position<total ? new Mark(values.getString(0),position,total) : null;
        } catch(JSONException malformed){return null;}
    }
    public void record(String key,String imageId,int position,int total){
        if(key==null || imageId==null || position<0 || position>=total)return;
        String data=new JSONArray().put(imageId).put(position).put(total).toString();
        String name="last."+key;
        synchronized(records){if(!data.equals(records.getString(name,null))) records.edit().putString(name,data).apply();}
    }
    public boolean visible(String key){return records.getBoolean("overlay."+key,true);}
    public void setVisible(String key,boolean value){
        if(value)records.edit().remove("overlay."+key).apply();
        else records.edit().putBoolean("overlay."+key,false).apply();
    }
    public void clear(String key){records.edit().remove("last."+key).apply();}
    void forgetIfCurrent(String key,String id){
        synchronized(records){Mark mark=get(key);if(mark!=null && id.equals(mark.id))clear(key);}
    }
}
