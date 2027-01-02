package dev.picbranch.ui;

import static dev.picbranch.AppLanguage.text;

import android.content.Context;
import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.ViewConfiguration;
import android.widget.ImageView;
import androidx.core.view.ViewCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;
import dev.picbranch.Appearance;
import dev.picbranch.R;
import dev.picbranch.render.RenderOptions;
import dev.picbranch.render.PictureSurface;
import dev.picbranch.render.PictureFit;

/** Pans within the image first. An outward single-finger drag at an edge goes to the pager. */
final class ZoomImage extends ImageView {
    private final Matrix transform = new Matrix();
    private final GestureDetector gestures;
    private final GestureDetector.SimpleOnGestureListener tapListener;
    private final ScaleGestureDetector pinch;
    private float zoom = 1, centerX, centerY;
    private boolean pinching;
    private boolean tracking;
    private boolean readerScrolling;
    private Runnable touchStarted, released;
    private Runnable accessibleClick, drawableChanged;
    private String fit = "contain";
    private int angle;
    interface Taps { void tap(float x,float y,boolean doubleTap); }
    interface TapPolicy { boolean immediate(float x,float y); }
    private Taps gesturesForReader;
    private TapPolicy tapPolicy;
    private TapPolicy deferDouble;
    private boolean pendingDouble;
    private float doubleX,doubleY;
    private long pressStart;
    private final int touchSlop;
    private boolean immediateTap,tapOnRelease;
    private java.util.function.IntConsumer pageSwipe;
    private Runnable detailsSwipe;
    private boolean detailsCandidate;
    private float downX,downY;
    private boolean multi, consumedPan, pendingAnchor, longPressed;
    private final PictureSurface surface;
    private RenderOptions options;
    private android.graphics.ColorFilter effectiveFilter;
    private boolean flipX,flipY;
    private float initialZoom=1;
    private int initialAnchor=4;
    private boolean viewportDragged;
    private ValueAnimator viewportFade;
    private final Paint viewportPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int viewportPaper,viewportOutline,viewportVisible;

