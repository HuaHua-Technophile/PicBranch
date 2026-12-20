package dev.picbranch;

import android.content.Context;
import android.content.SharedPreferences;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collection;
import java.util.List;
import android.util.Base64;

/** Distinguish a deleted file from a later file with the same name, length and time. */
public final class PhotoEpochs {
    private final SharedPreferences versions;
    public PhotoEpochs(Context context){versions=context.getApplicationContext().getSharedPreferences("deleted-file-epochs",Context.MODE_PRIVATE);}
    private static String fileKey(String source,String id){
        return fileKey(source,id,sha256());
    }
    private static MessageDigest sha256(){
        try {
            return MessageDigest.getInstance("SHA-256");
        }catch(NoSuchAlgorithmException e){throw new AssertionError(e);}
    }
    private static String fileKey(String source,String id,MessageDigest digest){
        byte[] hashed=digest.digest(id.getBytes(StandardCharsets.UTF_8));
        return source+"."+Base64.encodeToString(hashed,Base64.URL_SAFE|Base64.NO_WRAP|Base64.NO_PADDING);
    }
    public long get(String source,String id){
        long generation=versions.getLong("source."+source,0);
        long file=versions.contains("has."+source)?versions.getLong(fileKey(source,id),0):0;
        return (generation<<32) | (file&0xffffffffL);
    }
    /** Reimporting the same source must not surface cached pixels from its previous grant. */
    public boolean retireSource(String source){
        String name="source."+source;
        synchronized(PhotoEpochs.class){
            return versions.edit().putLong(name,versions.getLong(name,0)+1).commit();
        }
    }
    /** An explicit rescan is a cache boundary even if the provider exposes no change stamp. */
    public void refreshPixels(String source){
        String name="source."+source;
        synchronized(PhotoEpochs.class){
            versions.edit().putLong(name,versions.getLong(name,0)+1).apply();
        }
    }
    public void removed(String source,String id){removed(source,List.of(id));}
    public synchronized void removed(String source,Collection<String> ids){
        if(ids.isEmpty())return;
        SharedPreferences.Editor edit=versions.edit().putBoolean("has."+source,true);
        MessageDigest digest=sha256();
        for(String id:ids){
            String key=fileKey(source,id,digest);
            edit.putLong(key,versions.getLong(key,0)+1);
        }
        edit.commit();
    }
}
