package dev.picbranch;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import dev.picbranch.render.ImageBackdrop;

/** Shared photo-and-caption geometry for both display settings samples. */
final class DisplaySample extends FrameLayout {
    private final LinearLayout item;
    private final FrameLayout photo;
    private final GradientDrawable frame;
    private final Art artwork;
    private final View labels;
    private final boolean grid,compact;
    private final int imageWidth;
    private final UiSpacing spacing;

    DisplaySample(Context context,boolean grid,boolean compact,View labels){
        super(context);
        this.grid=grid;this.compact=compact;this.labels=labels;
        spacing=UiSpacing.get(context);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        imageWidth=dp(compact?72:110);
        item=new LinearLayout(context);
        item.setOrientation(grid?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        item.setGravity(grid?Gravity.TOP:Gravity.CENTER_VERTICAL);
        addView(item,new LayoutParams(grid?imageWidth:-1,-2,Gravity.CENTER_HORIZONTAL));
        photo=new FrameLayout(context);
        frame=new GradientDrawable();
        frame.setColor(Appearance.color(context,R.color.pb_placeholder));
        frame.setCornerRadius(dp(8));
        photo.setBackground(frame);
        photo.setClipToOutline(true);
        item.addView(photo,imageWidth,imageWidth);
        artwork=new Art(context);
        artwork.setImageResource(R.drawable.pb_fill_sample);
        artwork.setScaleType(ImageView.ScaleType.CENTER_CROP);
        photo.addView(artwork,-1,-1);
    }

    void layoutThumbnail(ThumbnailRatio ratio,boolean overlay){
        resize(photo,imageWidth,ratio.heightFor(imageWidth));
        ViewGroup parent=(ViewGroup)labels.getParent();
        if(parent!=(overlay?photo:item)){
            if(parent!=null)parent.removeView(labels);
            if(overlay)photo.addView(labels,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
            else item.addView(labels,-1,-2);
        }
        labels.setPadding(space(5),space(3),space(5),space(5));
    }

    void layoutList(DisplayDensity density){
        int edge=dp(compact?Math.min(40,density.thumbnailDp):density.thumbnailDp);
        resize(photo,edge,edge);
        if(labels.getParent()==null)item.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
        labels.setPaddingRelative(space(density.labelGapDp),space(density.insetDp),0,space(density.insetDp));
    }

    void cover(boolean crop,String fill,int color){
        if(!grid)return;
        frame.setColor(!crop && "transparent".equals(fill)?Color.TRANSPARENT:Appearance.color(getContext(),R.color.pb_placeholder));
        artwork.mode=crop?"theme":fill;
        artwork.color=color;
        artwork.setScaleType(crop?ImageView.ScaleType.CENTER_CROP:ImageView.ScaleType.FIT_CENTER);
        artwork.invalidate();
    }

    private static void resize(View view,int w,int h){
        ViewGroup.LayoutParams params=view.getLayoutParams();
        if(params.width==w && params.height==h)return;
        params.width=w;params.height=h;view.setLayoutParams(params);
    }

    private int dp(int value){return Math.round(getResources().getDisplayMetrics().density*value);}
    private int space(int value){return spacing.px(getContext(),value);}

    private static final class Art extends ImageView {
        private final ImageBackdrop backdrop=new ImageBackdrop();
        private String mode="theme";
        private int color=Color.BLACK;

        Art(Context context){super(context);}

        @Override protected void onDraw(Canvas canvas){
            if(getScaleType()==ScaleType.FIT_CENTER && !"transparent".equals(mode)){
                canvas.drawColor(Appearance.color(getContext(),R.color.pb_viewer));
                backdrop.draw(canvas,getDrawable(),getWidth(),getHeight(),mode,color);
            }
            super.onDraw(canvas);
        }
    }
}
