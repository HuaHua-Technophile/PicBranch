package dev.picbranch;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.text.Layout;
import android.text.TextPaint;
import android.widget.TextView;
import androidx.core.graphics.ColorUtils;
import java.util.Objects;

/** Applies the shared contrast effect to opted-in text without changing its layout. */
public class EffectText extends TextView {
    public enum Surface {
        PHOTO(1,0,1,1),
        GLASS(.92f,.35f,.72f,.85f),
        WALLPAPER(.92f,.35f,.72f,.85f),
        // Keep the shadow close to caption strokes in both themes, with no downward drift.
        BELOW_THUMBNAIL(.40f,0,.72f,.85f);

        boolean needsWallpaper(){return this==WALLPAPER || this==BELOW_THUMBNAIL;}

        private final float radius,offset,edge,alpha;

        Surface(float radius,float offset,float edge,float alpha){
            this.radius=radius;this.offset=offset;this.edge=edge;this.alpha=alpha;
        }
    }

    private final SharedPreferences.OnSharedPreferenceChangeListener listener=(store,key)->refreshEffect(false);
    private final Runnable backgroundChanged=()->refreshEffect(false);
    private HomeBackground background;
    private Surface surface;
    private TextEffect preview,applied;
    private boolean listening;
    private static final float INK_EDGE_DP=.11f;
    private boolean reinforced;
    private float outlineEdgeDp;
    private int outlineColor;

    public EffectText(Context context){super(context);}

    public final void setEffectSurface(Surface value){setEffect(value,null);}

    public final void setPreviewEffect(Surface value,TextEffect effect){setEffect(value,effect);}

    private void setEffect(Surface value,TextEffect effect){
        if(surface==value && Objects.equals(preview,effect))return;
        surface=value;
        preview=effect;
        refreshEffect(true);
        updateSubscription();
    }

    @Override public void setTextColor(int color){
        int previous=getCurrentTextColor();
        super.setTextColor(color);
        if(surface!=null && contrastColor(previous)!=contrastColor(color))applyEffect();
    }

    @Override protected void onAttachedToWindow(){
        super.onAttachedToWindow();
        if(surface!=null){
            updateSubscription();
            refreshEffect(false);
        }
    }

    @Override protected void onDetachedFromWindow(){
        if(listening){
            TextEffect.unlisten(getContext(),listener);
            listening=false;
        }
        stopWatchingBackground();
        super.onDetachedFromWindow();
    }

    private void updateSubscription(){
        boolean observe=surface!=null && preview==null && isAttachedToWindow();
        if(observe!=listening){
            listening=observe;
            if(observe)TextEffect.listen(getContext(),listener);
            else TextEffect.unlisten(getContext(),listener);
        }
        if(observe && surface.needsWallpaper()){
            if(background==null){
                background=App.get(getContext()).homeBackground();
                background.listen(backgroundChanged);
            }
        }else stopWatchingBackground();
    }

    private void stopWatchingBackground(){
        if(background==null)return;
        background.unlisten(backgroundChanged);
        background=null;
    }

    private void refreshEffect(boolean surfaceChanged){
        boolean paintable=surface!=null && (!surface.needsWallpaper() || preview!=null
                || App.get(getContext()).homeBackground().hasImage());
        TextEffect next=paintable?(preview!=null?preview:TextEffect.current(getContext())):null;
        if(!surfaceChanged && Objects.equals(applied,next))return;
        applied=next;
        applyEffect();
    }

    private void applyEffect(){
        float radius=0,offset=0;
        int shade=Color.TRANSPARENT;
        outlineEdgeDp=0;
        boolean reinforce=surface==Surface.BELOW_THUMBNAIL && applied!=null && applied.mode()==TextEffect.Mode.SHADOW
                && contrastColor(getCurrentTextColor())==Color.WHITE;
        if(reinforce!=reinforced){
            reinforced=reinforce;
            getPaint().setStyle(reinforce?Paint.Style.FILL_AND_STROKE:Paint.Style.FILL);
            getPaint().setStrokeWidth(reinforce?2f*INK_EDGE_DP*getResources().getDisplayMetrics().density:0);
        }
        if(surface!=null && applied!=null){
            TextEffect.Level level=applied.level();
            int contrast=contrastColor(getCurrentTextColor());
            if(applied.mode()==TextEffect.Mode.OUTLINE){
                outlineEdgeDp=surface.edge*level.outlineEdgeDp;
                outlineColor=ColorUtils.setAlphaComponent(contrast,Math.round(232*surface.alpha));
            }else if(reinforce){
                // A narrow white silhouette stays dense next to black strokes on dark wallpaper.
                // Reuse the layout pass for both regular lines and fading thumbnail titles.
                outlineEdgeDp=level.shadowRadiusDp*.24f+INK_EDGE_DP;
                outlineColor=ColorUtils.setAlphaComponent(contrast,255-(255-level.shadowAlpha)/3);
            }else{
                float density=getResources().getDisplayMetrics().density;
                radius=level.shadowRadiusDp*surface.radius*density;
                offset=surface.offset*density;
                int alpha=Math.round(level.shadowAlpha*surface.alpha);
                if(surface==Surface.BELOW_THUMBNAIL)alpha=255-(255-level.shadowAlpha)/3;
                shade=ColorUtils.setAlphaComponent(contrast,alpha);
            }
        }
        setShadowLayer(radius,0,offset,shade);
        invalidate();
    }

    private static int contrastColor(int foreground){
        return ColorUtils.calculateLuminance(foreground)>=.18?Color.BLACK:Color.WHITE;
    }

    @Override protected void onDraw(Canvas canvas){
        Layout layout=getLayout();
        if(outlineEdgeDp>0 && layout!=null){
            int saved=canvas.save();
            canvas.translate(getCompoundPaddingLeft(),getTotalPaddingTop());
            drawOutline(canvas,layout);
            canvas.restoreToCount(saved);
        }
        super.onDraw(canvas);
    }

    protected final void drawOutline(Canvas canvas,Layout layout){
        if(outlineEdgeDp<=0)return;
        TextPaint paint=layout.getPaint();
        Paint.Style style=paint.getStyle();
        Paint.Join join=paint.getStrokeJoin();
        float width=paint.getStrokeWidth();
        int color=paint.getColor();
        float density=getResources().getDisplayMetrics().density;
        float scale=Math.min(1f,paint.getTextSize()/(12f*density));
        try{
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setStrokeWidth(2f*outlineEdgeDp*density*scale);
            paint.setColor(outlineColor);
            layout.draw(canvas);
        }finally{
            paint.setStyle(style);
            paint.setStrokeJoin(join);
            paint.setStrokeWidth(width);
            paint.setColor(color);
        }
    }
}
