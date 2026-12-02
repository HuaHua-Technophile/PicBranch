package dev.picbranch;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.RequiresApi;
import androidx.core.graphics.ColorUtils;
import java.util.ArrayList;
import java.util.List;

/** A frosted surface over a sibling scene. Its contents remain sharp and interactive. */
public class GlassPane extends LinearLayout {
    public enum Layer {
        CHROME(.23f,.26f,.42f,.45f),
        DIALOG(.43f,.37f,.59f,.59f),
        PANEL(.32f,.30f),
        FLOATING(.44f,.45f,.58f,.60f),
        CONTROL(.12f,.12f),
        SELECTED(.22f,.23f);

        final float light,dark,lightFallback,darkFallback;
        Layer(float light,float dark){this(light,dark,light,dark);}
        Layer(float light,float dark,float lightFallback,float darkFallback){
            this.light=light;this.dark=dark;this.lightFallback=lightFallback;this.darkFallback=darkFallback;
        }
        float opacity(boolean lightTheme,boolean blurred){
            return lightTheme?(blurred?light:lightFallback):(blurred?dark:darkFallback);
        }
    }

    private final int radius;
    private final int blurRadius;
    private final int textShadow;
    private final Path mask=new Path();
    private final GradientDrawable translucent, fallback;
    private final int[] origin=new int[2], behind=new int[2];
    private Scene scene;
    private Blur blur;
    private boolean unsupported;

    public GlassPane(Context context,int radiusDp) {
        this(context,radiusDp,Layer.CHROME);
    }

    public GlassPane(Context context,int radiusDp,Layer layer) {
        super(context);
        radius=dp(context,radiusDp);
        boolean chrome=layer==Layer.CHROME;
        blurRadius=dp(context,chrome?9:16);
        textShadow=chrome?(Appearance.light(context)?0xe8ffffff:0xe8000000):Color.TRANSPARENT;
        translucent=surface(context,radiusDp,layer,true);
        fallback=surface(context,radiusDp,layer,false);
        setWillNotDraw(false);
        setOutlineProvider(new ViewOutlineProvider(){
            @Override public void getOutline(View view,Outline outline) {
                if(view.getWidth()>0 && view.getHeight()>0)
                    outline.setRoundRect(0,0,view.getWidth(),view.getHeight(),radius);
            }
        });
    }

    @Override public void onViewAdded(View child) {
        super.onViewAdded(child);
        if(textShadow!=Color.TRANSPARENT)outlineText(child);
    }

    private void outlineText(View view) {
        if(view instanceof TextView text) {
            float density=getResources().getDisplayMetrics().density;
            text.setShadowLayer(1.6f*density,0,.35f*density,textShadow);
        } else if(view instanceof ViewGroup group) {
            for(int i=0;i<group.getChildCount();i++)outlineText(group.getChildAt(i));
        }
    }

    public void backdrop(Scene next) {
        if(scene!=null)scene.overlays.remove(this);
        scene=next;
        if(next!=null)next.overlays.add(this);
        invalidate();
    }

    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
        super.onSizeChanged(w,h,oldW,oldH);
        mask.rewind();mask.addRoundRect(new RectF(0,0,w,h),radius,radius,Path.Direction.CW);
        translucent.setBounds(0,0,w,h);fallback.setBounds(0,0,w,h);
    }
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        int w=getWidth(),h=getHeight();
        if(w==0||h==0)return;
        int saved=canvas.save();
        try {
            canvas.clipPath(mask);
            boolean blurred=false;
            if(Build.VERSION.SDK_INT>=31 && canvas.isHardwareAccelerated() && !unsupported && scene!=null &&
                    scene.isLaidOut() && scene.isShown()){
                try {
                    if(blur==null)blur=new Blur(blurRadius);
                    getLocationInWindow(origin);scene.getLocationInWindow(behind);
                    blur.draw(canvas,scene,origin[0]-behind[0],origin[1]-behind[1],w,h);
                    blurred=true;
                } catch(IllegalStateException|UnsupportedOperationException failure) {
                    unsupported=true;
                }
            }
            (blurred?translucent:fallback).draw(canvas);
        } finally { canvas.restoreToCount(saved); }
    }

    public static GradientDrawable surface(Context context,int radiusDp,Layer layer){
        return surface(context,radiusDp,layer,true);
    }

    static GradientDrawable surface(Context context,int radiusDp,Layer layer,boolean blurred){
        boolean light=Appearance.light(context);
        int paper=Appearance.color(context,R.color.pb_surface);
        int accent=Appearance.color(context,R.color.pb_accent);
        boolean selected=layer==Layer.SELECTED;
        if(selected)paper=ColorUtils.blendARGB(paper,accent,.55f);
        int highlight=ColorUtils.blendARGB(paper,light?Color.WHITE:accent,light?.55f:.14f);
        int low=ColorUtils.blendARGB(paper,accent,light?.07f:.045f);
        int alpha=Math.round(layer.opacity(light,blurred)*255);
        GradientDrawable panel=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{ColorUtils.setAlphaComponent(highlight,alpha),ColorUtils.setAlphaComponent(low,alpha)});
        panel.setCornerRadius(dp(context,radiusDp));
        int rim=selected?accent:ColorUtils.blendARGB(
                Appearance.color(context,R.color.pb_divider),light?Color.WHITE:accent,light?.47f:.16f);
        int rimAlpha=selected?216:layer==Layer.CHROME?108:150;
        panel.setStroke(dp(context,selected?2:1),ColorUtils.setAlphaComponent(rim,rimAlpha));
        return panel;
    }

    private static int dp(Context c,int size){return Math.round(size*c.getResources().getDisplayMetrics().density);}

    public static class Scene extends FrameLayout {
        private final List<GlassPane> overlays=new ArrayList<>(2);
        public Scene(Context context){super(context);}
        @Override public void onDescendantInvalidated(View child,View target){
            super.onDescendantInvalidated(child,target);
            for(GlassPane pane:overlays)if(pane.isShown())pane.invalidate();
        }
    }

    @RequiresApi(31)
    private static final class Blur {
        private final RenderNode node=new RenderNode("PicBranch glass backdrop");
        private final int padding;
        Blur(int radius){
            padding=radius*2;
            node.setRenderEffect(RenderEffect.createBlurEffect(radius,radius,Shader.TileMode.CLAMP));
        }
        void draw(Canvas canvas,View scene,int x,int y,int width,int height){
            int w=width+padding*2,h=height+padding*2;
            node.setPosition(-padding,-padding,width+padding,height+padding);
            Canvas recording=node.beginRecording(w,h);
            try {
                recording.translate(padding-x,padding-y);
                scene.draw(recording);
            } finally { node.endRecording(); }
            canvas.drawRenderNode(node);
        }
    }
}
