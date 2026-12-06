package dev.picbranch;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.BitmapDrawable;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.animation.LinearInterpolator;
import android.view.animation.PathInterpolator;
import java.util.ArrayList;
import java.util.List;

/** Each action moves between its own slots while the glass surface stays in place. */
final class HeaderActionMotion {
    private static final int TRANSITION_MS=240;
    private static final int STAGGER_MS=11;
    private static final int EXIT_MS=105;
    private static final float RESTING_SCALE=.84f;
    private static final PathInterpolator EASE=new PathInterpolator(.22f,.72f,.24f,1f);

    private record Pose(float left,float top,float alpha,float scale) {}
    private record Track(Action action,Pose from,Pose to,int delay,int duration,boolean enter) {}

    private static final class Action {
        final View view;
        final int slot;
        final boolean history,customOnly;
        Pose pose;
        BitmapDrawable ghost;
        boolean target;

        Action(View view,int slot,boolean history,boolean customOnly){
            this.view=view;
            this.slot=slot;
            this.history=history;
            this.customOnly=customOnly;
        }

        boolean visibleOn(int tab){
            if(history)return tab==HomeNavigation.HISTORY;
            if(customOnly)return tab==HomeNavigation.CUSTOM;
            return tab==HomeNavigation.SYSTEM || tab==HomeNavigation.CUSTOM;
        }
    }

    private final GlassPane header;
    private final View expandedOnly;
    private final List<Action> actions=new ArrayList<>();
    private ValueAnimator animation;
    private ViewTreeObserver.OnPreDrawListener preDraw;
    private int tab=HomeNavigation.SYSTEM;
    private boolean searching;
    private boolean compactAlbums;

    HeaderActionMotion(GlassPane header,View[] albumActions,View expandedOnly,View add,View[] historyActions){
        this.header=header;
        this.expandedOnly=expandedOnly;
        for(int i=0;i<albumActions.length;i++)actions.add(new Action(albumActions[i],i,false,false));
        actions.add(new Action(add,albumActions.length,false,true));
        int slot=0;
        for(View action:historyActions){
            actions.add(new Action(action,slot,true,false));
            slot+=action instanceof SegmentedChoice group?group.getChildCount():1;
        }
    }

    void select(int next,int direction,boolean animate){
        boolean waitingForLayout=preDraw!=null;
        stop();
        tab=next;
        if(searching || !animate || !header.isLaidOut()){
            finish();
            return;
        }

        boolean movingShared=false,leaving=false;
        for(Action action:actions){
            View view=action.view;
            if(!waitingForLayout && action.ghost==null){
                action.pose=view.getVisibility()==View.VISIBLE && view.getAlpha()>.001f && view.getWidth()>0
                        ?new Pose(view.getX(),view.getY(),view.getAlpha(),view.getScaleX()):null;
            }
            action.target=visibleOn(action,next);
            if(action.target){
                movingShared|=action.pose!=null;
                View interactive=view instanceof SegmentedChoice group?group.option(0):view;
                boolean retained=view.getVisibility()==View.VISIBLE && interactive.isClickable();
                removeGhost(action);
                view.setVisibility(View.VISIBLE);
                setInteractive(view,retained);
                if(action.pose==null)view.setAlpha(0);
            }else{
                if(action.pose!=null && action.ghost==null)saveGhost(action);
                leaving|=action.ghost!=null;
                setInteractive(view,false);
                view.setVisibility(View.GONE);
            }
        }
        boolean replacing=leaving && !movingShared;
        // Wait for the final slots once. Subsequent frames only transform individual icons.
        preDraw=()->{
            removePreDraw();
            start(direction,replacing);
            return true;
        };
        header.getViewTreeObserver().addOnPreDrawListener(preDraw);
        header.invalidate();
    }

    void cancel(){
        stop();
        finish();
    }

    void searching(boolean value){
        searching=value;
        cancel();
    }

    void compactAlbums(boolean compact){
        if(compactAlbums==compact)return;
        compactAlbums=compact;
        cancel();
    }

    private boolean visibleOn(Action action,int page){
        return action.visibleOn(page) && (!compactAlbums || action.view!=expandedOnly);
    }

    private void stop(){
        removePreDraw();
        ValueAnimator previous=animation;
        animation=null;
        if(previous!=null)previous.cancel();
    }

    private void removePreDraw(){
        if(preDraw==null)return;
        ViewTreeObserver observer=header.getViewTreeObserver();
        if(observer.isAlive())observer.removeOnPreDrawListener(preDraw);
        preDraw=null;
    }

