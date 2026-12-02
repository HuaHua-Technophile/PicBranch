package dev.picbranch;

import android.content.res.ColorStateList;
import android.database.Cursor;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.text.format.DateUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import dev.picbranch.ViewingHistory.Visit;
import dev.picbranch.source.Sources;
import dev.picbranch.ui.AlbumCover;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;

final class HistoryPane extends FrameLayout {
    private final MainActivity host;
    private final ExecutorService io;
    private final RecyclerView list;
    private final Rows rows=new Rows();
    private List<Visit> visits=Collections.emptyList();
    private int generation;
    private boolean loaded;

    HistoryPane(MainActivity host,ExecutorService io){
        super(host);
        this.host=host;this.io=io;
        list=new RecyclerView(host);
        list.setContentDescription("看图历史列表");
        list.setClipToPadding(false);
        list.setItemAnimator(null);
        list.setLayoutManager(new LinearLayoutManager(host));
        list.setAdapter(rows);
        addView(list,-1,-1);
    }
    void insets(int top,int bottom){list.setPadding(0,top,0,bottom);}
    void listen(RecyclerView.OnScrollListener listener){list.addOnScrollListener(listener);}

    void reload(){
        int request=++generation;
        App app=App.get(host);
        list.setVisibility(INVISIBLE);
        io.execute(()->{
            List<Visit> available=new ArrayList<>();
            Sources sources=app.sources();
            Set<String> imported=new HashSet<>(sources.keys());
            Sources.LibraryAccess access=sources.libraryAccess();
            for(Visit visit:app.history().recent()){
                if(visit.source().startsWith("media.")){
                    if(access!=Sources.LibraryAccess.NONE && authorized(visit.picture().id))available.add(visit);
                }else if(imported.contains(visit.source()))available.add(visit);
            }
            host.runOnUiThread(()->{
                if(host.isDestroyed() || request!=generation)return;
                visits=available;loaded=true;
                rows.notifyDataSetChanged();
                list.setVisibility(VISIBLE);
            });
        });
    }

    private boolean authorized(String id){
        try(Cursor row=host.getContentResolver().query(Uri.parse(id),
                new String[]{MediaStore.Images.Media._ID},null,null,null)){
            return row!=null && row.moveToFirst();
        } catch(RuntimeException unavailable){return false;}
    }
    private int dp(int size){return Math.round(size*getResources().getDisplayMetrics().density);}
    private TextView text(int size,int color){
        TextView label=new TextView(host);
        label.setTextSize(size);label.setTextColor(host.ink(color));
        return label;
    }
    private final class Rows extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        @Override public int getItemCount(){return 1+(loaded?Math.max(1,visits.size()):0);}
        @Override public int getItemViewType(int position){return position==0?0:visits.isEmpty()?1:2;}
        @Override public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent,int type){
            if(type==2)return new Item(new LinearLayout(host));
            boolean heading=type==0;
            TextView label=text(heading?17:14,heading?R.color.pb_text:R.color.pb_secondary);
            label.setPadding(dp(5),dp(14),dp(5),dp(9));
            if(heading){label.setTypeface(Typeface.DEFAULT,Typeface.BOLD);ViewCompat.setAccessibilityHeading(label,true);}
            label.setText(heading?"看图历史":"打开图片后，最近看过的图片会出现在这里");
            return new RecyclerView.ViewHolder(label){};
        }
        @Override public void onBindViewHolder(RecyclerView.ViewHolder holder,int position){
            if(holder instanceof Item item)item.bind(visits.get(position-1));
        }
        @Override public void onViewRecycled(RecyclerView.ViewHolder holder){
            if(holder instanceof Item item)AlbumCover.clear(host,item.cover);
        }
    }
    private final class Item extends RecyclerView.ViewHolder{
        private final ImageView cover=new ImageView(host);
        private final TextView title=text(15,R.color.pb_text),detail=text(12,R.color.pb_secondary);
        private Visit bound;
        Item(LinearLayout line){
            super(line);
            RecyclerView.LayoutParams inset=new RecyclerView.LayoutParams(-1,-2);
            inset.setMargins(dp(3),dp(2),dp(3),dp(6));
            line.setLayoutParams(inset);
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.setPadding(dp(8),dp(7),dp(9),dp(7));
            line.setFocusable(true);
            line.setBackground(new RippleDrawable(ColorStateList.valueOf(host.ink(R.color.pb_ripple)),
                    GlassPane.surface(host,15,GlassPane.Layer.PANEL),null));
            GradientDrawable thumbnail=new GradientDrawable();
            thumbnail.setColor(host.ink(R.color.pb_placeholder));thumbnail.setCornerRadius(dp(9));
            cover.setBackground(thumbnail);cover.setClipToOutline(true);
            line.addView(cover,dp(49),dp(49));
            LinearLayout labels=new LinearLayout(host);labels.setOrientation(LinearLayout.VERTICAL);
            labels.setPaddingRelative(dp(11),0,0,0);
            title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
            for(TextView label:new TextView[]{title,detail}){
                label.setSingleLine(true);label.setEllipsize(TextUtils.TruncateAt.END);labels.addView(label);
            }
            line.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
            line.setOnClickListener(v->{
                int position=getBindingAdapterPosition()-1;
                if(position<0 || position>=visits.size())return;
                Visit visit=visits.get(position);
                if(visit!=bound)return;
                host.gallery(visit.source(),visit.album(),visit.picture().id);
            });
        }
        void bind(Visit visit){
            bound=visit;
            title.setText(visit.picture().name);
            detail.setText(visit.album()+" · "+DateUtils.getRelativeTimeSpanString(visit.time(),
                    System.currentTimeMillis(),DateUtils.MINUTE_IN_MILLIS));
            itemView.setContentDescription(visit.picture().name+"，"+detail.getText());
            AlbumCover.show(host,cover,visit.source(),visit.picture(),visit.generation());
        }
    }
}
