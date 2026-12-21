package dev.picbranch;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Canvas;
import androidx.core.graphics.ColorUtils;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.widget.TextView;
import dev.picbranch.ExplorerDisplay.Field;
import dev.picbranch.ExplorerMetadata.Label;
import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;
import java.util.function.Function;

/** Keeps the filename in its chosen position and joins adjacent details on the same line. */
final class ExplorerCaption extends ThumbnailCaption {
    private static final String DETAIL_SEPARATOR=" · ";
    private final EffectText beforeName,name,afterName,location;
    private final EffectText[] details;
    private final boolean list;
    private HomeBackground wallpaper;
    private final Runnable backgroundChanged=this::refreshPaper;
    private int paper;
    private boolean locationBeforeName,thumbnailOverlay,measuredOverlay;
    private List<Label> beforeLabels=List.of(),afterLabels=List.of();

    ExplorerCaption(Context context,boolean list,int titleSp,int detailSp){
        super(context);
        this.list=list;
        beforeName=label(detailSp);
        name=list?label(titleSp):new ThumbnailTitle(context);
        name.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        name.setTextSize(titleSp);
        name.setVisibility(GONE);
        if(list)name.setMaxLines(1);
        afterName=label(detailSp);
        location=label(detailSp);
        location.setSingleLine(true);
        location.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        details=new EffectText[]{beforeName,afterName,location};
        addView(beforeName,-1,-2);
        addView(name,-1,-2);
        addView(afterName,-1,-2);
        addView(location,-1,-2);
        setTone(false,false);
    }

    private EffectText label(int sp){
        EffectText view=new EffectText(getContext());
        view.setTextSize(sp);
        view.setEllipsize(TextUtils.TruncateAt.END);
        view.setVisibility(GONE);
        return view;
    }

    void setTitleSize(int sp){name.setTextSize(sp);}

    void setTitleLines(int lines){
        if(name instanceof ThumbnailTitle title)title.setTitleLines(lines);
    }

    void setDetailSize(int sp){
        for(TextView detail:details)detail.setTextSize(sp);
    }

    void setDetailLimit(int lines){
        beforeName.setMaxLines(lines);
        afterName.setMaxLines(lines);
    }

    void setThumbnailInsets(boolean overlay){
        thumbnailOverlay=overlay;
        watchWallpaper(isAttachedToWindow());
        Context context=getContext();
        UiSpacing spacing=UiSpacing.get(context);
        int horizontal=spacing.px(context,overlay?4:2);
        int edge=overlay?Math.min(horizontal,(int)Math.ceil(TextEffect.Level.STRONG.outlineEdgeDp
                *getResources().getDisplayMetrics().density)):0;
        for(int i=0;i<getChildCount();i++)getChildAt(i).setPaddingRelative(edge,0,edge,0);
        // Give glyph strokes room at the edges without changing the label's available text width.
        captionPadding(horizontal-edge);
    }

    private void captionPadding(int side){
        Context context=getContext();
        UiSpacing spacing=UiSpacing.get(context);
        int top=thumbnailOverlay?3:paper!=0?2:4;
        int bottom=thumbnailOverlay || paper!=0?2:0;
        setPaddingRelative(side,spacing.px(context,top),side,spacing.px(context,bottom));
    }

    @Override protected void onAttachedToWindow(){
        super.onAttachedToWindow();
        watchWallpaper(true);
    }

    @Override protected void onDetachedFromWindow(){
        watchWallpaper(false);
        super.onDetachedFromWindow();
    }

    private void watchWallpaper(boolean attached){
        boolean observe=attached && !list && !thumbnailOverlay && Appearance.light(getContext());
        if(observe && wallpaper==null){
            wallpaper=App.get(getContext()).homeBackground();
            wallpaper.listen(backgroundChanged);
        }else if(!observe && wallpaper!=null){
            wallpaper.unlisten(backgroundChanged);
            wallpaper=null;
        }
        if(attached)refreshPaper();
    }

    // A single light surface keeps small labels legible over mixed wallpaper without white glyph halos.
    private void refreshPaper(){
        int next=wallpaper!=null && wallpaper.hasImage()
                ?ColorUtils.setAlphaComponent(Appearance.color(getContext(),R.color.pb_surface),222):0;
        if(paper==next)return;
        paper=next;
        if(!thumbnailOverlay)captionPadding(getPaddingStart());
        invalidate();
    }

