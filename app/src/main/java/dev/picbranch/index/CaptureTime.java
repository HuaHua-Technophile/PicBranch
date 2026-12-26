package dev.picbranch.index;

import androidx.exifinterface.media.ExifInterface;
import dev.picbranch.core.Entry;
import dev.picbranch.core.Source;
import dev.picbranch.core.SourceUnavailableException;
import java.io.BufferedInputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Locale;

final class CaptureTime {
    static final long UNREAD=-2;
    private static final long NO_DATE=-1;
    private static final int HEADER_LIMIT=256*1024;
    private static final DateTimeFormatter EXIF_TIME=DateTimeFormatter.ofPattern("uuuu:MM:dd HH:mm:ss",Locale.ROOT)
            .withResolverStyle(ResolverStyle.STRICT);

    private CaptureTime(){}

    static long read(Source source,Entry entry) throws SourceUnavailableException{
        if(!supports(entry))return NO_DATE;
        try{
            Header bounded=new Header(source.open(entry.id),entry.size);
            try(InputStream header=new BufferedInputStream(bounded)){
                ExifInterface exif;
                try{exif=new ExifInterface(header);}
                finally{bounded.checkRead();}
                String original=exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL);
                if(original==null)return NO_DATE;
                LocalDateTime date=LocalDateTime.parse(original.trim(),EXIF_TIME);
                String offset=exif.getAttribute(ExifInterface.TAG_OFFSET_TIME_ORIGINAL);
                ZoneId zone=offset==null || offset.trim().isEmpty()?ZoneId.systemDefault():ZoneOffset.of(offset.trim());
                // Burst photos can share a whole second. EXIF stores the decimal part
                // separately, with arbitrary precision and no leading decimal point.
                return date.atZone(zone).toInstant().toEpochMilli()
                        +fractionMillis(exif.getAttribute(ExifInterface.TAG_SUBSEC_TIME_ORIGINAL));
            }
        }catch(SourceUnavailableException unavailable){
            throw unavailable;
        }catch(DateTimeException invalid){
            return NO_DATE;
        }catch(IOException | RuntimeException unreadable){
            return UNREAD;
        }
    }

    private static int fractionMillis(String fraction){
        if(fraction==null)return 0;
        String digits=fraction.trim();
        int millis=0;
        for(int i=0;i<digits.length();i++){
            char c=digits.charAt(i);
            if(c<'0' || c>'9')return 0;
            if(i<3)millis=millis*10+c-'0';
        }
        return switch(digits.length()){
            case 1 -> millis*100;
            case 2 -> millis*10;
            default -> millis;
        };
    }

    private static boolean supports(Entry entry){
        String name=entry.name.toLowerCase(Locale.ROOT);
        int dot=name.lastIndexOf('.');
        if(dot>=0)return switch(name.substring(dot+1)){
            case "jpg","jpeg","jpe","png","webp","heif","heic","avif" -> true;
            default -> false;
        };
        if(entry.mime==null)return false;
        return switch(entry.mime.toLowerCase(Locale.ROOT)){
            case "image/jpeg","image/png","image/webp","image/heif","image/heic","image/avif" -> true;
            default -> false;
        };
    }

    /** Metadata reads never pull full-resolution images from a remote share. */
    private static final class Header extends FilterInputStream {
        private final boolean knownSize;
        private int remaining;
        private IOException readFailure;
        Header(InputStream source,long size){
            super(source);
            knownSize=size>=0;
            remaining=knownSize?(int)Math.min(HEADER_LIMIT,size):HEADER_LIMIT;
        }
        @Override public int available()throws IOException{
            try{return knownSize?remaining:Math.min(remaining,super.available());}
            catch(IOException failure){throw remember(failure);}
        }
        @Override public int read()throws IOException{
            if(remaining==0)return -1;
            try{
                int value=super.read();
                if(value>=0)remaining--;
                else if(knownSize)throw new java.io.EOFException();
                return value;
            }catch(IOException failure){throw remember(failure);}
        }
        @Override public int read(byte[] buffer,int offset,int count)throws IOException{
            if(count==0)return 0;
            if(remaining==0)return -1;
            try{
                int read=super.read(buffer,offset,Math.min(count,remaining));
                if(read>0)remaining-=read;
                else if(knownSize && read<0)throw new java.io.EOFException();
                return read;
            }catch(IOException failure){throw remember(failure);}
        }
        @Override public long skip(long count)throws IOException{
            try{
                long skipped=super.skip(Math.min(count,remaining));
                remaining-=(int)skipped;
                return skipped;
            }catch(IOException failure){throw remember(failure);}
        }
        private IOException remember(IOException failure){
            if(readFailure==null || failure instanceof SourceUnavailableException)readFailure=failure;
            return failure;
        }
        void checkRead()throws IOException{
            // A parser can consume an upstream IOException and return empty attributes.
            if(readFailure!=null)throw readFailure;
        }
    }
}
