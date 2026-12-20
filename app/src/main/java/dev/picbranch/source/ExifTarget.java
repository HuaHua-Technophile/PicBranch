package dev.picbranch.source;

import android.app.RecoverableSecurityException;
import dev.picbranch.Diagnostics;
import android.content.Context;
import android.content.Intent;
import android.content.IntentSender;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import android.os.Process;
import android.provider.MediaStore;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.Collections;
import java.util.Objects;

/** Writes only through an existing, verified handle. Never truncate on open or retry by path. */
public final class ExifTarget {
    public static final class Consent extends IOException {
        public final IntentSender sender;
        Consent(IntentSender sender){this.sender=sender;}
    }

    /** Retain the original snapshot for recovery if we cannot confirm the final contents. */
    public static final class Uncertain extends IOException {
        Uncertain(Throwable failure){super(failure);}
    }

    private final Sources sources;
    private final Context context;
    private final String key,id;
    private final Uri uri;
    private final boolean media;

    ExifTarget(Sources sources,Context context,String key,String id,Uri uri,boolean media){
        this.sources=sources;
        this.context=context;
        this.key=key;
        this.id=id;
        this.uri=uri;
        this.media=media;
    }

    public Uri uri(){return uri;}

    public void replace(File backup,File edited)throws IOException{
        if(!backup.isFile() || backup.length()==0 || !edited.isFile() || edited.length()==0
                || !Objects.equals(uri,sources.exifTarget(key,id).uri()))throw new IOException();
        if(uri==null){
            try(SmbSource smb=(SmbSource)sources.connect(key)){smb.replaceExif(id,backup,edited);}
            return;
        }
        boolean verified=false;
        try(ParcelFileDescriptor pfd=open()){
            if(pfd==null)throw new IOException();
            FileDescriptor fd=pfd.getFileDescriptor();
            try{
                if(!OsConstants.S_ISREG(Os.fstat(fd).st_mode))throw new IOException();
            }catch(ErrnoException e){throw new IOException(e);}
            update(new Handle(){
                public long length()throws IOException{
                    try{return Os.fstat(fd).st_size;}catch(ErrnoException e){throw new IOException(e);}
                }
                public int read(byte[] b,long p,int n)throws IOException{
                    try{return Os.pread(fd,b,0,n,p);}catch(ErrnoException e){throw new IOException(e);}
                }
                public long write(byte[] b,long p,int n)throws IOException{
                    try{return Os.pwrite(fd,b,0,n,p);}catch(ErrnoException e){throw new IOException(e);}
                }
                public void finish(long size)throws IOException{
                    try{Os.ftruncate(fd,size);Os.fsync(fd);}catch(ErrnoException e){throw new IOException(e);}
                }
            },backup,edited);
            verified=true;
        }catch(IOException | RuntimeException e){
            if(verified)throw new Uncertain(e);
            throw e;
        }
    }

    private ParcelFileDescriptor open()throws IOException{
        var resolver=context.getContentResolver();
        if(media && Build.VERSION.SDK_INT>=30 && context.checkUriPermission(uri,Process.myPid(),
                Process.myUid(),Intent.FLAG_GRANT_WRITE_URI_PERMISSION)!=PackageManager.PERMISSION_GRANTED){
            try(Cursor row=resolver.query(uri,new String[]{MediaStore.MediaColumns.OWNER_PACKAGE_NAME},null,null,null)){
                if(row==null || !row.moveToFirst())throw new IOException();
                if(!context.getPackageName().equals(row.getString(0)))
                    throw new Consent(MediaStore.createWriteRequest(resolver,Collections.singleton(uri)).getIntentSender());
            }
        }
        try{
            // Refuse a redacted view. A redacted snapshot will also fail the byte comparison.
            Uri target=media && Build.VERSION.SDK_INT>=29?MediaStore.setRequireOriginal(uri):uri;
            return resolver.openFileDescriptor(target,"rw");
        }catch(SecurityException e){
            if(media && Build.VERSION.SDK_INT==29 && e instanceof RecoverableSecurityException recoverable)
                throw new Consent(recoverable.getUserAction().getActionIntent().getIntentSender());
            throw new IOException(e);
        }catch(UnsupportedOperationException e){throw new IOException(e);}
    }

    interface Handle {
        long length()throws IOException;
        int read(byte[] b,long pos,int count)throws IOException;
        long write(byte[] b,long pos,int count)throws IOException;
        void finish(long size)throws IOException;
    }

    static void update(Handle handle,File backup,File edited)throws IOException{
        byte[] bytes=new byte[65536],actual=new byte[bytes.length];
        check(handle,backup,bytes,actual);
        if(Thread.currentThread().isInterrupted())throw new IOException();
        try{
            commit(handle,edited,bytes,actual);
        }catch(IOException | RuntimeException failure){
            try{
                commit(handle,backup,bytes,actual);
            }catch(IOException | RuntimeException restore){
                failure.addSuppressed(restore);
                throw new Uncertain(failure);
            }
            Diagnostics.log(Diagnostics.Event.EXIF_RESTORED,failure);
            throw new IOException(failure);
        }
    }

    private static void commit(Handle h,File source,byte[] bytes,byte[] actual)throws IOException{
        long offset=0;
        try(FileInputStream input=new FileInputStream(source)){
            for(int n;(n=input.read(bytes))!=-1;){
                if(n==0 || h.write(bytes,offset,n)!=n)throw new IOException();
                offset+=n;
            }
        }
        if(offset==0 || offset!=source.length())throw new IOException();
        h.finish(offset);
        check(h,source,bytes,actual);
    }

    private static void check(Handle h,File expected,byte[] bytes,byte[] actual)throws IOException{
        long length=expected.length();
        if(length<=0 || h.length()!=length)throw new IOException();
        try(FileInputStream input=new FileInputStream(expected)){
            long offset=0;
            for(int n;(n=input.read(bytes))!=-1;){
                if(n==0 || h.read(actual,offset,n)!=n)throw new IOException();
                for(int i=0;i<n;i++)if(bytes[i]!=actual[i])throw new IOException();
                offset+=n;
            }
            if(offset!=length || h.length()!=length)throw new IOException();
        }
    }
}
