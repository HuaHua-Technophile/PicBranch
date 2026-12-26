package dev.picbranch.core;

import dev.picbranch.R;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/** Copy only the selected file's declared bytes. The caller owns both streams and publication. */
public final class FileCopy {
    private FileCopy() {}

    public static void transfer(InputStream input,OutputStream output,long size)throws IOException{
        byte[] buffer=new byte[64*1024];
        long written=0;
        while(true){
            if(Thread.currentThread().isInterrupted())throw new LocalizedIOException(R.string.pb_source_copy_failed);
            int count=input.read(buffer);
            if(count<0)break;
            if(count==0 || size>=0 && count>size-written)
                throw new LocalizedIOException(R.string.pb_source_copy_failed);
            output.write(buffer,0,count);
            written+=count;
        }
        if(size>=0 && written!=size)throw new LocalizedIOException(R.string.pb_source_copy_failed);
    }
}