    private void start(int direction,boolean replacing){
        List<Track> tracks=new ArrayList<>();
        for(Action action:actions){
            Pose before=action.pose;
            View view=action.view;
            int stagger=action.slot*STAGGER_MS;
            if(action.target){
                boolean enter=before==null;
                Pose end=new Pose(view.getLeft(),view.getTop(),1,1);
                Pose begin=enter?new Pose(end.left()+direction*dp(9),end.top(),0,RESTING_SCALE):before;
                int delay=stagger+(enter?(replacing?88:14):0);
                tracks.add(new Track(action,begin,end,delay,TRANSITION_MS-delay,enter));
                draw(action,begin);
            }else if(action.ghost!=null){
                Pose end=new Pose(before.left()-direction*dp(9),before.top(),0,RESTING_SCALE);
                tracks.add(new Track(action,before,end,stagger,EXIT_MS,false));
            }
        }
        if(tracks.isEmpty()){
            finish();
            return;
        }
        ValueAnimator next=ValueAnimator.ofFloat(0,TRANSITION_MS);
        next.setDuration(TRANSITION_MS);
        next.setInterpolator(new LinearInterpolator());
        next.addUpdateListener(value->{
            float elapsed=(float)value.getAnimatedValue();
            for(Track track:tracks){
                float step=Math.max(0,Math.min(1,(elapsed-track.delay())/track.duration()));
                float eased=EASE.getInterpolation(step);
                Pose from=track.from(),to=track.to();
                float scale=mix(from.scale(),to.scale(),eased);
                if(track.enter())scale+=(float)Math.sin(Math.PI*step)*step*.12f;
                draw(track.action(),new Pose(mix(from.left(),to.left(),eased),mix(from.top(),to.top(),eased),
                        mix(from.alpha(),to.alpha(),eased),scale));
            }
        });
        next.addListener(new AnimatorListenerAdapter(){
            @Override public void onAnimationEnd(Animator ended){
                if(animation!=ended)return;
                animation=null;
                finish();
            }
        });
        animation=next;
        next.start();
    }

    private void finish(){
        for(Action action:actions){
            removeGhost(action);
            action.pose=null;
            View view=action.view;
            boolean visible=!searching && visibleOn(action,tab);
            view.setVisibility(visible?View.VISIBLE:View.GONE);
            view.setAlpha(1);
            view.setScaleX(1);
            view.setScaleY(1);
            view.setTranslationX(0);
            view.setTranslationY(0);
            setInteractive(view,visible);
        }
    }

    private void draw(Action action,Pose pose){
        action.pose=pose;
        if(action.ghost!=null){
            BitmapDrawable ghost=action.ghost;
            int width=ghost.getBitmap().getWidth(),height=ghost.getBitmap().getHeight();
            float x=pose.left()+width*(1-pose.scale())/2,y=pose.top()+height*(1-pose.scale())/2;
            ghost.setBounds(Math.round(x),Math.round(y),Math.round(x+width*pose.scale()),Math.round(y+height*pose.scale()));
            ghost.setAlpha(Math.round(pose.alpha()*255));
        }else{
            View view=action.view;
            view.setTranslationX(pose.left()-view.getLeft());
            view.setTranslationY(pose.top()-view.getTop());
            view.setScaleX(pose.scale());
            view.setScaleY(pose.scale());
            view.setAlpha(pose.alpha());
        }
    }

    private void saveGhost(Action action){
        View view=action.view;
        if(view.getWidth()==0 || view.getHeight()==0)return;
        Bitmap bitmap=Bitmap.createBitmap(view.getWidth(),view.getHeight(),Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(bitmap));
        action.ghost=new BitmapDrawable(header.getResources(),bitmap);
        header.getOverlay().add(action.ghost);
        draw(action,action.pose);
    }

    private void removeGhost(Action action){
        if(action.ghost==null)return;
        header.getOverlay().remove(action.ghost);
        action.ghost=null;
    }

    private static void setInteractive(View view,boolean active){
        if(view instanceof SegmentedChoice group){
            // The historical modes move as one surface and remain individual focusable controls.
            group.setImportantForAccessibility(active?View.IMPORTANT_FOR_ACCESSIBILITY_YES:View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            for(int i=0;i<group.getChildCount();i++){
                View option=group.option(i);
                option.setClickable(active);
                option.setFocusable(active);
            }
            return;
        }
        view.setClickable(active);
        view.setFocusable(active);
        view.setImportantForAccessibility(active?View.IMPORTANT_FOR_ACCESSIBILITY_AUTO:View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    private static float mix(float from,float to,float progress){return from+(to-from)*progress;}
    private int dp(int value){return Math.round(value*header.getResources().getDisplayMetrics().density);}
}
