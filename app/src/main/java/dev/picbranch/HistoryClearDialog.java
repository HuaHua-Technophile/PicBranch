package dev.picbranch;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Context;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

final class HistoryClearDialog {
    private final MainActivity host;
    private final ViewingHistory history;
    private final IntConsumer cleared;
    private AlertDialog dialog;
    private DatePickerDialog picker;

    HistoryClearDialog(MainActivity host,ViewingHistory history,IntConsumer cleared){
        this.host=host;this.history=history;this.cleared=cleared;
    }

    void show(){
        if(dialog!=null && dialog.isShowing())return;
        String[] periods={"今天","最近 7 天","最近 30 天","自定义日期","全部历史"};
        dialog=AlbumPresentation.show(host,Appearance.dialog(host).setTitle("清除看图历史")
                .setItems(periods,(d,which)->AlbumPresentation.afterMenu(host,()->{
                    ZoneId zone=ZoneId.systemDefault();
                    LocalDate today=LocalDate.now(zone);
                    switch(which){
                        case 0 -> confirm(periods[which],()->history.clear(today,today,zone));
                        case 1 -> confirm(periods[which],()->history.clear(today.minusDays(6),today,zone));
                        case 2 -> confirm(periods[which],()->history.clear(today.minusDays(29),today,zone));
                        case 3 -> custom(today,zone);
                        case 4 -> confirm("全部",history::clear);
                        default -> { }
                    }
                })).setNegativeButton("取消",null));
    }

    void dismiss(){
        if(picker!=null)picker.dismiss();
        if(dialog!=null)dialog.dismiss();
    }

    private void confirm(String period,java.util.function.IntSupplier remove){
        dialog=AlbumPresentation.show(host,Appearance.dialog(host).setTitle("确认清除历史")
                .setMessage("清除"+period+"的看图记录？")
                .setNegativeButton("取消",null)
                .setPositiveButton("确认清除",(d,w)->cleared.accept(remove.getAsInt())));
    }

    private void custom(LocalDate today,ZoneId zone){
        AlertDialog.Builder builder=Appearance.dialog(host).setTitle("自定义日期");
        LinearLayout fields=new LinearLayout(builder.getContext());
        fields.setOrientation(LinearLayout.VERTICAL);
        fields.setPadding(dp(18),dp(6),dp(18),dp(4));
        DateRange range=new DateRange(today.minusDays(6),today);
        Button from=dateButton(builder.getContext()),through=dateButton(builder.getContext());
        Runnable labels=()->{
            DateTimeFormatter date=DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM);
            from.setText("开始日期  "+range.from.format(date));
            through.setText("结束日期  "+range.through.format(date));
            from.setContentDescription(from.getText());
            through.setContentDescription(through.getText());
        };
        labels.run();
        from.setOnClickListener(v->pick(range.from,null,range.through,zone,date->{range.from=date;labels.run();}));
        through.setOnClickListener(v->pick(range.through,range.from,today,zone,date->{range.through=date;labels.run();}));
        fields.addView(from,-1,-2);
        fields.addView(through,-1,-2);
        dialog=AlbumPresentation.show(host,builder.setView(fields).setNegativeButton("取消",null)
                .setPositiveButton("确认清除",(d,w)->cleared.accept(history.clear(range.from,range.through,zone))));
    }

    private void pick(LocalDate selected,LocalDate minimum,LocalDate maximum,ZoneId zone,Consumer<LocalDate> chosen){
        if(picker!=null && picker.isShowing())return;
        picker=new DatePickerDialog(Appearance.dialog(host).getContext(),(v,year,month,day)->
                chosen.accept(LocalDate.of(year,month+1,day)),selected.getYear(),selected.getMonthValue()-1,selected.getDayOfMonth());
        if(minimum!=null)picker.getDatePicker().setMinDate(millis(minimum,zone));
        picker.getDatePicker().setMaxDate(millis(maximum,zone));
        Appearance.prepareDialogMotion(picker);
        picker.show();
        Appearance.styleDialog(host,picker);
    }

    private long millis(LocalDate date,ZoneId zone){
        return date.atTime(12,0).atZone(zone).toInstant().toEpochMilli();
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
