package dev.picbranch;

import android.app.Activity;
import android.app.AlertDialog;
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
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/** Shares the field checklist, drag handle and keyboard-friendly move menu across settings. */
class DisplayFieldOptions<F extends Enum<F>> extends RecyclerView {
    record FieldText(String name,String label,String description) {
        FieldText(String name){this(name,name,null);}
    }
    record Supplement(String label,BooleanSupplier checked,Consumer<Boolean> toggle) {}
    record Checks(CheckBox first,CheckBox second) {}

    static Checks addChecks(Activity host,LinearLayout line,boolean paired){
        line.setGravity(Gravity.CENTER_VERTICAL);
        CheckBox first=newCheck(host);
        if(!paired){
            line.addView(first,new LinearLayout.LayoutParams(0,-2,1));
            return new Checks(first,null);
        }
        line.addView(first,new LinearLayout.LayoutParams(-2,-2));
        CheckBox second=newCheck(host);
        LinearLayout.LayoutParams next=new LinearLayout.LayoutParams(0,-2,1);
        next.setMarginStart(Math.round(8*host.getResources().getDisplayMetrics().density));
        line.addView(second,next);
        return new Checks(first,second);
    }

    private static CheckBox newCheck(Activity host){
        CheckBox check=new CheckBox(host);
        check.setMinimumHeight(Math.round(48*host.getResources().getDisplayMetrics().density));
        check.setTextColor(Appearance.color(host,R.color.pb_text));
        return check;
    }

    private static final int HEADER=0, FIELD=1, WITH_SUPPLEMENT=2;
    private final Activity host;
    private final List<F> order;
    private final Function<F,FieldText> text;
    private final Function<F,Supplement> supplement;
    private final Predicate<F> checked;
    private final BiConsumer<F,Boolean> onToggle;
    private final Consumer<List<F>> onReorder;
    private final ItemTouchHelper drag;
    private final Adapter<ViewHolder> rows;
    private AlertDialog moveDialog;

    DisplayFieldOptions(Activity host,View header,List<F> order,Function<F,String> label,Predicate<F> checked,
                        BiConsumer<F,Boolean> onToggle,Consumer<List<F>> onReorder,int pad){
        this(host,header,order,field->new FieldText(label.apply(field)),field->null,checked,onToggle,onReorder,pad);
    }

    DisplayFieldOptions(Activity host,View header,List<F> order,Function<F,FieldText> text,
                        Function<F,Supplement> supplement,Predicate<F> checked,BiConsumer<F,Boolean> onToggle,
                        Consumer<List<F>> onReorder,int pad){
        super(host);
        this.host=host;
        this.order=new ArrayList<>(order);
        this.text=text;
        this.supplement=supplement;
        this.checked=checked;
        this.onToggle=onToggle;
        this.onReorder=onReorder;
        setLayoutManager(new LinearLayoutManager(host));
        setPadding(pad,0,pad,pad/2);
        setClipToPadding(false);
        setFocusableInTouchMode(true);
        header.setLayoutParams(new LayoutParams(-1,-2));
        rows=new Adapter<>(){
            @Override public int getItemCount(){return 1+DisplayFieldOptions.this.order.size();}
            @Override public int getItemViewType(int index){
                if(index==0)return HEADER;
                return supplement.apply(fieldAt(index))==null?FIELD:WITH_SUPPLEMENT;
            }
            @Override public long getItemId(int index){return index==0?Long.MAX_VALUE:fieldAt(index).ordinal();}
            @Override public ViewHolder onCreateViewHolder(ViewGroup parent,int type){
                if(type==HEADER)return new ViewHolder(header){};
                FieldRow row=new FieldRow(DisplayFieldOptions.this.host,type==WITH_SUPPLEMENT);
                row.handle.setOnLongClickListener(v->{drag.startDrag(row);return true;});
                row.handle.setOnClickListener(v->showMoveMenu(row));
                return row;
            }
            @Override public void onBindViewHolder(ViewHolder holder,int index){
                if(index>0)bind((FieldRow)holder,fieldAt(index));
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

    private F fieldAt(int position){return order.get(position-1);}

    private boolean move(int from,int to){
        if(from<=0 || to<=0 || from==to || from>order.size() || to>order.size())return false;
        order.add(to-1,order.remove(from-1));
        rows.notifyItemMoved(from,to);
        onReorder.accept(List.copyOf(order));
        return true;
    }

    private void bind(FieldRow row,F field){
        FieldText label=text.apply(field);
        row.check.setOnCheckedChangeListener(null);
        row.check.setText(label.label());
        row.check.setContentDescription(label.description());
        row.check.setChecked(checked.test(field));
        row.check.setOnCheckedChangeListener((view,on)->onToggle.accept(field,on));
        if(row.secondary!=null){
            Supplement secondary=supplement.apply(field);
            row.secondary.setOnCheckedChangeListener(null);
            row.secondary.setText(secondary.label());
            row.secondary.setChecked(secondary.checked().getAsBoolean());
            row.secondary.setOnCheckedChangeListener((view,on)->secondary.toggle().accept(on));
        }
        row.handle.setContentDescription(label.name()+"，排序");
    }

    private void showMoveMenu(FieldRow row){
        if(order.size()<2 || moveDialog!=null && moveDialog.isShowing())return;
        int position=row.getBindingAdapterPosition();
        if(position<=0)return;
        F field=fieldAt(position);
        boolean atTop=position==1;
        String[] choices=atTop?new String[]{"下移"}:position==order.size()?new String[]{"上移"}:new String[]{"上移","下移"};
        moveDialog=Appearance.dialog(host).setTitle(text.apply(field).name()+"排序").setItems(choices,(dialog,next)->{
            int from=order.indexOf(field)+1;
            move(from,from+(atTop||next==1?1:-1));
        }).setNegativeButton("取消",null).show();
        Appearance.styleDialog(host,moveDialog);
    }

    private static final class FieldRow extends ViewHolder {
        private final CheckBox check,secondary;
        private final ImageButton handle;

        FieldRow(Activity host,boolean withSupplement){
            super(new LinearLayout(host));
            LinearLayout line=(LinearLayout)itemView;
            float scale=host.getResources().getDisplayMetrics().density;
            int target=Math.round(48*scale);
            line.setLayoutParams(new LayoutParams(-1,-2));
            Checks checks=addChecks(host,line,withSupplement);
            check=checks.first();
            secondary=checks.second();

            handle=new ImageButton(host);
            handle.setImageResource(R.drawable.ic_home_reorder);
            handle.setImageTintList(ColorStateList.valueOf(Appearance.color(host,R.color.pb_secondary)));
            handle.setPadding(0,0,0,0);
            TypedValue feedback=new TypedValue();
            if(host.getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless,feedback,true))
                handle.setBackgroundResource(feedback.resourceId);
            line.addView(handle,new LinearLayout.LayoutParams(target,target));
        }
    }
}
