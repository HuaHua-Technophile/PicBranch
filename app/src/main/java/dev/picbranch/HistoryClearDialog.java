package dev.picbranch;

import android.app.AlertDialog;
import android.content.Context;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import java.time.LocalDate;
import java.time.ZoneId;
import java.text.DateFormat;
import java.util.Date;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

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
                        case 0 -> confirm(R.string.pb_history_confirm_today,()->history.clear(today,today,zone));
                        case 1 -> confirm(R.string.pb_history_confirm_week,()->history.clear(today.minusDays(6),today,zone));
                        case 2 -> confirm(R.string.pb_history_confirm_month,()->history.clear(today.minusDays(29),today,zone));
                        case 3 -> custom(today,zone);
                        case 4 -> confirm(R.string.pb_history_confirm_all,history::clear);
                        default -> { }
                    }
                })).setNegativeButton(AppLanguage.text(R.string.pb_action_cancel),null));
    }

    void dismiss(){
        if(picker!=null)picker.dismiss();
        if(dialog!=null)dialog.dismiss();
    }

    private void confirm(int messageRes,java.util.function.IntSupplier remove){
        dialog=AlbumPresentation.show(host,Appearance.dialog(host).setTitle(AppLanguage.text(R.string.pb_history_confirm_title))
                .setMessage(messageRes)
                .setNegativeButton(AppLanguage.text(R.string.pb_action_cancel),null)
                .setPositiveButton(AppLanguage.text(R.string.pb_history_confirm_clear),(d,w)->cleared.accept(remove.getAsInt())));
    }

    private void custom(LocalDate today,ZoneId zone){
        AlertDialog.Builder builder=Appearance.dialog(host).setTitle(AppLanguage.text(R.string.pb_history_custom_dates));
        LinearLayout fields=new LinearLayout(builder.getContext());
        fields.setOrientation(LinearLayout.VERTICAL);
        UiSpacing spacing=UiSpacing.get(host);
        int side=spacing.px(host,18);
        fields.setPadding(side,spacing.px(host,6),side,spacing.px(host,4));
        DateRange range=new DateRange(today.minusDays(6),today);
        Button from=dateButton(builder.getContext()),through=dateButton(builder.getContext());
        DateFormat date=DisplayDates.date(DateFormat.MEDIUM);
        Runnable labels=()->{
            from.setText(AppLanguage.text(R.string.pb_history_date_start_value,date.format(atNoon(range.from,zone))));
            through.setText(AppLanguage.text(R.string.pb_history_date_end_value,date.format(atNoon(range.through,zone))));
            from.setContentDescription(from.getText());
            through.setContentDescription(through.getText());
        };
        labels.run();
        from.setOnClickListener(v->pick(AppLanguage.text(R.string.pb_history_date_start),range.from,null,range.through,selected->{range.from=selected;labels.run();}));
        through.setOnClickListener(v->pick(AppLanguage.text(R.string.pb_history_date_end),range.through,range.from,today,selected->{range.through=selected;labels.run();}));
        fields.addView(from,-1,-2);
        fields.addView(through,-1,-2);
        dialog=AlbumPresentation.show(host,builder.setView(fields).setNegativeButton(AppLanguage.text(R.string.pb_action_cancel),null)
                .setPositiveButton(AppLanguage.text(R.string.pb_history_confirm_clear),(d,w)->cleared.accept(history.clear(range.from,range.through,zone))));
    }

    private void pick(String title,LocalDate selected,LocalDate minimum,LocalDate maximum,Consumer<LocalDate> chosen){
        if(picker!=null && picker.isShowing())return;
        AlertDialog.Builder builder=Appearance.dialog(host).setTitle(title);
        HistoryDatePicker dates=new HistoryDatePicker(builder.getContext(),selected,minimum,maximum);
        picker=AlbumPresentation.show(host,builder.setView(dates).setNegativeButton(AppLanguage.text(R.string.pb_action_cancel),null)
                .setPositiveButton(AppLanguage.text(R.string.pb_action_done),(dialog,button)->chosen.accept(dates.selected())));
    }

    private static Date atNoon(LocalDate date,ZoneId zone){
        return Date.from(date.atTime(12,0).atZone(zone).toInstant());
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