    @Override protected void dispatchDraw(Canvas canvas){
        if(paper!=0 && !thumbnailOverlay && getHeight()>getPaddingTop()+getPaddingBottom()){
            int save=canvas.save();
            canvas.clipRect(0,0,getWidth(),getHeight());
            canvas.drawColor(paper);
            canvas.restoreToCount(save);
        }
        super.dispatchDraw(canvas);
    }

    void setTone(boolean photo,boolean overlay){
        setTone(photo,overlay,null);
    }

    void setTone(boolean photo,boolean overlay,TextEffect effect){
        Context context=getContext();
        boolean onPhoto=photo && overlay;
        int titleColor=onPhoto?Color.WHITE:Appearance.color(context,R.color.pb_text);
        int detailColor=onPhoto?Color.WHITE:Appearance.color(context,R.color.pb_secondary);
        boolean wallpaperEffect=!overlay && (list || !Appearance.light(context));
        EffectText.Surface surface=onPhoto?EffectText.Surface.PHOTO:wallpaperEffect?EffectText.Surface.WALLPAPER:null;
        tone(name,titleColor,surface,effect);
        for(EffectText detail:details)tone(detail,detailColor,surface,effect);
    }

    private static void tone(EffectText view,int color,EffectText.Surface surface,TextEffect effect){
        view.setTextColor(color);
        if(effect==null || surface!=EffectText.Surface.PHOTO)view.setEffectSurface(surface);
        else view.setPreviewEffect(surface,effect);
    }

    void bind(List<Field> order,String title,Function<Field,Label> valueFor){
        List<Label> leading=new ArrayList<>(),trailing=new ArrayList<>();
        List<Label> current=leading;
        Label pendingPath=null;
        String ownLine="";
        boolean pathBefore=false;
        for(Field field:order){
            if(field==Field.NAME){
                if(!title.isEmpty()){
                    if(pendingPath!=null){
                        ownLine=pendingPath.full();
                        pathBefore=true;
                        pendingPath=null;
                    }
                    current=trailing;
                }
                continue;
            }
            Label value=valueFor.apply(field);
            if(value.full().isEmpty())continue;
            if(field==Field.LOCATION){
                pendingPath=value;
            }else{
                if(pendingPath!=null){
                    current.add(pendingPath);
                    pendingPath=null;
                }
                current.add(value);
            }
        }
        if(pendingPath!=null)ownLine=pendingPath.full();
        if(!ownLine.isEmpty() && pathBefore!=locationBeforeName){
            removeView(location);
            addView(location,pathBefore?1:getChildCount());
            locationBeforeName=pathBefore;
        }
        if(list){
            assign(beforeName,join(leading));
            assign(afterName,join(trailing));
        }else if(!beforeLabels.equals(leading) || !afterLabels.equals(trailing)){
            beforeLabels=leading;
            afterLabels=trailing;
            requestLayout();
        }
        assign(name,title);
        assign(location,ownLine);
    }

    @Override protected void onMeasure(int widthSpec,int heightSpec){
        if(!list){
            int width=MeasureSpec.getMode(widthSpec)==MeasureSpec.UNSPECIFIED?Integer.MAX_VALUE:
                    MeasureSpec.getSize(widthSpec)-getPaddingLeft()-getPaddingRight();
            measureDetails(beforeName,beforeLabels,width);
            measureDetails(afterName,afterLabels,width);
        }
        measuredOverlay=thumbnailOverlay && MeasureSpec.getMode(widthSpec)==MeasureSpec.EXACTLY
                && MeasureSpec.getMode(heightSpec)!=MeasureSpec.UNSPECIFIED;
        if(!measuredOverlay){
            super.onMeasure(widthSpec,heightSpec);
            return;
        }

        // Reserve the title in short overlays, while drawing all fields in the chosen order.
        int width=MeasureSpec.getSize(widthSpec);
        int childWidth=MeasureSpec.makeMeasureSpec(Math.max(0,width-getPaddingLeft()-getPaddingRight()),MeasureSpec.EXACTLY);
        int inset=getPaddingTop()+getPaddingBottom();
        int height=Math.max(0,MeasureSpec.getSize(heightSpec)-inset);
        int used=name.getVisibility()==VISIBLE?measureWholeLines(name,childWidth,height):0;
        for(int i=0;i<getChildCount();i++){
            TextView child=(TextView)getChildAt(i);
            if(child!=name && child.getVisibility()!=GONE)used+=measureWholeLines(child,childWidth,height-used);
        }
        setMeasuredDimension(width,resolveSize(inset+used,heightSpec));
    }

