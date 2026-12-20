package dev.picbranch.ui;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** AndroidX rebuilds TIFF directories and can silently omit unknown tags. Fail before touching the original. */
final class ExifGuard {
    private ExifGuard(){}
    private static final int MAX_EXIF=4*1024*1024;
    private static final int[] WIDTH={0,1,1,2,4,8,1,1,2,4,8,4,8};

    static void verify(File original,File edited,String mime,Set<String> changed)throws IOException{
        MessageDigest payload;
        try{payload=MessageDigest.getInstance("SHA-256");}
        catch(NoSuchAlgorithmException impossible){throw new IOException(impossible);}
        var before=tags(original,mime,changed,payload);
        byte[] bytes=payload.digest();
        var after=tags(edited,mime,changed,payload);
        if(!MessageDigest.isEqual(bytes,payload.digest()))throw new IOException("Media payload changed");
        for(var tag:before.entrySet()){
            Value saved=after.get(tag.getKey());
            if(!tag.getValue().equals(saved))throw new IOException("Unedited EXIF field changed "+mime+" "+Integer.toHexString(tag.getKey()));
        }
    }

    static boolean hasLightSource(File file,String mime)throws IOException{
        return tags(file,mime,Set.of(),null).containsKey(0x19208);
    }

    private record Value(int format,ByteBuffer bytes){}

    private static Map<Integer,Value> tags(File file,String mime,Set<String> changed,MessageDigest payload)throws IOException{
        Map<Integer,Value> result=new HashMap<>();
        try(RandomAccessFile in=new RandomAccessFile(file,"r")){
            boolean jpeg="image/jpeg".equals(mime),png="image/png".equals(mime);
            if(jpeg){
                if(in.readUnsignedShort()!=0xffd8)throw new IOException();
            }else if(png){
                if(in.readLong()!=0x89504e470d0a1a0aL)throw new IOException();
            }else{
                if(!"image/webp".equals(mime) || in.readInt()!=0x52494646)throw new IOException();
                in.readInt();
                if(in.readInt()!=0x57454250)throw new IOException();
            }
            boolean found=false;
            byte[] block=new byte[65536];
            int chunks=0;
            while(in.getFilePointer()<in.length()){
                if(++chunks>65536)throw new IOException();
                long header=in.getFilePointer();
                boolean skipPayload=false;
                long size;
                boolean candidate;
                if(jpeg){
                    if(in.readUnsignedByte()!=255)throw new IOException();
                    int marker;
                    do{marker=in.readUnsignedByte();}while(marker==255);
                    if(marker==0xda || marker==0xd9){
                        hash(in,header,in.length(),block,payload);
                        break;
                    }
                    size=in.readUnsignedShort()-2;
                    candidate=marker==0xe1;
                }else if(png){
                    size=Integer.toUnsignedLong(in.readInt());
                    candidate=in.readInt()==0x65584966; // eXIf
                }else{
                    int type=in.readInt();
                    candidate=type==0x45584946; // EXIF
                    // AndroidX may promote simple WebP to extended and set the EXIF bit.
                    skipPayload=type==0x56503858; // VP8X
                    size=Integer.toUnsignedLong(Integer.reverseBytes(in.readInt()));
                }
                long start=in.getFilePointer();
                long end=start+size+(jpeg?0:png?4:(size&1));
                if(size<0 || end>in.length())throw new IOException();
                if(candidate){
                    boolean prefix=size>=6 && in.readInt()==0x45786966 && in.readUnsignedShort()==0;
                    if(!jpeg || prefix){
                        if(found || size>MAX_EXIF)throw new IOException();
                        found=true;
                        skipPayload=true;
                        int skip=prefix?6:0;
                        in.seek(start+skip);
                        byte[] raw=new byte[(int)size-skip];
                        in.readFully(raw);
                        parse(raw,changed,result);
                    }
                }
                if(!skipPayload)hash(in,header,end,block,payload);
                in.seek(end);
            }
        }
        return result;
    }

    private static void hash(RandomAccessFile in,long start,long end,byte[] block,MessageDigest digest)throws IOException{
        if(digest==null)return;
        in.seek(start);
        for(long remaining=end-start;remaining>0;){
            int size=(int)Math.min(remaining,block.length);
            in.readFully(block,0,size);
            digest.update(block,0,size);
            remaining-=size;
        }
    }

    private static void parse(byte[] raw,Set<String> changed,Map<Integer,Value> result)throws IOException{
        if(raw.length<8)throw new IOException();
        ByteBuffer tiff=ByteBuffer.wrap(raw);
        int order=tiff.getShort(0);
        if(order==0x4949)tiff.order(ByteOrder.LITTLE_ENDIAN);
        else if(order!=0x4d4d)throw new IOException();
        if(tiff.getShort(2)!=42)throw new IOException();
        directory(tiff,tiff.getInt(4),0,changed,result);
    }

    private static void directory(ByteBuffer t,int start,int group,Set<String> changed,
                                  Map<Integer,Value> result)throws IOException{
        if(start<8 || start>t.limit()-2)throw new IOException();
        int entries=Short.toUnsignedInt(t.getShort(start));
        if(entries>4096 || start+6+entries*12>t.limit())throw new IOException();
        int children=0;
        for(int i=0;i<entries;i++){
            int entry=start+2+i*12;
            int tag=Short.toUnsignedInt(t.getShort(entry));
            int type=Short.toUnsignedInt(t.getShort(entry+2));
            long count=Integer.toUnsignedLong(t.getInt(entry+4));
            if(type==0 || type>=WIDTH.length || count*WIDTH[type]>t.limit())throw new IOException();
            int size=(int)count*WIDTH[type];
            int pos=size>4?t.getInt(entry+8):entry+8;
            if(pos<0 || pos>t.limit()-size)throw new IOException();
            int child=group==0 && tag==0x8769?1:group==0 && tag==0x8825?2:
                    group==1 && tag==0xa005?3:0;
            if(child!=0){
                if(type!=4 || count!=1 || (children&(1<<child))!=0)throw new IOException();
                children|=1<<child;
                directory(t,t.getInt(pos),child,changed,result);
                continue;
            }
            if(tag==0x014a && group==0)throw new IOException(); // Unknown SubIFD layout.
            String field=switch((group<<16)|tag){
                case 0x010e -> "ImageDescription";
                case 0x010f -> "Make";
                case 0x0110 -> "Model";
                case 0x013b -> "Artist";
                case 0x8298 -> "Copyright";
                case 0x19003 -> "DateTimeOriginal";
                case 0x1a434 -> "LensModel";
                default -> "";
            };
            if(!field.isEmpty() && changed.contains(field))continue;
            // A rebuilt thumbnail can move to another offset within the TIFF block.
            if(group==4 && (tag==0x0201 || tag==0x0111))continue;
            Value value=new Value(type,ByteBuffer.wrap(t.array(),pos,size));
            if(result.put((group<<16)|tag,value)!=null)throw new IOException();
        }
        int next=t.getInt(start+2+entries*12);
        if(next!=0){
            if(group!=0)throw new IOException();
            directory(t,next,4,changed,result);
        }
    }
}
