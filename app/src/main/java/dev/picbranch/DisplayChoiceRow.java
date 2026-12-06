package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import androidx.core.graphics.ColorUtils;
import androidx.core.view.ViewCompat;
import dev.picbranch.render.PictureFit;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

/** Shared illustrated choices for display settings. Callers decide when to persist a selection. */
final class DisplayChoiceRow {
    static final int HORIZONTAL_INSET_DP=16;
    static final int GRID_COLUMNS=R.string.pb_settings_grid_columns,GRID_RATIO=R.string.pb_settings_thumbnail_ratio,GRID_SPACING=R.string.pb_settings_grid_spacing;

    private DisplayChoiceRow(){}

    static void columns(LinearLayout body,int selected,IntConsumer save){
        Context context=body.getContext();
        panelHeading(body,text(GRID_COLUMNS),R.drawable.ic_home_grid);
        addPanelPreviews(body,new String[]{text(R.string.pb_settings_columns_two),text(R.string.pb_settings_columns_three),text(R.string.pb_settings_columns_four)},selected-2,
                i->columnPreview(context,i+2),i->save.accept(i+2));
    }

    static void ratios(LinearLayout body,ThumbnailRatio selected,Consumer<ThumbnailRatio> save){
        Context context=body.getContext();
        Drawable picture=samplePhoto(context);
        ThumbnailRatio[] ratios=ThumbnailRatio.values();
        String[] labels=new String[ratios.length];
        for(int i=0;i<ratios.length;i++)labels[i]=ratios[i].label;
        panelHeading(body,text(GRID_RATIO),R.drawable.ic_display_ratio);
        addPanelPreviews(body,labels,selected.ordinal(),i->{
            float height=ratios[i].heightFor(26);
            RectF frame=new RectF(17,(44-height)/2,43,(44+height)/2);
            return preview(context,60,44,canvas->drawPhoto(context,canvas,picture,frame,true));
        },i->save.accept(ratios[i]));
    }

    static void density(LinearLayout body,String title,DisplayDensity selected,Consumer<DisplayDensity> save){
        Context context=body.getContext();
        DisplayDensity[] densities=DisplayDensity.values();
        String[] labels=new String[densities.length];
        for(int i=0;i<densities.length;i++)labels[i]=densities[i].label();
        panelHeading(body,title,R.drawable.ic_display_density);
        addPanelPreviews(body,labels,selected.ordinal(),i->densityPreview(context,densities[i]),i->save.accept(densities[i]));
    }

    static void spacing(LinearLayout body,ThumbnailSpacing selected,Consumer<ThumbnailSpacing> save){
        Context context=body.getContext();
        ThumbnailSpacing[] choices=ThumbnailSpacing.values();
        String[] labels=new String[choices.length];
        for(int i=0;i<choices.length;i++)labels[i]=choices[i].label();
        panelHeading(body,text(GRID_SPACING),R.drawable.ic_display_spacing);
        addPanelPreviews(body,labels,selected.ordinal(),i->spacingPreview(context,choices[i]),i->save.accept(choices[i]));
    }

    private static Drawable spacingPreview(Context context,ThumbnailSpacing spacing){
        UiSpacing uiSpacing=UiSpacing.get(context);
        return preview(context,44,37,canvas->{
            Paint fill=new Paint(Paint.ANTI_ALIAS_FLAG);
            fill.setColor(Appearance.color(context,R.color.pb_accent));
            float gap=switch(spacing){
                case NONE -> 1f;
                case STANDARD -> uiSpacing.scaledDp(5.5f);
                default -> uiSpacing.scaledDp(spacing.gapDp);
            };
            float size=(32-gap)/2;
            for(int y=0;y<2;y++)for(int x=0;x<2;x++){
                float left=6+x*(size+gap),top=2.5f+y*(size+gap);
                canvas.drawRoundRect(left,top,left+size,top+size,spacing.cornerDp*.28f,spacing.cornerDp*.28f,fill);
            }
        });
    }

    static Drawable densityPreview(Context context,DisplayDensity density){
        UiSpacing spacing=UiSpacing.get(context);
        return preview(context,54,38,canvas->{
            Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
            int soft=Appearance.color(context,R.color.pb_soft),accent=Appearance.color(context,R.color.pb_accent);
            float rowHeight=density.squareDp*.21f;
            float textX=3+rowHeight+spacing.scaledDp(density.labelGapDp)*.55f,stroke=2+density.textOffsetSp*.25f;
            for(int i=0;i<2;i++){
                float y=1+i*(rowHeight+2),center=y+rowHeight/2;
                paint.setColor(soft);
                canvas.drawRoundRect(3,y,51,y+rowHeight,3,3,paint);
                paint.setColor(accent);
                canvas.drawRoundRect(3,y,3+rowHeight,y+rowHeight,3,3,paint);
                canvas.drawRoundRect(textX,center-3.5f,46,center-3.5f+stroke,1,1,paint);
                canvas.drawRoundRect(textX,center+1,43,center+1+stroke,1,1,paint);
            }
        });
    }

