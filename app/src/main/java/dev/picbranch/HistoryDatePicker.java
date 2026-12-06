package dev.picbranch;

import android.content.Context;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.TextView;
import java.time.LocalDate;
import java.time.YearMonth;

/** A bounded date picker with a two-digit year label and an unambiguous century. */
final class HistoryDatePicker extends LinearLayout {
    private final LocalDate earliest,latest;
    private final NumberPicker year,month,day;
    private final TextView yearHeading;
    private LocalDate selected;

    HistoryDatePicker(Context context,LocalDate selected,LocalDate minimum,LocalDate maximum){
        super(context);
        earliest=minimum==null?LocalDate.of(1900,1,1):minimum;
        latest=maximum;
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER);
        int pad=Math.round(12*getResources().getDisplayMetrics().density);
        setPadding(pad,pad,pad,0);
        yearHeading=heading(AppLanguage.text(R.string.pb_date_year));
        TextView monthHeading=heading(AppLanguage.text(R.string.pb_date_month));
        TextView dayHeading=heading(AppLanguage.text(R.string.pb_date_day));
        year=picker(yearHeading);
        month=picker(monthHeading);
        day=picker(dayHeading);
        LinearLayout headings=new LinearLayout(context);
        LinearLayout pickers=new LinearLayout(context);
        addView(headings,-1,-2);
        addView(pickers,-1,-2);
        for(char field:android.text.format.DateFormat.getDateFormatOrder(context)){
            switch(field){
                case 'M' -> column(headings,pickers,monthHeading,month);
                case 'd' -> column(headings,pickers,dayHeading,day);
                case 'y' -> column(headings,pickers,yearHeading,year);
                default -> { }
            }
        }
        year.setFormatter(value->String.format(AppLanguage.locale(),"%02d",value%100));
        update(selected);
        NumberPicker.OnValueChangeListener changed=(picker,before,next)->{
            YearMonth current=YearMonth.of(year.getValue(),month.getValue());
            update(current.atDay(Math.min(day.getValue(),current.lengthOfMonth())));
        };
        year.setOnValueChangedListener(changed);
        month.setOnValueChangedListener(changed);
        day.setOnValueChangedListener(changed);
    }

    LocalDate selected(){return selected;}

    private void update(LocalDate requested){
        selected=requested.isBefore(earliest)?earliest:requested.isAfter(latest)?latest:requested;
        int y=selected.getYear(),m=selected.getMonthValue();
        range(year,earliest.getYear(),latest.getYear(),y);
        int minMonth=y==earliest.getYear()?earliest.getMonthValue():1;
        int maxMonth=y==latest.getYear()?latest.getMonthValue():12;
        range(month,minMonth,maxMonth,m);
        YearMonth current=YearMonth.from(selected);
        int minDay=current.equals(YearMonth.from(earliest))?earliest.getDayOfMonth():1;
        int maxDay=current.equals(YearMonth.from(latest))?latest.getDayOfMonth():current.lengthOfMonth();
        range(day,minDay,maxDay,selected.getDayOfMonth());
        yearHeading.setText(AppLanguage.text(R.string.pb_date_year_century,(y-1)/100+1));
    }

    private static void range(NumberPicker picker,int min,int max,int value){
        if(min>picker.getMaxValue())picker.setMaxValue(max);
        picker.setMinValue(min);
        picker.setMaxValue(max);
        picker.setValue(value);
    }

    private TextView heading(String label){
        TextView heading=new TextView(getContext());
        heading.setText(label);
        heading.setGravity(Gravity.CENTER);
        heading.setTextColor(Appearance.color(getContext(),R.color.pb_text));
        return heading;
    }

    private static void column(LinearLayout labels,LinearLayout pickers,TextView label,NumberPicker picker){
        labels.addView(label,new LayoutParams(0,-1,1));
        pickers.addView(picker,new LayoutParams(0,-2,1));
    }

    private NumberPicker picker(TextView label){
        NumberPicker picker=new NumberPicker(getContext());
        picker.setWrapSelectorWheel(false);
        picker.setId(generateViewId());
        label.setLabelFor(picker.getId());
        picker.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        return picker;
    }
}
