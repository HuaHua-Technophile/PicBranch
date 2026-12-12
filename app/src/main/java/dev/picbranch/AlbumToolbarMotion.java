package dev.picbranch;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.BitmapDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.PathInterpolator;
import java.util.ArrayList;
import java.util.List;
import dev.picbranch.HeaderActionMotion.Pose;

/** Transfers the geometry of shared controls and the artwork of outgoing controls between windows. */
final class AlbumToolbarMotion {
    private static final float REPLACE_AT=.40f;
    private static final float DISABLED_ALPHA=.45f;
    private static final PathInterpolator BACK_EASE=new PathInterpolator(.3f,.05f,.25f,1f);

    record Actions(View scope,View layout,View sort,View display,View selection,View replaceable){
        List<View> shared(){return List.of(scope,layout,sort,display,selection);}
    }

    record Snapshot(Origin[] shared,List<Ghost> outgoing,boolean scopeLeaves,int width,int direction,int left,int top){}
    private record Origin(Pose pose,int selected,float selectionPosition){}
    private record Ghost(Pose pose,Bitmap image){}
    private record Overlay(Pose pose,BitmapDrawable image){}

    private final ViewGroup row;
    private final List<View> shared;
    private final View back,scan,selection;
    private final List<Overlay> outgoing=new ArrayList<>();
    private Snapshot source;
    private boolean overlaysAttached;
    private int dx,dy;

    AlbumToolbarMotion(ViewGroup row,Actions actions,View back){
        this.row=row;
        this.shared=actions.shared();
        this.back=back;
        scan=actions.replaceable();
        selection=actions.selection();
    }

    static Snapshot capture(View row,Actions actions,List<View> branding,boolean scopeContinues){
        if(Pose.visible(actions.layout())==null)return null;
        Origin[] shared=actions.shared().stream().map(AlbumToolbarMotion::origin).toArray(Origin[]::new);
        List<Ghost> outgoing=new ArrayList<>();
        saveGhost(outgoing,actions.replaceable());
        for(View view:branding)saveGhost(outgoing,view);
        boolean scopeLeaves=!scopeContinues && shared[0]!=null;
        if(scopeLeaves)saveGhost(outgoing,actions.scope());
        int[] location=new int[2];
        row.getLocationInWindow(location);
        return new Snapshot(shared,List.copyOf(outgoing),scopeLeaves,((View)row.getParent()).getWidth(),
                row.getLayoutDirection(),location[0],location[1]);
    }

    private static Origin origin(View view){
        Pose pose=Pose.visible(view);
        if(pose==null)return null;
        if(view instanceof SegmentedChoice group)return new Origin(pose,group.selectedIndex(),group.toolbarSelectionPosition());
        return new Origin(pose,-1,-1);
    }

    private static void saveGhost(List<Ghost> outgoing,View view){
        Pose pose=Pose.visible(view);
        if(pose==null || pose.alpha()<=.001f)return;
        float scale=Math.min(1,256f/Math.max(view.getWidth(),view.getHeight()));
        Bitmap bitmap=Bitmap.createBitmap(Math.max(1,Math.round(view.getWidth()*scale)),
                Math.max(1,Math.round(view.getHeight()*scale)),Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(bitmap);
        canvas.scale(scale,scale);
        view.draw(canvas);
        outgoing.add(new Ghost(pose,bitmap));
    }

    void begin(Snapshot snapshot){
        source=snapshot;
        if(source==null)return;
        for(Ghost ghost:source.outgoing())outgoing.add(new Overlay(ghost.pose(),new BitmapDrawable(row.getResources(),ghost.image())));
    }

    void layout(){
        if(source==null || row.getWidth()==0)return;
        if(row.getWidth()!=source.width() || row.getLayoutDirection()!=source.direction()){
            attachOverlays(false);
            outgoing.clear();
            for(int i=0;i<shared.size();i++){
                View view=shared.get(i);
                slot(view).apply(view);
                drawSelection(view,source.shared()[i],1);
            }
            source=null;
            Pose.slot(scan).apply(scan);
            return;
        }
        int[] location=new int[2];
        row.getLocationInWindow(location);
        dx=source.left()-location[0];
        dy=source.top()-location[1];
    }

    void draw(float progress){
        if(row.getWidth()==0)return;
        int leading=row.getLayoutDirection()==View.LAYOUT_DIRECTION_RTL?1:-1;
        Pose backSlot=Pose.slot(back);
        backSlot.hidden(leading*dp(14),0).interpolate(backSlot,BACK_EASE.getInterpolation(progress)).apply(back);
        if(source==null)return;

        // A single fraction keeps the gap between adjacent shared controls continuous.
        float move=phase(progress,source.scopeLeaves()?REPLACE_AT:0,1);
        for(int i=0;i<shared.size();i++){
            View view=shared.get(i);
            if(view.getParent()!=row || view.getVisibility()!=View.VISIBLE)continue;
            Origin old=source.shared()[i];
            Pose slot=slot(view);
            Pose start=old==null?slot.hidden(0,dp(8)):old.pose().offset(dx,dy);
            start.interpolate(slot,move).apply(view);
            drawSelection(view,old,move);
        }

        Pose scanSlot=Pose.slot(scan);
        scanSlot.hidden(0,dp(10)).interpolate(scanSlot,phase(progress,REPLACE_AT,1)).apply(scan);
        attachOverlays(progress<REPLACE_AT);
        if(!overlaysAttached)return;
        float exit=phase(progress,0,REPLACE_AT);
        for(Overlay overlay:outgoing){
            Pose start=overlay.pose().offset(dx,dy);
            start.interpolate(start.hidden(0,-dp(10)),exit).apply(overlay.image());
        }
    }

    void selectionAvailable(boolean available,float progress){
        selection.setEnabled(available);
        if(source==null || progress>=1 || selection.getParent()!=row)selection.setAlpha(selectionAlpha());
    }

    private Pose slot(View view){
        return Pose.slot(view,view==selection?selectionAlpha():1f);
    }

    private float selectionAlpha(){return selection.isEnabled()?1f:DISABLED_ALPHA;}

    private static void drawSelection(View view,Origin old,float fraction){
        if(old==null || !(view instanceof SegmentedChoice group))return;
        int selected=group.selectedIndex();
        if(old.selected()!=selected || old.selectionPosition()!=selected)
            group.drawToolbarSelection(old.selected(),old.selectionPosition(),fraction);
    }

    private void attachOverlays(boolean attach){
        if(overlaysAttached==attach || outgoing.isEmpty())return;
        overlaysAttached=attach;
        for(Overlay overlay:outgoing){
            if(attach)row.getOverlay().add(overlay.image());
            else row.getOverlay().remove(overlay.image());
        }
    }

    void detach(){attachOverlays(false);}

    private static float phase(float progress,float start,float end){
        return HeaderActionMotion.ease((progress-start)/(end-start));
    }

    private float dp(int value){return row.getResources().getDisplayMetrics().density*value;}
}
