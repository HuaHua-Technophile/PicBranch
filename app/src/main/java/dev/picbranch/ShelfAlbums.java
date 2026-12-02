package dev.picbranch;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.RecyclerView;
import dev.picbranch.render.ImageBackdrop;
import dev.picbranch.ui.AlbumCover;
import java.util.Collections;
import java.util.List;

/** Two sections share one recycled viewport. Opening an album does not depend on its presentation. */
final class ShelfAlbums extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final int HEADER=0, NOTICE=1, LIST=2, CARD=3;
    private static final String SYSTEM="系统相册", IMPORTS="自己导入的相册";

    interface Actions {
        void browse(LibraryShelf.Album album);
        void options(LibraryShelf.Album album,View anchor);
        void retry();
    }

    private final Activity host;
    private final Prefs prefs;
    private final ReadingProgress progress;
    private final Actions actions;
    private List<LibraryShelf.Album> system=Collections.emptyList(), imported=Collections.emptyList();
    private boolean loaded, grid, crop, showName, showLocation, showCount, showLast;
    private Prefs.HomeShape shape;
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
    List<LibraryShelf.Album> importedAlbums(){return imported;}
    void updateImported(List<LibraryShelf.Album> previous,List<LibraryShelf.Album> next){
        if(imported!=previous)return;
        imported=next;
        int start=importsHeader()+1;
        for(int i=0;i<next.size();i++)if(previous.get(i)!=next.get(i))notifyItemChanged(start+i);
    }

    void replace(List<LibraryShelf.Album> system,List<LibraryShelf.Album> imported,boolean systemError,boolean importError) {
        this.system=system;
        this.imported=imported;
        this.systemError=systemError;
        this.importError=importError;
        loaded=true;
        notifyDataSetChanged();
    }

    private int importsHeader(){return 1+Math.max(system.size(),1);}
    @Override public int getItemCount(){return loaded ? importsHeader()+1+Math.max(imported.size(),1) : 0;}

    private LibraryShelf.Album albumAt(int position) {
        if(position>0 && position<=system.size())return system.get(position-1);
        int inImports=position-importsHeader()-1;
        return inImports>=0 && inImports<imported.size() ? imported.get(inImports) : null;
    }
    boolean isAlbum(int position){return albumAt(position)!=null;}
    String keyAt(int position) {
        LibraryShelf.Album album=albumAt(position);
        if(album!=null)return album.key;
        if(position==0)return "system-title";
        if(position==importsHeader())return "import-title";
        return position<importsHeader() ? "system-notice":"import-notice";
    }
    int positionOf(String key) {
        if(key==null)return -1;
        for(int i=0;i<getItemCount();i++)if(key.equals(keyAt(i)))return i;
        return -1;
    }
    void changed(String key) {
        int position=positionOf(key);
        if(position>=0)notifyItemChanged(position);
    }
    @Override public int getItemViewType(int position) {
        if(position==0 || position==importsHeader())return HEADER;
        if(!isAlbum(position))return NOTICE;
        return grid ? CARD : LIST;
    }
    private int dp(int n){return Math.round(n*host.getResources().getDisplayMetrics().density);}
    private int color(int resource){return host.getColor(resource);}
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
        LabelHolder(TextView label){super(label);this.label=label;}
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
        final TextView title,location,count,last,more;
        final LinearLayout fields;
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
            card.setBackground(new RippleDrawable(ColorStateList.valueOf(color(R.color.pb_ripple)),surface,null));
            card.setClipToOutline(true);

            int ink=tiled?Color.WHITE:color(R.color.pb_text);
            int secondary=tiled?Color.WHITE:color(R.color.pb_secondary);
            title=text(15,ink);title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
            location=text(12,secondary);location.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            count=text(12,secondary);
            last=text(12,tiled?Color.WHITE:color(R.color.pb_accent));
            fields=new LinearLayout(host);
            fields.setOrientation(LinearLayout.VERTICAL);
            fields.setPadding(dp(10),dp(7),dp(8),dp(7));
            fields.addView(title);fields.addView(location);fields.addView(count);fields.addView(last);
            more=text(22,tiled?Color.WHITE:color(R.color.pb_text));
            more.setText("⋯");
            more.setGravity(Gravity.CENTER);
            more.setFocusable(true);

            if(tiled){
                cover=new TileCover();
                cover.setBackgroundColor(color(R.color.pb_placeholder));
                card.addView(cover,new FrameLayout.LayoutParams(-1,-1));
                for(TextView field:new TextView[]{title,location,count,last})
                    field.setShadowLayer(dp(2),0,dp(1),0xee000000);
                card.addView(fields,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));

                GradientDrawable dark=new GradientDrawable();
                dark.setColor(0x99000000);
                dark.setCornerRadius(dp(8));
                more.setBackground(new InsetDrawable(dark,dp(7),dp(4),dp(4),dp(5)));
                more.setTextSize(19);
                FrameLayout.LayoutParams corner=new FrameLayout.LayoutParams(dp(36),dp(32),Gravity.TOP|Gravity.END);
                card.addView(more,corner);
                card.setOnLongClickListener(v->more.performClick());
            }else{
                cover=null;
                ((LinearLayout)card).setGravity(Gravity.CENTER_VERTICAL);
                ImageView icon=new ImageView(host);
                icon.setImageResource(R.drawable.ic_home_folder);
                icon.setColorFilter(color(R.color.pb_accent));
                LinearLayout.LayoutParams iconParams=new LinearLayout.LayoutParams(dp(22),dp(22));
                iconParams.setMarginStart(dp(12));
                card.addView(icon,iconParams);
                card.addView(fields,new LinearLayout.LayoutParams(0,-2,1));
                card.addView(more,new LinearLayout.LayoutParams(dp(48),dp(48)));
            }
            more.setOnClickListener(v->{if(stillBound())actions.options(album,more);});
            card.setOnClickListener(v->{if(stillBound())actions.browse(album);});
        }

        private boolean stillBound(){
            int pos=getBindingAdapterPosition();
            return pos!=RecyclerView.NO_POSITION && album!=null && albumAt(pos)==album;
        }

        void bind(LibraryShelf.Album a) {
            album=a;
            bindText(title,showName?a.title():null);
            bindText(location,showLocation?a.location:null);
            bindText(count,showCount?a.count+" 张":null);
            ReadingProgress.Mark mark=showLast && progress.visible(a.key)?progress.get(a.key):null;
            bindText(last,mark!=null?mark.label():null);
            boolean hasText=title.getVisibility()==View.VISIBLE || location.getVisibility()==View.VISIBLE ||
                    count.getVisibility()==View.VISIBLE || last.getVisibility()==View.VISIBLE;
            fields.setVisibility(hasText?View.VISIBLE:tiled?View.GONE:View.INVISIBLE);
            // Accessibility retains an identifiable target even with all optional labels hidden.
            StringBuilder description=new StringBuilder(a.title());
            for(TextView v:new TextView[]{location,count,last})if(v.getVisibility()==View.VISIBLE)
                description.append("，").append(v.getText());
            itemView.setTag(a.key);
            itemView.setContentDescription(description);
            more.setContentDescription(a.title()+"，画册选项");
            if(!tiled)return;
            ((Tile)itemView).ratio(shape);
            boolean compact=columns>=3;
            title.setTextSize(compact?12:15);
            for(TextView field:new TextView[]{location,count,last})field.setTextSize(compact?10:12);
            fields.setPadding(dp(compact?5:10),dp(compact?3:7),dp(compact?5:8),dp(compact?3:7));
            cover.invalidate();
            if(a.cover!=null)AlbumCover.show(host,cover,a.key,a.cover,a.generation,crop,shape.width,shape.height);
            else{
                AlbumCover.clear(host,cover);
                cover.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                cover.setImageResource(R.drawable.ic_branch);
            }
        }
        private void bindText(TextView target,String value){
            target.setText(value);
            target.setVisibility(value==null || value.isEmpty()?View.GONE:View.VISIBLE);
        }
    }

    @Override public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent,int type) {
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
                GradientDrawable surface=new GradientDrawable();
                surface.setCornerRadius(dp(13));
                surface.setColor(color(R.color.pb_surface));
                surface.setStroke(dp(1),color(R.color.pb_divider));
                label.setBackground(new RippleDrawable(ColorStateList.valueOf(color(R.color.pb_ripple)),surface,null));
            }
            RecyclerView.LayoutParams params=new RecyclerView.LayoutParams(-1,-2);
            if(!heading)params.setMargins(dp(3),0,dp(3),dp(5));
            label.setLayoutParams(params);
            return new LabelHolder(label);
        }
        return new AlbumHolder(type==CARD?new Tile():new LinearLayout(host),type);
    }
    @Override public void onBindViewHolder(RecyclerView.ViewHolder holder,int position){
        if(holder instanceof AlbumHolder){
            ((AlbumHolder)holder).bind(albumAt(position));
            return;
        }
        TextView label=((LabelHolder)holder).label;
        boolean sys=position<importsHeader();
        if(getItemViewType(position)==HEADER){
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
