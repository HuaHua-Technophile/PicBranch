package dev.picbranch.core;

import java.time.Instant;
import java.time.ZoneId;
import java.util.Arrays;

/** Only date transitions occupy memory. PageWindow and the reader keep media-only positions. */
public final class PhotoTimeline {
    public static final PhotoTimeline NONE=new Builder(ZoneId.of("UTC")).build();
    private final int[] starts;
    private final long[] dates;
    private final ZoneId zone;
    public final int count;

    private PhotoTimeline(int[] starts,long[] dates,int count,ZoneId zone){
        this.starts=starts;
        this.dates=dates;
        this.count=count;
        this.zone=zone;
    }

    public static BrowseOrder basis(BrowseOrder order){
        return order==BrowseOrder.MODIFIED?BrowseOrder.MODIFIED:BrowseOrder.TAKEN;
    }

    public static long timestamp(BrowseOrder order,long taken,long modified){
        return basis(order)==BrowseOrder.MODIFIED || taken<=0?modified:taken;
    }

    private static long localDay(long millis,ZoneId zone){
        if(millis<=0)return Long.MIN_VALUE;
        Instant instant=Instant.ofEpochMilli(millis);
        long localSeconds=instant.getEpochSecond()+zone.getRules().getOffset(instant).getTotalSeconds();
        return Math.floorDiv(localSeconds,86400L);
    }

    public static final class Builder {
        private final ZoneId zone;
        private int[] starts=new int[16];
        private long[] dates=new long[16];
        private int groups,count;
        private long previousDay;

        public Builder(ZoneId zone){this.zone=zone;}

        public void add(long millis){
            long day=localDay(millis,zone);
            if(groups==0 || day!=previousDay){
                if(groups==starts.length){
                    starts=Arrays.copyOf(starts,groups*2);
                    dates=Arrays.copyOf(dates,groups*2);
                }
                starts[groups]=count;
                dates[groups++]=millis;
                previousDay=day;
            }
            count++;
        }

        public PhotoTimeline build(){
            return new PhotoTimeline(Arrays.copyOf(starts,groups),Arrays.copyOf(dates,groups),count,zone);
        }
    }

    public boolean sameHeaders(PhotoTimeline other){
        return this==other || (Arrays.equals(starts,other.starts) && Arrays.equals(dates,other.dates));
    }

    public int headers(){return starts.length;}

    public int row(int media,boolean preferHeader){
        int index=Arrays.binarySearch(starts,media);
        return media+(index<0?~index:index+(preferHeader?0:1));
    }

    // Header i sits at starts[i]+i. Return the insertion point complemented for a media row.
    private int find(int row){
        int low=0,high=starts.length;
        while(low<high){
            int mid=(low+high)>>>1;
            int header=starts[mid]+mid;
            if(header==row)return mid;
            if(header<row)low=mid+1;
            else high=mid;
        }
        return ~low;
    }

    public boolean header(int row){return find(row)>=0;}
    public long date(int row){return dates[find(row)];}
    /** A date can recur in name/size order. Only select the run below this heading. */
    public int groupSize(int row){
        int group=find(row);
        if(group<0)return 0;
        return (group+1<starts.length?starts[group+1]:count)-starts[group];
    }
    public boolean sameDay(int row,long millis){
        return localDay(date(row),zone)==localDay(millis,zone);
    }
    public int media(int row){
        int index=find(row);
        return index>=0?starts[index]:row-(~index);
    }

    public int span(int row,int columns){return header(row)?columns:1;}

    public int column(int row,int columns){
        int index=find(row);
        if(index>=0)return 0;
        int groups=~index;
        return (row-groups-(groups==0?0:starts[groups-1]))%columns;
    }
}
