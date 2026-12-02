package dev.picbranch;

import android.content.Context;
import android.content.SharedPreferences;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import android.util.Base64;

/** Distinguish a deleted file from a later file with the same name, length and time. */
public final class PhotoEpochs {
    private final SharedPreferences versions;
    public PhotoEpochs(Context context){versions=context.getApplicationContext().getSharedPreferences("deleted-file-epochs",Context.MODE_PRIVATE);}
    private static String fileKey(String source,String id){
        try {
            byte[] digest=MessageDigest.getInstance("SHA-256").digest(id.getBytes(StandardCharsets.UTF_8));
            return source+"."+Base64.encodeToString(digest,Base64.URL_SAFE|Base64.NO_WRAP|Base64.NO_PADDING);
        }catch(NoSuchAlgorithmException e){throw new AssertionError(e);}
    }
    public long get(String source,String id){
        if(!versions.contains("has."+source))return 0;
        return versions.getLong(fileKey(source,id),0);
    }
    public synchronized void removed(String source,String id){
        String key=fileKey(source,id);
        versions.edit().putBoolean("has."+source,true).putLong(key,versions.getLong(key,0)+1).commit();
    }
}
