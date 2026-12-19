package dev.picbranch.render;

import static dev.picbranch.AppLanguage.text;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.BitmapDrawable;
import java.lang.ref.WeakReference;
import android.graphics.ColorFilter;
import android.graphics.Matrix;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import dev.picbranch.Appearance;
import dev.picbranch.R;
import dev.picbranch.UiSpacing;
import java.util.function.IntSupplier;

/** Compare an unmodified thumbnail with its current display adjustments. */
final class RenderAdjustmentSample extends LinearLayout {
    private final Photo original,adjusted;
    private WeakReference<Bitmap> source=new WeakReference<>(null);

    RenderAdjustmentSample(Context context,RenderOptions options,IntSupplier rotation){
        super(context);
        setOrientation(VERTICAL);
        int inset=UiSpacing.pxFor(context,4);
        setPaddingRelative(0,inset,0,inset);
        LinearLayout labels=new LinearLayout(context);
        labels.setGravity(Gravity.BOTTOM);
        labels.addView(label(text(R.string.pb_settings_sample_original)),new LayoutParams(0,-2,1));
        labels.addView(label(text(R.string.pb_settings_sample_adjusted)),new LayoutParams(0,-2,1));
        addView(labels,-1,-2);
        LinearLayout photos=new LinearLayout(context);
        int height=Math.round(getResources().getDisplayMetrics().density*80);
        original=new Photo(context,null,()->0);
        photos.addView(original,new LayoutParams(0,height,1));
        adjusted=new Photo(context,options,rotation);
        photos.addView(adjusted,new LayoutParams(0,height,1));
        addView(photos,-1,-2);
    }

    private TextView label(String label){
        Context context=getContext();
        TextView title=new TextView(context);
        title.setText(label);
        title.setTextColor(Appearance.color(context,R.color.pb_secondary));
        title.setTextSize(13);
        title.setGravity(Gravity.CENTER);
        return title;
    }

    void refresh(){adjusted.refresh();}

    void showPhoto(Drawable drawable){
        Bitmap bitmap=ImageBackdrop.bitmap(drawable);
        if(bitmap==null || bitmap.isRecycled() || source.get()==bitmap)return;
        // Glide may recycle the full-size drawable as soon as the page is rebound.
        // Share only an independent, bounded thumbnail between the comparison panes.
        int w=bitmap.getWidth(),h=bitmap.getHeight();
        float ratio=Math.min(1f,512f/Math.max(w,h));
        Bitmap preview=Bitmap.createScaledBitmap(bitmap,Math.max(1,Math.round(w*ratio)),
                Math.max(1,Math.round(h*ratio)),true);
        if(preview==bitmap)preview=bitmap.copy(Bitmap.Config.ARGB_8888,false);
        if(preview==null)return;
        source=new WeakReference<>(bitmap);
        original.show(preview);
        adjusted.show(preview);
        refresh();
    }

    private static final class Photo extends View {
        private Drawable picture;
        private final RenderOptions options;
        private final PictureSurface surface;
        private final Matrix matrix=new Matrix();
        private ColorFilter filter;

        private final IntSupplier rotation;
        private int degrees;

        Photo(Context context,RenderOptions options,IntSupplier rotation){
            super(context);
            this.options=options;
            this.rotation=rotation;
            surface=options==null?null:new PictureSurface(this);
            picture=context.getDrawable(R.drawable.pb_preview_namib).mutate();
            picture.setBounds(0,0,picture.getIntrinsicWidth(),picture.getIntrinsicHeight());
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        void show(Bitmap bitmap){
            if(surface!=null)surface.clear();
            picture=new BitmapDrawable(getResources(),bitmap);
            picture.setBounds(0,0,picture.getIntrinsicWidth(),picture.getIntrinsicHeight());
            invalidate();
        }

        void refresh(){
            degrees=rotation.getAsInt();
            filter=options.colorFilter(options.basic.colorFilter());
            picture.setColorFilter(filter);
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas){
            float width=picture.getIntrinsicWidth(),height=picture.getIntrinsicHeight();
            boolean sideways=degrees%180!=0;
            float w=sideways?height:width,h=sideways?width:height;
            float scale=Math.min(getWidth()/w,getHeight()/h);
            float left=(getWidth()-w*scale)/2,top=(getHeight()-h*scale)/2;
            boolean flipX=options!=null && options.flipX(),flipY=options!=null && options.flipY();
            PictureFit.transform(matrix,width,height,degrees,flipX?-scale:scale,flipY?-scale:scale,
                    getWidth()/2f,getHeight()/2f);
            int saved=canvas.save();
            canvas.clipRect(left,top,getWidth()-left,getHeight()-top);
            if(surface==null || !surface.draw(canvas,picture,matrix,options,filter,false)){
                canvas.concat(matrix);
                picture.draw(canvas);
            }
            canvas.restoreToCount(saved);
        }

        @Override protected void onDetachedFromWindow(){
            if(surface!=null)surface.clear();
            super.onDetachedFromWindow();
        }
    }
}
