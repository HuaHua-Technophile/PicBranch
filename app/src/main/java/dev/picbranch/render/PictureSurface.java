package dev.picbranch.render;

import android.graphics.*;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.View;

/** Draws the paper, the alpha backdrop and optional reconstruction in viewport coordinates. */
public final class PictureSurface {
    private final View owner;
    private final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint patterned=new Paint();
    private final Matrix pixelMatrix=new Matrix();
    private final RectF imageBounds=new RectF(), visible=new RectF();
    private final ImageBackdrop backdrop=new ImageBackdrop();
    private GpuSampler gpu;
    private boolean failedGpu;
    private final LegacySampler legacy;
    public PictureSurface(View owner){
        this.owner=owner;legacy=new LegacySampler(owner);
        int size=Math.max(4,Math.round(9*owner.getResources().getDisplayMetrics().density));
        patterned.setShader(new BitmapShader(checker(size),Shader.TileMode.REPEAT,Shader.TileMode.REPEAT));
    }

    static Bitmap checker(int size){
        Bitmap checker=Bitmap.createBitmap(size*2,size*2,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(checker);c.drawColor(0xffe4e4e4);Paint p=new Paint();p.setColor(0xffacacac);
        c.drawRect(0,0,size,size,p);c.drawRect(size,size,2*size,2*size,p);
        return checker;
    }
    public void clear(){legacy.clear();if(gpu!=null)gpu.clear();backdrop.clear();failedGpu=false;}
    public boolean draw(Canvas c,Drawable d,Matrix matrix,RenderOptions p,ColorFilter filter,boolean moving){
        if(moving)legacy.pause();
        boolean still=d instanceof BitmapDrawable;
        Bitmap b=ImageBackdrop.bitmap(d);
        int fallback=p.color();
        backdrop.draw(c,d,owner.getWidth(),owner.getHeight(),p.background(),fallback);
        if(b==null || b.isRecycled() || d.getIntrinsicWidth()<=0 || d.getIntrinsicHeight()<=0)return false;
        imageBounds.set(0,0,d.getIntrinsicWidth(),d.getIntrinsicHeight());matrix.mapRect(imageBounds);
        visible.set(imageBounds);
        if(!visible.intersect(0,0,owner.getWidth(),owner.getHeight()))return false;
        if(b.hasAlpha()){
            String alpha=p.transparency();
            if(alpha.equals("checker"))c.drawRect(visible,patterned);
            else{
                Paint fill=paint;fill.setShader(null);fill.setColorFilter(null);
                fill.setColor(alpha.equals("white")?Color.WHITE:alpha.equals("black")?Color.BLACK:fallback);
                c.drawRect(visible,fill);fill.setColor(Color.WHITE);
            }
        }
        // Keep the backdrop, transparency and color matrix while using native drawing during motion.
        if(!still || moving)return false;
        String type=p.sampling(),effect=p.filter();int gamma=p.gamma();
        if(type.equals("linear") && effect.equals("none") && gamma==100)return false;
        pixelMatrix.setScale(d.getIntrinsicWidth()/(float)b.getWidth(),d.getIntrinsicHeight()/(float)b.getHeight());
        pixelMatrix.postConcat(matrix);
        paint.setColor(Color.WHITE);paint.setColorFilter(filter);
        if(!failedGpu && Build.VERSION.SDK_INT>=33 && c.isHardwareAccelerated()){
            try{
                if(gpu==null)gpu=new GpuSampler();
                paint.setShader(gpu.get(b,type,gamma,effect));int saved=c.save();
                try{c.concat(pixelMatrix);c.drawRect(0,0,b.getWidth(),b.getHeight(),paint);}
                finally{c.restoreToCount(saved);paint.setShader(null);}
                return true;
            }catch(IllegalArgumentException | UnsupportedOperationException unavailable){failedGpu=true;}
        }
        return legacy.draw(c,b,pixelMatrix,visible,type.equals("cubic")?2:type.equals("lanczos")?3:1,gamma,effect,paint);
    }
}
