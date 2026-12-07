package dev.picbranch;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.ActivityOptions;
import android.content.Intent;
import android.os.Build;
import android.view.View;
import java.util.List;

/** Hands off the visible shelf actions between two windows in the same task. */
final class AlbumEntry {
    private static final String FROM_SHELF="dev.picbranch.fromShelf";
    private static final String ACTIONS="dev.picbranch.shelfActions";
    private static long sequence;
    private static long waitingId;
    private static AlbumToolbarMotion.Snapshot waitingActions;

    private AlbumEntry(){}

    static void launch(Activity host,Intent intent,View row,View search,AlbumToolbarMotion.Actions actions,List<View> branding,
                       boolean scopeContinues){
        intent.putExtra(FROM_SHELF,true);
        if(ValueAnimator.areAnimatorsEnabled() && search.isShown() && row.getWidth()>0 && row.getHeight()>0){
            remember(row,intent,AlbumToolbarMotion.capture(row,actions,branding,scopeContinues));
        }
        host.startActivity(intent,ActivityOptions.makeCustomAnimation(host,0,0).toBundle());
        legacyWindowMotion(host);
    }

    private static void remember(View row,Intent intent,AlbumToolbarMotion.Snapshot snapshot){
        if(snapshot==null)return;
        long id=++sequence;
        waitingId=id;
        waitingActions=snapshot;
        intent.putExtra(ACTIONS,id);
        row.postDelayed(()->{if(waitingId==id){waitingId=0;waitingActions=null;}},2500);
    }

    static boolean fromShelf(Intent intent){return intent.getBooleanExtra(FROM_SHELF,false);}

    static AlbumToolbarMotion.Snapshot takeActions(Intent intent){
        if(waitingId==0 || waitingId!=intent.getLongExtra(ACTIONS,0))return null;
        AlbumToolbarMotion.Snapshot actions=waitingActions;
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
