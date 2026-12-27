package dev.picbranch.ui;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import static dev.picbranch.ui.MarkupStroke.*;

final class MarkupBoard extends View {
    private final java.util.function.Supplier<Bitmap> image;
    private final ArrayList<MarkupStroke> history=new ArrayList<>();
    private int count;
    private float[] points=new float[256];
    private int end;
    private Bitmap layer, grid;
    private final android.graphics.Rect bounds=new android.graphics.Rect();
    private final GridCache preview=new GridCache();

    /** One entry bounds memory while reusing the grid across consecutive strokes. */
    private static final class GridCache {
        private Bitmap source,bitmap;
        private Texture type;
        private float size;
        Bitmap forStroke(Bitmap image,Texture texture,float width) {
            if(source!=image || type!=texture || size!=width) {
                source=image;
                type=texture;
                size=width;
                bitmap=shader(source,type,size);
            }
            return bitmap;
        }
    }
    Shape shape=Shape.PEN;
    Texture texture=Texture.NONE;
    float width=.012f;
    int color=0xffef4444;
    Runnable changed;

    MarkupBoard(EditorActivity host) {
        this(host,host::current);
    }

    MarkupBoard(android.content.Context context,java.util.function.Supplier<Bitmap> image){
        super(context);
        this.image=image;
        setLayerType(View.LAYER_TYPE_SOFTWARE,null);
    }

    boolean canUndo(){ return count>0; }
    boolean canRedo(){ return count<history.size(); }

    void step(int delta){
        count=Math.max(0,Math.min(history.size(),count+delta));
        layer=null;
        reset();
        changed.run();
    }

    EditorOp snapshot() {
        ArrayList<MarkupStroke> copy=new ArrayList<>(history.subList(0,count));
        return input -> render(input,new Canvas(input),copy);
    }

    static Bitmap render(Bitmap source,Canvas canvas,List<MarkupStroke> strokes) {
        if(strokes.stream().allMatch(MarkupStroke::solidMask)){
            for(MarkupStroke stroke:strokes)stroke.draw(canvas,null);
            return source;
        }
        // CLEAR operates on this transparent layer, never on the source image.
        canvas.saveLayer(0,0,canvas.getWidth(),canvas.getHeight(),null);
        GridCache cache=new GridCache();
        for (MarkupStroke stroke:strokes) {
            stroke.draw(canvas,cache.forStroke(source,stroke.texture,stroke.width));
        }
        canvas.restore();
        return source;
    }

    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
        bounds.set(0,0,w,h);
        layer=null;
        reset();
    }

    private void ensureLayer() {
        if (layer==null) {
            layer=Bitmap.createBitmap(getWidth(),getHeight(),Bitmap.Config.ARGB_8888);
            Canvas c=new Canvas(layer);
            for(int i=0;i<count;i++) {
                MarkupStroke stroke=history.get(i);
                stroke.draw(c,preview.forStroke(image.get(),stroke.texture,stroke.width));
            }
        }
    }

    @Override protected void onDraw(Canvas c){
        ensureLayer();
        c.drawBitmap(layer,null,bounds,null);
        if(end>0) stroke().draw(c,grid);
    }

    private MarkupStroke stroke(){
        return new MarkupStroke(shape,texture,width,color,Arrays.copyOf(points,end),getWidth(),getHeight());
    }

    void cancelStroke(){if(end>0)reset();}

    private void reset(){
        if(end>0 && getParent()!=null)getParent().requestDisallowInterceptTouchEvent(false);
        end=0;
        grid=null;
        invalidate();
    }

    private void add(float x,float y) {
        if(shape!=Shape.PEN && shape!=Shape.HIGHLIGHT && end>2) end=2;
        if(end>=32768) end-=2;
        if(end>=points.length) points=Arrays.copyOf(points,end*2);
        points[end++]=Math.max(0,Math.min(1,x/getWidth()));
        points[end++]=Math.max(0,Math.min(1,y/getHeight()));
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        switch(e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN -> {
                reset();
                grid=preview.forStroke(image.get(),texture,width);
                add(e.getX(),e.getY());
                getParent().requestDisallowInterceptTouchEvent(true);
            }
            case MotionEvent.ACTION_MOVE, MotionEvent.ACTION_UP -> {
                if(end==0) return true;
                for(int i=0;i<e.getHistorySize();i++) add(e.getHistoricalX(i),e.getHistoricalY(i));
                add(e.getX(),e.getY());
                if(e.getActionMasked()==MotionEvent.ACTION_UP) {
                    if(shape==Shape.FILL && texture==Texture.BLACK
                            && (points[0]==points[2] || points[1]==points[3])){
                        // An empty box must not consume an undo slot or discard redo history.
                        reset();
                        return true;
                    }
                    ensureLayer();
                    history.subList(count,history.size()).clear();
                    MarkupStroke stroke=stroke();
                    stroke.draw(new Canvas(layer),grid);
                    history.add(stroke);
                    count++;
                    reset();
                    changed.run();
                    performClick();
                }
            }
            case MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_POINTER_DOWN -> reset();
        }
        invalidate();
        return true;
    }

    @Override public boolean performClick(){
        super.performClick();
        return true;
    }
}
