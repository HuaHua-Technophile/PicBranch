package dev.picbranch.render;

import static dev.picbranch.AppLanguage.text;

import android.content.Context;
import android.graphics.Canvas;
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

/** Two renderings of the same bundled photograph for the image adjustment controls. */
final class RenderAdjustmentSample extends LinearLayout {
    private final Photo adjusted;

    RenderAdjustmentSample(Context context,RenderOptions options){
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
        photos.addView(new Photo(context,null),new LayoutParams(0,height,1));
        adjusted=new Photo(context,options);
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

    private static final class Photo extends View {
        private final Drawable picture;
        private final RenderOptions options;
        private final PictureSurface surface;
        private final Matrix matrix=new Matrix();
        private ColorFilter filter;

        Photo(Context context,RenderOptions options){
            super(context);
            this.options=options;
            surface=options==null?null:new PictureSurface(this);
            picture=context.getDrawable(R.drawable.pb_preview_namib).mutate();
            picture.setBounds(0,0,picture.getIntrinsicWidth(),picture.getIntrinsicHeight());
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        void refresh(){
            filter=options.colorFilter(options.basic.colorFilter());
            picture.setColorFilter(filter);
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas){
            float width=picture.getIntrinsicWidth(),height=picture.getIntrinsicHeight();
            float scale=Math.min(getWidth()/width,getHeight()/height);
            float left=(getWidth()-width*scale)/2,top=(getHeight()-height*scale)/2;
            boolean flipX=options!=null && options.flipX(),flipY=options!=null && options.flipY();
            matrix.setTranslate(-width/2,-height/2);
            matrix.postScale(flipX?-scale:scale,flipY?-scale:scale);
            matrix.postTranslate(getWidth()/2f,getHeight()/2f);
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
