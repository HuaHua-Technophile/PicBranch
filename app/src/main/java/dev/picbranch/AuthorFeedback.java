package dev.picbranch;

import android.content.Context;
import android.content.pm.PackageManager;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.IOException;
import java.io.OutputStream;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;

final class AuthorFeedback {
    private AuthorFeedback() {}

    static int failureMessage(int status){
        if(status==409)return R.string.pb_fb_duplicate;
        if(status==429)return R.string.pb_fb_limit;
        return R.string.pb_fb_error;
    }

    static boolean canSend(String draft){
        return draft.length()<=2000 && !draft.trim().isEmpty();
    }

    static int send(Context context,String content){
        HttpsURLConnection request=null;
        try{
            String version=context.getPackageManager().getPackageInfo(context.getPackageName(),0).versionName;
            byte[] payload=new JSONObject().put("project","picbranch").put("version",version)
                    .put("content",content).toString().getBytes(StandardCharsets.UTF_8);
            request=(HttpsURLConnection)new URL("https://pc.hua31.com/api/feedback").openConnection();
            request.setConnectTimeout(8000);
            request.setReadTimeout(12000);
            request.setInstanceFollowRedirects(false);
            request.setUseCaches(false);
            request.setRequestMethod("POST");
            request.setRequestProperty("Content-Type","application/json");
            request.setDoOutput(true);
            request.setFixedLengthStreamingMode(payload.length);
            try(OutputStream out=request.getOutputStream()){out.write(payload);}
            int status=request.getResponseCode();
            if(status!=201 && status!=200)return failureMessage(status);
            try(InputStream input=request.getInputStream()){
                ByteArrayOutputStream bytes=new ByteArrayOutputStream();
                byte[] chunk=new byte[512];
                int read;
                while((read=input.read(chunk))!=-1){
                    if(bytes.size()+read>8192)return R.string.pb_fb_error;
                    bytes.write(chunk,0,read);
                }
                if(new JSONObject(bytes.toString("UTF-8")).optBoolean("ok"))return R.string.pb_fb_sent;
            }
        }catch(IOException|JSONException|PackageManager.NameNotFoundException|SecurityException ignored){
            // Never write the message or a server response to device logs.
        }finally{
            if(request!=null)request.disconnect();
        }
        return R.string.pb_fb_error;
    }
}
