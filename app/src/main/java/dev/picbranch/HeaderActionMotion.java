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

    enum Mode { BROWSE,SEARCH,SELECTION }

    record Pose(float x,float y,float width,float height,float alpha) {
        static Pose slot(View view){
            return slot(view,1f);
        }

        static Pose slot(View view,float alpha){
            return new Pose(view.getLeft()+view.getWidth()/2f,view.getTop()+view.getHeight()/2f,
                    view.getWidth(),view.getHeight(),alpha);
        }

        static Pose visible(View view){
            if(view.getVisibility()!=View.VISIBLE || view.getWidth()==0 || view.getHeight()==0)return null;
            Pose slot=slot(view);
            return new Pose(slot.x+view.getTranslationX(),slot.y+view.getTranslationY(),
                    slot.width*view.getScaleX(),slot.height*view.getScaleY(),view.getAlpha());
        }

        Pose offset(float dx,float dy){return new Pose(x+dx,y+dy,width,height,alpha);}

        Pose hidden(float dx,float dy){return new Pose(x+dx,y+dy,width*RESTING_SCALE,height*RESTING_SCALE,0);}

        void apply(View view){
            // Reproduce the visual rectangle without relaying out the action row.
            int viewWidth=view.getWidth(),viewHeight=view.getHeight();
            view.setTranslationX(x-view.getLeft()-viewWidth/2f);
            view.setTranslationY(y-view.getTop()-viewHeight/2f);
            float scaleX=viewWidth>0?width/viewWidth:1;
            float scaleY=viewHeight>0?height/viewHeight:1;
            view.setScaleX(scaleX);
            view.setScaleY(scaleY);
            view.setAlpha(alpha);
            compensateGlyphs(view,scaleY>0?scaleX/scaleY:1);
        }

        void apply(BitmapDrawable ghost){
            ghost.setBounds(Math.round(x-width/2),Math.round(y-height/2),Math.round(x+width/2),Math.round(y+height/2));
            ghost.setAlpha(Math.round(alpha*255));
        }

        Pose interpolate(Pose end,float eased){
            return new Pose(mix(x,end.x,eased),mix(y,end.y,eased),mix(width,end.width,eased),
                    mix(height,end.height,eased),mix(alpha,end.alpha,eased));
        }
    }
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
    private final View multiSelect;
    private final List<Action> actions=new ArrayList<>();
    private ValueAnimator animation;
    private ViewTreeObserver.OnPreDrawListener preDraw;
    private int tab=HomeNavigation.SYSTEM;
    private Mode mode=Mode.BROWSE;

    HeaderActionMotion(ViewGroup header,View[] albumActions,View add,View multiSelect,View[] historyActions,View search,View createPlaylist){
        this.header=header;
        this.multiSelect=multiSelect;
        int slot=0;
        for(View action:albumActions)slot=add(action,slot,SYSTEM|CUSTOM);
        slot=add(add,slot,CUSTOM);
        int searchSlot=add(multiSelect,slot,SYSTEM|CUSTOM);
        slot=0;
        for(View action:historyActions)slot=add(action,slot,HISTORY);
        add(createPlaylist,0,1<<HomeNavigation.PLAYLISTS);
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
        if(mode!=Mode.BROWSE || !animate || !header.isLaidOut() || !header.isShown() || !ValueAnimator.areAnimatorsEnabled()){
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
            if(header.isShown() && ValueAnimator.areAnimatorsEnabled())start(direction,replacing);
            else finish();
            return true;
        };
        header.getViewTreeObserver().addOnPreDrawListener(preDraw);
        header.invalidate();
    }

    void cancel(){
        stop();
        finish();
    }

    void mode(Mode value){
        mode=value;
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
                Pose end=Pose.slot(view);
                Pose begin=enter?end.hidden(shift,0):before;
                int delay=stagger+(enter?(replacing?88:14):0);
                if(!begin.equals(end))tracks.add(new Track(action,begin,end,delay,TRANSITION_MS-delay,enter));
                begin.apply(view);
            }else if(action.ghost!=null){
                Pose end=before.hidden(-shift,0);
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
                Pose position=from.interpolate(to,eased);
                if(track.action().ghost!=null)position.apply(track.action().ghost);
                else new Pose(position.x(),position.y(),position.width()+to.width()*bounce,
                        position.height()+to.height()*bounce,position.alpha()).apply(track.action().view);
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
            boolean visible=action.visibleOn(tab) && (mode==Mode.BROWSE || mode==Mode.SEARCH && view==multiSelect);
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
        return Pose.visible(action.view);
    }

    static float ease(float progress){return EASE.getInterpolation(Math.max(0,Math.min(1,progress)));}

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
        pose.apply(action.ghost);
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
