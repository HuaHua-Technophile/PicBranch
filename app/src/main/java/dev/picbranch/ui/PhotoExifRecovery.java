package dev.picbranch.ui;

import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import dev.picbranch.App;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Set;

/** A journal is armed only after staging is complete, immediately before the first original write.
 * Never replay an interrupted operation against a possibly reused path. */
public final class PhotoExifRecovery {
    private static final Set<String> TYPES=Set.of("image/jpeg","image/png","image/webp");
    private final File marker,backup;
    private final String source,id,type;
    private final byte[] digest;

    private PhotoExifRecovery(File backup,String key,String id,String type,byte[] hash){
        this.backup=backup;
        this.marker=new File(backup.getPath()+".pending");
        this.source=key;
        this.id=id;
        this.type=type;
        digest=hash.clone();
    }

    static PhotoExifRecovery arm(File backup,String key,String id,String mime,byte[] digest)throws IOException{
        if(!TYPES.contains(mime) || digest.length!=32 || !backup.isFile())throw new IOException();
        var entry=new PhotoExifRecovery(backup,key,id,mime,digest);
        File draft=new File(backup.getPath()+".new");
        try{
            try(FileOutputStream bytes=new FileOutputStream(draft);DataOutputStream out=new DataOutputStream(bytes)){
                out.writeUTF(key);
                out.writeUTF(id);
                out.writeUTF(mime);
                out.write(digest);
                out.flush();
                bytes.getFD().sync();
            }
            Files.move(draft.toPath(),entry.marker.toPath(),StandardCopyOption.ATOMIC_MOVE);
            return entry;
        }finally{draft.delete();}
    }

    void complete(){
        marker.delete();
        backup.delete();
    }

    private static PhotoExifRecovery read(File file)throws IOException{
        try(DataInputStream in=new DataInputStream(new FileInputStream(file))){
            String key=in.readUTF(),id=in.readUTF(),type=in.readUTF();
            byte[] digest=new byte[32];
            in.readFully(digest);
            if(in.read()!=-1 || !TYPES.contains(type))throw new IOException();
            File backup=new File(file.getParentFile(),file.getName().substring(0,file.getName().length()-8));
            return new PhotoExifRecovery(backup,key,id,type,digest);
        }
    }

    /** Check access again at export time. An old backup must never bypass a withdrawn grant. */
    private boolean allowed(App app){
        if(source.startsWith("media.")){
            try(InputStream ignored=PhotoExif.input(app,source,id,true)){return true;}
            catch(IOException | RuntimeException unavailable){return false;}
        }
        return app.sources().canReadHomeImport(source);
    }

    private boolean canExport(App app){
        if(!allowed(app))return false;
        if(source.startsWith("media."))return true;
        // Prefer a fresh connection to a potentially stale shared reader. Opening the handle
        // also checks current server permissions without needing a decodable original.
        try(var fresh=app.sources().connect(source);var ignored=fresh.open(id)){
            return ignored!=null;
        }catch(IOException | RuntimeException denied){return false;}
    }

    public static PhotoExifRecovery pending(Context context){
        File[] files=context.getNoBackupFilesDir().listFiles((dir,name)->
                name.startsWith("exif-recovery-") && name.endsWith(".img.pending"));
        if(files==null || files.length==0)return null;
        synchronized(PhotoExif.COMMIT){
            for(File file:files){
                try{
                    PhotoExifRecovery item=read(file);
                    if(item.backup.isFile() && item.allowed(App.get(context)))return item;
                }catch(IOException | RuntimeException invalid){/* Preserve an unreadable backup for manual recovery. */}
            }
            return null;
        }
    }

    public long timestamp(){return marker.lastModified();}

    static byte[] hash(InputStream input)throws IOException{
        try{
            MessageDigest sum=MessageDigest.getInstance("SHA-256");
            byte[] bytes=new byte[65536];
            long size=0;
            for(int n;(n=input.read(bytes))!=-1;){
                if(n==0 || (size+=n)>64L*1024*1024)throw new IOException();
                sum.update(bytes,0,n);
            }
            if(size==0)throw new IOException();
            return sum.digest();
        }catch(NoSuchAlgorithmException impossible){throw new IOException(impossible);}
    }

    /** Only the explicit rescue action creates a new image. Never write to the old URI. */
    public Uri export(Context context)throws IOException{
        synchronized(PhotoExif.COMMIT){
            App app=App.get(context);
            if(!marker.isFile() || !canExport(app))throw new IOException();
            try(InputStream in=new FileInputStream(backup)){
                if(!Arrays.equals(hash(in),digest))throw new IOException();
            }
            var resolver=app.getContentResolver();
            var values=new ContentValues();
            String suffix=type.equals("image/jpeg")?"jpg":type.substring(6);
            values.put(MediaStore.Images.Media.DISPLAY_NAME,"PicBranch_recovered_"+System.currentTimeMillis()+"."+suffix);
            values.put(MediaStore.Images.Media.MIME_TYPE,type);
            if(Build.VERSION.SDK_INT>=29){
                values.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/PicBranch");
                values.put(MediaStore.Images.Media.IS_PENDING,1);
            }
            Uri result=resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);
            if(result==null)throw new IOException();
            boolean success=false;
            try{
                try(OutputStream out=resolver.openOutputStream(result,"w")){
                    if(out==null || Files.copy(backup.toPath(),out)!=backup.length())throw new IOException();
                }
                try(InputStream in=resolver.openInputStream(result)){
                    if(in==null || !Arrays.equals(hash(in),digest))throw new IOException();
                }
                if(!canExport(app))throw new IOException();
                if(Build.VERSION.SDK_INT>=29){
                    values.clear();
                    values.put(MediaStore.Images.Media.IS_PENDING,0);
                    if(resolver.update(result,values,null,null)!=1)throw new IOException();
                }
                success=true;
                complete();
                return result;
            }finally{
                if(!success)resolver.delete(result,null,null);
            }
        }
    }
}
