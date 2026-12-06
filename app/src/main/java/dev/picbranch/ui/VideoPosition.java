package dev.picbranch.ui;

import java.util.function.IntSupplier;

/** Tracks a resumable position independently of a MediaPlayer instance. */
final class VideoPosition {
    static final int NO_SEEK=-1;
    private int observed, wanted=NO_SEEK, inFlight=NO_SEEK;
    private boolean ended;

    void restore(int position){observed=Math.max(0,position);}
    boolean ended(){return ended;}
    boolean seeking(){return wanted!=NO_SEEK;}
    boolean canSample(){return !ended && !seeking();}

    int resume(){return seeking()?wanted:observed;}
    int display(int duration){return ended?duration:resume();}

    void observe(int position){
        if(canSample())observed=Math.max(observed,position);
    }

    int requestSeek(int position){
        ended=false;
        wanted=Math.max(0,position);
        if(inFlight!=NO_SEEK)return NO_SEEK;
        inFlight=wanted;
        return inFlight;
    }

    int completeSeek(IntSupplier position){
        if(inFlight==NO_SEEK)return NO_SEEK;
        if(inFlight!=wanted){
            inFlight=wanted;
            return inFlight;
        }
        observed=Math.max(0,position.getAsInt());
        wanted=inFlight=NO_SEEK;
        return NO_SEEK;
    }

    void disconnect(){
        observed=resume();
        wanted=inFlight=NO_SEEK;
        ended=false;
    }

    boolean complete(){
        if(seeking())return false;
        observed=0;
        ended=true;
        return true;
    }
}
