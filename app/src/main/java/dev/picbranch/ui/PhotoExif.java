package dev.picbranch.ui;

import android.content.Context;
import android.graphics.BitmapFactory;
import androidx.exifinterface.media.ExifInterface;
import dev.picbranch.App;
import dev.picbranch.Diagnostics;
import dev.picbranch.core.Cancel;
import dev.picbranch.source.ExifTarget;
import java.io.*;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.*;

/** Stage metadata privately before committing to the verified original. Run on a worker thread. */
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
    final boolean editable,needsOriginal;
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
        return open(context,key,id,()->{});
    }

    static PhotoExif open(Context context,String key,String id,Cancel cancel)throws IOException{
        try{
            return snapshot(context,key,id,true,cancel,(file,hash)->new PhotoExif(file,key,id,hash,false,context));
        }catch(OriginalUnavailable redacted){
            return snapshot(context,key,id,false,cancel,(file,hash)->new PhotoExif(file,key,id,hash,true,context));
        }
    }

    private interface Work<T>{T run(File file,byte[] hash)throws IOException;}

    private static final class OriginalUnavailable extends IOException {}

    static InputStream input(App app,String key,String id,boolean original)throws IOException{
        if(original && key.startsWith("media.") && android.os.Build.VERSION.SDK_INT>=29){
            var item=app.sources().exifTarget(key,id).uri();
            try{
                var in=app.getContentResolver().openInputStream(android.provider.MediaStore.setRequireOriginal(item));
                if(in==null)throw new IOException();
                return in;
            }catch(SecurityException | UnsupportedOperationException hidden){
                throw new OriginalUnavailable();
            }
        }
        return app.catalog().open(key,id);
    }

    private static <T>T snapshot(Context context,String key,String id,boolean original,Cancel cancel,Work<T> work)throws IOException{
        cancel.check();
        App app=App.get(context);
        if(!app.sources().canShowImport(key))throw new IOException();
        MessageDigest hash;
        try{hash=MessageDigest.getInstance("SHA-256");}
        catch(NoSuchAlgorithmException impossible){throw new IOException(impossible);}
        File file=File.createTempFile("exif-", ".img",context.getCacheDir());
        try{
            cancel.check();
            try(InputStream in=input(app,key,id,original); OutputStream out=new FileOutputStream(file)){
                byte[] block=new byte[65536];
                int total=0;
                while(true){
                    // A provider may swallow the interrupt while opening or reading a stream.
                    cancel.check();
                    int n=in.read(block);
                    cancel.check();
                    if(n<0)break;
                    if(n==0 || (total+=n)>64*1024*1024)throw new IOException();
                    if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
                    hash.update(block,0,n);
                    out.write(block,0,n);
                }
            }
            cancel.check();
            return work.run(file,hash.digest());
        }finally{file.delete();}
    }

    private static BitmapFactory.Options bounds(File file)throws IOException{
        BitmapFactory.Options b=new BitmapFactory.Options();
        b.inJustDecodeBounds=true;
        BitmapFactory.decodeFile(file.getPath(),b);
        if(b.outWidth<=0 || b.outHeight<=0 || b.outMimeType==null
                || (long)b.outWidth*b.outHeight>250_000_000L)throw new IOException();
        return b;
    }

    private PhotoExif(File file,String key,String id,byte[] digest,boolean needsOriginal,Context context)throws IOException{
        this.needsOriginal=needsOriginal;
        this.key=key;
        this.id=id;
        this.digest=digest;
        var b=bounds(file);
        width=b.outWidth;
        height=b.outHeight;
        size=file.length();
        mime=b.outMimeType;
        boolean writable=!(key.startsWith("local.") || key.startsWith("smb.")) || App.get(context).sources().canOfferCopy(key);
        editable=writable && ("image/jpeg".equals(mime) || "image/png".equals(mime) || "image/webp".equals(mime));
        fields=read(new ExifInterface(file));
    }

    // AndroidX synthesizes defaults even for files with no EXIF. Do not display or persist them.
    private static void removeDefaults(ExifInterface exif,boolean keepLight){
        for(String tag:List.of("DateTime","Orientation","LightSource")){
            if(keepLight && tag.equals("LightSource"))continue;
            long[] range=exif.getAttributeRange(tag);
            if(range!=null && range[0]<0)exif.setAttribute(tag,null);
        }
    }

    static Map<String,String> read(ExifInterface exif){
        removeDefaults(exif,false);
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

    // Serialize read/compare/write even when a second reader opens during a system prompt.
    static final Object COMMIT=new Object();

    void saveOriginal(Context context,Map<String,String> changes)throws IOException{
        if(needsOriginal || !editable || changes.isEmpty())throw new IOException();
        var edits=new LinkedHashMap<>(changes);
        synchronized(COMMIT){
            snapshot(context,key,id,true,()->{},(file,hash)->{
                if(!Arrays.equals(hash,digest))throw new IOException();
                ExifTarget target=App.get(context).sources().exifTarget(key,id);
                File backup=File.createTempFile("exif-recovery-", ".img",context.getNoBackupFilesDir());
                PhotoExifRecovery recovery=null;
                boolean retain=false;
                try{
                    try(FileOutputStream out=new FileOutputStream(backup)){
                        if(Files.copy(file.toPath(),out)!=size)throw new IOException();
                        out.getFD().sync();
                    }
                    rewrite(file,edits);
                    ExifGuard.verify(backup,file,mime,edits.keySet());
                    if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
                    recovery=PhotoExifRecovery.arm(backup,key,id,mime,digest);
                    retain=true;
                    try{
                        target.replace(backup,file);
                        retain=false;
                    }catch(ExifTarget.Uncertain failure){
                        Diagnostics.log(Diagnostics.Event.EXIF_RECOVERY_UNCERTAIN,failure);
                        throw failure;
                    }catch(IOException rejected){
                        retain=false;
                        throw rejected;
                    }
                    return null;
                }finally{
                    if(!retain){
                        if(recovery!=null)recovery.complete();
                        else backup.delete();
                    }
                }
            });
        }
        App.get(context).catalog().exifChanged(key,id);
    }

    static void rewrite(File copy,Map<String,String> edits)throws IOException{
        var before=bounds(copy);
        var exif=new ExifInterface(copy);
        var original=read(new ExifInterface(copy));
        // Some writers store LightSource=0 as ULONG. AndroidX reads it as a synthetic
        // default. Keep that encoded tag only when the original directory had it.
        removeDefaults(exif,ExifGuard.hasLightSource(copy,before.outMimeType));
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
        var written=read(saved);
        for(var entry:original.entrySet()){
            if(!edits.containsKey(entry.getKey()) && !entry.getValue().equals(written.get(entry.getKey())))
                throw new IOException();
        }
        for(var edit:edits.entrySet()){
            String value=saved.getAttribute(edit.getKey());
            if(!edit.getValue().equals(value==null?"":value))throw new IOException();
        }
    }
}
