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
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.RecyclerView;
import dev.picbranch.render.ImageBackdrop;
import dev.picbranch.ui.AlbumCover;
import dev.picbranch.Prefs.HomeField;
import dev.picbranch.core.BrowseOrder;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Two sections share one recycled viewport. Opening an album does not depend on its presentation. */
final class ShelfAlbums extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final int HIDDEN_ACTION=0, NOTICE=1, LIST=2, CARD=3;

    interface Actions {
        void browse(LibraryShelf.Album album);
        void resume(LibraryShelf.Album album,ReadingProgress.Mark mark);
        default boolean hasAlbumMenu(){return false;}
        default void manage(LibraryShelf.Album album,ReadingProgress.Mark mark){resume(album,mark);}
        default void hiddenAlbums(){}
        void retry();
    }

    private final Activity host;
    private final Prefs prefs;
    private final ReadingProgress progress;
    private final Actions actions;
    private final AlbumPresentation presentation;
    private List<LibraryShelf.Album> system=Collections.emptyList(), imported=Collections.emptyList();
    private List<LibraryShelf.Album> visibleSystem=Collections.emptyList(),visibleImported=Collections.emptyList();
    private List<LibraryShelf.Album> matches=Collections.emptyList();
    private SearchQuery query=new SearchQuery("");
    private boolean loaded, showSystem=true, grid, crop, showName, showLocation, showCount, showLast;
    private Prefs.HomeShape shape;
    private List<HomeField> fieldOrder=Collections.emptyList();
    private int columns, fillColor;
    private String fill;
    private boolean systemError, importError;
    private int hiddenCount;
    private boolean showingHidden;

    ShelfAlbums(Activity host,Prefs prefs,ReadingProgress progress,Actions actions) {
        this.host=host;
        this.prefs=prefs;
        this.progress=progress;
        this.actions=actions;
        presentation=new AlbumPresentation(host);
    }

    void configure(boolean grid) {
        this.grid=grid;
        columns=prefs.homeColumns();
        shape=prefs.homeShape();
        fieldOrder=prefs.homeFieldOrder();
        fill=prefs.homeBackdrop();
        fillColor=prefs.homeBackdropColor();
        crop=prefs.homeCrop();
        showName=prefs.homeShowName();
        showLocation=prefs.homeShowLocation();
        showCount=prefs.homeShowCount();
        showLast=prefs.homeShowLast();
        notifyDataSetChanged();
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

    private List<LibraryShelf.Album> albums(){return filtering()?matches:showSystem?visibleSystem:visibleImported;}
    private boolean hasHiddenAction(){return showSystem && !filtering() && (hiddenCount>0 || showingHidden);}
    @Override public int getItemCount(){return loaded?(hasHiddenAction()?1:0)+Math.max(albums().size(),1):0;}

    private LibraryShelf.Album albumAt(int position) {
        int index=position-(hasHiddenAction()?1:0);
        return index>=0 && index<albums().size()?albums().get(index):null;
    }
    boolean isAlbum(int position){return albumAt(position)!=null;}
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
    private int color(int resource){return Appearance.color(host,resource);}
    private TextView text(int size,int ink) {
        TextView view=new TextView(host);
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
        private Prefs.HomeShape ratio=Prefs.HomeShape.SQUARE;
        Tile(){super(host);}
        void ratio(Prefs.HomeShape value){
            if(ratio==value)return;
            ratio=value;
            requestLayout();
        }
        @Override protected void onMeasure(int width,int height){
            int tileHeight=MeasureSpec.getMode(height)==MeasureSpec.EXACTLY
                    ?MeasureSpec.getSize(height):ratio.heightFor(MeasureSpec.getSize(width));
            super.onMeasure(width,MeasureSpec.makeMeasureSpec(tileHeight,MeasureSpec.EXACTLY));
        }
    }
    private final class TileCover extends ImageView {
        private final ImageBackdrop backdrop=new ImageBackdrop();
        TileCover(){super(host);}
        @Override public void setImageDrawable(Drawable drawable){
            if(backdrop!=null && getDrawable()!=drawable)backdrop.clear();
            super.setImageDrawable(drawable);
        }
        @Override protected void onDraw(Canvas canvas){
            Drawable picture=getDrawable();
            if(getScaleType()==ScaleType.FIT_CENTER && picture!=null){
                canvas.drawColor(color(R.color.pb_viewer));
                backdrop.draw(canvas,picture,getWidth(),getHeight(),fill,fillColor);
            }
            super.onDraw(canvas);
        }
    }

    final class AlbumHolder extends RecyclerView.ViewHolder {
        final boolean tiled;
        final ImageView cover;
        final TextView title,location,count;
        final LinearLayout fields;
        private List<HomeField> appliedOrder=Collections.emptyList();
        private ReadingProgress.Mark mark;
        LibraryShelf.Album album;

        AlbumHolder(ViewGroup card,int type) {
            super(card);
            tiled=type!=LIST;
            card.setFocusable(true);
            if(!tiled)card.setMinimumHeight(dp(58));
            RecyclerView.LayoutParams lp=new RecyclerView.LayoutParams(-1,-2);
            lp.setMargins(dp(3),dp(2),dp(3),dp(8));
            card.setLayoutParams(lp);
            GradientDrawable surface=new GradientDrawable();
            surface.setColor(color(R.color.pb_surface));
            surface.setStroke(dp(1),color(R.color.pb_divider));
            surface.setCornerRadius(dp(16));
            card.setBackground(new RippleDrawable(ColorStateList.valueOf(color(R.color.pb_ripple)),
                    tiled?surface:GlassPane.panel(card,16),null));
            card.setClipToOutline(true);

            int ink=tiled?Color.WHITE:color(R.color.pb_text);
            int secondary=tiled?Color.WHITE:color(R.color.pb_secondary);
            title=text(15,ink);title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
            location=text(12,secondary);location.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            count=text(12,secondary);
            fields=new LinearLayout(host);
            fields.setOrientation(LinearLayout.VERTICAL);
            fields.setPadding(dp(10),dp(7),dp(8),dp(7));

            if(tiled){
                cover=new TileCover();
                cover.setBackgroundColor(color(R.color.pb_placeholder));
                card.addView(cover,new FrameLayout.LayoutParams(-1,-1));
                title.setShadowLayer(dp(3),0,0,Color.BLACK);
                location.setShadowLayer(dp(3),0,0,Color.BLACK);
                count.setShadowLayer(dp(3),0,0,Color.BLACK);
                card.addView(fields,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
            }else{
                cover=null;
                ((LinearLayout)card).setGravity(Gravity.CENTER_VERTICAL);
                fields.addView(title);fields.addView(location);fields.addView(count);
                ImageView icon=new ImageView(host);
                icon.setImageResource(R.drawable.ic_home_folder);
                icon.setColorFilter(color(R.color.pb_accent));
                LinearLayout.LayoutParams iconParams=new LinearLayout.LayoutParams(dp(22),dp(22));
                iconParams.setMarginStart(dp(12));
                card.addView(icon,iconParams);
                card.addView(fields,new LinearLayout.LayoutParams(0,-2,1));
            }
            card.setOnLongClickListener(v->{
                if(!stillBound() || mark==null && !actions.hasAlbumMenu())return false;
                actions.manage(album,mark);
                return true;
            });
            card.setOnClickListener(v->{if(stillBound())actions.browse(album);});
        }

        private boolean stillBound(){
            int pos=getBindingAdapterPosition();
            return pos!=RecyclerView.NO_POSITION && album!=null && albumAt(pos)==album;
        }

        void bind(LibraryShelf.Album a) {
            album=a;
            if(tiled && !fieldOrder.equals(appliedOrder)){
                fields.removeAllViews();
                for(HomeField field:fieldOrder)fields.addView(fieldView(field));
                appliedOrder=fieldOrder;
            }
            bindText(title,showName?a.title():null);
            bindText(location,showLocation?a.location:null);
            mark=progress.get(a.key);
            itemView.setLongClickable(mark!=null || actions.hasAlbumMenu());
            bindText(count,showLast && mark!=null?mark.label(a.count):showCount?a.countLabel():null);
            boolean hasText=title.getVisibility()==View.VISIBLE || location.getVisibility()==View.VISIBLE ||
                    count.getVisibility()==View.VISIBLE;
            fields.setVisibility(hasText?View.VISIBLE:tiled?View.GONE:View.INVISIBLE);
            // Accessibility retains an identifiable target even with all optional labels hidden.
            StringBuilder description=new StringBuilder(a.title());
            for(int i=0;i<fields.getChildCount();i++){
                TextView label=(TextView)fields.getChildAt(i);
                if(label!=title && label.getVisibility()==View.VISIBLE)description.append("，").append(label.getText());
            }
            itemView.setTag(a.key);
            itemView.setContentDescription(description);
            if(!tiled)return;
            ((Tile)itemView).ratio(shape);
            boolean compact=columns>=3;
            title.setTextSize(compact?12:16);
            location.setTextSize(compact?10:12);
            count.setTextSize(compact?10:12);
            fields.setPadding(dp(compact?6:11),dp(compact?3:7),dp(compact?6:11),dp(compact?4:9));
            cover.invalidate();
            if(a.cover!=null && !a.cover.isVideo())AlbumCover.show(host,cover,a.key,a.cover,a.generation,crop,shape.width,shape.height);
            else{
                AlbumCover.clear(host,cover);
                cover.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                cover.setImageResource(R.drawable.ic_branch);
            }
        }
        private TextView fieldView(HomeField field){
            return switch(field){
                case COUNT -> count;
                case NAME -> title;
                case LOCATION -> location;
            };
        }
        private void bindText(TextView target,String value){
            target.setText(value);
            target.setVisibility(value==null || value.isEmpty()?View.GONE:View.VISIBLE);
        }
    }

    @Override public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent,int type) {
        if(type==HIDDEN_ACTION){
            FrameLayout row=new FrameLayout(host);
            Button hidden=new Button(host,null,android.R.attr.borderlessButtonStyle);
            hidden.setTextColor(color(R.color.pb_accent));hidden.setAllCaps(false);
            hidden.setOnClickListener(v->actions.hiddenAlbums());
            row.addView(hidden,new FrameLayout.LayoutParams(-2,-2,Gravity.END));
            return new LabelHolder(row,hidden);
        }
        if(type==NOTICE){
            TextView label=text(14,color(R.color.pb_secondary));
            label.setSingleLine(false);
            label.setPadding(dp(12),dp(11),dp(12),dp(11));
            label.setBackground(new RippleDrawable(ColorStateList.valueOf(color(R.color.pb_ripple)),
                    GlassPane.panel(label,13),null));
            RecyclerView.LayoutParams params=new RecyclerView.LayoutParams(-1,-2);
            params.setMargins(dp(3),0,dp(3),dp(5));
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
        boolean sys=showSystem;
        if(holder.getItemViewType()==HIDDEN_ACTION){
            label.setText(showingHidden?"返回系统相册":"已隐藏 ("+hiddenCount+")");
            ViewCompat.setStateDescription(label,showingHidden?"正在查看隐藏相册":null);
            return;
        }
        boolean retry=sys?systemError:importError;
        label.setText(retry?"暂时无法读取，点按重试":filtering()?"未找到匹配的相册":
                sys?(showingHidden?"暂无隐藏相册":"当前没有可显示的系统相册"):"可添加本地文件夹或 SMB 共享");
        label.setOnClickListener(retry?v->actions.retry():null);
        label.setClickable(retry);
        label.setFocusable(retry);
    }
    @Override public void onViewRecycled(RecyclerView.ViewHolder holder){
        if(holder instanceof AlbumHolder){
            AlbumHolder h=(AlbumHolder)holder;
            if(h.cover!=null)AlbumCover.clear(host,h.cover);
            h.album=null;
        }
    }
}
