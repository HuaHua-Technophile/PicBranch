package dev.picbranch;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import dev.picbranch.Prefs.HomeField;
import java.util.List;

/** Keeps the settings panels and reorderable fields in a single scrolling viewport. */
final class HomeFieldOptions extends RecyclerView {
    private static final int HEADER=0, FIELD=1, COUNT_FIELD=2;
    private final Prefs prefs;
    private final Activity host;
    private final Runnable changed;
    private final List<HomeField> order;
    private final ItemTouchHelper drag;
    private final Adapter<ViewHolder> rows;
    private AlertDialog moveDialog;

    HomeFieldOptions(Activity host,View heading,Prefs prefs,Runnable changed,int pad) {
        super(host);
        this.host=host;
        this.prefs=prefs;
        this.changed=changed;
        order=prefs.homeFieldOrder();
        setLayoutManager(new LinearLayoutManager(host));
        setPadding(pad,0,pad,pad/2);
        setClipToPadding(false);
        setFocusableInTouchMode(true);
        heading.setLayoutParams(new LayoutParams(-1,-2));
        rows=new Adapter<>(){
            @Override public int getItemCount(){return 1+order.size();}
            @Override public int getItemViewType(int index){
                if(index==0)return HEADER;
                return order.get(index-1)==HomeField.COUNT?COUNT_FIELD:FIELD;
            }
            @Override public long getItemId(int index){return index==0?Long.MAX_VALUE:order.get(index-1).ordinal();}
            @Override public ViewHolder onCreateViewHolder(ViewGroup parent,int type){
                return type==HEADER?new ViewHolder(heading){}:new FieldRow(host,type==COUNT_FIELD);
            }
            @Override public void onBindViewHolder(ViewHolder holder,int index){
                if(holder instanceof FieldRow row)row.bind(order.get(index-1));
            }
        };
        rows.setHasStableIds(true);
        setAdapter(rows);
        drag=new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(ItemTouchHelper.UP|ItemTouchHelper.DOWN,0){
            @Override public boolean isLongPressDragEnabled(){return false;}
            @Override public int getDragDirs(RecyclerView view,ViewHolder holder){
                return holder instanceof FieldRow?super.getDragDirs(view,holder):0;
            }
            @Override public boolean canDropOver(RecyclerView view,ViewHolder current,ViewHolder target){
                return target instanceof FieldRow;
            }
            @Override public ViewHolder chooseDropTarget(ViewHolder selected,List<ViewHolder> targets,int x,int y){
                View dragged=selected.itemView;
                int center=y+dragged.getHeight()/2;
                int closest=Math.abs(y-dragged.getTop());
                ViewHolder result=null;
                for(ViewHolder candidate:targets){
                    View row=candidate.itemView;
                    int distance=Math.abs(center-row.getTop()-row.getHeight()/2);
                    if(distance<closest){
                        closest=distance;
                        result=candidate;
                    }
                }
                return result;
            }
            @Override public boolean onMove(RecyclerView view,ViewHolder current,ViewHolder target){
                return move(current.getBindingAdapterPosition(),target.getBindingAdapterPosition());
            }
            @Override public void onSelectedChanged(ViewHolder holder,int action){
                super.onSelectedChanged(holder,action);
                if(holder!=null && action==ItemTouchHelper.ACTION_STATE_DRAG)
                    holder.itemView.setBackground(GlassPane.surface(host,9,GlassPane.Layer.FLOATING,false));
            }
            @Override public void clearView(RecyclerView view,ViewHolder holder){
                super.clearView(view,holder);
                holder.itemView.setBackground(null);
            }
            @Override public void onSwiped(ViewHolder holder,int direction){}
        });
        drag.attachToRecyclerView(this);
    }
    @Override protected void onDetachedFromWindow(){
        if(moveDialog!=null){moveDialog.dismiss();moveDialog=null;}
        super.onDetachedFromWindow();
    }

    private int dp(int size){return Math.round(size*getResources().getDisplayMetrics().density);}

    private boolean move(int from,int to){
        if(from<=0 || to<=0 || from==to || from>order.size() || to>order.size())return false;
        order.add(to-1,order.remove(from-1));
        rows.notifyItemMoved(from,to);
        prefs.setHomeFieldOrder(order);
        changed.run();
        return true;
    }

    private final class FieldRow extends ViewHolder {
        private final CheckBox check;
        private final CheckBox progress;
        private final ImageButton handle;

        FieldRow(Context context,boolean withProgress){
            super(new LinearLayout(context));
            LinearLayout line=(LinearLayout)itemView;
            line.setLayoutParams(new LayoutParams(-1,-2));
            line.setGravity(Gravity.CENTER_VERTICAL);
            check=new CheckBox(context);
            check.setMinimumHeight(dp(48));
            if(withProgress){
                line.addView(check,new LinearLayout.LayoutParams(-2,-2));
                progress=new CheckBox(context);
                progress.setText("显示阅读进度");
                progress.setMinimumHeight(dp(48));
                LinearLayout.LayoutParams next=new LinearLayout.LayoutParams(0,-2,1);
                next.setMarginStart(dp(8));
                line.addView(progress,next);
            }else{
                progress=null;
                line.addView(check,new LinearLayout.LayoutParams(0,-2,1));
            }

            handle=new ImageButton(context);
            handle.setImageResource(R.drawable.ic_home_reorder);
            handle.setImageTintList(ColorStateList.valueOf(Appearance.color(context,R.color.pb_secondary)));
            handle.setPadding(0,0,0,0);
            TypedValue feedback=new TypedValue();
            if(context.getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless,feedback,true))
                handle.setBackgroundResource(feedback.resourceId);
            line.addView(handle,new LinearLayout.LayoutParams(dp(48),dp(48)));
            handle.setOnLongClickListener(v->{drag.startDrag(this);return true;});
            handle.setOnClickListener(v->showMoveMenu());
        }

        void bind(HomeField field){
            check.setOnCheckedChangeListener(null);
            check.setText(field==HomeField.SOURCE?"来源（仅自定义）":field.label);
            check.setContentDescription(field==HomeField.SOURCE?"来源，仅在自定义相册列表显示":
                    field.listOnly?field.label+"，仅在列表显示":null);
            check.setChecked(prefs.homeShows(field));
            check.setOnCheckedChangeListener((v,on)->{prefs.setHomeShows(field,on);changed.run();});
            if(progress!=null){
                progress.setOnCheckedChangeListener(null);
                progress.setChecked(prefs.homeShowLast());
                progress.setOnCheckedChangeListener((v,on)->{prefs.setHomeShowLast(on);changed.run();});
            }
            handle.setContentDescription(field.label+"，排序");
        }

        private void showMoveMenu(){
            if(moveDialog!=null && moveDialog.isShowing())return;
            int position=getBindingAdapterPosition();
            if(position<=0)return;
            HomeField field=order.get(position-1);
            boolean atTop=position==1;
            String[] choices=atTop?new String[]{"下移"}:position==order.size()?new String[]{"上移"}:new String[]{"上移","下移"};
            moveDialog=Appearance.dialog(host).setTitle(field.label+"排序").setItems(choices,(dialog,next)->{
                int from=order.indexOf(field)+1;
                move(from,from+(atTop||next==1?1:-1));
            }).setNegativeButton("取消",null).show();
            Appearance.styleDialog(host,moveDialog);
        }
    }
}
