package dev.picbranch;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import androidx.annotation.RequiresApi;
import androidx.core.graphics.ColorUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.WeakHashMap;

/** A frosted surface over a sibling scene. Its contents remain sharp and interactive. */
public class GlassPane extends LinearLayout {
    public enum Layer {
        CHROME(.23f,.30f,.54f,.60f),
        MEDIA_CHROME(.67f,.72f,.77f,.80f),
        READER_CHROME(.54f,.56f,.62f,.65f),
        DOCK(.17f,.24f,.48f,.56f),
        DIALOG(.36f,.39f,.62f,.65f),
        PANEL(.32f,.33f),
        FLOATING(.28f,.36f,.54f,.62f),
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

    private final int radius,radiusDp;
    private int blurRadius,refraction,bendWidth;
    private Layer layer;
    private final Path mask=new Path();
    private final RectF glassEdge=new RectF();
    private final Paint lightRim=new Paint(Paint.ANTI_ALIAS_FLAG);
    private GradientDrawable translucent, fallback;
    private final int[] origin=new int[2], behind=new int[2];
    private Scene scene;
    private Blur blur;
    private boolean unsupported;
    private int revealHeight=-1;

    public GlassPane(Context context,int radiusDp) {
        this(context,radiusDp,Layer.CHROME);
    }

    public GlassPane(Context context,int radiusDp,Layer layer) {
        super(context);
        radius=dp(context,radiusDp);
        lightRim.setStyle(Paint.Style.STROKE);
        this.radiusDp=radiusDp;
        setLayer(layer);
        setWillNotDraw(false);
        setOutlineProvider(new ViewOutlineProvider(){
            @Override public void getOutline(View view,Outline outline) {
                int height=visibleHeight();
                if(view.getWidth()>0 && height>0)
                    outline.setRoundRect(0,0,view.getWidth(),height,radius);
                if(GlassPane.this.layer==Layer.DOCK)outline.setAlpha(.58f);
            }
        });
    }

    public void setLayer(Layer next){
        if(layer==next)return;
        layer=next;
        Context context=getContext();
        boolean dock=layer==Layer.DOCK;
        blurRadius=dp(context,layer==Layer.READER_CHROME?5:dock?13:chrome(layer)?11:15);
        refraction=dp(context,dock?8:radiusDp>0?4:0);
        bendWidth=dp(context,dock?16:10);
        lightRim.setStrokeWidth(getResources().getDisplayMetrics().density*(dock?1.1f:.72f));
        translucent=surface(context,radiusDp,layer,true);
        fallback=surface(context,radiusDp,layer,false);
        blur=null;
        updateShape(getWidth(),visibleHeight());
        invalidateOutline();
        invalidate();
    }

    private static boolean chrome(Layer layer){
        return layer==Layer.CHROME || layer==Layer.MEDIA_CHROME || layer==Layer.READER_CHROME;
    }

    public void backdrop(Scene next) {
        if(scene==next)return;
        if(scene!=null)scene.overlays.remove(this);
        scene=next;
        if(next!=null)next.overlays.add(this);
        invalidate();
    }

    private int visibleHeight(){return revealHeight<0?getHeight():Math.min(revealHeight,getHeight());}

    void revealHeight(int height){
        if(revealHeight==height)return;
        revealHeight=height;
        updateShape(getWidth(),visibleHeight());
        invalidateOutline();
        invalidate();
    }

    private void updateShape(int width,int height){
        mask.rewind();
        mask.addRoundRect(0,0,width,height,radius,radius,Path.Direction.CW);
        translucent.setBounds(0,0,width,height);
        fallback.setBounds(0,0,width,height);
        float inset=lightRim.getStrokeWidth()/2f;
        glassEdge.set(inset,inset,width-inset,height-inset);
    }

