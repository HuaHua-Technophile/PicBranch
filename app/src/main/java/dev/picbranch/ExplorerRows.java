package dev.picbranch;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.text.format.Formatter;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import dev.picbranch.core.Entry;
import dev.picbranch.ui.AlbumCover;
import dev.picbranch.ui.PageWindow;
import java.text.DateFormat;
import java.util.Date;
import java.util.List;
import java.util.StringJoiner;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/** Renders the current directory window and dispatches actions by bound file identity. */
final class ExplorerRows extends RecyclerView.Adapter<ExplorerRows.Holder> {
    private final Activity host;
    private final String source;
    private final AlbumPresentation presentation;
    private final LongSupplier generation;
    private final Consumer<Entry> open;
    private final Consumer<Entry> menu;
    private final boolean pickingCover;
    private final DateFormat dateFormat;
    private final ColorStateList glyphTint;
    private PageWindow window;
    private boolean listMode,showLocations,thumbnailOverlay=ExplorerDisplay.OVERLAY_DEFAULT;
    private boolean showFileName=true,showExtension;
    private List<ExplorerDisplay.Field> fields=List.of();
    private int titleSp=ExplorerDisplay.TITLE_DEFAULT,detailSp=ExplorerDisplay.DETAIL_DEFAULT;
    private DisplayDensity density=DisplayDensity.STANDARD;
    private ThumbnailRatio thumbnailRatio=ThumbnailRatio.SQUARE;
    private ThumbnailSpacing thumbnailSpacing=ThumbnailSpacing.NONE;