    @Override protected void onLayout(boolean changed,int left,int top,int right,int bottom){
        if(!measuredOverlay){
            super.onLayout(changed,left,top,right,bottom);
            return;
        }
        int y=getPaddingTop();
        int x=getPaddingLeft();
        for(int i=0;i<getChildCount();i++){
            var child=getChildAt(i);
            if(child.getVisibility()==GONE)continue;
            int height=child.getMeasuredHeight();
            child.layout(x,y,x+child.getMeasuredWidth(),y+height);
            y+=height;
        }
    }

    private static int measureWholeLines(TextView child,int widthSpec,int available){
        child.measure(widthSpec,MeasureSpec.makeMeasureSpec(available,MeasureSpec.AT_MOST));
        Layout layout=child.getLayout();
        int measured=child.getMeasuredHeight(),fit=0;
        if(layout!=null){
            int padding=child.getCompoundPaddingTop()+child.getCompoundPaddingBottom();
            int last=Math.min(layout.getLineCount(),child.getMaxLines())-1;
            for(int line=last;line>=0;line--){
                int end=layout.getLineBottom(line)+padding;
                if(end<=measured){fit=end;break;}
            }
        }
        if(fit!=measured)child.measure(widthSpec,MeasureSpec.makeMeasureSpec(fit,MeasureSpec.EXACTLY));
        return fit;
    }

    private static void measureDetails(TextView view,List<Label> values,int width){
        int available=width-view.getCompoundPaddingLeft()-view.getCompoundPaddingRight();
        assign(view,available<=0?"":thumbnailLines(values,view.getPaint(),available,view.getMaxLines()));
    }

    private static String join(List<Label> values){
        StringJoiner row=new StringJoiner(DETAIL_SEPARATOR);
        for(Label value:values)row.add(value.full());
        return row.toString();
    }

    private static String thumbnailLines(List<Label> values,TextPaint paint,int width,int limit){
        StringJoiner lines=new StringJoiner("\n");
        String row="";
        int count=1;
        for(Label value:values){
            String field=fitField(value,paint,width);
            if(field.isEmpty())continue;
            if(row.isEmpty())row=field;
            else{
                String together=row+DETAIL_SEPARATOR+field;
                if(fits(together,paint,width))row=together;
                else{
                    if(count>=limit){
                        String more=row+" …";
                        if(fits(more,paint,width))row=more;
                        break;
                    }
                    lines.add(row);
                    row=field;
                    count++;
                }
            }
        }
        if(!row.isEmpty())lines.add(row);
        return lines.toString();
    }

    private static String fitField(Label label,TextPaint paint,int width){
        String full=label.full().replace('\n',' ').replace('\r',' ').replace('\u2028',' ').replace('\u2029',' ');
        if(fits(full,paint,width))return full;
        if(!label.compact().isEmpty() && fits(label.compact(),paint,width))return label.compact();
        if(!label.dateOnly().isEmpty())return fits(label.dateOnly(),paint,width)?label.dateOnly():"";
        return TextUtils.ellipsize(full,paint,width,TextUtils.TruncateAt.END).toString();
    }

    private static boolean fits(String value,TextPaint paint,int width){return Layout.getDesiredWidth(value,paint)<=width;}

    void clear(){
        beforeLabels=afterLabels=List.of();
        assign(beforeName,"");assign(name,"");assign(afterName,"");assign(location,"");
    }

    private static void assign(TextView view,String text){
        if(!TextUtils.equals(view.getText(),text))view.setText(text);
        int visibility=text.isEmpty()?GONE:VISIBLE;
        if(view.getVisibility()!=visibility)view.setVisibility(visibility);
    }
}
