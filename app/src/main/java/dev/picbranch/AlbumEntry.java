package dev.picbranch;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.ActivityOptions;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Build;
import android.view.View;

/** Hands off the visible shelf actions between two windows in the same task. */
final class AlbumEntry {
    private static final String FROM_SHELF="dev.picbranch.fromShelf";
    private static final String ACTIONS="dev.picbranch.shelfActions";
    private static long sequence;
    private static long waitingId;
    private static Bitmap waitingActions;

    private AlbumEntry(){}

    static void launch(Activity host,Intent intent,View row,View search){
        intent.putExtra(FROM_SHELF,true);
        if(ValueAnimator.areAnimatorsEnabled() && search.isShown() && row.getWidth()>0 && row.getHeight()>0){
            actions(row,search,intent);
        }
        host.startActivity(intent,ActivityOptions.makeCustomAnimation(host,0,0).toBundle());
        legacyWindowMotion(host);
    }

    private static void actions(View row,View search,Intent intent){
        // Cap the software snapshot independently of the display's density.
        int width=row.getWidth(),height=row.getHeight();
        float scale=Math.min(1f,1600f/width);
        Bitmap image=Bitmap.createBitmap(Math.round(width*scale),Math.max(1,Math.round(height*scale)),Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(image);
        canvas.scale(scale,scale);
        // The destination draws the live magnifier at the same slot throughout the handoff.
        canvas.clipOutRect(search.getX(),0,search.getX()+search.getWidth(),height);
        row.draw(canvas);
        long id=++sequence;
        waitingId=id;
        waitingActions=image;
        intent.putExtra(ACTIONS,id);
        row.postDelayed(()->{if(waitingId==id){waitingId=0;waitingActions=null;}},2500);
    }

    static boolean fromShelf(Intent intent){return intent.getBooleanExtra(FROM_SHELF,false);}

    static Bitmap takeActions(Intent intent){
        if(waitingId==0 || waitingId!=intent.getLongExtra(ACTIONS,0))return null;
        Bitmap actions=waitingActions;
        waitingId=0;
        waitingActions=null;
        return actions;
    }

    static void windowMotion(Activity host){
        if(Build.VERSION.SDK_INT>=34){
            host.overrideActivityTransition(Activity.OVERRIDE_TRANSITION_OPEN,0,0);
            host.overrideActivityTransition(Activity.OVERRIDE_TRANSITION_CLOSE,0,0);
        }
    }

    static void legacyWindowMotion(Activity host){
        if(Build.VERSION.SDK_INT<34)host.overridePendingTransition(0,0);
    }
}
