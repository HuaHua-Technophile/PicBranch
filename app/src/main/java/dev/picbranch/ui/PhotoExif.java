package dev.picbranch.ui;

import android.Manifest;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import androidx.exifinterface.media.ExifInterface;
import dev.picbranch.App;
import java.io.*;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.*;

/** Only a private, short-lived copy is ever opened for writing. Run on a worker thread. */
final class PhotoExif {
    static final List<String> EDITABLE=List.of("DateTimeOriginal","Make","Model","LensModel",
            "Artist","Copyright","ImageDescription");
    private static final List<String> DETAILS=List.of("DateTime","DateTimeDigitized","OffsetTimeOriginal",
            "SubSecTimeOriginal","Software","LensMake","ExposureTime","FNumber","PhotographicSensitivity",
            "FocalLength","FocalLengthIn35mmFilm","ExposureBiasValue","ExposureProgram","MeteringMode",
            "Flash","WhiteBalance","LightSource","ExposureMode","DigitalZoomRatio","Orientation",
            "ColorSpace","ExifVersion","XResolution","YResolution","ResolutionUnit","GPSDateStamp",
            "GPSTimeStamp","UserComment");
    private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("uuuu:MM:dd HH:mm:ss",Locale.ROOT)
            .withResolverStyle(ResolverStyle.STRICT);
    final int width,height;
    final long size;
    final String mime;
    final boolean editable;
    final Map<String,String> fields;
    private final String key,id;
    private final byte[] digest;

    static boolean valid(String tag,String value){
        if(tag==null || !EDITABLE.contains(tag) || value==null || value.length()>1024)return false;
        if(value.isEmpty())return true;
        // AndroidX writes STRING values as US-ASCII, silently replacing other characters.
        if(!"DateTimeOriginal".equals(tag))return value.matches("[ -~]+");
        try{return value.length()==19 && LocalDateTime.parse(value,DATE).getYear()>0;}
        catch(DateTimeException invalid){return false;}
    }

    static PhotoExif open(Context context,String key,String id)throws IOException{
        boolean writable=Build.VERSION.SDK_INT>=29 || context.checkSelfPermission(
                Manifest.permission.WRITE_EXTERNAL_STORAGE)==PackageManager.PERMISSION_GRANTED;
        return snapshot(context,key,id,(file,hash)->new PhotoExif(file,key,id,hash,writable));
    }

    private interface Work<T>{T run(File file,byte[] hash)throws IOException;}

    private static <T>T snapshot(Context context,String key,String id,Work<T> work)throws IOException{
        App app=App.get(context);
        if(!app.sources().canShowImport(key))throw new IOException();
        MessageDigest hash;
        try{hash=MessageDigest.getInstance("SHA-256");}
        catch(NoSuchAlgorithmException impossible){throw new IOException(impossible);}
        File file=File.createTempFile("exif-", ".img",context.getCacheDir());
        try{
            try(InputStream in=app.catalog().open(key,id); OutputStream out=new FileOutputStream(file)){
                byte[] block=new byte[65536];
                int total=0;
                for(int n;(n=in.read(block))!=-1;){
                    if(n==0 || (total+=n)>64*1024*1024)throw new IOException();
                    if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
                    hash.update(block,0,n);
                    out.write(block,0,n);
                }
            }
            return work.run(file,hash.digest());
        }finally{Files.deleteIfExists(file.toPath());}
    }

    private static BitmapFactory.Options bounds(File file)throws IOException{
        BitmapFactory.Options b=new BitmapFactory.Options();
        b.inJustDecodeBounds=true;
        BitmapFactory.decodeFile(file.getPath(),b);
        if(b.outWidth<=0 || b.outHeight<=0 || b.outMimeType==null
                || (long)b.outWidth*b.outHeight>250_000_000L)throw new IOException();
        return b;
    }

    private PhotoExif(File file,String key,String id,byte[] digest,boolean writable)throws IOException{
        this.key=key;
        this.id=id;
        this.digest=digest;
        var b=bounds(file);
        width=b.outWidth;
        height=b.outHeight;
        size=file.length();
        mime=b.outMimeType;
        editable=writable && ("image/jpeg".equals(mime) || "image/png".equals(mime) || "image/webp".equals(mime));
        fields=read(new ExifInterface(file));
    }

