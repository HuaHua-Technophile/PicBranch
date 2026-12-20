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
import dev.picbranch.ExplorerDisplay.FolderMarker;
import dev.picbranch.render.ImageBackdrop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.IntFunction;

/** One row of a thumbnail grid or up to two list rows in the available preview space. */
final class DisplaySample<T extends View> extends ViewGroup {
    private final boolean grid,compact,home;
    private final UiSpacing spacing;
    private final IntFunction<T> labels;
    private static final int[] ARTWORK={
            R.drawable.pb_fill_sample,R.drawable.pb_preview_namib,R.drawable.pb_preview_malaspina,R.drawable.pb_preview_atlantic
    };
    private final List<Tile<T>> tiles=new ArrayList<>(4);
    private ThumbnailRatio ratio=ThumbnailRatio.SQUARE;
    private ThumbnailSpacing gridSpacing=ThumbnailSpacing.NONE;
    private boolean overlay;
    private int active,laidOut,edge,gap,gridWidth,gridHeight,listInset,listGap;

    DisplaySample(Context context,boolean grid,boolean compact,boolean home,IntFunction<T> labels){
        super(context);
        this.grid=grid;this.compact=compact;this.home=home;this.labels=labels;
        spacing=UiSpacing.get(context);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
    }

    void layoutThumbnail(int columns,ThumbnailRatio ratio,ThumbnailSpacing spacing,boolean overlay){
        showTiles(columns);
        if(this.ratio!=ratio || this.gridSpacing!=spacing || this.overlay!=overlay){
            this.ratio=ratio;this.gridSpacing=spacing;this.overlay=overlay;
            requestLayout();
        }
        int corner=dp(home&&spacing==ThumbnailSpacing.STANDARD?16:spacing.cornerDp);
        for(int i=0;i<active;i++)tiles.get(i).layoutThumbnail(home,columns,corner,overlay);
    }

    void layoutList(DisplayDensity density){
        showTiles(2);
        listInset=home?spacing.px(getContext(),density.insetDp):0;
        listGap=home?listInset*2:ExplorerListSpacing.pixels(getContext(),spacing,density);
        for(int i=0;i<active;i++)tiles.get(i).layoutList(home,density);
    }

    void cover(boolean crop,String fill,int color){
        for(int i=0;i<active;i++)tiles.get(i).cover(crop,fill,color);
    }

    void markFolder(int index,FolderMarker marker){tiles.get(index).markFolder(!grid,marker);}

    void markVideo(int index,boolean video){tiles.get(index).markVideo(!grid,video);}

    void bind(BiConsumer<Integer,T> bindLabels){
        for(int i=0;i<active;i++)bindLabels.accept(i,tiles.get(i).labels);
    }

    private void showTiles(int count){
        if(active==count)return;
        while(tiles.size()<count){
            int index=tiles.size();
            Tile<T> tile=new Tile<>(getContext(),grid,home,labels.apply(index),ARTWORK[index]);
            tiles.add(tile);
            addView(tile,new LayoutParams(-1,-2));
        }
        for(int i=0;i<tiles.size();i++)tiles.get(i).setVisibility(i<count?VISIBLE:GONE);
        active=count;
    }

    @Override protected void onMeasure(int widthSpec,int heightSpec){
        int width=MeasureSpec.getSize(widthSpec);
        int limit=dp(compact?106:186);
        if(MeasureSpec.getMode(heightSpec)!=MeasureSpec.UNSPECIFIED)limit=Math.min(limit,MeasureSpec.getSize(heightSpec));
        int height=0;
        if(active>0){
            if(grid){
                // Use the unspaced grid to size the preview, then fit the chosen gaps inside it.
                measureGrid(width,limit,ThumbnailSpacing.NONE);
                width=gridWidth;
                height=gridHeight;
                if(gridSpacing!=ThumbnailSpacing.NONE)measureGrid(width,height,gridSpacing);
            }else height=measureList(width,limit);
        }
        setMeasuredDimension(resolveSize(width,widthSpec),resolveSize(height,heightSpec));
    }

