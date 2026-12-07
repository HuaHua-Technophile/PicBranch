package dev.picbranch;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.BitmapDrawable;
import android.view.View;
import android.view.ViewGroup;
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
    private static final int SYSTEM=1<<HomeNavigation.SYSTEM;
    private static final int CUSTOM=1<<HomeNavigation.CUSTOM;
    private static final int HISTORY=1<<HomeNavigation.HISTORY;
    private static final int ALL_PAGES=SYSTEM|CUSTOM|HISTORY|(1<<HomeNavigation.SETTINGS);

    private record Pose(float x,float y,float width,float height,float alpha) {}
    private record Track(Action action,Pose from,Pose to,int delay,int duration,boolean enter) {}

    private static final class Action {
        final View view;
        final int slot;
        final int pages;
        Pose pose;
        BitmapDrawable ghost;
        boolean target;

        Action(View view,int slot,int pages){
            this.view=view;
            this.slot=slot;
            this.pages=pages;
        }

        boolean visibleOn(int tab){
            return (pages&(1<<tab))!=0;
        }
    }

    private final ViewGroup header;
    private final List<Action> actions=new ArrayList<>();
    private ValueAnimator animation;
    private ViewTreeObserver.OnPreDrawListener preDraw;
    private int tab=HomeNavigation.SYSTEM;
    private boolean searching;
    HeaderActionMotion(ViewGroup header,View[] albumActions,View add,View[] historyActions,View search){
        this.header=header;
        int slot=0;
        for(View action:albumActions)slot=add(action,slot,SYSTEM|CUSTOM);
        int searchSlot=add(add,slot,CUSTOM);
        slot=0;
        for(View action:historyActions)slot=add(action,slot,HISTORY);
        add(search,Math.max(searchSlot,slot),ALL_PAGES);
    }

    private int add(View action,int slot,int pages){
        actions.add(new Action(action,slot,pages));
        return slot+FloatingToolbar.span(action);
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
            if(!waitingForLayout)action.pose=capture(action);
            action.target=action.visibleOn(tab);
            if(action.target){
                movingShared|=action.pose!=null && action.pose.alpha()>.001f && action.pages!=ALL_PAGES;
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
        int shift=direction*dp(9);
        for(Action action:actions){
            Pose before=action.pose;
            View view=action.view;
            int stagger=action.slot*STAGGER_MS;
            if(action.target){
                boolean enter=before==null;
                Pose end=new Pose(view.getLeft()+view.getWidth()/2f,view.getTop()+view.getHeight()/2f,
                        view.getWidth(),view.getHeight(),1);
                Pose begin=enter?offsetAndFade(end,shift):before;
                int delay=stagger+(enter?(replacing?88:14):0);
                if(!begin.equals(end))tracks.add(new Track(action,begin,end,delay,TRANSITION_MS-delay,enter));
                draw(action,begin.x(),begin.y(),begin.width(),begin.height(),begin.alpha());
            }else if(action.ghost!=null){
                Pose end=offsetAndFade(before,-shift);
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
                float bounce=track.enter()?(float)Math.sin(Math.PI*step)*step*.12f:0;
                draw(track.action(),mix(from.x(),to.x(),eased),mix(from.y(),to.y(),eased),
                        mix(from.width(),to.width(),eased)+to.width()*bounce,
                        mix(from.height(),to.height(),eased)+to.height()*bounce,mix(from.alpha(),to.alpha(),eased));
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
            boolean visible=!searching && action.visibleOn(tab);
            view.setVisibility(visible?View.VISIBLE:View.GONE);
            view.setAlpha(1);
            view.setScaleX(1);
            view.setScaleY(1);
            view.setTranslationX(0);
            view.setTranslationY(0);
            compensateGlyphs(view,1);
            setInteractive(view,visible);
        }
    }

    private static Pose capture(Action action){
        if(action.ghost!=null){
            var bounds=action.ghost.getBounds();
            return new Pose(bounds.exactCenterX(),bounds.exactCenterY(),bounds.width(),bounds.height(),
                    action.ghost.getAlpha()/255f);
        }
        View view=action.view;
        if(view.getVisibility()!=View.VISIBLE || view.getWidth()==0 || view.getHeight()==0)return null;
        float halfWidth=view.getWidth()/2f,halfHeight=view.getHeight()/2f;
        return new Pose(view.getX()+halfWidth,view.getY()+halfHeight,
                view.getWidth()*view.getScaleX(),view.getHeight()*view.getScaleY(),view.getAlpha());
    }

    private static Pose offsetAndFade(Pose pose,int shift){
        return new Pose(pose.x()+shift,pose.y(),pose.width()*RESTING_SCALE,pose.height()*RESTING_SCALE,0);
    }

    private static void draw(Action action,float x,float y,float width,float height,float alpha){
        if(action.ghost!=null){
            BitmapDrawable ghost=action.ghost;
            ghost.setBounds(Math.round(x-width/2),Math.round(y-height/2),Math.round(x+width/2),Math.round(y+height/2));
            ghost.setAlpha(Math.round(alpha*255));
        }else{
            View view=action.view;
            // Reproduce the old visual rectangle in the new slot before the first draw.
            view.setTranslationX(x-view.getLeft()-view.getWidth()/2f);
            view.setTranslationY(y-view.getTop()-view.getHeight()/2f);
            float scaleX=view.getWidth()>0?width/view.getWidth():1;
            float scaleY=view.getHeight()>0?height/view.getHeight():1;
            view.setScaleX(scaleX);
            view.setScaleY(scaleY);
            view.setAlpha(alpha);
            // The track stretches to match its slot. Its icons keep their optical proportions.
            compensateGlyphs(view,scaleY>0?scaleX/scaleY:1);
        }
    }

    private static void compensateGlyphs(View view,float scale){
        if(view instanceof ChromeIconButton icon){
            icon.compensateSlotScale(scale);
        }else if(view instanceof SegmentedChoice group){
            for(int i=0;i<group.getChildCount();i++){
                if(group.option(i) instanceof ChromeIconButton icon)icon.compensateSlotScale(scale);
            }
        }
    }

    private void saveGhost(Action action){
        View view=action.view;
        Pose pose=action.pose;
        if(pose.alpha()<=.001f || view.getWidth()==0 || view.getHeight()==0)return;
        Bitmap bitmap=Bitmap.createBitmap(view.getWidth(),view.getHeight(),Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(bitmap));
        action.ghost=new BitmapDrawable(header.getResources(),bitmap);
        header.getOverlay().add(action.ghost);
        draw(action,pose.x(),pose.y(),pose.width(),pose.height(),pose.alpha());
    }

    private void removeGhost(Action action){
        if(action.ghost==null)return;
        header.getOverlay().remove(action.ghost);
        action.ghost=null;
    }

    private static void setInteractive(View view,boolean active){
        if(view instanceof SegmentedChoice group){
            // A mode group moves as one surface while preserving individual focus targets.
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
