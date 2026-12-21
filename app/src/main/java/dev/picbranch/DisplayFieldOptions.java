package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Paint;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Predicate;

/** Shares the field checklist, drag handle and keyboard-friendly move menu across settings. */
class DisplayFieldOptions<F extends Enum<F>> extends RecyclerView {
    record FieldText(String name,String label,String description) {
        FieldText(String name){this(name,name,null);}
    }
    record Supplement(String label,BooleanSupplier checked,Consumer<Boolean> toggle,String primaryRequirement) {
        Supplement(String label,BooleanSupplier checked,Consumer<Boolean> toggle){this(label,checked,toggle,null);}
    }
    record TitleLines(IntSupplier current,IntConsumer change) {}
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
        next.setMarginStart(UiSpacing.pxFor(host,8));
        line.addView(second,next);
        return new Checks(first,second);
    }

    static CheckBox shadeCheck(Activity host,boolean checked){
        CheckBox check=newCheck(host);
        check.setText(text(R.string.pb_settings_thumbnail_shade));
        check.setTextSize(14);
        check.setChecked(checked);
        return check;
    }

    private static CheckBox newCheck(Activity host){
        CheckBox check=new CheckBox(host);
        check.setMinimumHeight(Math.round(48*host.getResources().getDisplayMetrics().density));
        check.setTextColor(Appearance.color(host,R.color.pb_text));
        return check;
    }

    private static final int FOOTER=8, HEADER=0, FIELD=1, WITH_SUPPLEMENT=2, WITH_TITLE_LINES=4;
    static final int TITLE_LINES_LABEL=R.string.pb_settings_thumbnail_name_lines;
    private final Activity host;
    private final LinearLayout header;
    private View leading;
    private final LinearLayout footer;
    private final List<F> order;
    private final Function<F,FieldText> text;
    private final Function<F,Supplement> supplement;
    private final F titleField;
    private final Predicate<F> checked;
    private final BiConsumer<F,Boolean> onToggle;
    private final Consumer<List<F>> onReorder;
    private final ItemTouchHelper drag;
    private final Adapter<ViewHolder> rows;
    private AlertDialog moveDialog;

    DisplayFieldOptions(Activity host,View header,List<F> order,Function<F,FieldText> text,
                        Function<F,Supplement> supplement,F titleField,TitleLines titleLines,
                        Predicate<F> checked,BiConsumer<F,Boolean> onToggle,
                        Consumer<List<F>> onReorder,int pad){
        super(host);
        this.host=host;
        this.header=new LinearLayout(host);
        this.header.setOrientation(LinearLayout.VERTICAL);
        this.header.addView(header,new LinearLayout.LayoutParams(-1,-2));
        footer=new LinearLayout(host);
        footer.setLayoutParams(new LayoutParams(-1,-2));
        this.order=new ArrayList<>(order);
        this.text=text;
        this.supplement=supplement;
        this.titleField=titleField;
        this.checked=checked;
        this.onToggle=onToggle;
        this.onReorder=onReorder;
        setLayoutManager(new LinearLayoutManager(host));
        setPadding(pad,0,pad,UiSpacing.pxFor(host,5));
        setClipToPadding(false);
        setFocusableInTouchMode(true);
        this.header.setLayoutParams(new LayoutParams(-1,-2));
        rows=new Adapter<>(){
            @Override public int getItemCount(){return 2+DisplayFieldOptions.this.order.size();}
            @Override public int getItemViewType(int index){
                if(index==0)return HEADER;
                if(index==getItemCount()-1)return FOOTER;
                F field=fieldAt(index);
                return FIELD | (supplement.apply(field)==null?0:WITH_SUPPLEMENT)
                        | (field==titleField?WITH_TITLE_LINES:0);
            }
            @Override public long getItemId(int index){
                if(index==0)return Long.MAX_VALUE;
                if(index==getItemCount()-1)return Long.MAX_VALUE-1;
                return fieldAt(index).ordinal();
            }
            @Override public ViewHolder onCreateViewHolder(ViewGroup parent,int type){
                if(type==FOOTER)return new ViewHolder(footer){};
                if(type==HEADER)return new ViewHolder(DisplayFieldOptions.this.header){};
                FieldRow row=new FieldRow(DisplayFieldOptions.this.host,(type&WITH_SUPPLEMENT)!=0,
                        (type&WITH_TITLE_LINES)!=0?titleLines:null);
                row.handle.setOnLongClickListener(v->{drag.startDrag(row);return true;});
                row.handle.setOnClickListener(v->showMoveMenu(row));
                return row;
            }
            @Override public void onBindViewHolder(ViewHolder holder,int index){
                if(holder instanceof FieldRow row){
                    bind(row,fieldAt(index));
                    if(row.lines!=null)row.lines.bind(titleLines.current().getAsInt());
                }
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

    void scrollContent(View view,View preview){
        // Keep the footer row stable across resizes. Empty, it measures to zero height.
        footer.removeAllViews();
        if(preview!=null)footer.addView(preview,new LinearLayout.LayoutParams(-1,-2));
        if(leading!=null)header.removeView(leading);
        leading=view;
        if(view!=null){
            header.addView(view,0,new LinearLayout.LayoutParams(-1,-2));
            UiFonts.styleInserted(view);
        }
    }

    int settingPosition(String label){
        if(SettingsDestination.find(header,label)!=null)return 0;
        for(int i=0;i<order.size();i++){
            F field=order.get(i);
            FieldText primary=text.apply(field);
            Supplement secondary=supplement.apply(field);
            if(label.equals(primary.name()) || label.equals(primary.label()) || label.equals(primary.description())
                    || secondary!=null && label.equals(secondary.label())
                    || field==titleField && label.equals(text(TITLE_LINES_LABEL)))return i+1;
        }
        return NO_POSITION;
    }

    View settingView(int position,String label){
        ViewHolder holder=findViewHolderForAdapterPosition(position);
        if(holder==null)return null;
        View match=SettingsDestination.find(holder.itemView,label);
        return match==null && holder instanceof FieldRow row?row.check:match;
    }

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
        Supplement secondary=supplement.apply(field);
        if(row.secondary!=null){
            row.secondary.setOnCheckedChangeListener(null);
            row.secondary.setText(secondary.label());
            row.secondary.setChecked(secondary.checked().getAsBoolean());
            updateSupplementAvailability(row,secondary);
            row.secondary.setOnCheckedChangeListener((view,on)->{
                if(view.isEnabled())secondary.toggle().accept(on);
                else view.setChecked(secondary.checked().getAsBoolean());
            });
        }
        row.check.setOnCheckedChangeListener((view,on)->{
            if(secondary!=null)updateSupplementAvailability(row,secondary);
            onToggle.accept(field,on);
        });
        row.handle.setContentDescription(text(R.string.pb_settings_reorder_field,label.name()));
    }

    private static void updateSupplementAvailability(FieldRow row,Supplement secondary){
        boolean enabled=secondary.primaryRequirement()==null || row.check.isChecked();
        row.secondary.setEnabled(enabled);
        row.secondary.setAlpha(enabled?1f:.5f);
        row.secondary.setContentDescription(enabled?null:text(R.string.pb_settings_control_desc,secondary.label(),secondary.primaryRequirement()));
    }

    private void showMoveMenu(FieldRow row){
        if(order.size()<2 || moveDialog!=null && moveDialog.isShowing())return;
        int position=row.getBindingAdapterPosition();
        if(position<=0)return;
        F field=fieldAt(position);
        boolean atTop=position==1;
        String[] choices=atTop?new String[]{text(R.string.pb_settings_move_down)}:position==order.size()?new String[]{text(R.string.pb_settings_move_up)}:new String[]{text(R.string.pb_settings_move_up),text(R.string.pb_settings_move_down)};
        moveDialog=Appearance.dialog(host).setTitle(text(R.string.pb_settings_reorder_field,text.apply(field).name())).setItems(choices,(dialog,next)->{
            int from=order.indexOf(field)+1;
            move(from,from+(atTop||next==1?1:-1));
        }).setNegativeButton(text(R.string.pb_action_cancel),null).show();
        Appearance.styleSettingsDialog(host,moveDialog);
    }

    private static final class FieldRow extends ViewHolder {
        private final CheckBox check,secondary;
        private final InlineTitleLines lines;
        private final ImageButton handle;

        FieldRow(Activity host,boolean withSupplement,TitleLines titleLines){
            super(titleLines==null?new LinearLayout(host):new TitleFieldLayout(host));
            LinearLayout line=titleLines==null?(LinearLayout)itemView:new LinearLayout(host);
            float scale=host.getResources().getDisplayMetrics().density;
            int target=Math.round(48*scale);
            itemView.setLayoutParams(new LayoutParams(-1,-2));
            Checks checks=addChecks(host,line,withSupplement);
            check=checks.first();
            secondary=checks.second();

            lines=titleLines==null?null:new InlineTitleLines(host,titleLines.change());

            handle=new ImageButton(host);
            handle.setImageResource(R.drawable.ic_home_reorder);
            handle.setImageTintList(ColorStateList.valueOf(Appearance.color(host,R.color.pb_secondary)));
            handle.setPadding(0,0,0,0);
            TypedValue feedback=new TypedValue();
            if(host.getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless,feedback,true))
                handle.setBackgroundResource(feedback.resourceId);
            if(lines==null)line.addView(handle,new LinearLayout.LayoutParams(target,target));
            else{
                compactLabel(check);
                if(withSupplement){
                    compactLabel(secondary);
                    ((LinearLayout.LayoutParams)secondary.getLayoutParams()).setMarginStart(0);
                }
                TitleFieldLayout layout=(TitleFieldLayout)itemView;
                layout.addView(line);
                layout.addView(lines);
                layout.addView(handle);
            }
        }

        private static void compactLabel(CheckBox label){
            label.setTextSize(13);
            label.setMaxLines(1);
            label.setEllipsize(TextUtils.TruncateAt.END);
            label.setAutoSizeTextTypeUniformWithConfiguration(9,13,1,TypedValue.COMPLEX_UNIT_SP);
        }
    }

    private static final class InlineTitleLines extends AnimatedRadioGroup {
        private final int[] ids=new int[ThumbnailTitle.MAX_LINES];
        private final String[] fullLabels=new String[ThumbnailTitle.MAX_LINES];
        private final Paint labelPaint=new Paint();
        private final float minLabelSize;
        private boolean binding;

        InlineTitleLines(Activity host,IntConsumer change){
            super(host,2,8);
            setOrientation(HORIZONTAL);
            minLabelSize=TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,9,
                    host.getResources().getDisplayMetrics());
            setContentDescription(text(TITLE_LINES_LABEL));
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            for(int i=0;i<ids.length;i++){
                RadioButton choice=DisplayChoiceRow.animatedCompactChoice(host,true);
                ids[i]=View.generateViewId();
                choice.setId(ids[i]);
                String label=text(i==0?R.string.pb_settings_line_one:R.string.pb_settings_line_count,i+1);
                fullLabels[i]=label;
                choice.setText(label);
                choice.setContentDescription(text(R.string.pb_settings_control_desc,text(TITLE_LINES_LABEL),label));
                addView(choice,new RadioGroup.LayoutParams(0,-2,1));
            }
            setOnCheckedChangeListener((group,id)->{
                if(binding)return;
                for(int i=0;i<ids.length;i++)if(ids[i]==id){change.accept(i+1);return;}
            });
        }

        void fitLabels(int width){
            int cellWidth=width/ids.length;
            for(int i=0;i<ids.length;i++){
                RadioButton choice=(RadioButton)getChildAt(i);
                labelPaint.set(choice.getPaint());
                labelPaint.setTextSize(minLabelSize);
                int textWidth=cellWidth-choice.getCompoundPaddingLeft()-choice.getCompoundPaddingRight();
                String label=labelPaint.measureText(fullLabels[i])<=textWidth?fullLabels[i]:Integer.toString(i+1);
                if(!label.contentEquals(choice.getText()))choice.setText(label);
            }
        }

        void bind(int lines){
            binding=true;
            check(ids[ThumbnailTitle.clampLines(lines)-1]);
            binding=false;
        }

    }

    /** Fits the labels, line choices and drag handle on one horizontal row. */
    private static final class TitleFieldLayout extends ViewGroup {
        private final int target,minChoiceWidth;

        TitleFieldLayout(Activity host){
            super(host);
            float scale=host.getResources().getDisplayMetrics().density;
            target=Math.round(48*scale);
            minChoiceWidth=Math.round(27*scale);
        }

        @Override protected void onMeasure(int widthSpec,int heightSpec){
            View checks=getChildAt(0),handle=getChildAt(2);
            InlineTitleLines choices=(InlineTitleLines)getChildAt(1);
            int width=MeasureSpec.getSize(widthSpec);
            int available=Math.max(0,width-target);
            int free=MeasureSpec.makeMeasureSpec(0,MeasureSpec.UNSPECIFIED);
            checks.measure(free,free);
            int remaining=available-checks.getMeasuredWidth();
            int choiceWidth=Math.min(available,Math.max(minChoiceWidth*ThumbnailTitle.MAX_LINES,
                    Math.min(target*ThumbnailTitle.MAX_LINES,remaining)));
            checks.measure(exact(available-choiceWidth),free);
            choices.fitLabels(choiceWidth);
            choices.measure(exact(choiceWidth),exact(target));
            handle.measure(exact(target),exact(target));
            setMeasuredDimension(width,resolveSize(Math.max(target,checks.getMeasuredHeight()),heightSpec));
        }

        @Override protected void onLayout(boolean changed,int left,int top,int right,int bottom){
            View checks=getChildAt(0),choices=getChildAt(1),handle=getChildAt(2);
            place(checks,0,(getHeight()-checks.getMeasuredHeight())/2);
            place(choices,checks.getMeasuredWidth(),(getHeight()-target)/2);
            place(handle,getWidth()-target,(getHeight()-target)/2);
        }

        private void place(View view,int start,int top){
            int width=view.getMeasuredWidth();
            int left=getLayoutDirection()==LAYOUT_DIRECTION_RTL?getWidth()-start-width:start;
            view.layout(left,top,left+width,top+view.getMeasuredHeight());
        }

        private static int exact(int size){return MeasureSpec.makeMeasureSpec(size,MeasureSpec.EXACTLY);}
    }
}
