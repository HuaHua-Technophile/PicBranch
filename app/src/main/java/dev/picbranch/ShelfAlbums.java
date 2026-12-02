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
import java.util.Collections;
import java.util.List;

/** Two sections share one recycled viewport. Opening an album does not depend on its presentation. */
final class ShelfAlbums extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final int HEADER=0, NOTICE=1, LIST=2, CARD=3, CUSTOM_HEADER=4;
    private static final String SYSTEM="系统相册", IMPORTS="自定义相册";

    interface Actions {
        void browse(LibraryShelf.Album album);
        void resume(LibraryShelf.Album album,ReadingProgress.Mark mark);
        void add();
        void retry();
    }

    private final Activity host;
    private final Prefs prefs;
    private final ReadingProgress progress;
    private final Actions actions;
    private List<LibraryShelf.Album> system=Collections.emptyList(), imported=Collections.emptyList();
    private boolean loaded, showSystem=true, grid, crop, showName, showLocation, showCount, showLast;
    private Prefs.HomeShape shape;
    private List<HomeField> fieldOrder=Collections.emptyList();
    private int columns, fillColor;
    private String fill;
    private boolean systemError, importError;

    ShelfAlbums(Activity host,Prefs prefs,ReadingProgress progress,Actions actions) {
        this.host=host;
        this.prefs=prefs;
        this.progress=progress;
        this.actions=actions;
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
        notifyDataSetChanged();
    }
    List<LibraryShelf.Album> importedAlbums(){return imported;}
    void updateImported(List<LibraryShelf.Album> previous,List<LibraryShelf.Album> next){
        if(imported!=previous)return;
        imported=next;
        if(!showSystem)for(int i=0;i<next.size();i++)if(previous.get(i)!=next.get(i))notifyItemChanged(1+i);
    }

    void replace(List<LibraryShelf.Album> system,List<LibraryShelf.Album> imported,boolean systemError,boolean importError) {
        this.system=system;
        this.imported=imported;
        this.systemError=systemError;
        this.importError=importError;
        loaded=true;
        notifyDataSetChanged();
    }

    private List<LibraryShelf.Album> albums(){return showSystem?system:imported;}
    @Override public int getItemCount(){return loaded?1+Math.max(albums().size(),1):showSystem?0:1;}

    private LibraryShelf.Album albumAt(int position) {
        return position>0 && position<=albums().size()?albums().get(position-1):null;
    }
    boolean isAlbum(int position){return albumAt(position)!=null;}
    String keyAt(int position) {
        LibraryShelf.Album album=albumAt(position);
        if(album!=null)return album.key;
        return position==0?"album-heading":"album-notice";
    }
    int positionOf(String key) {
        if(key==null)return -1;
        for(int i=0;i<getItemCount();i++)if(key.equals(keyAt(i)))return i;
        return -1;
    }
    @Override public int getItemViewType(int position) {
        if(position==0)return showSystem?HEADER:CUSTOM_HEADER;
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
                    tiled?surface:GlassPane.surface(host,16,GlassPane.Layer.PANEL),null));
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
                for(TextView field:new TextView[]{title,location,count})
                    field.setShadowLayer(dp(2),0,dp(1),0xee000000);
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
                if(!stillBound() || mark==null)return false;
                actions.resume(album,mark);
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
            itemView.setLongClickable(mark!=null);
            bindText(count,showLast && mark!=null?mark.label(a.count):showCount?a.count+"张":null);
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
            title.setTextSize(compact?12:15);
            for(TextView field:new TextView[]{location,count})field.setTextSize(compact?10:12);
            fields.setPadding(dp(compact?5:10),dp(compact?3:7),dp(compact?5:8),dp(compact?3:7));
            cover.invalidate();
            if(a.cover!=null)AlbumCover.show(host,cover,a.key,a.cover,a.generation,crop,shape.width,shape.height);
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
        if(type==CUSTOM_HEADER){
            LinearLayout row=new LinearLayout(host);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(4),dp(5),dp(3),dp(4));
            row.setLayoutParams(new RecyclerView.LayoutParams(-1,-2));
            TextView label=text(17,color(R.color.pb_text));
            label.setText(IMPORTS);label.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
            ViewCompat.setAccessibilityHeading(label,true);
            row.addView(label,new LinearLayout.LayoutParams(0,-2,1));
            Button add=new Button(host,null,android.R.attr.borderlessButtonStyle);
            add.setText("添加");add.setContentDescription("添加连接");add.setAllCaps(false);
            add.setTextSize(14);add.setTextColor(color(R.color.pb_accent));
            add.setMinHeight(dp(48));add.setMinimumHeight(dp(48));
            add.setPaddingRelative(dp(12),0,dp(14),0);
            Drawable plus=host.getDrawable(R.drawable.ic_home_add).mutate();
            plus.setBounds(0,0,dp(18),dp(18));plus.setTint(color(R.color.pb_accent));
            add.setCompoundDrawablesRelative(plus,null,null,null);add.setCompoundDrawablePadding(dp(5));
            add.setBackground(new RippleDrawable(ColorStateList.valueOf(color(R.color.pb_ripple)),
                    GlassPane.surface(host,13,GlassPane.Layer.CONTROL),null));
            add.setOnClickListener(v->actions.add());
            row.addView(add,new LinearLayout.LayoutParams(-2,-2));
            return new LabelHolder(row,label);
        }
        if(type==HEADER || type==NOTICE){
            boolean heading=type==HEADER;
            TextView label=text(heading?17:14,color(heading?R.color.pb_text:R.color.pb_secondary));
            label.setSingleLine(false);
            if(heading){
                label.setPadding(dp(4),dp(14),dp(4),dp(7));
                label.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
                ViewCompat.setAccessibilityHeading(label,true);
            }else{
                label.setPadding(dp(12),dp(11),dp(12),dp(11));
                label.setBackground(new RippleDrawable(ColorStateList.valueOf(color(R.color.pb_ripple)),
                        GlassPane.surface(host,13,GlassPane.Layer.PANEL),null));
            }
            RecyclerView.LayoutParams params=new RecyclerView.LayoutParams(-1,-2);
            if(!heading)params.setMargins(dp(3),0,dp(3),dp(5));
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
        if(position==0){
            label.setText(sys?SYSTEM:IMPORTS);
            return;
        }
        boolean retry=sys?systemError:importError;
        label.setText(retry ? "暂时无法读取，点按重试" : sys ? "当前没有可显示的系统相册" : "可添加本地文件夹或 SMB 共享");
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
