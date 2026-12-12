package dev.picbranch;

import android.app.AlertDialog;
import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.time.LocalDate;
import java.time.ZoneId;
import java.text.DateFormat;
import java.util.Date;
import java.util.OptionalInt;
import java.util.TimeZone;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

final class HistoryClearDialog {
    private final MainActivity host;
    private final ViewingHistory history;
    private final IntConsumer cleared;
    private AlertDialog dialog;
    private AlertDialog picker;

    HistoryClearDialog(MainActivity host,ViewingHistory history,IntConsumer cleared){
        this.host=host;this.history=history;this.cleared=cleared;
    }

    void show(){
        if(dialog!=null && dialog.isShowing())return;
        String[] periods={AppLanguage.text(R.string.pb_history_today),AppLanguage.text(R.string.pb_history_recent_week),AppLanguage.text(R.string.pb_history_recent_month),AppLanguage.text(R.string.pb_history_custom_dates),AppLanguage.text(R.string.pb_history_all)};
        dialog=AlbumPresentation.show(host,Appearance.dialog(host).setTitle(AppLanguage.text(R.string.pb_history_clear))
                .setItems(periods,(d,which)->AlbumPresentation.afterMenu(host,()->{
                    ZoneId zone=ZoneId.systemDefault();
                    LocalDate today=LocalDate.now(zone);
                    switch(which){
                        case 0 -> confirm(R.string.pb_history_confirm_today,today,today,zone);
                        case 1 -> confirm(R.string.pb_history_confirm_week,today.minusDays(6),today,zone);
                        case 2 -> confirm(R.string.pb_history_confirm_month,today.minusDays(29),today,zone);
                        case 3 -> custom(today,zone);
                        case 4 -> confirm(R.string.pb_history_confirm_all,null,null,zone);
                        default -> { }
                    }
                })).setNegativeButton(AppLanguage.text(R.string.pb_action_cancel),null));
    }

    void dismiss(){
        if(picker!=null)picker.dismiss();
        if(dialog!=null)dialog.dismiss();
    }

    private void confirm(int messageRes,LocalDate from,LocalDate through,ZoneId zone){
        AlertDialog.Builder builder=Appearance.dialog(host).setTitle(AppLanguage.text(R.string.pb_history_confirm_title));
        LinearLayout fields=fields(builder.getContext());
        fields.addView(label(builder.getContext(),AppLanguage.text(messageRes),16,R.color.pb_text),-1,-2);
        if(from!=null){
            DateFormat date=dateFormat(zone);
            fields.addView(label(builder.getContext(),dateLabel(R.string.pb_history_date_start_value,date,from,zone),
                    14,R.color.pb_secondary),-1,-2);
            fields.addView(label(builder.getContext(),dateLabel(R.string.pb_history_date_end_value,date,through,zone),
                    14,R.color.pb_secondary),-1,-2);
        }
        ClearSummary summary=new ClearSummary(fields,from==null?history::previewClear:()->history.previewClear(from,through,zone));
        showConfirmation(builder,fields,summary);
    }

    private void custom(LocalDate today,ZoneId zone){
        AlertDialog.Builder builder=Appearance.dialog(host).setTitle(AppLanguage.text(R.string.pb_history_custom_dates));
        LinearLayout fields=fields(builder.getContext());
        DateRange range=new DateRange(today.minusDays(6),today);
        Button from=dateButton(builder.getContext()),through=dateButton(builder.getContext());
        DateFormat date=dateFormat(zone);
        fields.addView(from,-1,-2);
        fields.addView(through,-1,-2);
        ClearSummary summary=new ClearSummary(fields,()->history.previewClear(range.from,range.through,zone));
        Runnable labels=()->{
            from.setText(dateLabel(R.string.pb_history_date_start_value,date,range.from,zone));
            through.setText(dateLabel(R.string.pb_history_date_end_value,date,range.through,zone));
            summary.update(false);
        };
        labels.run();
        from.setOnClickListener(v->pick(AppLanguage.text(R.string.pb_history_date_start),range.from,null,range.through,selected->{range.from=selected;labels.run();}));
        through.setOnClickListener(v->pick(AppLanguage.text(R.string.pb_history_date_end),range.through,range.from,today,selected->{range.through=selected;labels.run();}));
        showConfirmation(builder,fields,summary);
    }