    private void measureGrid(int width,int limit,ThumbnailSpacing preset){
        gap=Math.min(preset.pixels(getContext(),spacing),width/(active+1));
        edge=Math.min(preset.edgePixels(getContext(),spacing),Math.min(width/(active+1),limit/2));
        int spacingWidth=edge*2+(active-1)*gap;
        int availableHeight=Math.max(0,limit-edge*2);
        int availableWidth=width-spacingWidth;
        int cellWidthLimit=availableHeight*ratio.width/ratio.height;
        if(!overlay){
            int captionLimit=availableHeight*2/3;
            // Reserve room for the selected caption fields and recheck after shrinking media.
            for(int pass=0;pass<2;pass++){
                int expectedWidth=Math.min(availableWidth/active,cellWidthLimit);
                int captionHeight=0;
                for(int i=0;i<active;i++){
                    View caption=tiles.get(i).labels;
                    caption.measure(exact(expectedWidth),atMost(captionLimit));
                    captionHeight=Math.max(captionHeight,caption.getMeasuredHeight());
                }
                int next=(availableHeight-captionHeight)*ratio.width/ratio.height;
                if(next>=cellWidthLimit)break;
                cellWidthLimit=next;
            }
        }
        int cellArea=Math.min(availableWidth,active*cellWidthLimit);
        gridWidth=cellArea+spacingWidth;
        int height=0;
        for(int i=0;i<active;i++){
            Tile<T> tile=tiles.get(i);
            int cellWidth=(i+1)*cellArea/active-i*cellArea/active;
            tile.measureThumbnail(cellWidth,ratio.heightFor(cellWidth),availableHeight);
            height=Math.max(height,tile.getMeasuredHeight());
        }
        laidOut=active;
        gridHeight=height+edge*2;
    }

    private int measureList(int width,int limit){
        int height=listInset*2;
        int side=home?spacing.px(getContext(),3):0;
        int rowWidth=Math.max(0,width-side*2);
        laidOut=0;
        for(int i=0;i<active;i++){
            Tile<T> tile=tiles.get(i);
            int between=i==0?0:listGap;
            int rowLimit=limit-height-between;
            if(rowLimit<tile.getMinimumHeight())break;
            tile.measure(exact(rowWidth),i==0?atMost(rowLimit):MeasureSpec.UNSPECIFIED);
            int rowHeight=tile.getMeasuredHeight();
            if(rowHeight>rowLimit)break;
            height+=between+rowHeight;
            laidOut++;
        }
        return laidOut==0?0:height;
    }

    @Override protected void onLayout(boolean changed,int left,int top,int right,int bottom){
        int width=right-left;
        int x=grid?(width-gridWidth)/2+edge:home?spacing.px(getContext(),3):0;
        int y=grid?(bottom-top-gridHeight)/2+edge:listInset;
        boolean rtl=grid&&getLayoutDirection()==LAYOUT_DIRECTION_RTL;
        for(int i=0;i<active;i++){
            Tile<T> tile=tiles.get(i);
            if(i>=laidOut){tile.layout(0,0,0,0);continue;}
            int w=tile.getMeasuredWidth(),h=tile.getMeasuredHeight();
            int start=rtl?width-x-w:x;
            tile.layout(start,y,start+w,y+h);
            if(grid)x+=w+gap;else y+=h+listGap;
        }
    }

    private int dp(int value){return Math.round(getResources().getDisplayMetrics().density*value);}
    private static int exact(int value){return MeasureSpec.makeMeasureSpec(value,MeasureSpec.EXACTLY);}
    private static int atMost(int value){return MeasureSpec.makeMeasureSpec(value,MeasureSpec.AT_MOST);}

    private static final class Tile<T extends View> extends LinearLayout {
        private final FrameLayout photo;
        private final GradientDrawable frame;
        private final Art artwork;
        private final T labels;
        private final int placeholder;
        private ExplorerFolderBadge folderBadge;
        private ThumbnailBadge videoBadge;
        private ImageView videoPlay;
        private DisplayDensity listDensity;

        Tile(Context context,boolean grid,boolean home,T labels,int artworkId){
            super(context);
            this.labels=labels;
            setOrientation(grid?VERTICAL:HORIZONTAL);
            setGravity(grid?Gravity.TOP:Gravity.CENTER_VERTICAL);
            placeholder=Appearance.color(context,R.color.pb_placeholder);
            if(grid){
                photo=new FrameLayout(context);
                frame=new GradientDrawable();
                frame.setColor(placeholder);
                photo.setBackground(frame);
                photo.setClipToOutline(true);
            }else{
                int corner=home?16:10;
                photo=new ListRowThumbnail(context,corner);
                frame=(GradientDrawable)photo.getBackground();
                setBackground(GlassPane.panel(this,corner));
            }
            addView(photo,0,0);
            artwork=new Art(context);
            artwork.setImageResource(artworkId);
            artwork.setScaleType(ImageView.ScaleType.CENTER_CROP);
            photo.addView(artwork,-1,-1);
        }

