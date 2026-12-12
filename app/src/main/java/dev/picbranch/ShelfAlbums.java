package dev.picbranch;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.view.AccessibilityDelegateCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;
import androidx.recyclerview.widget.RecyclerView;
import dev.picbranch.render.ImageBackdrop;
import dev.picbranch.ui.AlbumCover;
import dev.picbranch.Prefs.HomeField;
import dev.picbranch.core.BrowseOrder;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.EnumMap;
import java.util.List;

/** Two sections share one recycled viewport. Opening an album does not depend on its presentation. */
final class ShelfAlbums extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final int HIDDEN_ACTION=0, NOTICE=1, LIST=2, CARD=3;

    interface Actions {
        void browse(LibraryShelf.Album album);
        void resume(LibraryShelf.Album album,ReadingProgress.Mark mark);
        default boolean hasAlbumMenu(){return false;}
        default void manage(LibraryShelf.Album album,ReadingProgress.Mark mark){resume(album,mark);}
        default void select(LibraryShelf.Album album){}
        default boolean selected(LibraryShelf.Album album){return false;}
        default void hiddenAlbums(){}
        default void addConnection(){}
        void retry();
    }

    private final Activity host;
    private final Prefs prefs;
    private final ReadingProgress progress;
    private final Actions actions;
    private final AlbumPresentation presentation;
    private final java.text.DateFormat dateFormat;
    private final UiSpacing uiSpacing;
    private List<LibraryShelf.Album> system=Collections.emptyList(), imported=Collections.emptyList();
    private List<LibraryShelf.Album> visibleSystem=Collections.emptyList(),visibleImported=Collections.emptyList();
    private List<LibraryShelf.Album> matches=Collections.emptyList();
    private SearchQuery query=new SearchQuery("");
    private boolean loaded, showSystem=true, grid, crop;
    private ThumbnailRatio shape;
    private CaptionFields cardFields,listFields;
    private DisplayDensity density;
    private ThumbnailSpacing spacing;
    private int columns,fillColor,titleSp,detailSp,titleLines;
    private String fill;
    private boolean systemError, importError, systemAccessRequired;
    private boolean selecting;
    private int hiddenCount;
    private boolean showingHidden;

    private record CaptionFields(List<HomeField> order,boolean name,boolean location,boolean count,boolean progress){}

    ShelfAlbums(Activity host,Prefs prefs,ReadingProgress progress,Actions actions) {
        this.host=host;
        this.prefs=prefs;
        this.progress=progress;
        this.actions=actions;
        uiSpacing=UiSpacing.get(host);
        presentation=new AlbumPresentation(host);
        dateFormat=DisplayDates.date(host);
    }

    void configure(boolean grid) {
        this.grid=grid;
        columns=prefs.homeColumns();
        shape=prefs.homeShape();
        density=prefs.homeDensity();
        DisplayFonts.Size font=prefs.homeFonts().forMode(grid);
        titleSp=font.title();detailSp=font.detail();
        titleLines=prefs.homeThumbnailTitleLines();
        spacing=prefs.homeThumbnailSpacing();
        cardFields=captionFields(true);
        listFields=captionFields(false);
        fill=prefs.homeBackdrop();
        fillColor=prefs.homeBackdropColor();
        crop=prefs.homeCrop();
        notifyDataSetChanged();
    }
    private CaptionFields captionFields(boolean grid){
        List<HomeField> order=new ArrayList<>();
        for(HomeField field:prefs.homeFieldOrder(grid)){
            if(!field.listOnly || !grid && prefs.homeShows(field,false))order.add(field);
        }
        return new CaptionFields(order,prefs.homeShows(HomeField.NAME,grid),prefs.homeShows(HomeField.LOCATION,grid),
                prefs.homeShows(HomeField.COUNT,grid),prefs.homeShowLast(grid));
    }
    boolean loaded(){return loaded;}
    void select(boolean systemSection){
        if(showSystem==systemSection)return;
        showSystem=systemSection;
        updateMatches();
        notifyDataSetChanged();
    }
    List<LibraryShelf.Album> importedAlbums(){return imported;}
    void updateImported(List<LibraryShelf.Album> previous,List<LibraryShelf.Album> next){
        if(imported!=previous)return;
        List<LibraryShelf.Album> old=albums();
        imported=next;
        visibleImported=sorted(next,presentation.shelfOrder(false));
        if(showSystem)return;
        updateMatches();
        List<LibraryShelf.Album> updated=albums();
        if(old.size()!=updated.size()){
            notifyDataSetChanged();
            return;
        }
        for(int i=0;i<old.size();i++){
            if(!old.get(i).key.equals(updated.get(i).key)){
                notifyDataSetChanged();
                return;
            }
        }
        for(int i=0;i<old.size();i++)if(old.get(i)!=updated.get(i))notifyItemChanged(i);
    }

    void replace(List<LibraryShelf.Album> system,List<LibraryShelf.Album> imported,boolean systemError,boolean importError) {
        this.system=system;
        this.imported=imported;
        this.systemError=systemError;
        this.importError=importError;
        loaded=true;
        resort();
    }
    void resort(){
        visibleSystem=sorted(system,presentation.shelfOrder(true));
        visibleImported=sorted(imported,presentation.shelfOrder(false));
        updateMatches();
        notifyDataSetChanged();
    }
    boolean filtering(){return !query.isEmpty();}
    boolean search(String text){
        SearchQuery next=new SearchQuery(text);
        if(query.sameAs(next))return false;
        query=next;
        updateMatches();
        notifyDataSetChanged();
        return true;
    }
    private void updateMatches(){
        if(!filtering()){
            matches=Collections.emptyList();
            return;
        }
        List<LibraryShelf.Album> next=new ArrayList<>();
        for(LibraryShelf.Album album:showSystem?visibleSystem:visibleImported)
            if(query.matches(album.title(),album.location))next.add(album);
        matches=next;
    }
    static List<LibraryShelf.Album> sorted(List<LibraryShelf.Album> albums,AlbumPresentation.Order order){
        if(order.field()==BrowseOrder.DEFAULT && !order.descending())return albums;
        List<LibraryShelf.Album> sorted=new ArrayList<>(albums);
        if(order.field()==BrowseOrder.DEFAULT){
            Collections.reverse(sorted);
            return sorted;
        }
        Collator collator=Collator.getInstance();
        Comparator<LibraryShelf.Album> name=Comparator.comparing(LibraryShelf.Album::title,collator);
        if(order.field()==BrowseOrder.NAME){
            sorted.sort((order.descending()?name.reversed():name).thenComparing(album->album.key));
        }else{
            sorted.sort((left,right)->{
                long a=left.sortValue(order.field()),b=right.sortValue(order.field());
                if(a<0 && b>=0)return 1;
                if(b<0 && a>=0)return -1;
                if(a>=0 && a!=b)return order.descending()?Long.compare(b,a):Long.compare(a,b);
                int tie=name.compare(left,right);
                return tie!=0?tie:left.key.compareTo(right.key);
            });
        }
        return sorted;
    }
    void hiddenAlbums(int count,boolean showing){hiddenCount=count;showingHidden=showing;}
    void systemAccessRequired(boolean required){
        if(systemAccessRequired==required)return;
        systemAccessRequired=required;
        if(loaded && showSystem && visibleSystem.isEmpty())notifyDataSetChanged();
    }

    private List<LibraryShelf.Album> albums(){return filtering()?matches:showSystem?visibleSystem:visibleImported;}
    private boolean hasHiddenAction(){return showSystem && !filtering() && (hiddenCount>0 || showingHidden);}
    @Override public int getItemCount(){
        if(!loaded || showSystem && systemAccessRequired && visibleSystem.isEmpty())return 0;
        return (hasHiddenAction()?1:0)+Math.max(albums().size(),1);
    }

    private LibraryShelf.Album albumAt(int position) {
        int index=position-(hasHiddenAction()?1:0);
        return index>=0 && index<albums().size()?albums().get(index):null;
    }
    boolean isAlbum(int position){return albumAt(position)!=null;}
    void selectionChanged(RecyclerView list,boolean active){
        selecting=active;
        for(int index=0;index<list.getChildCount();index++){
            if(list.getChildViewHolder(list.getChildAt(index)) instanceof AlbumHolder album)album.updateSelection();
        }
    }
    String keyAt(int position) {
        LibraryShelf.Album album=albumAt(position);
        if(album!=null)return album.key;
        return position==0 && hasHiddenAction()?"hidden-albums-action":"album-notice";
    }
    int positionOf(String key) {
        if(key==null)return -1;
        for(int i=0;i<getItemCount();i++)if(key.equals(keyAt(i)))return i;
        return -1;
    }
    @Override public int getItemViewType(int position) {
        if(position==0 && hasHiddenAction())return HIDDEN_ACTION;
        if(!isAlbum(position))return NOTICE;
        return grid ? CARD : LIST;
    }
    private int dp(int n){return Math.round(n*host.getResources().getDisplayMetrics().density);}
    private int space(int n){return uiSpacing.px(host,n);}
    private int color(int resource){return Appearance.color(host,resource);}
    private EffectText text(int size,int ink) {
        EffectText view=new EffectText(host);
        view.setTextSize(size);
        view.setTextColor(ink);
        view.setSingleLine(true);
        view.setEllipsize(TextUtils.TruncateAt.END);
        return view;
    }
    private static final class LabelHolder extends RecyclerView.ViewHolder {
        final TextView label;
        LabelHolder(View row,TextView label){super(row);this.label=label;}
    }
    private final class Tile extends FrameLayout {
        private final Drawable contactShade=CompactShadow.edge(true);
        private ThumbnailRatio ratio=ThumbnailRatio.SQUARE;
        private boolean contactShadow;
        Tile(){super(host);}
        void ratio(ThumbnailRatio value){
            if(ratio==value)return;
            ratio=value;
            requestLayout();
        }
        void contactShadow(boolean enabled){
            if(contactShadow==enabled)return;
            contactShadow=enabled;
            invalidate();
        }
        @Override protected void dispatchDraw(Canvas canvas){
            super.dispatchDraw(canvas);
            if(contactShadow && getHeight()>0){
                // A one-pixel edge keeps the no-spacing grid from casting onto its neighbours.
                contactShade.setBounds(0,getHeight()-1,getWidth(),getHeight());
                contactShade.draw(canvas);
            }
        }
        @Override protected void onMeasure(int width,int height){
            int tileHeight=MeasureSpec.getMode(height)==MeasureSpec.EXACTLY
                    ?MeasureSpec.getSize(height):ratio.heightFor(MeasureSpec.getSize(width));
            super.onMeasure(width,MeasureSpec.makeMeasureSpec(tileHeight,MeasureSpec.EXACTLY));
        }
    }
    private final class TileCover extends ImageView {
        private final ImageBackdrop backdrop=new ImageBackdrop();
        private final GradientDrawable cardSurface;
        private Runnable imageChanged;
        private boolean transparent;
        TileCover(GradientDrawable cardSurface){
            super(host);
            this.cardSurface=cardSurface;
            setBackgroundColor(color(R.color.pb_placeholder));
        }
        @Override public void setImageDrawable(Drawable drawable){
            if(backdrop!=null && getDrawable()!=drawable)backdrop.clear();
            super.setImageDrawable(drawable);
            applyFill();
            if(imageChanged!=null)imageChanged.run();
        }
        @Override public void setScaleType(ScaleType type){
            super.setScaleType(type);
            applyFill();
        }
        void applyFill(){
            if(cardSurface==null)return;
            boolean next=getScaleType()==ScaleType.FIT_CENTER && getDrawable()!=null && "transparent".equals(fill);
            if(next==transparent)return;
            transparent=next;
            cardSurface.setColor(next?Color.TRANSPARENT:color(R.color.pb_surface));
            setBackgroundColor(next?Color.TRANSPARENT:color(R.color.pb_placeholder));
        }
        @Override protected void onDraw(Canvas canvas){
            Drawable picture=getDrawable();
            if(getScaleType()==ScaleType.FIT_CENTER && picture!=null && !"transparent".equals(fill)){
                canvas.drawColor(color(R.color.pb_viewer));
                backdrop.draw(canvas,picture,getWidth(),getHeight(),fill,fillColor);
            }
            super.onDraw(canvas);
        }
    }

    final class AlbumHolder extends RecyclerView.ViewHolder {
        final boolean tiled;
        final ImageView cover;
        final EffectText title,location,count,status;
        final LinearLayout fields;
        private final ListRowThumbnail listThumbnail;
        private final EnumMap<HomeField,TextView> listDetails=new EnumMap<>(HomeField.class);
        private List<HomeField> appliedOrder=Collections.emptyList();
        private DisplayDensity appliedDensity;
        private ThumbnailSpacing appliedSpacing;
        private int appliedColumns;
        private int appliedTitleSp,appliedDetailSp;
        private final GradientDrawable surface,coverMask;
        private final FrameLayout actionsSlot;
        private final EntryActionsButton operations;
        private final SelectionMark selectionMark;
        private ReadingProgress.Mark mark;
        private boolean expectingCover;
        private Boolean captionOnPhoto;
        LibraryShelf.Album album;

        AlbumHolder(ViewGroup card,int type) {
            super(card);
            tiled=type!=LIST;
            card.setFocusable(true);
            card.setLayoutParams(new RecyclerView.LayoutParams(-1,-2));
            surface=new GradientDrawable();
            surface.setColor(color(R.color.pb_surface));
            surface.setStroke(dp(1),color(R.color.pb_divider));
            surface.setCornerRadius(dp(16));
            coverMask=tiled?new GradientDrawable():null;
            if(coverMask!=null){
                coverMask.setColor(Color.WHITE);
                coverMask.setCornerRadius(dp(16));
            }
            card.setBackground(new RippleDrawable(ColorStateList.valueOf(color(R.color.pb_ripple)),
                    tiled?surface:GlassPane.panel(card,16),coverMask));
            card.setClipToOutline(true);
            if(!tiled)CompactShadow.lift(card,16);

            int ink=tiled?Color.WHITE:color(R.color.pb_text);
            int secondary=tiled?Color.WHITE:color(R.color.pb_secondary);
            title=tiled?new ThumbnailTitle(host):text(15,ink);
            title.setTextColor(ink);
            title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
            location=text(12,secondary);location.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            count=text(12,secondary);
            status=text(12,secondary);
            status.setId(R.id.pb_visual_album_access_status);
            status.setSingleLine(false);
            status.setMaxLines(2);
            fields=new LinearLayout(host);
            fields.setOrientation(LinearLayout.VERTICAL);
            fields.setClipChildren(!tiled);
            fields.setPadding(space(10),space(7),space(8),space(7));
            fields.addView(status);

            if(tiled){
                listThumbnail=null;
                TileCover artwork=new TileCover(surface);
                cover=artwork;
                artwork.imageChanged=this::styleCoverCaption;
                card.addView(cover,new FrameLayout.LayoutParams(-1,-1));
                styleCoverCaption();
                card.addView(fields,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
            }else{
                title.setEffectSurface(EffectText.Surface.WALLPAPER);
                location.setEffectSurface(EffectText.Surface.WALLPAPER);
                count.setEffectSurface(EffectText.Surface.WALLPAPER);
                status.setEffectSurface(EffectText.Surface.WALLPAPER);
                cover=new ImageView(host);
                cover.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                listThumbnail=new ListRowThumbnail(host,16);
                listThumbnail.addView(cover,-1,-1);
                ((LinearLayout)card).setGravity(Gravity.CENTER_VERTICAL);
                listThumbnail.fitRow((LinearLayout)card,density.squareDp);
                card.addView(fields,new LinearLayout.LayoutParams(0,-2,1));
            }
            actionsSlot=new FrameLayout(host);
            operations=new EntryActionsButton(host,tiled,()->{
                if(stillBound() && !selecting && hasMenu())actions.manage(album,mark);
            });
            int target=operations.targetSize();
            actionsSlot.addView(operations,new FrameLayout.LayoutParams(target,target));
            selectionMark=new SelectionMark(host);
            if(tiled){
                actionsSlot.addView(selectionMark,new FrameLayout.LayoutParams(dp(24),dp(24),Gravity.CENTER));
                card.addView(actionsSlot,new FrameLayout.LayoutParams(target,target,Gravity.END|Gravity.TOP));
            }else{
                FrameLayout.LayoutParams markPosition=new FrameLayout.LayoutParams(dp(24),dp(24),Gravity.END|Gravity.TOP);
                markPosition.setMarginEnd(dp(5));
                markPosition.topMargin=dp(5);
                listThumbnail.addView(selectionMark,markPosition);
                card.addView(actionsSlot,new LinearLayout.LayoutParams(target,target));
            }
            card.setOnLongClickListener(v->{
                if(!stillBound())return false;
                actions.select(album);
                return true;
            });
            card.setOnClickListener(v->{
                if(!stillBound())return;
                if(selecting)actions.select(album);
                else actions.browse(album);
            });
            ViewCompat.setAccessibilityDelegate(card,new AccessibilityDelegateCompat(){
                @Override public void onInitializeAccessibilityNodeInfo(View view,AccessibilityNodeInfoCompat info){
                    super.onInitializeAccessibilityNodeInfo(view,info);
                    if(selecting){
                        info.setSelected(false);
                        info.setCheckable(true);
                        info.setChecked(view.isSelected());
                    }
                }
            });
        }

        private boolean hasMenu(){return mark!=null || actions.hasAlbumMenu();}

        void updateSelection(){
            if(album==null)return;
            boolean selected=selecting && actions.selected(album);
            itemView.setSelected(selected);
            selectionMark.showSelection(selecting,selected);
            boolean menuAvailable=hasMenu();
            operations.setVisibility(!selecting && menuAvailable?View.VISIBLE:View.GONE);
            actionsSlot.setVisibility(menuAvailable || tiled && selecting?View.VISIBLE:View.GONE);
        }

        private boolean stillBound(){
            int pos=getBindingAdapterPosition();
            return pos!=RecyclerView.NO_POSITION && album!=null && albumAt(pos)==album;
        }

        void bind(LibraryShelf.Album a) {
            album=a;
            CaptionFields visible=tiled?cardFields:listFields;
            List<HomeField> order=visible.order();
            if(!order.equals(appliedOrder)){
                fields.removeAllViews();
                fields.addView(status);
                for(HomeField field:order)fields.addView(fieldView(field));
                UiFonts.styleInserted(fields);
                appliedOrder=order;
            }
            bindText(title,visible.name()?a.title():null);
            if(title instanceof ThumbnailTitle thumbnailTitle){
                thumbnailTitle.setTitleLines(titleLines);
            }
            bindText(location,visible.location()?a.location:null);
            mark=a.readable?progress.get(a.key):null;
            operations.label(a.title());
            updateSelection();
            bindText(count,a.countOrProgressLabel(visible.count(),visible.progress(),mark));
            boolean matchedLocation=!visible.location() && query.needsLocation(a.title(),a.location);
            bindText(status,!a.readable?host.getString(R.string.pb_visual_check_folder_access)
                    :matchedLocation?host.getString(R.string.pb_visual_location_match):null);
            BrowseVisual.icon(status,!a.readable?R.drawable.ic_visual_lock:matchedLocation?R.drawable.ic_visual_pin:0);
            applyDensity();
            applyTextSizes();
            if(!tiled){
                for(HomeField field:order)if(field.listOnly)bindText(fieldView(field),detail(field,a));
            }
            boolean hasText=false;
            // Accessibility retains an identifiable target even with all optional labels hidden.
            StringBuilder description=new StringBuilder(a.title());
            for(int i=0;i<fields.getChildCount();i++){
                TextView label=(TextView)fields.getChildAt(i);
                if(label.getVisibility()!=View.VISIBLE)continue;
                hasText=true;
                if(label!=title)description.append("，").append(label.getText());
            }
            fields.setVisibility(hasText?View.VISIBLE:View.GONE);
            itemView.setTag(a.key);
            itemView.setContentDescription(description);
            if(tiled){
                ((Tile)itemView).ratio(shape);
                cover.invalidate();
            }
            expectingCover=a.cover!=null && !a.cover.isVideo();
            if(expectingCover){
                cover.clearColorFilter();
                if(tiled)AlbumCover.show(host,cover,a.key,a.cover,a.generation,crop,shape.width,shape.height);
                else AlbumCover.showList(host,cover,a.key,a.cover,a.generation);
            }
            else{
                AlbumCover.clear(host,cover);
                cover.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                if(!a.readable || !tiled)cover.setColorFilter(color(R.color.pb_accent));
                else cover.clearColorFilter();
                cover.setImageResource(!a.readable?R.drawable.ic_visual_lock:tiled?R.drawable.ic_branch
                        :a.videoCount>0?android.R.drawable.ic_media_play:R.drawable.ic_home_folder);
            }
            if(tiled){
                ((TileCover)cover).applyFill();
                styleCoverCaption();
            }
        }

        private void styleCoverCaption(){
            boolean photo=expectingCover && cover.getDrawable()!=null;
            if(captionOnPhoto!=null && captionOnPhoto==photo)return;
            captionOnPhoto=photo;
            EffectText.Surface effect=photo?EffectText.Surface.PHOTO:null;
            title.setTextColor(photo?Color.WHITE:color(R.color.pb_text));
            int detail=photo?Color.WHITE:color(R.color.pb_secondary);
            location.setTextColor(detail);
            count.setTextColor(detail);
            status.setTextColor(detail);
            status.setCompoundDrawableTintList(status.getTextColors());
            status.setEffectSurface(effect);
            title.setEffectSurface(effect);
            location.setEffectSurface(effect);
            count.setEffectSurface(effect);
        }

        private void applyDensity(){
            if(appliedDensity==density && (!tiled || appliedColumns==columns && appliedSpacing==spacing))return;
            appliedDensity=density;
            appliedSpacing=spacing;
            appliedColumns=columns;
            RecyclerView.LayoutParams cell=(RecyclerView.LayoutParams)itemView.getLayoutParams();
            int gap=tiled?spacing.pixels(host,uiSpacing):0;
            int horizontal=tiled?0:space(3);
            cell.setMarginStart(horizontal);cell.setMarginEnd(horizontal);
            cell.topMargin=tiled?gap/2:space(density.insetDp);
            cell.bottomMargin=tiled?gap-cell.topMargin:cell.topMargin;
            itemView.setLayoutParams(cell);
            boolean narrow=tiled && columns>=3;
            if(tiled){
                int radiusDp=spacing==ThumbnailSpacing.STANDARD?16:spacing.cornerDp;
                int radius=dp(radiusDp);
                surface.setCornerRadius(radius);
                coverMask.setCornerRadius(radius);
                boolean flush=spacing==ThumbnailSpacing.NONE;
                ((Tile)itemView).contactShadow(flush);
                if(flush){
                    itemView.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
                    itemView.setElevation(0);
                    itemView.invalidateOutline();
                }else CompactShadow.lift(itemView,radiusDp);
                fields.setPaddingRelative(space(narrow?6:11),space(narrow?3:7),space(narrow?6:11),space(narrow?4:9));
            }else{
                int inset=space(density.insetDp);
                itemView.setPaddingRelative(0,0,space(8),0);
                fields.setPaddingRelative(space(density.labelGapDp),inset,space(4),inset);
                listThumbnail.fitRow((LinearLayout)itemView,density.squareDp);
            }
        }

        private void applyTextSizes(){
            int titleSize=DisplayTextSize.NAME.homeSp(titleSp,density,tiled,columns);
            int detailSize=DisplayTextSize.DETAIL.homeSp(detailSp,density,tiled,columns);
            if(appliedTitleSp!=titleSize){appliedTitleSp=titleSize;title.setTextSize(titleSize);}
            if(appliedDetailSp!=detailSize){
                appliedDetailSp=detailSize;
                location.setTextSize(detailSize);count.setTextSize(detailSize);
                for(TextView label:listDetails.values())label.setTextSize(detailSize);
            }
        }

        private TextView fieldView(HomeField field){
            return switch(field){
                case COUNT -> count;
                case NAME -> title;
                case LOCATION -> location;
                default -> listDetails.computeIfAbsent(field,ignored->{
                    EffectText detail=text(DisplayTextSize.DETAIL.homeSp(detailSp,density,tiled,columns),color(R.color.pb_secondary));
                    detail.setEffectSurface(EffectText.Surface.WALLPAPER);
                    return detail;
                });
            };
        }

        private String detail(HomeField field,LibraryShelf.Album album){
            return switch(field){
                case SOURCE -> showSystem?null:album.sourceType;
                case RECENT -> date(host.getString(R.string.pb_home_last_media_field),album.sortValue(BrowseOrder.TAKEN));
                case MODIFIED -> date(host.getString(R.string.pb_home_modified_field),album.sortValue(BrowseOrder.MODIFIED));
                default -> null;
            };
        }

        private String date(String label,long time){
            return time>0?label+" "+dateFormat.format(new Date(time)):null;
        }
        private void bindText(TextView target,String value){
            target.setText(value);
            target.setVisibility(value==null || value.isEmpty()?View.GONE:View.VISIBLE);
        }
    }

    @Override public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent,int type) {
        if(type==HIDDEN_ACTION){
            FrameLayout row=new FrameLayout(host);
            row.setLayoutParams(new RecyclerView.LayoutParams(-1,-2));
            Button hidden=new Button(host,null,android.R.attr.borderlessButtonStyle);
            hidden.setTextColor(color(R.color.pb_accent));hidden.setAllCaps(false);
            hidden.setOnClickListener(v->actions.hiddenAlbums());
            row.addView(hidden,new FrameLayout.LayoutParams(-2,-2,Gravity.END));
            return new LabelHolder(row,hidden);
        }
        if(type==NOTICE){
            TextView label=text(14,color(R.color.pb_secondary));
            label.setSingleLine(false);
            label.setPadding(space(12),space(11),space(12),space(11));
            label.setBackground(new RippleDrawable(ColorStateList.valueOf(color(R.color.pb_ripple)),
                    GlassPane.panel(label,13),null));
            CompactShadow.lift(label,13);
            RecyclerView.LayoutParams params=new RecyclerView.LayoutParams(-1,-2);
            params.setMargins(space(3),0,space(3),space(5));
            label.setLayoutParams(params);
            return new LabelHolder(label,label);
        }
        return new AlbumHolder(type==CARD?new Tile():new LinearLayout(host),type);
    }
    @Override public void onBindViewHolder(RecyclerView.ViewHolder holder,int position){
        if(holder instanceof AlbumHolder){
            ((AlbumHolder)holder).bind(albumAt(position));
            return;
        }
        TextView label=((LabelHolder)holder).label;
        RecyclerView.LayoutParams params=(RecyclerView.LayoutParams)holder.itemView.getLayoutParams();
        int margin=space((grid?LibraryFrame.CONTENT_GUTTER_DP:0)+(holder.getItemViewType()==NOTICE?3:0));
        if(params.getMarginStart()!=margin || params.getMarginEnd()!=margin){
            params.setMarginStart(margin);params.setMarginEnd(margin);
            holder.itemView.setLayoutParams(params);
        }
        boolean sys=showSystem;
        if(holder.getItemViewType()==HIDDEN_ACTION){
            label.setText(showingHidden?host.getString(R.string.pb_home_back_to_system):host.getString(R.string.pb_home_hidden_albums,hiddenCount));
            ViewCompat.setStateDescription(label,showingHidden?host.getString(R.string.pb_home_viewing_hidden):null);
            return;
        }
        boolean retry=sys?systemError:importError;
        boolean add=!retry && !sys && !filtering();
        label.setText(retry?host.getString(R.string.pb_home_retry_reading):filtering()?host.getString(R.string.pb_home_no_matches):
                sys?(showingHidden?host.getString(R.string.pb_home_no_hidden):host.getString(R.string.pb_home_no_system)):host.getString(R.string.pb_home_add_first_source));
        BrowseVisual.icon(label,retry?R.drawable.ic_explorer_refresh:filtering()?R.drawable.ic_search
                :add?R.drawable.ic_visual_folder_add:R.drawable.ic_home_folder);
        label.setOnClickListener(retry?v->actions.retry():add?v->actions.addConnection():null);
        label.setClickable(retry || add);
        label.setFocusable(retry || add);
    }
    @Override public void onViewRecycled(RecyclerView.ViewHolder holder){
        if(holder instanceof AlbumHolder){
            AlbumHolder h=(AlbumHolder)holder;
            AlbumCover.clear(host,h.cover);
            h.album=null;
        }
    }
    @Override public void onViewAttachedToWindow(RecyclerView.ViewHolder holder){
        if(holder instanceof AlbumHolder album)album.updateSelection();
    }
}