    private void showConfirmation(AlertDialog.Builder builder,LinearLayout fields,ClearSummary summary){
        ScrollView scroll=new ScrollView(builder.getContext());
        scroll.addView(fields,-1,-2);
        AlertDialog shown=AlbumPresentation.show(host,builder.setView(scroll)
                .setNegativeButton(AppLanguage.text(R.string.pb_action_cancel),null)
                .setPositiveButton(AppLanguage.text(R.string.pb_history_confirm_clear),null));
        dialog=shown;
        summary.clearButton=shown.getButton(AlertDialog.BUTTON_POSITIVE);
        summary.update(false);
        summary.clearButton.setOnClickListener(view->{
            OptionalInt removed=history.clear(summary.plan);
            if(!removed.isPresent()){summary.update(true);return;}
            shown.dismiss();
            cleared.accept(removed.getAsInt());
        });
    }

    private LinearLayout fields(Context theme){
        LinearLayout fields=new LinearLayout(theme);
        fields.setOrientation(LinearLayout.VERTICAL);
        UiSpacing spacing=UiSpacing.get(host);
        int side=spacing.px(host,24);
        fields.setPaddingRelative(side,spacing.px(host,8),side,spacing.px(host,12));
        return fields;
    }

    private static TextView label(Context theme,String value,int size,int color){
        TextView label=new TextView(theme);
        label.setText(value);
        label.setTextSize(size);
        label.setTextColor(Appearance.color(theme,color));
        return label;
    }

    private final class ClearSummary {
        private final Supplier<ViewingHistory.ClearPlan> preview;
        private final TextView removing,keeping,changed;
        private ViewingHistory.ClearPlan plan;
        private Button clearButton;

        private ClearSummary(LinearLayout fields,Supplier<ViewingHistory.ClearPlan> preview){
            this.preview=preview;
            Context theme=fields.getContext();
            int gap=UiSpacing.pxFor(host,10);
            removing=label(theme,"",15,R.color.pb_text);
            removing.setPaddingRelative(0,gap,0,0);
            SettingsIcons.action(removing,R.drawable.ic_history_clear);
            removing.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
            fields.addView(removing,-1,-2);
            keeping=label(theme,"",15,R.color.pb_text);
            SettingsIcons.action(keeping,R.drawable.ic_visual_keep);
            keeping.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
            fields.addView(keeping,-1,-2);
            TextView scope=label(theme,AppLanguage.text(R.string.pb_visual_history_scope),13,R.color.pb_secondary);
            scope.setPaddingRelative(0,gap,0,0);
            fields.addView(scope,-1,-2);
            changed=label(theme,AppLanguage.text(R.string.pb_visual_history_changed),14,R.color.pb_text);
            changed.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
            changed.setVisibility(View.GONE);
            changed.setPaddingRelative(0,gap,0,0);
            fields.addView(changed,-1,-2);
        }

        private void update(boolean stale){
            plan=preview.get();
            removing.setText(AppLanguage.text(R.string.pb_visual_history_removing,plan.removing()));
            keeping.setText(AppLanguage.text(R.string.pb_visual_history_keeping,plan.keeping()));
            changed.setVisibility(stale?View.VISIBLE:View.GONE);
            if(clearButton!=null)clearButton.setEnabled(plan.removing()>0);
        }
    }

    private void pick(String title,LocalDate selected,LocalDate minimum,LocalDate maximum,Consumer<LocalDate> chosen){
        if(picker!=null && picker.isShowing())return;
        AlertDialog.Builder builder=Appearance.dialog(host).setTitle(title);
        HistoryDatePicker dates=new HistoryDatePicker(builder.getContext(),selected,minimum,maximum);
        picker=AlbumPresentation.show(host,builder.setView(dates).setNegativeButton(AppLanguage.text(R.string.pb_action_cancel),null)
                .setPositiveButton(AppLanguage.text(R.string.pb_action_done),(dialog,button)->chosen.accept(dates.selected())));
    }

    private static DateFormat dateFormat(ZoneId zone){
        DateFormat date=DisplayDates.date(DateFormat.MEDIUM);
        date.setTimeZone(TimeZone.getTimeZone(zone.getId()));
        return date;
    }

    private static String dateLabel(int label,DateFormat format,LocalDate date,ZoneId zone){
        return AppLanguage.text(label,format.format(Date.from(date.atTime(12,0).atZone(zone).toInstant())));
    }

    private Button dateButton(Context theme){
        Button button=new Button(theme,null,android.R.attr.borderlessButtonStyle);
        button.setAllCaps(false);
        button.setMinHeight(dp(48));
        button.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        return button;
    }

    private int dp(int size){return Math.round(size*host.getResources().getDisplayMetrics().density);}

    private static final class DateRange {
        LocalDate from,through;
        DateRange(LocalDate from,LocalDate through){this.from=from;this.through=through;}
    }
}