    static TextView heading(LinearLayout body,String title){
        return heading(body,title,0);
    }

    static TextView heading(LinearLayout body,String title,int icon){
        return heading(body,title,icon,13,6);
    }

    static TextView panelHeading(LinearLayout body,String title,int icon){
        return heading(body,title,icon,9,4);
    }

    private static TextView heading(LinearLayout body,String title,int icon,int topInset,int bottomInset){
        Context context=body.getContext();
        TextView label=new TextView(context);
        label.setText(title);
        label.setTextSize(15);
        label.setTextColor(Appearance.color(context,R.color.pb_text));
        label.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        UiSpacing spacing=UiSpacing.get(context);
        label.setPadding(0,spacing.px(context,topInset),0,spacing.px(context,bottomInset));
        if(icon==0)ViewCompat.setAccessibilityHeading(label,true);
        else SettingsIcons.heading(label,icon);
        body.addView(label);
        return label;
    }

    static void add(LinearLayout body,String[] labels,int selected,IntFunction<Drawable> previews,IntConsumer save){
        add(body,labels,selected,previews,save,false);
    }

    static RadioGroup add(LinearLayout body,String[] labels,int selected,IntFunction<Drawable> previews,IntConsumer save,
                          boolean separateFocus){
        return add(body,labels,selected,previews,save,separateFocus,false);
    }

    static void addPanelPreviews(LinearLayout body,String[] labels,int selected,IntFunction<Drawable> previews,IntConsumer save){
        add(body,labels,selected,previews,save,false,true);
    }