    ZoomImage(Context context) {
        super(context);
        touchSlop=ViewConfiguration.get(context).getScaledTouchSlop();
        surface=new PictureSurface(this);
        options=new RenderOptions(context);
        viewportPaper=Appearance.color(context,R.color.pb_viewer);
        viewportOutline=Appearance.color(context,R.color.pb_text);
        viewportVisible=Appearance.color(context,R.color.pb_accent);
        setScaleType(ScaleType.MATRIX);
        setClickable(true);
        tapListener = new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) { return true; }
            @Override public boolean onDoubleTap(MotionEvent e) {
                detailsCandidate=false;
                float x=relativeX(e.getX()),y=relativeY(e.getY());
                // GestureDetector confirms a double tap on the second DOWN. Side effects
                // must wait until the second UP, while preset zoom keeps its original timing.
                if(deferDouble!=null && deferDouble.immediate(x,y)){
                    doubleX=x;doubleY=y;
                    // e is the first DOWN. downX/downY already belong to the second DOWN.
                    pendingDouble=!readerScrolling && sameDoubleCell(downX,downY);
                }else if(gesturesForReader!=null)gesturesForReader.tap(x,y,true);
                else zoomAt(x,y);
                return true;
            }
            @Override public boolean onSingleTapConfirmed(MotionEvent e) {
                return dispatchSingleTap(e.getX(),e.getY());
            }
            @Override public boolean onSingleTapUp(MotionEvent e) {
                detailsCandidate=false;
                tapOnRelease=immediateTap && !multi && !pinching && !longPressed;
                return tapOnRelease;
            }
            @Override public void onLongPress(MotionEvent e) {
                if(tracking && !multi && !pinching && isLongClickable() && performLongClick()){
                    longPressed=true;
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
            }
            @Override public boolean onScroll(MotionEvent a, MotionEvent b, float dx, float dy) {
                if (pinching || b.getPointerCount() > 1) return true;
                float scaledW = drawnWidth(), scaledH = drawnHeight();
                if (scaledW <= 0 || scaledH <= 0) {
                    getParent().requestDisallowInterceptTouchEvent(false);
                    return true;
                }
                float previousX = centerX,previousY=centerY;
                centerX -= dx / scaledW;
                centerY -= dy / scaledH;
                applyTransform();
                if(Math.abs(centerX-previousX)*scaledW>1 || Math.abs(centerY-previousY)*scaledH>1)
                    viewportDragged=true;
                if(Math.abs(centerX-previousX)*scaledW>1)consumedPan=true;
                if (Math.abs(dx) >= Math.abs(dy) && Math.abs(centerX - previousX) * scaledW < 0.5f) {
                    getParent().requestDisallowInterceptTouchEvent(false);
                }
                return true;
            }
        };
        gestures = new GestureDetector(context,tapListener);
        pinch = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScaleBegin(ScaleGestureDetector detector) {
                pinching = true;
                getParent().requestDisallowInterceptTouchEvent(true);
                return true;
            }
            @Override public boolean onScale(ScaleGestureDetector detector) {
                viewportDragged=true;
                zoomTo(zoom * detector.getScaleFactor(), detector.getFocusX(), detector.getFocusY());
                return true;
            }
        });
        pinch.setQuickScaleEnabled(false);
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if(action!=MotionEvent.ACTION_DOWN && !tracking)return true;
        if (action == MotionEvent.ACTION_DOWN) {
            pendingDouble=false;
            pressStart=event.getEventTime();
            tracking=true;
            clearViewport();
            invalidate();
            if(touchStarted!=null)touchStarted.run();
            detailsCandidate=detailsSwipe!=null && fitsPage();
            pinching = false;
            multi=false;consumedPan=false;longPressed=false;downX=event.getX();downY=event.getY();
            boolean immediate=tapPolicy!=null && tapPolicy.immediate(relativeX(downX),relativeY(downY));
            if(immediate!=immediateTap){
                cancelDetection(false);
                immediateTap=immediate;
                gestures.setOnDoubleTapListener(immediateTap?null:tapListener);
            }
            tapOnRelease=false;
            // Give the pager the first horizontal movement at fit-to-screen scale.
            // Handing it over after GestureDetector consumes the drag can lose a short swipe.
            getParent().requestDisallowInterceptTouchEvent(zoom > 1.001f || drawnWidth()>getWidth()+1);
        } else if (action == MotionEvent.ACTION_POINTER_DOWN) {
            multi=true;
            getParent().requestDisallowInterceptTouchEvent(true);
        }
        if(pendingDouble){
            if(action==MotionEvent.ACTION_CANCEL || event.getPointerCount()!=1 || multi
                    || event.getEventTime()-pressStart>=ViewConfiguration.getLongPressTimeout()
                    || movedBeyondTap(event.getX(),event.getY())
                    || action==MotionEvent.ACTION_UP && !sameDoubleCell(event.getX(),event.getY()))pendingDouble=false;
            for(int i=0;pendingDouble && i<event.getHistorySize();i++)
                if(movedBeyondTap(event.getHistoricalX(i),event.getHistoricalY(i)))pendingDouble=false;
        }
        pinch.onTouchEvent(event);
        gestures.onTouchEvent(event);
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            boolean single=action==MotionEvent.ACTION_UP && tapOnRelease;
            boolean doubleReleased=pendingDouble && action==MotionEvent.ACTION_UP && !multi && !pinching
                    && !longPressed && !viewportDragged && !readerScrolling;
            pendingDouble=false;
            tapOnRelease=false;
            tracking=false;
            if(action==MotionEvent.ACTION_UP && viewportDragged && !readerScrolling && isShown()
                    && ValueAnimator.areAnimatorsEnabled() && canDrawViewport()){
                if(viewportFade==null){
                    viewportFade=ValueAnimator.ofFloat(1,0).setDuration(150);
                    viewportFade.setInterpolator(null);
                    viewportFade.addUpdateListener(a->invalidate());
                }
                viewportFade.start();
            }
            if(!single && action==MotionEvent.ACTION_UP && pageSwipe!=null && !multi && !pinching && !consumedPan && !longPressed){
                float dx=event.getX()-downX,dy=event.getY()-downY;
                if(Math.abs(dx)>Math.max(36*getResources().getDisplayMetrics().density,getWidth()*.10f)
                        && Math.abs(dx)>Math.abs(dy)*1.35f)pageSwipe.accept(dx<0?1:-1);
            }
            if(detailsCandidate && detailsSwipe!=null && action==MotionEvent.ACTION_UP && !single
                    && !multi && !pinching && !longPressed && !viewportDragged && fitsPage()
                    && ReaderDetailsSwipe.matches(downX,downY,event.getX(),event.getY(),
                            getHeight(),getResources().getDisplayMetrics().density))detailsSwipe.run();
            detailsCandidate=false;
            pinching = false;
            if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(false);
            invalidate();
            if(doubleReleased && gesturesForReader!=null)gesturesForReader.tap(doubleX,doubleY,true);
            else if(single)dispatchSingleTap(downX,downY);
            if (released!=null) released.run();
        }
        return true;
    }

    void onGesture(Taps listener){gesturesForReader=listener;}
    void onTapPolicy(TapPolicy policy){tapPolicy=policy;}
    void deferDoubleTap(TapPolicy policy){deferDouble=policy;}

    private boolean sameDoubleCell(float x,float y){
        if(x<0 || y<0 || x>=getWidth() || y>=getHeight())return false;
        return third(doubleX)==third(relativeX(x)) && third(doubleY)==third(relativeY(y));
    }

    private static int third(float value){return value<1f/3f?0:value<2f/3f?1:2;}

    private boolean movedBeyondTap(float x,float y){
        float dx=x-downX,dy=y-downY;
        return dx*dx+dy*dy>touchSlop*touchSlop;
    }

    private float relativeX(float x){return x/Math.max(1,getWidth());}
    private float relativeY(float y){return y/Math.max(1,getHeight());}

    private boolean dispatchSingleTap(float x,float y){
        if(gesturesForReader!=null)gesturesForReader.tap(relativeX(x),relativeY(y),false);
        return reportTouchClick();
    }

    private void cancelDetection(boolean includeScale){
        long now=SystemClock.uptimeMillis();
        MotionEvent cancel=MotionEvent.obtain(now,now,MotionEvent.ACTION_CANCEL,0,0,0);
        try{
            gestures.onTouchEvent(cancel);
            if(includeScale)pinch.onTouchEvent(cancel);
        }finally{cancel.recycle();}
    }

    void resetTouchRecognition(){
        clearViewport();
        pendingDouble=false;
        cancelDetection(true);
        tapOnRelease=false;
        tracking=false;
        pinching=false;
    }
    void onAccessibleClick(Runnable listener){
        onAccessibleClick(listener,text(R.string.pb_reader_tools_toggle));
    }
    void onAccessibleClick(Runnable listener,String label){
        accessibleClick=listener;
        setFocusable(true);
        ViewCompat.replaceAccessibilityAction(this,AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_CLICK,
                label,(view,args)->performClick());
    }
    void onPageSwipe(java.util.function.IntConsumer handler){pageSwipe=handler;}
    void onDetailsSwipe(Runnable handler){detailsSwipe=handler;}
    private boolean fitsPage(){
        return !readerScrolling && ReaderDetailsSwipe.fits(zoom,drawnWidth(),drawnHeight(),getWidth(),getHeight());
    }
    void zoomAt(float x,float y){zoomTo(Math.abs(zoom-initialZoom)<.05f?Math.min(8,initialZoom*2.5f):initialZoom,
            x*getWidth(),y*getHeight());}
    boolean isTracking() { return tracking; }
    void onTouchStarted(Runnable listener) { touchStarted=listener; }
    void onReleased(Runnable listener) { released=listener; }
    void onDrawableChanged(Runnable listener) { drawableChanged=listener; }
    void readerMotion(boolean scrolling) {
        if(readerScrolling==scrolling)return;
        readerScrolling=scrolling;
        if(scrolling){detailsCandidate=false;pendingDouble=false;clearViewport();}
        invalidate();
    }

    void render(String nextFit,int degrees,android.graphics.ColorFilter filter,RenderOptions settings){
        boolean reset=!fit.equals(nextFit) || angle!=degrees;
        fit=nextFit;
        angle=degrees;
        if(settings!=null){
            options=settings;
            flipX=settings.flipX();flipY=settings.flipY();
            float z=settings.fixedScale()?settings.zoomPercent()/100f:1;
            int anchor=settings.fixedPosition()?settings.anchor():4;
            reset|=initialZoom!=z || initialAnchor!=anchor;
            initialZoom=z;initialAnchor=anchor;
        }
        if(reset)resetPosition();
        effectiveFilter=options.colorFilter(filter);
        setColorFilter(effectiveFilter);
        applyTransform();
        invalidate();
    }
    private void resetPosition(){zoom=initialZoom;centerX=0;centerY=0;pendingAnchor=true;}

    private boolean swapped() { return angle==90 || angle==270; }
    private float dimension(boolean x) {
        Drawable d = getDrawable();
        return d==null ? 0 : x!=swapped() ? d.getIntrinsicWidth() : d.getIntrinsicHeight();
    }
    private float baseScale(boolean x) {
        float w=dimension(true), h=dimension(false);
        if (w<=0 || h<=0 || getWidth()<=0 || getHeight()<=0) return 0;
        return PictureFit.scale(fit,getWidth()/w,getHeight()/h,x);
    }
    private float drawnWidth() { return dimension(true)*baseScale(true)*zoom; }
    private float drawnHeight() { return dimension(false)*baseScale(false)*zoom; }

    private void zoomTo(float next, float x, float y) {
        float w = drawnWidth(), h = drawnHeight();
        if (w <= 0 || h <= 0) return;
        next = Math.max(Math.min(initialZoom,1), Math.min(Math.max(6,initialZoom*2), next));
        float delta = zoom / next - 1f;
        centerX += (x - getWidth() * 0.5f) * delta / w;
        centerY += (y - getHeight() * 0.5f) * delta / h;
        zoom = next;
        applyTransform();
    }

    float[] snapshot() { return new float[]{zoom, centerX, centerY}; }
    void restore(float[] state) {
        clearViewport();
        if(state==null){resetPosition();applyTransform();return;}
        pendingAnchor=false;
        zoom = Math.max(.1f, Math.min(16, state[0]));
        centerX=state[1];
        centerY=state[2];
        applyTransform();
    }

    private void applyTransform() {
        if (transform == null || fit==null) return;
        float sx=baseScale(true)*zoom, sy=baseScale(false)*zoom;
        if (sx<=0 || sy<=0) return;
        float w = drawnWidth(), h = drawnHeight();
        boolean anchored=initialAnchor!=4;
        if(pendingAnchor){
            centerX=PictureFit.initialOffset(w,getWidth(),initialAnchor%3);
            centerY=PictureFit.initialOffset(h,getHeight(),initialAnchor/3);
            pendingAnchor=false;
        }
        centerX=PictureFit.constrainOffset(centerX,w,getWidth(),anchored);
        centerY=PictureFit.constrainOffset(centerY,h,getHeight(),anchored);
        Drawable d=getDrawable();
        PictureFit.transform(transform,d.getIntrinsicWidth(),d.getIntrinsicHeight(),angle,
                flipX?-sx:sx,flipY?-sy:sy,getWidth()*.5f+centerX*w,getHeight()*.5f+centerY*h);
        setImageMatrix(transform);
    }
    @Override public void setImageDrawable(Drawable drawable) {
        boolean changed=getDrawable()!=drawable;
        if(surface!=null && changed){
            detailsCandidate=false;
            surface.clear();
            clearViewport();
        }
        super.setImageDrawable(drawable);
        applyTransform();
        if(changed && drawableChanged!=null)drawableChanged.run();
    }
    @Override protected void onDraw(Canvas canvas){
        if(options==null || surface==null || !surface.draw(canvas,getDrawable(),getImageMatrix(),options,
                effectiveFilter,tracking || readerScrolling))super.onDraw(canvas);
        if(viewportDragged && !readerScrolling)drawViewport(canvas);
    }
    private void clearViewport(){
        viewportDragged=false;
        if(viewportFade!=null)viewportFade.cancel();
    }
    private boolean canDrawViewport(){
        float minimum=110*getResources().getDisplayMetrics().density;
        return getWidth()>=minimum && getHeight()>=minimum
                && (drawnWidth()>getWidth()+1 || drawnHeight()>getHeight()+1);
    }
    private void drawViewport(Canvas canvas){
        if(!tracking && (viewportFade==null || !viewportFade.isRunning()))return;
        if(!canDrawViewport())return;
        float alpha=tracking?1:(float)viewportFade.getAnimatedValue();
        float w=drawnWidth(),h=drawnHeight();
        float density=getResources().getDisplayMetrics().density;
        float scale=Math.min(64*density/w,52*density/h);
        float mapW=w*scale,mapH=h*scale;
        float pad=5*density,end=getWidth()-12*density,top=12*density,left=end-mapW;
        viewportPaint.setStyle(Paint.Style.FILL);
        viewportPaint.setColor(viewportPaper);
        viewportPaint.setAlpha(Math.round(225*alpha));
        canvas.drawRoundRect(left-pad,top-pad,end+pad,top+mapH+pad,4*density,4*density,viewportPaint);
        viewportPaint.setStyle(Paint.Style.STROKE);
        viewportPaint.setStrokeWidth(density);
        viewportPaint.setColor(viewportOutline);
        viewportPaint.setAlpha(Math.round(205*alpha));
        canvas.drawRect(left,top,end,top+mapH,viewportPaint);
        var x=PictureFit.visibleRange(w,getWidth(),centerX);
        var y=PictureFit.visibleRange(h,getHeight(),centerY);
        viewportPaint.setColor(viewportVisible);
        viewportPaint.setAlpha(Math.round(255*alpha));
        viewportPaint.setStrokeWidth(2*density);
        canvas.drawRect(left+x.start()*mapW,top+y.start()*mapH,
                left+x.end()*mapW,top+y.end()*mapH,viewportPaint);
    }
    @Override protected void onDetachedFromWindow(){
        resetTouchRecognition();
        if(surface!=null)surface.clear();
        super.onDetachedFromWindow();
    }
    int recommendedWindowMode(){
        if(options==null || !isHardwareAccelerated() || !(getDrawable() instanceof android.graphics.drawable.BitmapDrawable)
                || getDisplay()==null)return android.content.pm.ActivityInfo.COLOR_MODE_DEFAULT;
        android.graphics.Bitmap b=((android.graphics.drawable.BitmapDrawable)getDrawable()).getBitmap();
        if(android.os.Build.VERSION.SDK_INT>=34 && options.hdr() && b.hasGainmap() && getDisplay().isHdr()
                && options.gamma()==100 && effectiveFilter==null && options.sampling().equals("linear") && options.filter().equals("none"))
            return android.content.pm.ActivityInfo.COLOR_MODE_HDR;
        if(options.wide() && b.getColorSpace()!=null && b.getColorSpace().isWideGamut() && getDisplay().isWideColorGamut()
                && getResources().getConfiguration().isScreenWideColorGamut())
            return android.content.pm.ActivityInfo.COLOR_MODE_WIDE_COLOR_GAMUT;
        return android.content.pm.ActivityInfo.COLOR_MODE_DEFAULT;
    }
    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        applyTransform();
    }
    private boolean reportTouchClick(){super.performClick();return true;}
    @Override public boolean performClick(){
        if(accessibleClick==null)return super.performClick();
        accessibleClick.run();
        super.performClick();
        return true;
    }
}
