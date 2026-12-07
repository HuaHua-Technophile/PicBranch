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
import dev.picbranch.index.Index.FolderPreview;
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
    private final ExplorerFolderPreviews folderPreviews;
    private RecyclerView recycler;
    private PageWindow window;
    private Entry deleting;
    private List<Entry> deleted=List.of();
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

    ExplorerRows(Activity host,String source,AlbumPresentation presentation,Catalog catalog,LongSupplier generation,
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
        folderPreviews=new ExplorerFolderPreviews(catalog,source,this::updateAttachedFolderPreviews);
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
    @Override public void onAttachedToRecyclerView(RecyclerView recycler){this.recycler=recycler;}
    @Override public void onDetachedFromRecyclerView(RecyclerView recycler){this.recycler=null;}
    @Override public void onViewAttachedToWindow(Holder holder){holder.bindFolderPreview();}
    @Override public void onViewRecycled(Holder holder){
        holder.bound=null;
        holder.resetImage();
    }

    void resumeFolderPreviews(){folderPreviews.resume();updateAttachedFolderPreviews();}
    void pauseFolderPreviews(){folderPreviews.pause();}
    void closeFolderPreviews(){folderPreviews.close();}
    void refreshFolderPreviews(){folderPreviews.invalidate();updateAttachedFolderPreviews();}

    void showDeletion(Entry pending,List<Entry> finished){
        if(deleting==pending && deleted.equals(finished))return;
        deleting=pending;deleted=List.copyOf(finished);
        if(recycler==null)return;
        for(int i=0;i<recycler.getChildCount();i++)
            if(recycler.getChildViewHolder(recycler.getChildAt(i)) instanceof Holder holder)holder.updateDeletion();
    }

    static boolean sameEntry(Entry entry,Entry other){
        return entry!=null && other!=null && entry.directory==other.directory && entry.id.equals(other.id);
    }

    static boolean containsEntry(List<Entry> entries,Entry target){
        for(Entry entry:entries)if(sameEntry(entry,target))return true;
        return false;
    }

    private void updateAttachedFolderPreviews(){
        if(recycler==null)return;
        for(int i=0;i<recycler.getChildCount();i++){
            if(recycler.getChildViewHolder(recycler.getChildAt(i)) instanceof Holder holder
                    && holder.getBindingAdapterPosition()!=RecyclerView.NO_POSITION)holder.bindFolderPreview();
        }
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
        private ImageView folderGlyph,folderBadge;
        private int appliedTitleSp,appliedDetailSp;
        private DisplayDensity appliedDensity=density;
        private ThumbnailSpacing appliedSpacing;
        private boolean appliedOverlay;
        private boolean imageRequested;
        private Boolean photoCaption;
        private FolderPreview shownFolder;
        private long shownGeneration;
        private ThumbnailRatio shownRatio;
        private Entry bound;

        Holder(Tile tile){
            super(tile);
            boolean line=tile.line;
            tile.setFocusable(true);
            tile.setGravity(line?Gravity.CENTER_VERTICAL:Gravity.TOP);
            tile.setOrientation(line?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
            tile.setBackground(ripple(Color.TRANSPARENT,10));
            icon=new ThumbnailImage();
            icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            if(line){
                thumbnail=null;
                tile.setPaddingRelative(0,0,space(2),0);
                ListRowThumbnail listThumbnail=new ListRowThumbnail(host,10);
                listThumbnail.fitRow(tile,density.squareDp);
                preview=listThumbnail;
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
                placeLabels(tile,thumbnailOverlay);
            }
            ((ThumbnailImage)icon).imageChanged=this::updatePreviewTone;
            operations=line && !pickingCover && menu!=null?new ImageButton(host):null;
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
            if(bound==null || pickingCover || menu==null || getBindingAdapterPosition()==RecyclerView.NO_POSITION)return false;
            menu.accept(bound);return true;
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
                updatePreviewTone();
                labels.setDetailLimit(2);
                thumbnail.addView(labels,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
                videoBadge.bringToFront();
            }else{
                labels.setTone(false,false);
                labels.setDetailLimit(Integer.MAX_VALUE);
                tile.addView(labels,-1,-2);
            }
        }

        private void updatePreviewTone(){
            boolean overPhoto=imageRequested && icon.getDrawable()!=null && icon.getScaleType()==ImageView.ScaleType.CENTER_CROP;
            if(folderGlyph!=null){
                boolean folder=bound!=null && bound.directory;
                folderGlyph.setVisibility(folder && !overPhoto?View.VISIBLE:View.GONE);
                folderBadge.setVisibility(folder && overPhoto?View.VISIBLE:View.GONE);
            }
            if(!appliedOverlay)return;
            if(photoCaption!=null && photoCaption==overPhoto)return;
            photoCaption=overPhoto;
            labels.setTone(overPhoto,true);
        }

        void bind(Entry entry){
            Tile tile=(Tile)itemView;
            if(appliedDensity!=density){
                appliedDensity=density;
                if(tile.line){
                    layoutListLabels();
                    ((ListRowThumbnail)preview).fitRow(tile,density.squareDp);
                }
            }
            ThumbnailRatio ratio=tile.line?ThumbnailRatio.SQUARE:thumbnailRatio;
            if(thumbnail!=null){
                if(appliedSpacing!=thumbnailSpacing)layoutGrid(tile);
                thumbnail.ratio(ratio);
                if(appliedOverlay!=thumbnailOverlay)placeLabels(tile,thumbnailOverlay);
                labels.setTitleLines(titleLines);
            }
            Entry previous=bound;
            bound=entry;
            boolean sameDirectory=entry!=null && entry.directory && previous!=null && previous.directory
                    && entry.id.equals(previous.id);
            if(!sameDirectory && (entry==null || entry.directory || previous!=null && previous.directory))resetImage();
            updateDeletion();
            videoBadge.setVisibility(entry!=null && entry.isVideo()?View.VISIBLE:View.GONE);
            if(operations!=null)operations.setVisibility(entry==null?View.INVISIBLE:View.VISIBLE);
            if(entry==null){
                labels.clear();
                itemView.setContentDescription(null);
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
            if(entry.directory){bindFolderPreview();return;}
            imageRequested=entry.isImage();
            int glyphInset=!imageRequested && thumbnail!=null && appliedOverlay?dp(28):0;
            if(icon.getPaddingBottom()!=glyphInset)icon.setPadding(0,0,0,glyphInset);
            if(imageRequested){
                icon.setImageTintList(null);
                if(tile.line)AlbumCover.showList(host,icon,source,entry,generation.getAsLong());
                else AlbumCover.show(host,icon,source,entry,generation.getAsLong(),true,ratio.width,ratio.height);
                updatePreviewTone();
                return;
            }
            AlbumCover.clear(host,icon);
            icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            icon.setImageTintList(glyphTint);
            icon.setImageResource(entry.isVideo()?android.R.drawable.ic_media_play:R.drawable.ic_explorer_file);
            updatePreviewTone();
        }

        private void updateDeletion(){
            boolean gone=containsEntry(deleted,bound);
            boolean pending=sameEntry(bound,deleting);
            boolean available=bound!=null && !gone && !pending;
            itemView.setAlpha(gone?0f:pending?.55f:1f);
            itemView.setEnabled(!gone && !pending);
            itemView.setClickable(available);
            itemView.setFocusable(bound!=null && !gone);
            itemView.setLongClickable(available && !pickingCover && menu!=null);
            itemView.setImportantForAccessibility(bound==null || gone?View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                    :View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
            if(operations!=null)operations.setEnabled(available);
        }

        private void resetImage(){
            imageRequested=false;shownFolder=null;
            AlbumCover.clear(host,icon);
            icon.setImageDrawable(null);
            updatePreviewTone();
        }

        private void bindFolderPreview(){
            if(bound==null || !bound.directory)return;
            makeFolderIdentity();
            boolean row=thumbnail==null;
            int glyphInset=!row && appliedOverlay?dp(28):0;
            if(folderGlyph.getPaddingBottom()!=glyphInset)folderGlyph.setPadding(0,0,0,glyphInset);
            FolderPreview cover=folderPreviews.get(bound.id,presentation.cover(source,bound.id));
            ThumbnailRatio ratio=row?ThumbnailRatio.SQUARE:thumbnailRatio;
            long nextGeneration=generation.getAsLong();
            boolean available=cover!=null && (cover.selected()!=null || cover.automatic()!=null);
            if(available && (!sameFolder(cover) || shownGeneration!=nextGeneration || shownRatio!=ratio)){
                shownFolder=cover;shownGeneration=nextGeneration;shownRatio=ratio;
                imageRequested=true;
                icon.setPadding(0,0,0,0);
                icon.setImageTintList(null);
                AlbumCover.showFolder(host,icon,source,cover,nextGeneration,row,ratio.width,ratio.height);
            }else if(!available && shownFolder!=null)resetImage();
            updatePreviewTone();
        }

        private boolean sameFolder(FolderPreview next){
            return shownFolder!=null && samePhoto(shownFolder.selected(),next.selected())
                    && samePhoto(shownFolder.automatic(),next.automatic())
                    && samePhoto(shownFolder.alternate(),next.alternate());
        }

        private boolean samePhoto(Entry old,Entry next){
            return old==next || old!=null && next!=null && old.id.equals(next.id)
                    && old.size==next.size && old.modified==next.modified;
        }

        private void makeFolderIdentity(){
            if(folderGlyph!=null)return;
            folderGlyph=new ImageView(host);
            folderGlyph.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            folderGlyph.setImageResource(R.drawable.ic_explorer_folder);
            folderGlyph.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            preview.addView(folderGlyph,0,new FrameLayout.LayoutParams(-1,-1));
            folderBadge=new ImageView(host);
            folderBadge.setScaleType(ImageView.ScaleType.FIT_CENTER);
            folderBadge.setImageResource(R.drawable.ic_explorer_folder);
            folderBadge.setPadding(dp(4),dp(3),dp(4),dp(3));
            folderBadge.setBackground(surface(Appearance.color(host,R.color.pb_surface),6));
            folderBadge.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            FrameLayout.LayoutParams badgePosition=new FrameLayout.LayoutParams(dp(28),dp(23),Gravity.TOP|Gravity.START);
            badgePosition.topMargin=space(4);badgePosition.setMarginStart(space(4));
            preview.addView(folderBadge,badgePosition);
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