    private static RadioGroup add(LinearLayout body,String[] labels,int selected,IntFunction<Drawable> previews,IntConsumer save,
                                  boolean separateFocus,boolean displayPanel){
        Context context=body.getContext();
        UiSpacing spacing=UiSpacing.get(context);
        RadioGroup row=new RadioGroup(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        boolean compact=previews==null;
        int[] ids=new int[labels.length];
        for(int i=0;i<labels.length;i++){
            RadioButton button=compact?compactChoice(context,separateFocus):choice(context,separateFocus);
            ids[i]=View.generateViewId();
            button.setId(ids[i]);
            button.setText(labels[i].replace('，','\n'));
            button.setContentDescription(labels[i]);
            if(previews!=null){
                button.setCompoundDrawablePadding(spacing.px(context,displayPanel?3:4));
                button.setCompoundDrawablesWithIntrinsicBounds(null,previews.apply(i),null,null);
                int horizontal=spacing.px(context,4),vertical=spacing.px(context,displayPanel?4:6);
                button.setPadding(horizontal,vertical,horizontal,vertical);
            }
            RadioGroup.LayoutParams cell=new RadioGroup.LayoutParams(0,compact?dp(context,48):-2,1);
            if(i>0)cell.setMarginStart(spacing.px(context,compact?3:displayPanel?4:6));
            row.addView(button,cell);
        }
        if(selected>=0)row.check(ids[selected]);
        if(save!=null)row.setOnCheckedChangeListener((group,id)->{
            for(int i=0;i<ids.length;i++)if(ids[i]==id){save.accept(i);return;}
        });
        body.addView(row,-1,-2);
        return row;
    }

    static RadioButton choice(Context context,boolean separateFocus){
        RadioButton button=new RadioButton(context);
        button.setButtonDrawable((Drawable)null);
        button.setTextColor(Appearance.color(context,R.color.pb_text));
        button.setTextSize(13);
        button.setGravity(Gravity.CENTER);
        button.setMinHeight(dp(context,48));
        button.setBackground(choiceBackground(context,separateFocus));
        return button;
    }

    static RadioButton compactChoice(Context context,boolean separateFocus){
        RadioButton button=choice(context,separateFocus);
        UiSpacing spacing=UiSpacing.get(context);
        int side=spacing.px(context,2),vertical=spacing.px(context,8);
        button.setBackground(new InsetDrawable(button.getBackground(),side,vertical,side,vertical));
        button.setMaxLines(1);
        button.setEllipsize(TextUtils.TruncateAt.END);
        button.setAutoSizeTextTypeUniformWithConfiguration(9,13,1,TypedValue.COMPLEX_UNIT_SP);
        button.setMinWidth(0);
        int padding=spacing.px(context,3);
        button.setPadding(padding,0,padding,0);
        return button;
    }

    private static Drawable choiceBackground(Context context,boolean separateFocus){
        StateListDrawable states=new StateListDrawable();
        if(separateFocus){
            var selectedFocus=GlassPane.surface(context,10,GlassPane.Layer.SELECTED);
            selectedFocus.setStroke(dp(context,3),Appearance.color(context,R.color.pb_text));
            states.addState(new int[]{android.R.attr.state_checked,android.R.attr.state_focused},selectedFocus);
        }
        states.addState(new int[]{android.R.attr.state_checked},GlassPane.surface(context,10,GlassPane.Layer.SELECTED));
        var focus=GlassPane.surface(context,10,separateFocus?GlassPane.Layer.CONTROL:GlassPane.Layer.SELECTED);
        if(separateFocus)focus.setStroke(dp(context,2),Appearance.color(context,R.color.pb_secondary));
        states.addState(new int[]{android.R.attr.state_focused},focus);
        states.addState(new int[0],GlassPane.surface(context,10,GlassPane.Layer.CONTROL));
        return new RippleDrawable(ColorStateList.valueOf(Appearance.color(context,R.color.pb_ripple)),states,null);
    }

    static Drawable columnPreview(Context context,int count){
        return preview(context,60,44,canvas->{
            Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
            int accent=Appearance.color(context,R.color.pb_accent),soft=Appearance.color(context,R.color.pb_soft);
            float cell=(52-3f*(count-1))/count;
            for(int row=0;row<2;row++){
                paint.setColor(ColorUtils.blendARGB(accent,soft,row==0?.37f:.58f));
                for(int i=0;i<count;i++){
                    float x=4+i*(cell+3),y=8+15*row;
                    canvas.drawRoundRect(x,y,x+cell,y+12,2.5f,2.5f,paint);
                }
            }
        });
    }

    static Drawable photoFit(Context context,boolean crop){
        Drawable picture=samplePhoto(context);
        return preview(context,68,56,canvas->drawPhoto(context,canvas,picture,new RectF(8,2,60,54),crop));
    }

    static Drawable samplePhoto(Context context){
        Drawable picture=context.getDrawable(R.drawable.pb_fill_sample).mutate();
        picture.setFilterBitmap(true);
        return picture;
    }

    private static void drawPhoto(Context context,Canvas canvas,Drawable picture,RectF frame,boolean crop){
        drawPhoto(context,canvas,picture,frame,crop?"cover":"contain");
    }

    static void drawPhoto(Context context,Canvas canvas,Drawable picture,RectF frame,String fit){
        Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        Path clip=new Path();
        clip.addRoundRect(frame,4,4,Path.Direction.CW);
        int save=canvas.save();
        canvas.clipPath(clip);
        paint.setColor(Appearance.color(context,R.color.pb_placeholder));
        canvas.drawRect(frame,paint);
        float w=picture.getIntrinsicWidth(),h=picture.getIntrinsicHeight();
        float sx=PictureFit.scale(fit,frame.width()/w,frame.height()/h,true);
        float sy=PictureFit.scale(fit,frame.width()/w,frame.height()/h,false);
        canvas.translate(frame.centerX()-w*sx/2,frame.centerY()-h*sy/2);
        canvas.scale(sx,sy);
        picture.setBounds(0,0,(int)w,(int)h);
        picture.draw(canvas);
        canvas.restoreToCount(save);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1);
        paint.setColor(Appearance.color(context,R.color.pb_divider));
        canvas.drawRoundRect(frame,4,4,paint);
    }

    static Drawable preview(Context context,int width,int height,Consumer<Canvas> draw){
        Bitmap bitmap=Bitmap.createBitmap(dp(context,width),dp(context,height),Bitmap.Config.ARGB_8888);
        bitmap.setDensity(context.getResources().getDisplayMetrics().densityDpi);
        Canvas canvas=new Canvas(bitmap);
        canvas.scale(bitmap.getWidth()/(float)width,bitmap.getHeight()/(float)height);
        draw.accept(canvas);
        return new BitmapDrawable(context.getResources(),bitmap);
    }

    private static int dp(Context context,int size){
        return Math.round(size*context.getResources().getDisplayMetrics().density);
    }
}
