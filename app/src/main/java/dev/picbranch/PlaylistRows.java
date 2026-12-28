package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import dev.picbranch.SelectionPlayback.Track;
import dev.picbranch.ui.AlbumCover;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** Playlist order is previewed locally. Only a completed gesture is sent to the owner. */
final class PlaylistRows extends RecyclerView {
    private final BranchActivity host;
    private final Consumer<Track> play,remove;
    private final BiConsumer<Integer,Integer> move;
    private final ArrayList<Track> order=new ArrayList<>();
    private Set<String> readable=Set.of();
    private final ItemTouchHelper drag;
    private final Adapter<Row> rows;
    private AlertDialog menu;
    private Row dragging;
    private int origin,preview;
    private boolean touching,releasing;
    private static final Object POSITION=new Object();

    PlaylistRows(BranchActivity host,Consumer<Track> play,Consumer<Track> remove,BiConsumer<Integer,Integer> move){
        super(host);
        this.host=host;
        this.play=play;
        this.remove=remove;
        this.move=move;
        setLayoutManager(new LinearLayoutManager(host));
        setClipToPadding(false);
        rows=new Adapter<>(){
            @Override public int getItemCount(){return order.size();}
            @Override public Row onCreateViewHolder(ViewGroup parent,int type){return new Row(new TrackLine());}
            @Override public void onBindViewHolder(Row row,int index){row.bind(index);}
            @Override public void onBindViewHolder(Row row,int index,List<Object> payloads){
                if(payloads.contains(POSITION) && row.bound==order.get(index))row.position(index);
                else row.bind(index);
            }
            @Override public void onViewRecycled(Row row){row.clear();}
        };
        setAdapter(rows);
        drag=new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(ItemTouchHelper.UP|ItemTouchHelper.DOWN,0){
            @Override public boolean isLongPressDragEnabled(){return false;}
            @Override public boolean onMove(RecyclerView view,ViewHolder current,ViewHolder target){
                int to=target.getBindingAdapterPosition();
                if(current!=dragging || to<0 || to>=order.size() || to==preview)return false;
                shift(preview,to);
                preview=to;
                return true;
            }
            @Override public void onSelectedChanged(ViewHolder selected,int state){
                super.onSelectedChanged(selected,state);
                if(state==ItemTouchHelper.ACTION_STATE_IDLE)finishDrag(releasing);
                else if(state==ItemTouchHelper.ACTION_STATE_DRAG && selected instanceof Row row)
                    row.surface(true);
            }
            @Override public void clearView(RecyclerView view,ViewHolder holder){
                super.clearView(view,holder);
                if(holder instanceof Row row)row.surface(false);
            }
            @Override public void onSwiped(ViewHolder holder,int direction){}
        });
        drag.attachToRecyclerView(this);
    }

    /** For an already verified snapshot. If access is pending, pass an empty set instead. */
    void submit(List<Track> items){
        Set<String> ids=new java.util.HashSet<>();
        for(Track track:items)ids.add(track.packedId());
        submit(items,ids);
    }

    void submit(List<Track> items,Set<String> readableIds){
        if(menu!=null)menu.dismiss();
        // A fresh snapshot supersedes any drag that began against an earlier playlist.
        dragging=null;
        if(readable.equals(readableIds) && order.equals(items))return;
        readable=Set.copyOf(readableIds);
        order.clear();
        order.addAll(items);
        rows.notifyDataSetChanged();
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event){
        int action=event.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN)touching=true;
        // ItemTouchHelper reports both UP and CANCEL as IDLE, before its settling animation.
        releasing=action==MotionEvent.ACTION_UP;
        try{return super.dispatchTouchEvent(event);}
        finally{
            if(releasing || action==MotionEvent.ACTION_CANCEL){
                touching=false;
                finishDrag(releasing);
            }
            releasing=false;
        }
    }

    @Override protected void onDetachedFromWindow(){
        touching=false;
        finishDrag(false);
        if(menu!=null)menu.dismiss();
        super.onDetachedFromWindow();
    }

    private void finishDrag(boolean commit){
        if(dragging==null)return;
        dragging=null;
        if(origin==preview)return;
        if(commit)move.accept(origin,preview);
        else shift(preview,origin);
    }

    private void shift(int from,int to){
        order.add(to,order.remove(from));
        rows.notifyItemMoved(from,to);
        rows.notifyItemRangeChanged(Math.min(from,to),Math.abs(to-from)+1,POSITION);
    }

    private boolean step(Row row,int offset){
        int from=row.current(),to=from+offset;
        if(from<0 || to<0 || to>=order.size())return false;
        shift(from,to);
        scrollToPosition(to);
        move.accept(from,to);
        return true;
    }

    private void chooseMove(Row row){
        int from=row.current();
        if(from<0 || order.size()<2 || menu!=null && menu.isShowing())return;
        Track item=row.bound;
        List<String> labels=new ArrayList<>();
        if(from>0)labels.add(text(R.string.pb_settings_move_up));
        if(from<order.size()-1)labels.add(text(R.string.pb_settings_move_down));
        menu=AlbumPresentation.show(host,Appearance.dialog(host)
                .setTitle(row.handle.getContentDescription())
                .setItems(labels.toArray(new String[0]),(dialog,index)->{
                    if(row.bound==item && row.current()==from)step(row,from==0 || index==1?1:-1);
                }).setNegativeButton(text(R.string.pb_action_cancel),null));
    }

    private int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}

    /** Keeps full-size action targets without exhausting the title column on a narrow window. */
    private final class TrackLine extends LinearLayout {
        final LinearLayout actions=new LinearLayout(host);
        final int target=dp(ChromeIconButton.TARGET_DP);

        TrackLine(){super(host);}

        @Override protected void onMeasure(int widthSpec,int heightSpec){
            if(MeasureSpec.getMode(widthSpec)!=MeasureSpec.UNSPECIFIED){
                int labels=dp(Math.round(110*Math.max(1,getResources().getConfiguration().fontScale)));
                boolean narrow=MeasureSpec.getSize(widthSpec)<dp(60)+labels+2*target;
                int orientation=narrow?VERTICAL:HORIZONTAL;
                if(actions.getOrientation()!=orientation)actions.setOrientation(orientation);
            }
            super.onMeasure(widthSpec,heightSpec);
        }
    }

    private final class Row extends ViewHolder {
        private final ImageView cover=new ImageView(host);
        private final TextView title=new TextView(host),detail=new TextView(host);
        private final ChromeIconButton handle,discard;
        private Track bound;
        private boolean available;
        private int up=-1,down=-1;

        Row(TrackLine line){
            super(line);
            LayoutParams margins=new LayoutParams(-1,-2);
            margins.setMargins(dp(2),0,dp(2),UiSpacing.pxFor(host,6));
            line.setLayoutParams(margins);
            line.setGravity(Gravity.CENTER_VERTICAL);
            surface(false);
            ListRowThumbnail thumb=new ListRowThumbnail(host,13);
            cover.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            thumb.addView(cover,-1,-1);
            thumb.fitRow(line,60);
            LinearLayout labels=new LinearLayout(host);
            labels.setOrientation(LinearLayout.VERTICAL);
            labels.setPaddingRelative(dp(10),dp(6),0,dp(6));
            labels.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            title.setTextSize(15);
            title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
            title.setMaxLines(2);
            title.setEllipsize(TextUtils.TruncateAt.END);
            detail.setTextSize(12);
            detail.setTextColor(host.ink(R.color.pb_secondary));
            detail.setSingleLine(true);
            detail.setEllipsize(TextUtils.TruncateAt.END);
            labels.addView(title,-1,-2);
            labels.addView(detail,-1,-2);
            line.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
            line.setOnClickListener(view->{if(current()>=0 && available)play.accept(bound);});
            discard=new ChromeIconButton(host,R.drawable.ic_explorer_close,text(R.string.pb_playlist_remove_item),
                    ()->{if(current()>=0)remove.accept(bound);});
            discard.setId(R.id.pb_playlist_remove);
            discard.style(false,R.color.pb_secondary);
            handle=new ChromeIconButton(host,R.drawable.ic_home_reorder,"",()->chooseMove(this));
            handle.setId(R.id.pb_playlist_handle);
            handle.setTooltipText(null);
            handle.setOnLongClickListener(view->{
                int index=current();
                if(index<0 || order.size()<2)return false;
                if(!touching){chooseMove(this);return true;}
                dragging=this;
                origin=preview=index;
                drag.startDrag(this);
                return true;
            });
            line.actions.addView(discard,line.target,line.target);
            line.actions.addView(handle,line.target,line.target);
            line.addView(line.actions,LinearLayout.LayoutParams.WRAP_CONTENT,LinearLayout.LayoutParams.WRAP_CONTENT);
            OnKeyListener keys=(view,key,event)->{
                if(!event.hasModifiers(KeyEvent.META_CTRL_ON)
                        || key!=KeyEvent.KEYCODE_DPAD_UP && key!=KeyEvent.KEYCODE_DPAD_DOWN)return false;
                if(event.getAction()==KeyEvent.ACTION_DOWN)step(this,key==KeyEvent.KEYCODE_DPAD_UP?-1:1);
                return true;
            };
            line.setOnKeyListener(keys);
            handle.setOnKeyListener(keys);
        }

        void surface(boolean lifted){
            itemView.setBackground(new RippleDrawable(ColorStateList.valueOf(host.ink(R.color.pb_ripple)),
                    lifted?GlassPane.surface(host,13,GlassPane.Layer.FLOATING,false):GlassPane.panel(itemView,13),null));
        }

        int current(){
            int index=getBindingAdapterPosition();
            return dragging==null && index>=0 && index<order.size() && order.get(index)==bound?index:NO_POSITION;
        }

        void clear(){
            AlbumCover.clear(host,cover);
            cover.setImageDrawable(null);
            title.setText(null);
            itemView.setContentDescription(null);
            bound=null;
        }

        void bind(int index){
            bound=order.get(index);
            available=readable.contains(bound.packedId());
            itemView.setClickable(available);
            itemView.setFocusable(available);
            title.setTextColor(host.ink(available?R.color.pb_text:R.color.pb_secondary));
            title.setText(available?bound.entry().name:text(R.string.pb_playlist_unavailable));
            if(available && bound.entry().isImage()){
                cover.setImageTintList(null);
                Catalog.State state=App.get(host).catalog().state(bound.source());
                AlbumCover.showList(host,cover,bound.source(),bound.entry(),state==null?0:state.generation);
            }else{
                AlbumCover.clear(host,cover);
                cover.setImageDrawable(null);
                if(available){
                    cover.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                    cover.setImageTintList(ColorStateList.valueOf(host.ink(R.color.pb_secondary)));
                    cover.setImageResource(ExplorerRows.kindIcon(bound.entry()));
                }
            }
            position(index);
        }

        void position(int index){
            String count=text(R.string.pb_reader_page_counter,index+1,order.size());
            detail.setText(available?count+" · "+text(bound.entry().isVideo()?R.string.pb_file_kind_video:
                    R.string.pb_file_kind_image):count);
            String label=count+" · "+title.getText();
            itemView.setContentDescription(available?text(R.string.pb_playlist_play_item)+" · "+label:label);
            discard.setContentDescription(text(R.string.pb_playlist_remove_item)+" · "+label);
            handle.setContentDescription(text(R.string.pb_settings_reorder_field,label));
            handle.setEnabled(order.size()>1);
            if(up!=-1)ViewCompat.removeAccessibilityAction(handle,up);
            if(down!=-1)ViewCompat.removeAccessibilityAction(handle,down);
            up=index==0?-1:ViewCompat.addAccessibilityAction(handle,text(R.string.pb_settings_move_up),
                    (view,args)->step(this,-1));
            down=index==order.size()-1?-1:ViewCompat.addAccessibilityAction(handle,text(R.string.pb_settings_move_down),
                    (view,args)->step(this,1));
        }
    }
}