    ExplorerRows(Activity host,String source,AlbumPresentation presentation,LongSupplier generation,
                 boolean listMode,boolean pickingCover,Consumer<Entry> open,Consumer<Entry> menu) {
        this.host=host;
        this.source=source;
        this.presentation=presentation;
        this.generation=generation;
        this.listMode=listMode;
        this.pickingCover=pickingCover;
        this.open=open;
        this.menu=menu;
        dateFormat=DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT);
        glyphTint=ColorStateList.valueOf(Appearance.color(host,R.color.pb_accent));
    }

    void window(PageWindow window,boolean showLocations){
        this.window=window;
        this.showLocations=showLocations;
        notifyDataSetChanged();
    }

    void listMode(boolean listMode){
        if(this.listMode==listMode)return;
        this.listMode=listMode;
        notifyDataSetChanged();
    }

    void displayOptions(ExplorerDisplay display,DisplayDensity density,ThumbnailRatio ratio,ThumbnailSpacing spacing){
        var selected=display.fields();
        var visible=display.visibleFieldOrder(selected);
        int titleSp=display.titleSp(),detailSp=display.detailSp();
        boolean overlay=display.thumbnailOverlay(),fileName=display.showFileName();
        boolean extension=selected.contains(ExplorerDisplay.Field.EXTENSION);
        boolean styleChanged=!fields.equals(visible) || this.titleSp!=titleSp || this.detailSp!=detailSp
                || thumbnailRatio!=ratio || thumbnailSpacing!=spacing || thumbnailOverlay!=overlay
                || showFileName!=fileName || showExtension!=extension;
        if(!styleChanged && this.density==density)return;
        fields=List.copyOf(visible);this.titleSp=titleSp;this.detailSp=detailSp;
        showFileName=fileName;showExtension=extension;
        this.density=density;thumbnailRatio=ratio;thumbnailSpacing=spacing;thumbnailOverlay=overlay;
        if(styleChanged || listMode)notifyDataSetChanged();
    }

    @Override public int getItemCount(){return window==null?0:window.size();}
    @Override public int getItemViewType(int position){return listMode?1:0;}
    @Override public Holder onCreateViewHolder(ViewGroup parent,int type){return new Holder(new Tile(type==1));}
    @Override public void onBindViewHolder(Holder holder,int position){holder.bind(window.get(position));}
    @Override public void onViewRecycled(Holder holder){
        AlbumCover.clear(host,holder.icon);
        holder.bound=null;
    }

    private int dp(int value){return Math.round(value*host.getResources().getDisplayMetrics().density);}

    private GradientDrawable surface(int color,int radius){
        GradientDrawable shape=new GradientDrawable();
        shape.setColor(color);shape.setCornerRadius(dp(radius));
        return shape;
    }
    private RippleDrawable ripple(int tone,int radius){
        return new RippleDrawable(ColorStateList.valueOf(Appearance.color(host,R.color.pb_ripple)),
                surface(tone,radius),surface(Color.WHITE,radius));
    }

    private TextView text(int size,int color){
        TextView label=new TextView(host);
        label.setTextSize(size);
        label.setTextColor(Appearance.color(host,color));
        label.setSingleLine(true);
        label.setEllipsize(TextUtils.TruncateAt.END);
        return label;
    }

    private final class Tile extends LinearLayout {
        final boolean line;
        Tile(boolean line){super(host);this.line=line;}
    }
    private final class ThumbnailFrame extends FrameLayout {
        private ThumbnailRatio ratio=ThumbnailRatio.SQUARE;
        ThumbnailFrame(){super(host);}
        void ratio(ThumbnailRatio value){
            if(ratio==value)return;
            ratio=value;
            requestLayout();
        }
        @Override protected void onMeasure(int width,int height){
            if(MeasureSpec.getMode(width)==MeasureSpec.EXACTLY)
                height=MeasureSpec.makeMeasureSpec(ratio.heightFor(MeasureSpec.getSize(width)),MeasureSpec.EXACTLY);
            super.onMeasure(width,height);
        }
    }

    private final class ThumbnailImage extends ImageView {
        private Runnable imageChanged;
        ThumbnailImage(){super(host);}
        @Override public void setImageDrawable(android.graphics.drawable.Drawable drawable){
            super.setImageDrawable(drawable);
            if(imageChanged!=null)imageChanged.run();
        }
    }

    final class Holder extends RecyclerView.ViewHolder {
        private final ImageView icon;
        private final ThumbnailFrame thumbnail;
        private final LinearLayout labels;
        private final TextView name,detail,location;
        private final ImageButton operations;
        private int appliedTitleSp,appliedDetailSp;
        private DisplayDensity appliedDensity=density;
        private ThumbnailSpacing appliedSpacing;
        private boolean appliedOverlay;
        private boolean imageRequested;
        private Boolean photoCaption;
        private Entry bound;

        Holder(Tile tile){
            super(tile);
            boolean line=tile.line;
            tile.setFocusable(true);
            tile.setGravity(line?Gravity.CENTER_VERTICAL:Gravity.TOP);
            tile.setOrientation(line?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
            if(line)layoutRow(tile,density);
            tile.setBackground(ripple(Color.TRANSPARENT,10));
            icon=line?new ImageView(host):new ThumbnailImage();
            icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            if(line){
                thumbnail=null;
                icon.setBackground(surface(Appearance.color(host,R.color.pb_placeholder),9));
                icon.setClipToOutline(true);
                tile.addView(icon,dp(density.thumbnailDp),dp(density.thumbnailDp));
            }else{
                thumbnail=new ThumbnailFrame();
                thumbnail.setBackground(surface(Appearance.color(host,R.color.pb_placeholder),9));
                thumbnail.setClipToOutline(true);
                tile.addView(thumbnail,-1,-2);
                thumbnail.addView(icon,new FrameLayout.LayoutParams(-1,-1));
                layoutGrid(tile);
            }
            labels=new LinearLayout(host);
            labels.setOrientation(LinearLayout.VERTICAL);
            labels.setPaddingRelative(dp(line?density.labelGapDp:2),dp(line?0:5),dp(2),0);
            labels.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            appliedTitleSp=textSp(titleSp,line);
            appliedDetailSp=textSp(detailSp,line);
            name=text(appliedTitleSp,R.color.pb_text);
            name.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
            if(!line){
                name.setSingleLine(false);
                name.setMaxLines(2);
            }
            detail=text(appliedDetailSp,R.color.pb_secondary);
            detail.setSingleLine(false);
            location=text(appliedDetailSp,R.color.pb_secondary);
            location.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            location.setVisibility(View.GONE);
            labels.addView(name);
            labels.addView(detail);
            labels.addView(location);
            if(line)tile.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
            else{
                ((ThumbnailImage)icon).imageChanged=this::updateCaptionTone;
                placeLabels(tile,thumbnailOverlay);
            }
            operations=line && !pickingCover?new ImageButton(host):null;
            if(operations!=null){
                operations.setBackground(ripple(Color.TRANSPARENT,14));
                operations.setPadding(dp(13),dp(13),dp(13),dp(13));
                operations.setScaleType(ImageView.ScaleType.FIT_CENTER);
                operations.setImageResource(R.drawable.ic_explorer_more);
                operations.setImageTintList(ColorStateList.valueOf(Appearance.color(host,R.color.pb_secondary)));
                operations.setOnClickListener(v->openMenu());
                tile.addView(operations,dp(48),dp(48));
            }
            tile.setOnClickListener(v->{
                if(bound!=null && getBindingAdapterPosition()!=RecyclerView.NO_POSITION)open.accept(bound);
            });
            tile.setOnLongClickListener(v->openMenu());
        }

        private boolean openMenu(){
            if(bound==null || pickingCover || getBindingAdapterPosition()==RecyclerView.NO_POSITION)return false;
            menu.accept(bound);return true;
        }

        private void layoutRow(Tile tile,DisplayDensity style){
            tile.setPaddingRelative(dp(6),dp(style.insetDp),dp(2),dp(style.insetDp));
            tile.setMinimumHeight(dp(style.rowDp));
        }

        private void layoutGrid(Tile tile){
            appliedSpacing=thumbnailSpacing;
            int gap=thumbnailSpacing.pixels(host.getResources().getDisplayMetrics().density);
            int leading=gap/2,trailing=gap-leading;
            tile.setPaddingRelative(0,leading,0,trailing);
            ((GradientDrawable)thumbnail.getBackground()).setCornerRadius(dp(thumbnailSpacing.cornerDp));
            thumbnail.invalidateOutline();
        }

        private int textSp(int base,boolean line){
            return line?density.textSp(base):ExplorerDisplay.thumbnailTextSp(base);
        }

        private void placeLabels(Tile tile,boolean overlay){
            appliedOverlay=overlay;
            photoCaption=null;
            if(labels.getParent() instanceof ViewGroup previous)previous.removeView(labels);
            if(overlay){
                labels.setPaddingRelative(dp(6),dp(4),dp(6),dp(5));
                updateCaptionTone();
                detail.setMaxLines(2);
                thumbnail.addView(labels,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
            }else{
                labels.setPaddingRelative(dp(2),dp(5),dp(2),0);
                name.setTextColor(Appearance.color(host,R.color.pb_text));
                detail.setTextColor(Appearance.color(host,R.color.pb_secondary));
                location.setTextColor(Appearance.color(host,R.color.pb_secondary));
                for(TextView label:new TextView[]{name,detail,location})label.setShadowLayer(0,0,0,Color.TRANSPARENT);
                detail.setMaxLines(Integer.MAX_VALUE);
                tile.addView(labels,-1,-2);
            }
        }

        private void updateCaptionTone(){
            if(!appliedOverlay)return;
            boolean overPhoto=imageRequested && icon.getDrawable()!=null && icon.getScaleType()==ImageView.ScaleType.CENTER_CROP;
            if(photoCaption!=null && photoCaption==overPhoto)return;
            photoCaption=overPhoto;
            if(overPhoto){
                Appearance.thumbnailLabel(name);
                Appearance.thumbnailLabel(detail);
                Appearance.thumbnailLabel(location);
            }else{
                int shadow=Appearance.color(host,R.color.pb_placeholder);
                name.setTextColor(Appearance.color(host,R.color.pb_text));
                int secondary=Appearance.color(host,R.color.pb_secondary);
                detail.setTextColor(secondary);location.setTextColor(secondary);
                for(TextView label:new TextView[]{name,detail,location})label.setShadowLayer(dp(1),0,0,shadow);
            }
        }

        void bind(Entry entry){
            Tile tile=(Tile)itemView;
            if(appliedDensity!=density){
                appliedDensity=density;
                if(tile.line){
                    layoutRow(tile,density);
                    labels.setPaddingRelative(dp(density.labelGapDp),0,dp(2),0);
                    ViewGroup.LayoutParams size=icon.getLayoutParams();
                    size.width=dp(density.thumbnailDp);size.height=size.width;
                    icon.setLayoutParams(size);
                }
            }
            ThumbnailRatio ratio=tile.line?ThumbnailRatio.SQUARE:thumbnailRatio;
            if(thumbnail!=null){
                if(appliedSpacing!=thumbnailSpacing)layoutGrid(tile);
                thumbnail.ratio(ratio);
                if(appliedOverlay!=thumbnailOverlay)placeLabels(tile,thumbnailOverlay);
            }
            bound=entry;
            itemView.setClickable(entry!=null);
            itemView.setFocusable(entry!=null);
            itemView.setImportantForAccessibility(entry==null?View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                    :View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
            itemView.setLongClickable(entry!=null && !pickingCover);
            if(operations!=null)operations.setVisibility(entry==null?View.INVISIBLE:View.VISIBLE);
            if(entry==null){
                imageRequested=false;
                name.setText("");
                name.setVisibility(View.GONE);
                detail.setVisibility(View.GONE);
                location.setVisibility(View.GONE);
                itemView.setContentDescription(null);
                AlbumCover.clear(host,icon);
                icon.setImageDrawable(null);
                return;
            }
            int effectiveTitle=textSp(titleSp,tile.line),effectiveDetail=textSp(detailSp,tile.line);
            if(appliedTitleSp!=effectiveTitle){appliedTitleSp=effectiveTitle;name.setTextSize(effectiveTitle);}
            if(appliedDetailSp!=effectiveDetail){
                appliedDetailSp=effectiveDetail;detail.setTextSize(effectiveDetail);location.setTextSize(effectiveDetail);
            }
            String baseLabel=entry.directory?presentation.title(source,entry.id,entry.name):entry.name;
            if(baseLabel==null)baseLabel="";
            String title=entry.directory?baseLabel:fileTitle(baseLabel,extension(entry),showFileName,showExtension);
            name.setText(title);
            name.setVisibility(TextUtils.isEmpty(title)?View.GONE:View.VISIBLE);
            String type=kind(entry);
            bindMetadata(entry,type,baseLabel);
            if(operations!=null)operations.setContentDescription(baseLabel+"，更多操作");
            String cover=entry.directory?presentation.cover(source,entry.id):null;
            Entry photo=entry.isImage()?entry:cover==null?null:new Entry(cover,"","",false,-1,-1);
            imageRequested=photo!=null;
            int glyphInset=photo==null && thumbnail!=null && appliedOverlay?dp(28):0;
            if(icon.getPaddingBottom()!=glyphInset)icon.setPadding(0,0,0,glyphInset);
            if(photo!=null){
                icon.setImageTintList(null);
                AlbumCover.show(host,icon,source,photo,generation.getAsLong(),true,ratio.width,ratio.height);
                updateCaptionTone();
                return;
            }
            AlbumCover.clear(host,icon);
            icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            icon.setImageTintList(entry.directory?null:glyphTint);
            icon.setImageResource(entry.directory?R.drawable.ic_explorer_folder
                    :entry.isVideo()?android.R.drawable.ic_media_play:R.drawable.ic_explorer_file);
            updateCaptionTone();
        }

        private void bindMetadata(Entry entry,String type,String name){
            String relative=showLocations && fields.contains(ExplorerDisplay.Field.LOCATION)?entry.relativeFolder:null;
            String visibleLocation=relative==null?"":relative.isEmpty()?"当前文件夹":relative;
            StringJoiner labels=new StringJoiner(" · ");
            StringBuilder summary=new StringBuilder(name).append('，').append(type);
            if(relative!=null)summary.append("，位置：").append(visibleLocation);
            boolean pendingLocation=false,announcedDetails=false;
            for(ExplorerDisplay.Field field:fields){
                if(field==ExplorerDisplay.Field.LOCATION){
                    pendingLocation=relative!=null;
                    continue;
                }
                String value=switch(field){
                    case TYPE -> type;
                    case SIZE -> entry.size<0?"":Formatter.formatShortFileSize(host,entry.size);
                    case MODIFIED -> date("修改",entry.modified);
                    case TAKEN -> date("拍摄",entry.taken);
                    case CREATED -> date("创建",entry.created);
                    case ACCESSED -> date("访问",entry.accessed);
                    case CHANGED -> date("属性更改",entry.changed);
                    case EXTENSION,LOCATION -> "";
                };
                if(value.isEmpty())continue;
                // The final path keeps its dedicated ellipsized line. A path moved earlier
                // follows the chosen order inline, even when some of its neighbors are absent.
                if(pendingLocation){
                    labels.add(visibleLocation);
                    pendingLocation=false;
                }
                labels.add(value);
                if(field!=ExplorerDisplay.Field.TYPE){
                    summary.append(announcedDetails?" · ":"，").append(value);
                    announcedDetails=true;
                }
            }
            detail.setText(labels.toString());
            detail.setVisibility(labels.length()==0?View.GONE:View.VISIBLE);
            location.setText(pendingLocation?visibleLocation:"");
            location.setVisibility(pendingLocation?View.VISIBLE:View.GONE);
            itemView.setContentDescription(summary.toString());
        }
        private String date(String label,long time){
            return time>0?label+" "+dateFormat.format(new Date(time)):"";
        }
    }

    static String fileTitle(String name,String suffix,boolean showName,boolean showExtension){
        if(!showName)return showExtension?suffix:"";
        if(showExtension || suffix.isEmpty())return name;
        return name.substring(0,name.length()-suffix.length());
    }

    static String extension(Entry entry){
        if(entry.directory || entry.name==null)return "";
        int dot=entry.name.lastIndexOf('.');
        return dot>0 && dot<entry.name.length()-1?entry.name.substring(dot):"";
    }
    static String kind(Entry entry){
        if(entry.directory)return "文件夹";
        if(entry.isImage())return "图片";
        if(entry.isVideo())return "视频";
        if(entry.mime!=null && entry.mime.startsWith("audio/"))return "音频";
        if("application/pdf".equals(entry.mime))return "PDF 文档";
        if("text/plain".equals(entry.mime))return "文本文档";
        if("application/zip".equals(entry.mime))return "压缩文件";
        return "文件";
    }
}
