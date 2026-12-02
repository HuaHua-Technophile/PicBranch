package dev.picbranch.index;

import dev.picbranch.core.Source;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import static org.junit.Assert.*;

/** Compare only directory-reader concurrency on one connected fixture, in interleaved order. */
public final class ScanMeasurement {
    public static String measure(Source source,int samples,Consumer<String> progress)throws Exception {
        Set<String> manifest=new HashSet<>(Arrays.asList("a/同名.jpg","b/同名.jpg","b/深/图.png"));
        for(int i=0;i<189;i++)manifest.add(String.format(Locale.ROOT,"b/深/组%d/照片%04d.jpg",i%8,i));
        List<String> reference=new ArrayList<>();
        progress.accept("warmup: starting sequential enumeration");
        ImageWalker.walk(source,()->{},e->reference.add(e.id),e->{},1);
        assertEquals(manifest,new HashSet<>(reference));assertEquals(192,reference.size());
        progress.accept("warmup: verified 192 IDs");
        long[][] first=new long[5][samples],total=new long[5][samples];
        int[][] rounds={{1,2,4},{4,1,2},{2,4,1},{1,4,2},{2,1,4}};
        for(int r=0;r<samples;r++)for(int n:rounds[r]){
            List<String> result=new ArrayList<>(192);
            progress.accept("round="+(r+1)+" threads="+n+" starting");
            long start=System.nanoTime();long[] firstImage={0};
            ImageWalker.walk(source,()->{},e->{
                if(result.isEmpty())firstImage[0]=System.nanoTime()-start;
                result.add(e.id);
            },e->{},n);
            total[n][r]=System.nanoTime()-start;first[n][r]=firstImage[0];
            assertEquals(reference,result);
            progress.accept(String.format(Locale.ROOT,"round=%d threads=%d verified=192 scan_ms=%.2f",r+1,n,total[n][r]/1e6));
        }
        StringBuilder report=new StringBuilder();
        for(int n:new int[]{1,2,4}){
            Arrays.sort(first[n]); Arrays.sort(total[n]);
            report.append(String.format(Locale.ROOT,"threads=%d manifest=192 rounds=%d first_entry_ms=%.3f scan_ms=%.3f%n",
                    n,samples,first[n][samples/2]/1e6,total[n][samples/2]/1e6));
        }
        return report.toString();
    }
}
