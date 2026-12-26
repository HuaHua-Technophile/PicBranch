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
    static final int LIMIT=2000;
    private static final java.util.regex.Pattern LINK=java.util.regex.Pattern.compile(
            "https?://(?:www\\.)?|www\\.",java.util.regex.Pattern.CASE_INSENSITIVE);

    static int failureMessage(int status){
        if(status==409)return R.string.pb_fb_duplicate;
        if(status==429)return R.string.pb_fb_limit;
        return R.string.pb_fb_error;
    }

    // ECMAScript trim: Unicode space separators, BOM and line terminators.
    private static boolean space(char c){
        return Character.isSpaceChar(c) || c == 0xfeff || (c >= 9 && c <= 13);
    }

    static String normalize(String draft){
        int start=0,end=draft.length();
        while(start<end && space(draft.charAt(start)))start++;
        while(end>start && space(draft.charAt(end-1)))end--;
        return draft.substring(start,end);
    }

    static int length(String value){
        return value.codePointCount(0,value.length());
    }

    static boolean tooManyLinks(String value){
        var links=LINK.matcher(value);
        int count=0;
        while(links.find())if(++count>3)return true;
        return false;
    }

    static boolean canSend(String draft){
        if(draft.indexOf('\0')>=0 || length(draft)>LIMIT || tooManyLinks(draft))return false;
        for(int i=0;i<draft.length();i++){
            char c=draft.charAt(i);
            if(!space(c) && c!='\u200b' && c!='\u200d' && c!='\u0085')return true;
        }
        return false;
    }

    // Keep the exact preview and the payload together. Never shorten the user's text.
    static String compose(String draft, boolean attach, String events, int api){
        if(!attach)return draft;
        String body=normalize(draft);
        String prefix=(body.isEmpty()?"":body+"\n\n")+"[PicBranch / Android API "+api+" / UTC]\n";
        String lines=events.trim();
        int start=0,remaining=LIMIT-length(prefix);
        if(remaining<=0)return "";
        int count=length(lines);
        while(count>remaining){
            int next=lines.indexOf('\n',start);
            if(next<0)return "";
            count-=lines.codePointCount(start,next+1);
            start=next+1;
        }
        return lines.isEmpty()?"":prefix+lines.substring(start);
    }

    static int send(Context context,String content) throws IOException{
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
                if(Boolean.TRUE.equals(new JSONObject(bytes.toString("UTF-8")).opt("ok")))return R.string.pb_fb_sent;
            }
        }catch(JSONException|PackageManager.NameNotFoundException|SecurityException ignored){
            // Never write the message or a server response to device logs.
        }finally{
            if(request!=null)request.disconnect();
        }
        return R.string.pb_fb_error;
    }
}