        void layoutThumbnail(boolean home,int columns,int corner,boolean overlay){
            markCorner(corner);
            ViewGroup parent=(ViewGroup)labels.getParent();
            if(parent!=(overlay?photo:this)){
                if(parent!=null)parent.removeView(labels);
                if(overlay)photo.addView(labels,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
                else addView(labels,-1,-2);
                UiFonts.styleInserted(labels);
            }
            if(labels instanceof ExplorerCaption caption){
                caption.setThumbnailInsets(overlay);
                return;
            }
            boolean narrow=columns>=3;
            int horizontal=space(home?(narrow?6:11):overlay?6:2);
            int top=space(home?(narrow?3:7):overlay?4:5);
            int bottom=space(home?ThumbnailCaption.albumBottomDp(narrow):overlay?5:0);
            labels.setPaddingRelative(horizontal,top,horizontal,bottom);
        }

        void layoutList(boolean home,DisplayDensity density){
            if(listDensity==density)return;
            listDensity=density;
            ((ListRowThumbnail)photo).fitRow(this,density.squareDp);
            int inset=space(density.insetDp);
            setPaddingRelative(0,0,space(home?8:2),0);
            if(labels.getParent()==null){
                addView(labels,new LinearLayout.LayoutParams(0,-2,1));
                UiFonts.styleInserted(labels);
                if(!home){
                    ImageView more=new ImageView(getContext());
                    more.setImageResource(R.drawable.ic_explorer_more);
                    more.setColorFilter(Appearance.color(getContext(),R.color.pb_secondary));
                    more.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                    int insetIcon=dp(13);
                    more.setPadding(insetIcon,insetIcon,insetIcon,insetIcon);
                    addView(more,dp(48),dp(48));
                }
            }
            labels.setPaddingRelative(space(density.labelGapDp),inset,space(home?4:2),inset);
        }

        void measureThumbnail(int width,int height,int limit){
            LayoutParams size=(LayoutParams)photo.getLayoutParams();
            if(size.width!=width || size.height!=height){
                size.width=width;size.height=height;
                photo.forceLayout();
                forceLayout();
            }
            measure(exact(width),atMost(limit));
        }

        void cover(boolean crop,String fill,int color){
            int frameColor=!crop&&"transparent".equals(fill)?Color.TRANSPARENT:placeholder;
            if(frame.getColor().getDefaultColor()!=frameColor)frame.setColor(frameColor);
            artwork.cover(crop,fill,color);
        }

        void markFolder(boolean list,FolderMarker marker){
            if(marker==null){
                if(folderBadge!=null)folderBadge.setVisibility(GONE);
                return;
            }
            if(folderBadge==null)folderBadge=new ExplorerFolderBadge(photo,list);
            folderBadge.marker(marker);
            folderBadge.setVisibility(VISIBLE);
        }

        void markVideo(boolean list,boolean video){
            if(videoPlay==null && video){
                Context context=getContext();
                videoPlay=new ImageView(context);
                videoPlay.setImageResource(R.drawable.ic_display_video);
                videoPlay.setColorFilter(Appearance.color(context,R.color.pb_accent));
                videoPlay.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
                int size=dp(list?20:24);
                photo.addView(videoPlay,new FrameLayout.LayoutParams(size,size,Gravity.CENTER));
                videoBadge=new ThumbnailBadge(photo,list,true);
                videoBadge.setText(AppLanguage.text(R.string.pb_file_kind_video));
            }
            if(videoPlay==null)return;
            artwork.setVisibility(video?INVISIBLE:VISIBLE);
            videoPlay.setVisibility(video?VISIBLE:GONE);
            videoBadge.setVisibility(video?VISIBLE:GONE);
        }

        private void markCorner(int corner){
            if(frame.getCornerRadius()==corner)return;
            frame.setCornerRadius(corner);
            photo.invalidateOutline();
        }

        private int dp(int value){return Math.round(getResources().getDisplayMetrics().density*value);}
        private int space(int value){return UiSpacing.pxFor(getContext(),value);}
    }

    private static final class Art extends ImageView {
        private final ImageBackdrop backdrop=new ImageBackdrop();
        private String mode="theme";
        private int color=Color.BLACK;

        Art(Context context){super(context);}

        void cover(boolean crop,String fill,int color){
            ScaleType scale=crop?ScaleType.CENTER_CROP:ScaleType.FIT_CENTER;
            if(getScaleType()==scale && mode.equals(fill) && this.color==color)return;
            mode=fill;
            this.color=color;
            setScaleType(scale);
            invalidate();
        }

        @Override protected void onDetachedFromWindow(){backdrop.clear();super.onDetachedFromWindow();}

        @Override protected void onDraw(Canvas canvas){
            if(getScaleType()==ScaleType.FIT_CENTER && !"transparent".equals(mode)){
                canvas.drawColor(Appearance.color(getContext(),R.color.pb_viewer));
                backdrop.draw(canvas,getDrawable(),getWidth(),getHeight(),mode,color);
            }
            super.onDraw(canvas);
        }
    }
}
