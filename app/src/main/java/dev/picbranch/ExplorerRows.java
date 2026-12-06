package dev.picbranch;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import dev.picbranch.ExplorerDisplay.Field;
import dev.picbranch.ExplorerDisplay.FieldLayout;
import dev.picbranch.core.Entry;
import dev.picbranch.ui.AlbumCover;
import dev.picbranch.ui.PageWindow;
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
    private final ExplorerMetadata metadata;
    private final ColorStateList glyphTint;
    private final UiSpacing uiSpacing;
    private PageWindow window;
    private long renderedGeneration=Long.MIN_VALUE;
    private boolean listMode,showLocations,thumbnailOverlay=ExplorerDisplay.OVERLAY_DEFAULT;
    private FieldPresentation thumbnailFields=new FieldPresentation(ExplorerDisplay.DEFAULT_FIELD_LAYOUT);
    private FieldPresentation detailFields=new FieldPresentation(ExplorerDisplay.DEFAULT_FIELD_LAYOUT);
    private DisplayFonts fonts=DisplayFonts.DEFAULT;
    private int titleLines=ThumbnailTitle.DEFAULT_LINES;
    private DisplayDensity density=DisplayDensity.STANDARD;
    private ThumbnailRatio thumbnailRatio=ThumbnailRatio.SQUARE;
    private ThumbnailSpacing thumbnailSpacing=ThumbnailSpacing.NONE;

    private record FieldPresentation(List<Field> order,boolean showName,boolean showExtension){
        FieldPresentation(FieldLayout layout){
            this(layout.visibleOrder(),layout.selected().contains(Field.NAME),layout.selected().contains(Field.EXTENSION));
        }
    }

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
        uiSpacing=UiSpacing.get(host);
        metadata=new ExplorerMetadata(host);
        glyphTint=ColorStateList.valueOf(Appearance.color(host,R.color.pb_accent));
    }

    void window(PageWindow window,boolean showLocations){
        this.window=window;
        this.showLocations=showLocations;
        renderedGeneration=Long.MIN_VALUE;
        notifyDataSetChanged();
    }

    boolean replace(int total,int first,List<Entry> primed){
        long currentGeneration=generation.getAsLong();
        // A new generation can change a thumbnail even when the source provides no modified time.
        boolean unchanged=currentGeneration==renderedGeneration && window.matchesPrimed(total,first,primed);
        renderedGeneration=currentGeneration;
        window.replace(total,first,primed);
        if(!unchanged)notifyDataSetChanged();
        else{
            // Neighboring pages may have changed. Invalidate their holders, without restarting
            // every thumbnail in the page whose exact data is already on screen.
            if(first>0)notifyItemRangeChanged(0,first);
            int end=first+primed.size();
            if(end<total)notifyItemRangeChanged(end,total-end);
        }
        return unchanged;
    }

    void listMode(boolean listMode){
        if(this.listMode==listMode)return;
        this.listMode=listMode;
        notifyDataSetChanged();
    }

    void displayOptions(ExplorerDisplay display,DisplayDensity density,ThumbnailRatio ratio,ThumbnailSpacing spacing){
        var nextThumbnails=new FieldPresentation(display.fieldLayout(true));
        var nextDetails=new FieldPresentation(display.fieldLayout(false));
        DisplayFonts nextFonts=display.fonts();
        int lines=display.thumbnailTitleLines();
        boolean overlay=display.thumbnailOverlay();
        boolean fieldsChanged=listMode?!detailFields.equals(nextDetails):!thumbnailFields.equals(nextThumbnails);
        boolean styleChanged=fieldsChanged || !fonts.forMode(!listMode).equals(nextFonts.forMode(!listMode))
                || thumbnailRatio!=ratio || thumbnailSpacing!=spacing || thumbnailOverlay!=overlay;
        boolean linesChanged=titleLines!=lines;
        boolean densityChanged=this.density!=density;
        fonts=nextFonts;
        thumbnailFields=nextThumbnails;detailFields=nextDetails;
        if(!styleChanged && !linesChanged && !densityChanged)return;
        titleLines=lines;
        this.density=density;thumbnailRatio=ratio;thumbnailSpacing=spacing;thumbnailOverlay=overlay;
        if(styleChanged || (listMode?densityChanged:linesChanged))notifyDataSetChanged();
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
    private int space(int value){return uiSpacing.px(host,value);}

    private GradientDrawable surface(int color,int radius){
        GradientDrawable shape=new GradientDrawable();
        shape.setColor(color);shape.setCornerRadius(dp(radius));
        return shape;
    }
    private RippleDrawable ripple(int tone,int radius){
        return new RippleDrawable(ColorStateList.valueOf(Appearance.color(host,R.color.pb_ripple)),
                surface(tone,radius),surface(Color.WHITE,radius));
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
        private final FrameLayout preview;
        private final ExplorerCaption labels;
        private final TextView videoBadge;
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
                preview=new ListRowThumbnail(host,10);
                tile.addView(preview,dp(density.thumbnailDp),ViewGroup.LayoutParams.MATCH_PARENT);
            }else{
                thumbnail=new ThumbnailFrame();
                preview=thumbnail;
                tile.addView(thumbnail,-1,-2);
                preview.setBackground(surface(Appearance.color(host,R.color.pb_placeholder),9));
                preview.setClipToOutline(true);
            }
            preview.addView(icon,-1,-1);
            if(!line)layoutGrid(tile);
            videoBadge=new TextView(host);
            videoBadge.setText(AppLanguage.text(R.string.pb_file_kind_video));
            videoBadge.setTextSize(line?8:10);
            videoBadge.setTextColor(Color.WHITE);
            videoBadge.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
            videoBadge.setIncludeFontPadding(false);
            videoBadge.setSingleLine(true);
            videoBadge.setPadding(space(line?3:4),space(2),space(line?3:4),space(2));
            videoBadge.setBackground(surface(0xdd233037,5));
            videoBadge.setVisibility(View.GONE);
            videoBadge.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            FrameLayout.LayoutParams badgePosition=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.END);
            badgePosition.setMarginEnd(space(line?2:5));
            badgePosition.topMargin=space(line?2:5);
            preview.addView(videoBadge,badgePosition);
            DisplayFonts.Size size=fonts.forMode(!line);
            appliedTitleSp=textSp(size.title(),line);
            appliedDetailSp=textSp(size.detail(),line);
            labels=new ExplorerCaption(host,line,appliedTitleSp,appliedDetailSp);
            labels.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            if(line){
                layoutListLabels();
                tile.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
            }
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
            tile.setPaddingRelative(0,0,space(2),0);
            tile.setMinimumHeight(dp(style.rowDp));
        }

        private void layoutListLabels(){
            int inset=space(density.insetDp);
            labels.setPaddingRelative(space(density.labelGapDp),inset,space(2),inset);
        }

        private void layoutGrid(Tile tile){
            appliedSpacing=thumbnailSpacing;
            int gap=thumbnailSpacing.pixels(host,uiSpacing);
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
            labels.setThumbnailInsets(overlay);
            if(overlay){
                updateCaptionTone();
                labels.setDetailLimit(2);
                thumbnail.addView(labels,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
                videoBadge.bringToFront();
            }else{
                labels.setTone(false,false);
                labels.setDetailLimit(Integer.MAX_VALUE);
                tile.addView(labels,-1,-2);
            }
        }

        private void updateCaptionTone(){
            if(!appliedOverlay)return;
            boolean overPhoto=imageRequested && icon.getDrawable()!=null && icon.getScaleType()==ImageView.ScaleType.CENTER_CROP;
            if(photoCaption!=null && photoCaption==overPhoto)return;
            photoCaption=overPhoto;
            labels.setTone(overPhoto,true);
        }

        void bind(Entry entry){
            Tile tile=(Tile)itemView;
            if(appliedDensity!=density){
                appliedDensity=density;
                if(tile.line){
                    layoutRow(tile,density);
                    layoutListLabels();
                    ViewGroup.LayoutParams size=preview.getLayoutParams();
                    size.width=dp(density.thumbnailDp);
                    preview.setLayoutParams(size);
                }
            }
            ThumbnailRatio ratio=tile.line?ThumbnailRatio.SQUARE:thumbnailRatio;
            if(thumbnail!=null){
                if(appliedSpacing!=thumbnailSpacing)layoutGrid(tile);
                thumbnail.ratio(ratio);
                if(appliedOverlay!=thumbnailOverlay)placeLabels(tile,thumbnailOverlay);
                labels.setTitleLines(titleLines);
            }
            bound=entry;
            itemView.setClickable(entry!=null);
            itemView.setFocusable(entry!=null);
            itemView.setImportantForAccessibility(entry==null?View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                    :View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
            itemView.setLongClickable(entry!=null && !pickingCover);
            videoBadge.setVisibility(entry!=null && entry.isVideo()?View.VISIBLE:View.GONE);
            if(operations!=null)operations.setVisibility(entry==null?View.INVISIBLE:View.VISIBLE);
            if(entry==null){
                imageRequested=false;
                labels.clear();
                itemView.setContentDescription(null);
                AlbumCover.clear(host,icon);
                icon.setImageDrawable(null);
                return;
            }
            DisplayFonts.Size size=fonts.forMode(!tile.line);
            int effectiveTitle=textSp(size.title(),tile.line),effectiveDetail=textSp(size.detail(),tile.line);
            if(appliedTitleSp!=effectiveTitle){appliedTitleSp=effectiveTitle;labels.setTitleSize(effectiveTitle);}
            if(appliedDetailSp!=effectiveDetail){
                appliedDetailSp=effectiveDetail;labels.setDetailSize(effectiveDetail);
            }
            String baseLabel=entry.directory?presentation.title(source,entry.id,entry.name):entry.name;
            if(baseLabel==null)baseLabel="";
            FieldPresentation fields=tile.line?detailFields:thumbnailFields;
            String title=entry.directory?baseLabel:fileTitle(baseLabel,extension(entry),fields.showName(),fields.showExtension());
            bindMetadata(entry,title,baseLabel,fields.order());
            if(operations!=null)operations.setContentDescription(AppLanguage.text(R.string.pb_explorer_more_actions,baseLabel));
            String cover=entry.directory?presentation.cover(source,entry.id):null;
            Entry photo=entry.isImage()?entry:cover==null?null:new Entry(cover,"","",false,-1,-1);
            imageRequested=photo!=null;
            int glyphInset=photo==null && thumbnail!=null && appliedOverlay?dp(28):0;
            if(icon.getPaddingBottom()!=glyphInset)icon.setPadding(0,0,0,glyphInset);
            if(photo!=null){
                icon.setImageTintList(null);
                if(tile.line)AlbumCover.showList(host,icon,source,photo,generation.getAsLong());
                else AlbumCover.show(host,icon,source,photo,generation.getAsLong(),true,ratio.width,ratio.height);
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

        private void bindMetadata(Entry entry,String title,String name,List<Field> fields){
            String relative=showLocations && fields.contains(Field.LOCATION)?entry.relativeFolder:null;
            String visibleLocation=relative==null?"":relative.isEmpty()?AppLanguage.text(R.string.pb_explorer_current_folder):relative;
            StringJoiner details=new StringJoiner(" · ");
            StringJoiner summary=new StringJoiner(AppLanguage.text(R.string.pb_explorer_accessibility_separator));
            summary.add(name).add(kind(entry));
            if(relative!=null)summary.add(AppLanguage.text(R.string.pb_explorer_announce_location,visibleLocation));
            labels.bind(fields,title,field->{
                ExplorerMetadata.Label value=metadata.label(field,entry,visibleLocation,thumbnail!=null);
                if(field!=Field.LOCATION && !value.full().isEmpty())details.add(value.full());
                return value;
            });
            if(details.length()>0)summary.add(details.toString());
            itemView.setContentDescription(summary.toString());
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
        if(entry.directory)return AppLanguage.text(R.string.pb_file_kind_folder);
        if(entry.isImage())return AppLanguage.text(R.string.pb_file_kind_image);
        if(entry.isVideo())return AppLanguage.text(R.string.pb_file_kind_video);
        if(entry.mime!=null && entry.mime.startsWith("audio/"))return AppLanguage.text(R.string.pb_file_kind_audio);
        if("application/pdf".equals(entry.mime))return AppLanguage.text(R.string.pb_file_kind_pdf);
        if("text/plain".equals(entry.mime))return AppLanguage.text(R.string.pb_file_kind_text);
        if("application/zip".equals(entry.mime))return AppLanguage.text(R.string.pb_file_kind_archive);
        return AppLanguage.text(R.string.pb_file_kind_file);
    }
}
