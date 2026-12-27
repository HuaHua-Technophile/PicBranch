package dev.picbranch;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.GridLayoutManager;
import dev.picbranch.ExplorerDisplay.Field;
import dev.picbranch.ExplorerDisplay.FieldLayout;
import dev.picbranch.ExplorerDisplay.FolderMarker;
import dev.picbranch.core.Entry;
import dev.picbranch.core.BrowseOrder;
import dev.picbranch.core.PhotoTimeline;
import dev.picbranch.index.Index.FolderPreview;
import dev.picbranch.ui.AlbumCover;
import dev.picbranch.ui.PageWindow;
import java.util.List;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.StringJoiner;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.function.Predicate;

/** Renders the current directory window and dispatches actions by bound file identity. */
final class ExplorerRows extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final int HEADER=2;
    private PhotoTimeline timeline=PhotoTimeline.NONE;
    private java.text.DateFormat headerDate;
    PhotoTimeline timeline(){return timeline;}

    void bindTimeline(GridLayoutManager layout){
        var spans=new GridLayoutManager.SpanSizeLookup(){
            @Override public int getSpanSize(int position){
                return timeline.span(position,layout.getSpanCount());
            }
            @Override public int getSpanIndex(int position,int columns){
                return timeline.column(position,columns);
            }
        };
        spans.setSpanGroupIndexCacheEnabled(true);
        layout.setSpanSizeLookup(spans);
    }
    private final Activity host;
    private final String source;
    private final AlbumPresentation presentation;
    private final LongSupplier generation;
    private final Consumer<Entry> open;
    private final Consumer<List<Entry>> toggleRange;
    private final RangeTouch rangeTouch=new RangeTouch();
    private final Predicate<Entry> selected;
    private final boolean pickingCover;
    private final ExplorerMetadata metadata;
    private final ColorStateList glyphTint;
    private final UiSpacing uiSpacing;
    private final ExplorerFolderPreviews folderPreviews;
    private RecyclerView recycler;
    private PageWindow window;
    private final ScrollDate scrollDate=new ScrollDate(position->window==null?null:window.peek(timeline.media(position)));
    private BrowseOrder dateOrder;
    private final Catalog catalog;
    private int loadingGroup=-1;
    private final HashMap<Integer,List<Entry>> selectedGroups=new HashMap<>();
    void scrollDates(BrowseOrder order){dateOrder=order;scrollDate.order(order);}
    private Entry deleting;
    private List<Entry> deleted=List.of();
    private long renderedGeneration=Long.MIN_VALUE;
    private boolean listMode,showLocations,selecting,thumbnailShade,thumbnailOverlay=ExplorerDisplay.OVERLAY_DEFAULT;
    private FieldPresentation thumbnailFields=new FieldPresentation(ExplorerDisplay.DEFAULT_FIELD_LAYOUT);
    private FieldPresentation detailFields=new FieldPresentation(ExplorerDisplay.DEFAULT_FIELD_LAYOUT);
    private DisplayFonts fonts=DisplayFonts.DEFAULT;
    private int titleLines=ThumbnailTitle.DEFAULT_LINES;
    private DisplayDensity density=DisplayDensity.STANDARD;
    private ThumbnailRatio thumbnailRatio=ThumbnailRatio.SQUARE;
    private ThumbnailSpacing thumbnailSpacing=ThumbnailSpacing.NONE;
    private FolderMarker folderMarker=FolderMarker.ICON;

    private record FieldPresentation(List<Field> order,boolean showName,boolean showExtension){
        FieldPresentation(FieldLayout layout){
            this(layout.visibleOrder(),layout.selected().contains(Field.NAME),layout.selected().contains(Field.EXTENSION));
        }
    }

    ExplorerRows(Activity host,String source,AlbumPresentation presentation,Catalog catalog,LongSupplier generation,
                 boolean listMode,boolean pickingCover,Consumer<Entry> open,
                 Consumer<List<Entry>> toggleRange,Predicate<Entry> selected) {
        this.host=host;
        this.source=source;
        this.catalog=catalog;
        this.presentation=presentation;
        this.generation=generation;
        this.listMode=listMode;
        this.pickingCover=pickingCover;
        this.open=open;
        this.toggleRange=toggleRange;
        this.selected=selected;
        uiSpacing=UiSpacing.get(host);
        metadata=new ExplorerMetadata(host);
        glyphTint=ColorStateList.valueOf(Appearance.color(host,R.color.pb_accent));
        folderPreviews=new ExplorerFolderPreviews(catalog,source,this::updateAttachedFolderPreviews);
    }

    void window(PageWindow window,boolean showLocations){
        cancelTouches();
        selectedGroups.clear();
        timeline=PhotoTimeline.NONE;
        scrollDate.reset();
        this.window=window;
        this.showLocations=showLocations;
        renderedGeneration=Long.MIN_VALUE;
        notifyDataSetChanged();
    }

    boolean replace(int total,int first,List<Entry> primed){
        return replace(total,first,primed,PhotoTimeline.NONE);
    }

    void pageChanged(int first,int size){
        if(size<=0)return;
        scrollDate.pageChanged();
        int start=timeline.row(first,false);
        notifyItemRangeChanged(start,timeline.row(first+size-1,false)+1-start);
    }

    boolean replace(int total,int first,List<Entry> primed,PhotoTimeline next){
        cancelTouches();
        selectedGroups.clear();
        boolean sameDates=timeline.sameHeaders(next);
        timeline=next;
        long currentGeneration=generation.getAsLong();
        // A new generation can change a thumbnail even when the source provides no modified time.
        boolean unchanged=sameDates && currentGeneration==renderedGeneration && window.matchesPrimed(total,first,primed);
        renderedGeneration=currentGeneration;
        window.replace(total,first,primed);
        if(!unchanged){
            headerDate=null;
            notifyDataSetChanged();
            scrollDate.pageChanged();
        }else{
            // Neighboring pages may have changed. Invalidate their holders, without restarting
            // every thumbnail in the page whose exact data is already on screen.
            if(first>0)pageChanged(0,first);
            int end=first+primed.size();
            if(end<total)pageChanged(end,total-end);
            // The retained first page may contain a header whose other pages were dropped.
            if(selecting && recycler!=null)for(int i=0;i<recycler.getChildCount();i++){
                if(recycler.getChildViewHolder(recycler.getChildAt(i)) instanceof DateHolder date)date.refresh();
            }
        }
        return unchanged;
    }

    void listMode(boolean listMode){
        if(this.listMode==listMode)return;
        cancelTouches();
        this.listMode=listMode;
        notifyDataSetChanged();
    }

    void displayOptions(ExplorerDisplay display,DisplayDensity density,ThumbnailRatio ratio,ThumbnailSpacing spacing){
        var nextThumbnails=new FieldPresentation(display.fieldLayout(true));
        var nextDetails=new FieldPresentation(display.fieldLayout(false));
        DisplayFonts nextFonts=display.fonts();
        int lines=display.thumbnailTitleLines();
        boolean overlay=display.thumbnailOverlay(),shade=display.thumbnailShade();
        FolderMarker nextMarker=Catalog.homeFeed(source)?FolderMarker.ICON:display.folderMarker();
        boolean fieldsChanged=listMode?!detailFields.equals(nextDetails):!thumbnailFields.equals(nextThumbnails);
        boolean styleChanged=fieldsChanged || !fonts.forMode(!listMode).equals(nextFonts.forMode(!listMode))
                || thumbnailRatio!=ratio || thumbnailSpacing!=spacing || thumbnailOverlay!=overlay || thumbnailShade!=shade || folderMarker!=nextMarker;
        boolean linesChanged=titleLines!=lines;
        boolean densityChanged=this.density!=density;
        fonts=nextFonts;
        thumbnailFields=nextThumbnails;detailFields=nextDetails;
        if(!styleChanged && !linesChanged && !densityChanged)return;
        titleLines=lines;
        folderMarker=nextMarker;
        this.density=density;thumbnailRatio=ratio;thumbnailSpacing=spacing;thumbnailOverlay=overlay;thumbnailShade=shade;
        if(styleChanged || (listMode?densityChanged:linesChanged))notifyDataSetChanged();
    }

    @Override public int getItemCount(){return window==null?0:window.size()+timeline.headers();}
    @Override public int getItemViewType(int position){return timeline.header(position)?HEADER:listMode?1:0;}
    @Override public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent,int type){
        if(type!=HEADER)return new Holder(new Tile(type==1));
        return new DateHolder(new LinearLayout(host));
    }
    @Override public void onBindViewHolder(RecyclerView.ViewHolder row,int position){
        if(row instanceof Holder holder)holder.bind(window.get(timeline.media(position)));
        else ((DateHolder)row).bind(position);
    }
    @Override public void onAttachedToRecyclerView(RecyclerView recycler){
        this.recycler=recycler;
        scrollDate.attach(recycler);
        recycler.addOnItemTouchListener(rangeTouch);
    }
    @Override public void onDetachedFromRecyclerView(RecyclerView recycler){
        cancelTouches();
        recycler.removeOnItemTouchListener(rangeTouch);
        scrollDate.detach();
        this.recycler=null;
    }
    @Override public void onViewAttachedToWindow(RecyclerView.ViewHolder row){
        if(row instanceof DateHolder date)date.refresh();
        if(!(row instanceof Holder holder))return;
        holder.updateSelection(false);
        holder.bindFolderPreview();
    }
    @Override public void onViewRecycled(RecyclerView.ViewHolder row){
        if(!(row instanceof Holder holder))return;
        holder.bound=null;
        holder.resetImage();
    }

    void resumeFolderPreviews(){folderPreviews.resume();updateAttachedFolderPreviews();}
    void pauseFolderPreviews(){folderPreviews.pause();}
    void closeFolderPreviews(){folderPreviews.close();}
    void refreshFolderPreviews(){folderPreviews.invalidate();updateAttachedFolderPreviews();}

    void showDeletion(Entry pending,List<Entry> finished){
        if(deleting==pending && deleted.equals(finished))return;
        cancelTouches();
        deleting=pending;deleted=List.copyOf(finished);
        if(recycler==null)return;
        for(int i=0;i<recycler.getChildCount();i++){
            if(recycler.getChildViewHolder(recycler.getChildAt(i)) instanceof Holder holder){
                holder.updateDeletion();
                holder.updateSelection(false);
            }
        }
    }

    void selectionChanged(boolean active){
        cancelTouches();
        selecting=active && !pickingCover;
        if(!selecting)selectedGroups.clear();
        updateMarks(true);
    }

    private void updateMarks(boolean announce){
        if(recycler==null)return;
        for(int i=0;i<recycler.getChildCount();i++){
            var child=recycler.getChildViewHolder(recycler.getChildAt(i));
            if(child instanceof Holder holder)holder.updateSelection(announce);
            if(announce && child instanceof DateHolder date)date.refresh();
        }
    }

    String pinchKey(int row){
        if(window==null || listMode || row<0 || row>=getItemCount() || timeline.header(row))return null;
        Entry item=window.peek(timeline.media(row));
        return item==null?null:(item.directory?"d":"f")+item.id;
    }

    void cancelTouches(){
        rangeTouch.cancel();
        if(loadingGroup<0)return;
        window.cancelRange();
        int old=loadingGroup;
        loadingGroup=-1;
        refreshGroup(old);
    }

    private void refreshGroup(int row){
        if(recycler!=null && recycler.findViewHolderForAdapterPosition(row) instanceof DateHolder holder)holder.refresh();
    }

    private final class DateHolder extends RecyclerView.ViewHolder {
        final TextView title=new TextView(host);
        final SelectionMark mark=new SelectionMark(host);
        final ProgressBar loading=new ProgressBar(host,null,android.R.attr.progressBarStyleSmall);
        DateHolder(LinearLayout line){
            super(line);
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.setMinimumHeight(dp(48));
            int inset=uiSpacing.px(host,16);
            line.setPaddingRelative(inset,uiSpacing.px(host,8),inset,uiSpacing.px(host,8));
            line.setLayoutParams(new RecyclerView.LayoutParams(-1,-2));
            androidx.core.view.ViewCompat.setAccessibilityHeading(line,true);
            title.setTextColor(Appearance.color(host,R.color.pb_text));
            title.setTextSize(16);
            title.setTypeface(title.getTypeface(),android.graphics.Typeface.BOLD);
            title.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            line.addView(title,new LinearLayout.LayoutParams(0,-2,1));
            loading.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            line.addView(mark,dp(24),dp(24));
            line.addView(loading,dp(24),dp(24));
            if(!pickingCover){
                line.setFocusable(true);
                line.setOnClickListener(v->chooseGroup(getBindingAdapterPosition()));
                line.setOnLongClickListener(v->{chooseGroup(getBindingAdapterPosition());return true;});
            }
        }
        void bind(int row){
            if(headerDate==null)headerDate=DisplayDates.date(java.text.DateFormat.LONG);
            long time=timeline.date(row);
            String date=time<=0?AppLanguage.text(R.string.pb_timeline_unknown):headerDate.format(new java.util.Date(time));
            title.setText(date+" · "+timeline.groupSize(row));
            refresh();
        }
        void refresh(){
            int row=getBindingAdapterPosition();
            if(row<0 || !timeline.header(row))return;
            boolean busy=loadingGroup==row;
            loading.setVisibility(busy?View.VISIBLE:View.GONE);
            GroupState state=selecting?groupState(row):GroupState.INCOMPLETE;
            boolean full=state==GroupState.FULL;
            mark.showSelection(!pickingCover && !busy && state!=GroupState.UNKNOWN,full,false);
            itemView.setSelected(full);
            itemView.setContentDescription(pickingCover?title.getText():title.getText()+" · "+AppLanguage.text(
                    busy?R.string.pb_group_cancel:state==GroupState.UNKNOWN?R.string.pb_group_toggle:
                            full?R.string.pb_group_unselect:R.string.pb_group_select));
        }
    }

    private enum GroupState { FULL, INCOMPLETE, UNKNOWN }

    private GroupState groupState(int row){
        int first=timeline.media(row),size=timeline.groupSize(row);
        List<Entry> group=selectedGroups.get(first);
        for(int i=0;i<size;i++){
            Entry item=group==null?window.peek(first+i):group.get(i);
            if(item==null)return GroupState.UNKNOWN;
            if(!selected.test(item))return GroupState.INCOMPLETE;
        }
        return GroupState.FULL;
    }

    private void chooseGroup(int row){
        if(row<0 || !timeline.header(row) || pickingCover || recycler==null
                || recycler.hasPendingAdapterUpdates() || deleting!=null || !deleted.isEmpty())return;
        boolean repeat=loadingGroup==row;
        cancelTouches();
        if(repeat)return;
        int first=timeline.media(row),size=timeline.groupSize(row);
        int before=first>0?1:0,after=first+size<timeline.count?1:0;
        var state=catalog.state(source);
        BrowseOrder order=dateOrder;
        loadingGroup=row;
        refreshGroup(row);
        PhotoTimeline days=timeline;
        window.readRange(first-before,before+size+after,(i,item)->{
            long millis=PhotoTimeline.timestamp(order,item.taken,item.modified);
            return MediaRange.eligible(item) && days.sameDay(row,millis)==(i>=before && i<before+size);
        },items->{
            loadingGroup=-1;
            refreshGroup(row);
            if(host.isDestroyed() || host.isFinishing() || recycler==null || !recycler.isShown()
                    || !recycler.hasWindowFocus())return;
            if(items==null || state!=catalog.state(source)){
                Toast.makeText(host,R.string.pb_source_photo_changed,Toast.LENGTH_SHORT).show();
                return;
            }
            List<Entry> group=items.subList(before,before+size);
            ArrayList<Entry> add=new ArrayList<>();
            for(Entry item:group)if(!selected.test(item))add.add(item);
            if(add.isEmpty())selectedGroups.remove(first);
            else selectedGroups.put(first,group);
            toggleRange.accept(add.isEmpty()?group:add);
        });
    }

    /** Only claim a horizontal start in a multi-select grid. Vertical scrolling stays native. */
    private final class RangeTouch extends RecyclerView.SimpleOnItemTouchListener {
        private MediaRange range;
        private float x,y;
        private boolean crossed,escaped;

        // Both grids draw behind floating controls. Their padding marks the interactive viewport.
        private boolean inside(float px,float py){
            return px>=recycler.getPaddingLeft() && px<recycler.getWidth()-recycler.getPaddingRight()
                    && py>=recycler.getPaddingTop() && py<recycler.getHeight()-recycler.getPaddingBottom();
        }

        private boolean stayedInside(MotionEvent event){
            if(!inside(event.getX(),event.getY()))return false;
            for(int i=0;i<event.getHistorySize();i++){
                if(!inside(event.getHistoricalX(i),event.getHistoricalY(i)))return false;
            }
            return true;
        }

        private int hit(MotionEvent event){
            View child=recycler.findChildViewUnder(event.getX(),event.getY());
            if(child==null || !(recycler.getChildViewHolder(child) instanceof Holder holder)
                    || !holder.available())return -1;
            return timeline.media(holder.getBindingAdapterPosition());
        }

        private Entry visible(int media){
            if(media<0 || recycler.hasPendingAdapterUpdates())return null;
            int row=timeline.row(media,false);
            if(!(recycler.findViewHolderForAdapterPosition(row) instanceof Holder holder)
                    || !holder.available() || !sameEntry(holder.bound,window.peek(media)))return null;
            View tile=holder.itemView;
            if(tile.getBottom()<=recycler.getPaddingTop() ||
                    tile.getTop()>=recycler.getHeight()-recycler.getPaddingBottom())return null;
            return holder.bound;
        }

        @Override public boolean onInterceptTouchEvent(RecyclerView view,MotionEvent event){
            int action=event.getActionMasked();
            if(action==MotionEvent.ACTION_DOWN){
                cancel();
                if(!selecting || listMode || view.getScrollState()!=RecyclerView.SCROLL_STATE_IDLE
                        || !stayedInside(event))return false;
                int start=hit(event);
                Entry item=visible(start);
                if(!MediaRange.eligible(item))return false;
                x=event.getX();y=event.getY();
                range=new MediaRange(start,item,selected.test(item));
                // LibraryFrame otherwise intercepts the drag to change tabs and clears selection.
                view.getParent().requestDisallowInterceptTouchEvent(true);
                return false;
            }
            if(range==null)return false;
            // Before the direction is known, remember even a sub-slop excursion. Consuming
            // that MOVE now would also prevent the RecyclerView from starting a vertical scroll.
            if(!escaped && !stayedInside(event)){
                escaped=true;
                View start=view.findChildViewUnder(x,y);
                if(start!=null)start.cancelLongPress();
            }
            if(action!=MotionEvent.ACTION_MOVE || event.getPointerCount()!=1){
                boolean suppressClick=escaped && action==MotionEvent.ACTION_UP;
                cancel();
                // Cancel the child's pending click too if another finger lands before interception.
                return suppressClick || action==MotionEvent.ACTION_POINTER_DOWN;
            }
            int slop=ViewConfiguration.get(host).getScaledTouchSlop();
            float dx=Math.abs(event.getX()-x),dy=Math.abs(event.getY()-y);
            if(dx<=slop && dy<=slop)return false;
            if(dx<=dy*1.5f){cancel();return false;}
            if(escaped)cancel();else move(event);
            return true;
        }

        private void move(MotionEvent event){
            if(!stayedInside(event)){cancel();return;}
            int target=hit(event);
            if(target<0 || target==range.end())return;
            if(!range.move(target,this::visible,selected)){cancel();return;}
            crossed=true;
            updateMarks(false);
        }

        @Override public void onTouchEvent(RecyclerView view,MotionEvent event){
            if(range==null)return;
            switch(event.getActionMasked()){
                case MotionEvent.ACTION_MOVE -> move(event);
                case MotionEvent.ACTION_UP -> {
                    int target=stayedInside(event)?hit(event):-1;
                    if(target>=0 && (crossed || target!=range.end())
                            && range.move(target,this::visible,selected)){
                        List<Entry> changes=range.changes();
                        range=null;
                        crossed=false;
                        toggleRange.accept(changes);
                        updateMarks(false);
                    }else cancel();
                }
                default -> cancel();
            }
        }

        void cancel(){
            range=null;
            escaped=false;
            if(crossed){crossed=false;updateMarks(false);}
        }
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
        boolean checkable,checked;
        Tile(boolean line){super(host);this.line=line;}

        @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){
            super.onInitializeAccessibilityNodeInfo(info);
            info.setCheckable(checkable);
            info.setChecked(checked);
            if(isLongClickable() && !checkable){
                info.removeAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_LONG_CLICK);
                info.addAction(new AccessibilityNodeInfo.AccessibilityAction(AccessibilityNodeInfo.ACTION_LONG_CLICK,
                        AppLanguage.text(R.string.pb_action_multiselect)));
            }
        }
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
        private Runnable removeLocation;
        void highlightLocation(RecyclerView grid,String target){
            if(bound==null || bound.directory || !target.equals(bound.id))return;
            if(removeLocation!=null)removeLocation.run();
            removeLocation=SelectionLocation.highlight(grid,itemView);
        }
        private final ImageView icon;
        private final ThumbnailFrame thumbnail;
        private final FrameLayout preview;
        private final ExplorerCaption labels;
        private final TextView videoBadge;
        private SelectionMark selectionMark;
        private ImageView folderGlyph;
        private ExplorerFolderBadge folderBadge;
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
            // Same cover label as the folder marker, only the corner and the content differ.
            videoBadge=new ThumbnailBadge(preview,line,true);
            videoBadge.setText(AppLanguage.text(R.string.pb_file_kind_video));
            videoBadge.setVisibility(View.GONE);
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
            tile.setOnClickListener(v->{
                if(!available())return;
                if(selecting)toggleRange.accept(List.of(bound));else open.accept(bound);
            });
            tile.setOnLongClickListener(v->{
                if(!available() || pickingCover)return false;
                toggleRange.accept(List.of(bound));
                return true;
            });
        }

        private boolean available(){
            return bound!=null && itemView.isEnabled() && getBindingAdapterPosition()!=RecyclerView.NO_POSITION;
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
                labels.setShaded(false);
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
            labels.setShaded(overPhoto && thumbnailShade);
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
                else if(appliedOverlay)updatePreviewTone();
                labels.setTitleLines(titleLines);
            }
            Entry previous=bound;
            if(removeLocation!=null && !sameEntry(previous,entry)){
                removeLocation.run();
                removeLocation=null;
            }
            bound=entry;
            boolean sameDirectory=entry!=null && entry.directory && previous!=null && previous.directory
                    && entry.id.equals(previous.id);
            if(!sameDirectory && (entry==null || entry.directory || previous!=null && previous.directory))resetImage();
            updateDeletion();
            videoBadge.setVisibility(entry!=null && entry.isVideo()?View.VISIBLE:View.GONE);
            updateSelection(false);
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
            icon.setImageResource(kindIcon(entry));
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
            itemView.setLongClickable(available && !pickingCover);
            itemView.setImportantForAccessibility(bound==null || gone?View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                    :View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        }

        private void updateSelection(boolean announce){
            Tile tile=(Tile)itemView;
            boolean checkable=selecting && bound!=null && tile.isEnabled();
            boolean checked=checkable && selected.test(bound);
            if(selectionMark==null && checkable){
                selectionMark=new SelectionMark(host);
                var position=new FrameLayout.LayoutParams(dp(24),dp(24),Gravity.TOP|Gravity.END);
                position.setMarginEnd(dp(5));
                position.topMargin=dp(5);
                preview.addView(selectionMark,position);
            }
            if(selectionMark!=null){
                boolean previewChecked=checkable && rangeTouch.range!=null
                        ?rangeTouch.range.preview(bound,checked):checked;
                selectionMark.showSelection(checkable,previewChecked,announce);
                if(checkable)selectionMark.bringToFront();
            }
            // The video label stays opposite the check mark while selecting.
            if(videoBadge.getVisibility()==View.VISIBLE){
                var position=(FrameLayout.LayoutParams)videoBadge.getLayoutParams();
                boolean start=checkable;
                int gravity=Gravity.TOP|(start?Gravity.START:Gravity.END);
                if(position.gravity!=gravity){
                    int margin=Math.max(position.getMarginStart(),position.getMarginEnd());
                    position.gravity=gravity;
                    position.setMarginStart(start?margin:0);
                    position.setMarginEnd(start?0:margin);
                    videoBadge.setLayoutParams(position);
                }
            }
            boolean changed=tile.checkable!=checkable || tile.checked!=checked;
            tile.checkable=checkable;
            tile.checked=checked;
            if(announce && changed)tile.sendAccessibilityEvent(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED);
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
            folderBadge.marker(folderMarker);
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
            folderBadge=new ExplorerFolderBadge(preview,thumbnail==null);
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
    static String kind(Entry entry){return AppLanguage.text(visualKind(entry).label);}

    static int kindIcon(Entry entry){return visualKind(entry).icon;}

    private static VisualKind visualKind(Entry entry){
        if(entry.directory)return VisualKind.FOLDER;
        if(entry.isImage())return VisualKind.IMAGE;
        if(entry.isVideo())return VisualKind.VIDEO;
        if(entry.mime!=null && entry.mime.startsWith("audio/"))return VisualKind.AUDIO;
        if("application/pdf".equals(entry.mime))return VisualKind.PDF;
        if("text/plain".equals(entry.mime))return VisualKind.TEXT;
        if("application/zip".equals(entry.mime))return VisualKind.ARCHIVE;
        return VisualKind.OTHER;
    }

    private enum VisualKind {
        FOLDER(R.string.pb_file_kind_folder,R.drawable.ic_home_folder),
        IMAGE(R.string.pb_file_kind_image,R.drawable.ic_home_photos),
        VIDEO(R.string.pb_file_kind_video,android.R.drawable.ic_media_play),
        AUDIO(R.string.pb_file_kind_audio,R.drawable.ic_visual_audio),
        PDF(R.string.pb_file_kind_pdf,R.drawable.ic_visual_pdf),
        TEXT(R.string.pb_file_kind_text,R.drawable.ic_visual_text),
        ARCHIVE(R.string.pb_file_kind_archive,R.drawable.ic_visual_archive),
        OTHER(R.string.pb_file_kind_file,R.drawable.ic_explorer_file);
        private final int label,icon;
        VisualKind(int label,int icon){this.label=label;this.icon=icon;}
    }
}