    @Override protected void onDetachedFromWindow(){
        blur=null;
        super.onDetachedFromWindow();
    }

    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
        super.onSizeChanged(w,h,oldW,oldH);
        updateShape(w,visibleHeight());
        if(w==0||h==0)return;
        boolean light=Appearance.light(getContext());
        lightRim.setShader(new LinearGradient(w*.18f,0,w*.72f,h,new int[]{
                light?0xeaffffff:0x88ffffff,light?0x49ffffff:0x22ffffff,
                light?0x380f3128:0x46000000,light?0xaaffffff:0x58ffffff},
                new float[]{0,.30f,.73f,1},Shader.TileMode.CLAMP));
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
                    if(blur==null)blur=new Blur(blurRadius,refraction,bendWidth);
                    getLocationInWindow(origin);scene.getLocationInWindow(behind);
                    blur.draw(canvas,scene.frame(false),origin[0]-behind[0],origin[1]-behind[1],w,h,radius);
                    blurred=true;
                } catch(IllegalStateException|UnsupportedOperationException failure) {
                    unsupported=true;
                }
            }
            (blurred?translucent:fallback).draw(canvas);
            if(radius>0)canvas.drawRoundRect(glassEdge,radius,radius,lightRim);
        } finally { canvas.restoreToCount(saved); }
    }

    @Override protected void dispatchDraw(Canvas canvas){
        if(revealHeight<0){super.dispatchDraw(canvas);return;}
        int saved=canvas.save();
        try{canvas.clipPath(mask);super.dispatchDraw(canvas);}
        finally{canvas.restoreToCount(saved);}
    }

    public static GradientDrawable surface(Context context,int radiusDp,Layer layer){
        return surface(context,radiusDp,layer,true);
    }

    /** Inline surfaces sample the wallpaper only, avoiding a feedback loop through the page. */
    public static Drawable panel(View view,int radiusDp){
        return new WallpaperSurface(view,radiusDp);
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
        int rimAlpha=selected?216:layer==Layer.DOCK||chrome(layer)?84:128;
        panel.setStroke(dp(context,selected?2:1),ColorUtils.setAlphaComponent(rim,rimAlpha));
        return panel;
    }

    private static int dp(Context c,int size){return Math.round(size*c.getResources().getDisplayMetrics().density);}

    public static class Scene extends FrameLayout {
        private final List<GlassPane> overlays=new ArrayList<>(2);
        private final WeakHashMap<View,Boolean> panels=new WeakHashMap<>();
        private final FrameLayout wallpaper;
        private final ImageView artwork;
        private final HomeBackground background;
        private final Runnable backgroundChanged=this::showWallpaper;
        private final ViewTreeObserver.OnScrollChangedListener scroll=this::scrolled;
        private long sceneRevision,wallpaperRevision;
        private Frame sceneFrame,wallpaperFrame;

        public Scene(Context context){
            super(context);
            background=App.get(context).homeBackground();
            wallpaper=new FrameLayout(context);
            wallpaper.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            wallpaper.setBackgroundColor(Appearance.color(context,R.color.pb_background));
            View wash=new View(context);
            wash.setBackground(Appearance.wash(context));
            wallpaper.addView(wash,new LayoutParams(-1,dp(context,300)));
            artwork=new ImageView(context);
            artwork.setId(R.id.pb_home_background);
            artwork.setScaleType(ImageView.ScaleType.CENTER_CROP);
            artwork.setAlpha(Appearance.light(context)?.70f:.48f);
            wallpaper.addView(artwork,-1,-1);
            addView(wallpaper,-1,-1);
        }
        @Override protected void onAttachedToWindow(){
            super.onAttachedToWindow();
            getViewTreeObserver().addOnScrollChangedListener(scroll);
            background.listen(backgroundChanged);
            showWallpaper();
        }
        @Override protected void onDetachedFromWindow(){
            background.unlisten(backgroundChanged);
            getViewTreeObserver().removeOnScrollChangedListener(scroll);
            sceneFrame=null;wallpaperFrame=null;
            super.onDetachedFromWindow();
        }
        private void showWallpaper(){background.show(artwork);}

        @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
            super.onSizeChanged(w,h,oldW,oldH);
            wallpaperRevision++;
            scrolled();
        }
        @Override public void onDescendantInvalidated(View child,View target){
            super.onDescendantInvalidated(child,target);
            sceneRevision++;
            if(child==wallpaper){
                wallpaperRevision++;
                invalidatePanels();
            }
            invalidateChrome();
        }
        private void scrolled(){
            sceneRevision++;
            if(artwork.getDrawable()!=null)invalidatePanels();
            invalidateChrome();
        }
        private void invalidateChrome(){
            for(GlassPane pane:overlays)if(pane.isShown())pane.invalidate();
        }
        private void invalidatePanels(){
            for(View panel:panels.keySet())if(panel.isShown())panel.invalidate();
        }
        @RequiresApi(31)
        private RenderNode frame(boolean underlay){
            if(underlay){
                if(wallpaperFrame==null)wallpaperFrame=new Frame("PicBranch wallpaper",dp(getContext(),15));
                return wallpaperFrame.capture(wallpaper,wallpaperRevision);
            }
            if(sceneFrame==null)sceneFrame=new Frame("PicBranch page",0);
            return sceneFrame.capture(this,sceneRevision);
        }
    }

    private static final class WallpaperSurface extends Drawable {
        private final View owner;
        private final int radius;
        private final GradientDrawable tint,fallback;
        private final Path clip=new Path();
        private final int[] origin=new int[2],behind=new int[2];

        WallpaperSurface(View owner,int radiusDp){
            this.owner=owner;
            Context context=owner.getContext();
            radius=dp(context,radiusDp);
            tint=surface(context,radiusDp,Layer.PANEL,true);
            fallback=surface(context,radiusDp,Layer.PANEL,false);
        }
        @Override protected void onBoundsChange(Rect bounds){
            tint.setBounds(bounds);fallback.setBounds(bounds);
            clip.rewind();
            clip.addRoundRect(new RectF(bounds),radius,radius,Path.Direction.CW);
        }
        @Override public void draw(Canvas canvas){
            if(Build.VERSION.SDK_INT>=31 && canvas.isHardwareAccelerated()){
                for(ViewParent parent=owner.getParent();parent!=null;parent=parent.getParent()){
                    if(parent instanceof Scene scene){
                        scene.panels.put(owner,Boolean.TRUE);
                        if(scene.artwork.getDrawable()!=null && scene.wallpaper.getWidth()>0 && scene.wallpaper.getHeight()>0){
                            drawWallpaper(canvas,scene);
                            tint.draw(canvas);
                            return;
                        }
                        break;
                    }
                }
            }
            fallback.draw(canvas);
        }
        @RequiresApi(31)
        private void drawWallpaper(Canvas canvas,Scene scene){
            owner.getLocationInWindow(origin);
            scene.wallpaper.getLocationInWindow(behind);
            int saved=canvas.save();
            canvas.clipPath(clip);
            canvas.translate(behind[0]-origin[0],behind[1]-origin[1]);
            canvas.drawRenderNode(scene.frame(true));
            canvas.restoreToCount(saved);
        }
        @Override public void setAlpha(int alpha){tint.setAlpha(alpha);fallback.setAlpha(alpha);invalidateSelf();}
        @Override public void setColorFilter(ColorFilter filter){tint.setColorFilter(filter);fallback.setColorFilter(filter);invalidateSelf();}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
        @Override public void getOutline(Outline outline){tint.getOutline(outline);}
    }

    @RequiresApi(31)
    private static final class Frame {
        private final RenderNode node;
        private long revision=Long.MIN_VALUE;
        Frame(String name,int blur){
            node=new RenderNode(name);
            if(blur>0)node.setRenderEffect(RenderEffect.createBlurEffect(blur,blur,Shader.TileMode.CLAMP));
        }
        RenderNode capture(View source,long next){
            int width=source.getWidth(),height=source.getHeight();
            if(revision!=next || !node.hasDisplayList() || width!=node.getWidth() || height!=node.getHeight()){
                node.setPosition(0,0,width,height);
                Canvas recording=node.beginRecording(width,height);
                try{source.draw(recording);}finally{node.endRecording();}
                revision=next;
            }
            return node;
        }
    }

    @RequiresApi(31)
    private static final class Blur {
        private final RenderNode node=new RenderNode("PicBranch glass backdrop");
        private final int padding,refraction,bendWidth;
        private final RenderEffect blur;
        private int lastWidth,lastHeight;
        private int lastX,lastY;
        private RenderNode recordedScene;
        private boolean lensUnavailable;
        Blur(int radius,int refraction,int bendWidth){
            padding=radius*2;
            this.refraction=refraction;this.bendWidth=bendWidth;
            blur=RenderEffect.createBlurEffect(radius,radius,Shader.TileMode.CLAMP);
            node.setRenderEffect(blur);
        }
        void draw(Canvas canvas,RenderNode scene,int x,int y,int width,int height,int radius){
            boolean resized=lastWidth!=width || lastHeight!=height;
            if(Build.VERSION.SDK_INT>=33 && refraction>0 && !lensUnavailable && resized){
                try{node.setRenderEffect(Lens.create(blur,width,height,padding,radius,refraction,bendWidth));}
                catch(IllegalArgumentException|IllegalStateException unavailable){lensUnavailable=true;}
            }
            // The child display list can refresh independently of the glass crop.
            if(resized || recordedScene!=scene || x!=lastX || y!=lastY || !node.hasDisplayList()){
                node.setPosition(-padding,-padding,width+padding,height+padding);
                Canvas recording=node.beginRecording(width+padding*2,height+padding*2);
                try {
                    recording.translate(padding-x,padding-y);
                    recording.drawRenderNode(scene);
                } finally { node.endRecording(); }
                recordedScene=scene;
                lastX=x;lastY=y;lastWidth=width;lastHeight=height;
            }
            canvas.drawRenderNode(node);
        }
    }

    @RequiresApi(33)
    private static final class Lens {
        private static final String SHADER="""
                uniform shader page;
                uniform float2 center;
                uniform float2 halfSize;
                uniform float3 lens;
                half4 main(float2 p) {
                    float2 local = p - center;
                    float2 sides = abs(local) - (halfSize - lens.x);
                    float2 corner = max(sides, float2(0.0));
                    float inner = lens.x - length(corner) - min(max(sides.x, sides.y), 0.0);
                    float2 normal = dot(corner, corner) > 0.001
                        ? normalize(corner) * sign(local)
                        : (sides.x > sides.y ? float2(sign(local.x), 0.0) : float2(0.0, sign(local.y)));
                    float rim = 1.0 - smoothstep(0.0, lens.y, max(inner, 0.0));
                    half4 glass = page.eval(p - normal * (lens.z * rim * rim));
                    half gray = dot(glass.rgb, half3(0.2126, 0.7152, 0.0722));
                    return half4(clamp(mix(half3(gray), glass.rgb, 1.12), 0.0, glass.a), glass.a);
                }
                """;

        static RenderEffect create(RenderEffect blur,int width,int height,int padding,int radius,int strength,int bend){
            RuntimeShader shader=new RuntimeShader(SHADER);
            shader.setFloatUniform("center",width/2f+padding,height/2f+padding);
            shader.setFloatUniform("halfSize",width/2f,height/2f);
            shader.setFloatUniform("lens",Math.min(radius,Math.min(width,height)/2f),bend,strength);
            return RenderEffect.createChainEffect(RenderEffect.createRuntimeShaderEffect(shader,"page"),blur);
        }
    }
}
