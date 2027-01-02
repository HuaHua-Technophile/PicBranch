package dev.picbranch;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import dev.picbranch.core.BrowseOrder;
import dev.picbranch.core.PhotoTimeline;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.BiConsumer;

final class SortDialog {
    private SortDialog(){}

    static List<BrowseOrder> albumFields(boolean system,boolean smb){
        var fields=new ArrayList<>(List.of(BrowseOrder.TAKEN,BrowseOrder.NAME,BrowseOrder.MODIFIED));
        if(system)fields.add(BrowseOrder.ADDED);
        if(smb)fields.addAll(List.of(BrowseOrder.CREATED,BrowseOrder.ACCESSED,BrowseOrder.CHANGED));
        fields.add(BrowseOrder.SIZE);
        fields.add(BrowseOrder.DEFAULT);
        return fields;
    }

    static AlertDialog showInline(Activity host,String title,List<BrowseOrder> orders,Function<BrowseOrder,String> label,
                                  BrowseOrder selected,boolean descending,Prefs prefs,boolean systemTab,BiConsumer<BrowseOrder,Boolean> apply){
        AlertDialog.Builder builder=Appearance.dialog(host).setTitle(title);
        LinearLayout content=new LinearLayout(builder.getContext());
        content.setOrientation(LinearLayout.VERTICAL);
        UiSpacing spacing=UiSpacing.get(host);
        int inset=spacing.px(host,22);
        content.setPadding(inset,spacing.px(host,8),inset,0);
        RadioGroup fields=new RadioGroup(builder.getContext());
        fields.setOrientation(RadioGroup.VERTICAL);
        for(BrowseOrder order:orders){
            RadioButton row=new RadioButton(builder.getContext());
            row.setId(View.generateViewId());
            row.setText(label.apply(order));
            row.setMinHeight(dp(host,48));
            row.setPaddingRelative(spacing.px(host,8),0,0,0);
            SettingsIcons.action(row,icon(order));
            fields.addView(row,-1,-2);
        }
        fields.check(fields.getChildAt(Math.max(0,orders.indexOf(selected))).getId());
        content.addView(fields,-1,-2);

        View divider=new View(builder.getContext());
        divider.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        divider.setBackgroundColor(Appearance.color(host,R.color.pb_divider));
        LinearLayout.LayoutParams gap=new LinearLayout.LayoutParams(-1,dp(host,1));
        gap.setMargins(0,spacing.px(host,7),0,spacing.px(host,3));
        content.addView(divider,gap);

        RadioGroup direction=new AnimatedRadioGroup(builder.getContext(),2);
        direction.setOrientation(RadioGroup.HORIZONTAL);
        direction.setBaselineAligned(false);
        RadioButton asc=DisplayChoiceRow.animatedChoice(builder.getContext(),true);
        RadioButton desc=DisplayChoiceRow.animatedChoice(builder.getContext(),true);
        for(RadioButton option:new RadioButton[]{asc,desc}){
            option.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
            int padding=spacing.px(host,6);
            option.setPaddingRelative(padding,0,padding,0);
        }
        SettingsIcons.action(asc,R.drawable.ic_sort_ascending);
        SettingsIcons.action(desc,R.drawable.ic_home_sort);
        asc.setId(View.generateViewId());
        desc.setId(View.generateViewId());
        direction.addView(asc,new RadioGroup.LayoutParams(0,-2,1));
        direction.addView(desc,new RadioGroup.LayoutParams(0,-2,1));
        direction.check(descending?desc.getId():asc.getId());
        android.widget.Switch timeline=prefs==null?null:SettingsSwitch.row(builder.getContext(),"",0);
        if(timeline!=null)timeline.setChecked(prefs.timeline(systemTab));
        Runnable updateDirection=()->{
            int index=fields.indexOfChild(fields.findViewById(fields.getCheckedRadioButtonId()));
            BrowseOrder order=index>=0?orders.get(index):BrowseOrder.DEFAULT;
            if(timeline!=null)timeline.setText(AppLanguage.text(R.string.pb_timeline_headers,
                    PhotoTimeline.basis(order).label()));
            int ascendingLabel=R.string.pb_sort_ascending,descendingLabel=R.string.pb_sort_descending;
            if(order==BrowseOrder.NAME){
                ascendingLabel=R.string.pb_sort_name_ascending;
                descendingLabel=R.string.pb_sort_name_descending;
            }else if(order==BrowseOrder.SIZE){
                ascendingLabel=R.string.pb_sort_smallest_first;
                descendingLabel=R.string.pb_sort_largest_first;
            }else if(order.isTime()){
                ascendingLabel=R.string.pb_sort_oldest_first;
                descendingLabel=R.string.pb_sort_newest_first;
            }
            asc.setText(AppLanguage.text(ascendingLabel));
            desc.setText(AppLanguage.text(descendingLabel));
        };
        updateDirection.run();
        fields.setOnCheckedChangeListener((group,id)->updateDirection.run());
        content.addView(direction);
        if(timeline!=null)content.addView(timeline,-1,-2);

        ScrollView scroll=new ScrollView(builder.getContext());
        scroll.addView(content,-1,-2);
        AlertDialog dialog=builder.setView(scroll).setNegativeButton(AppLanguage.text(R.string.pb_action_cancel),null)
                .setNeutralButton(SettingsDefaults.label(),null)
                .setPositiveButton(AppLanguage.text(R.string.pb_action_apply),(choice,button)->{
                    int index=fields.indexOfChild(fields.findViewById(fields.getCheckedRadioButtonId()));
                    if(index>=0 && index<orders.size()){
                        if(timeline!=null){
                            if(systemTab)prefs.setSystemTimeline(timeline.isChecked());
                            else prefs.setCustomTimeline(timeline.isChecked());
                        }
                        apply.accept(orders.get(index),desc.isChecked());
                    }
                }).show();
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
            fields.check(fields.getChildAt(orders.indexOf(BrowseOrder.TAKEN)).getId());
            direction.check(desc.getId());
            if(timeline!=null)timeline.setChecked(false);
            scroll.scrollTo(0,0);
        });
        Appearance.styleSettingsDialog(host,dialog);
        return dialog;
    }

    private static int icon(BrowseOrder order){
        return switch(order){
            case DEFAULT -> R.drawable.ic_home_list;
            case NAME -> R.drawable.ic_explorer_file;
            case MODIFIED -> R.drawable.ic_sort_modified;
            case CREATED -> R.drawable.ic_sort_created;
            case ACCESSED -> R.drawable.ic_home_recent;
            case CHANGED -> R.drawable.ic_home_display;
            case ADDED -> R.drawable.ic_home_add;
            case TAKEN -> R.drawable.ic_sort_taken;
            case SIZE -> R.drawable.ic_sort_size;
        };
    }

    private static int dp(Context context,int size){
        return Math.round(size*context.getResources().getDisplayMetrics().density);
    }
}