    // AndroidX synthesizes defaults even for files with no EXIF. Do not display or persist them.
    private static void removeDefaults(ExifInterface exif){
        for(String tag:List.of("DateTime","Orientation","LightSource")){
            long[] range=exif.getAttributeRange(tag);
            if(range!=null && range[0]<0)exif.setAttribute(tag,null);
        }
    }

    static Map<String,String> read(ExifInterface exif){
        removeDefaults(exif);
        var values=new LinkedHashMap<String,String>();
        for(var tags:List.of(EDITABLE,DETAILS)){
            for(String tag:tags){
                String value=exif.getAttribute(tag);
                if(value==null || value.isEmpty() || ("Orientation".equals(tag) && "0".equals(value)))continue;
                values.put(tag,value.length()>2048?value.substring(0,2048)+"…":value);
            }
        }
        double[] gps=exif.getLatLong();
        if(gps!=null && Math.abs(gps[0])<=90 && Math.abs(gps[1])<=180){
            values.put("GPSLatitude",String.format(Locale.ROOT,"%.6f°",gps[0]));
            values.put("GPSLongitude",String.format(Locale.ROOT,"%.6f°",gps[1]));
        }
        double altitude=exif.getAltitude(Double.NaN);
        if(Double.isFinite(altitude))values.put("GPSAltitude",String.format(Locale.ROOT,"%.2f m",altitude));
        return Collections.unmodifiableMap(values);
    }

    Uri saveCopy(Context context,Map<String,String> changes)throws IOException{
        if(!editable || changes.isEmpty())throw new IOException();
        var edits=new LinkedHashMap<>(changes);
        return snapshot(context,key,id,(file,hash)->{
            if(!Arrays.equals(hash,digest))throw new IOException();
            rewrite(file,edits);
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            return publish(context,file,mime);
        });
    }

    static void rewrite(File copy,Map<String,String> edits)throws IOException{
        var before=bounds(copy);
        var exif=new ExifInterface(copy);
        removeDefaults(exif);
        int orientation=exif.getAttributeInt(ExifInterface.TAG_ORIENTATION,0);
        for(var edit:edits.entrySet()){
            String tag=edit.getKey(),value=edit.getValue();
            if(!valid(tag,value))throw new IOException();
            exif.setAttribute(tag,value.isEmpty()?null:value);
        }
        exif.saveAttributes();
        var after=bounds(copy);
        var saved=new ExifInterface(copy);
        if(before.outWidth!=after.outWidth || before.outHeight!=after.outHeight
                || !before.outMimeType.equals(after.outMimeType)
                || saved.getAttributeInt(ExifInterface.TAG_ORIENTATION,0)!=orientation)throw new IOException();
        for(var edit:edits.entrySet()){
            String value=saved.getAttribute(edit.getKey());
            if(!edit.getValue().equals(value==null?"":value))throw new IOException();
        }
    }

    private static Uri publish(Context context,File file,String mime)throws IOException{
        var resolver=context.getContentResolver();
        ContentValues values=new ContentValues();
        String extension="image/jpeg".equals(mime)?".jpg":"."+mime.substring(6);
        values.put(MediaStore.Images.Media.DISPLAY_NAME,"PicBranch_EXIF_"+System.currentTimeMillis()+extension);
        values.put(MediaStore.Images.Media.MIME_TYPE,mime);
        if(Build.VERSION.SDK_INT>=29){
            values.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/PicBranch");
            values.put(MediaStore.Images.Media.IS_PENDING,1);
        }
        Uri uri=resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);
        if(uri==null)throw new IOException();
        boolean done=false;
        try{
            try(OutputStream out=resolver.openOutputStream(uri,"w")){
                if(out==null || Files.copy(file.toPath(),out)!=file.length())throw new IOException();
            }
            if(Build.VERSION.SDK_INT>=29){
                values.clear();
                values.put(MediaStore.Images.Media.IS_PENDING,0);
                if(resolver.update(uri,values,null,null)!=1)throw new IOException();
            }
            done=true;
            return uri;
        }finally{
            if(!done)resolver.delete(uri,null,null);
        }
    }
}
