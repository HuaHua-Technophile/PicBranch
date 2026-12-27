package dev.picbranch;

import static dev.picbranch.AppLanguage.text;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.ScrollView;
import android.widget.TextView;
import dev.picbranch.core.PhotoSearch;
import java.time.LocalDate;
import java.util.function.Consumer;

/** The editable query remains the only persisted state. Picker changes are local until Apply. */
final class PhotoDateDialog {
    private final Activity host;
    private final Consumer<String> submit;
    private final String name;
    private final boolean filtered;
    private LocalDate first,last;
    private Button year,from,through;
    private AlertDialog dialog,picker;

    PhotoDateDialog(Activity host,String query,Consumer<String> submit){
        this.host=host;
        this.submit=submit;
        var filter=PhotoSearch.parse(query);
        filtered=filter!=null && filter.dated();
        name=filter==null?"":filter.name();
        if(filtered){
            first=filter.first();
            last=filter.last();
        }else entireYear(LocalDate.now().getYear());
    }

    private void entireYear(int value){
        first=LocalDate.of(value,1,1);
        last=LocalDate.of(value,12,31);
    }

    private boolean fullYear(){
        return first.getYear()==last.getYear() && first.getDayOfYear()==1 && last.getDayOfYear()==last.lengthOfYear();
    }

    private String query(){
        String token=fullYear()?first.toString().substring(0,4):first.equals(last)?first.toString():first+".."+last;
        return "@"+token+(name.isEmpty()?"":" "+name);
    }

    void show(){
        var builder=Appearance.dialog(host).setTitle(text(R.string.pb_search_date));
        var context=builder.getContext();
        LinearLayout body=new LinearLayout(context);
        body.setOrientation(LinearLayout.VERTICAL);
        int gap=UiSpacing.pxFor(host,16);
        body.setPadding(gap,0,gap,0);
        year=button(body,this::chooseYear);
        from=button(body,()->chooseDay(true));
        through=button(body,()->chooseDay(false));
        update();
        TextView note=new TextView(context);
        note.setText(text(R.string.pb_search_date_hint));
        note.setTextColor(Appearance.color(host,R.color.pb_secondary));
        note.setPadding(UiSpacing.pxFor(host,8),gap/2,0,gap/2);
        body.addView(note,-1,-2);
        ScrollView scroll=new ScrollView(context);
        scroll.addView(body);
        builder.setView(scroll).setNegativeButton(text(R.string.pb_action_cancel),null)
                .setPositiveButton(text(R.string.pb_action_apply),(d,i)->submit.accept(query()));
        if(filtered)builder.setNeutralButton(text(R.string.pb_search_date_clear),(d,i)->
                submit.accept(name.startsWith("@")?"@"+name:name));
        dialog=AlbumPresentation.show(host,builder);
    }

    private Button button(LinearLayout body,Runnable action){
        Context theme=body.getContext();
        Button b=new Button(theme,null,android.R.attr.borderlessButtonStyle);
        b.setAllCaps(false);
        b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        b.setMinHeight(Math.round(48*theme.getResources().getDisplayMetrics().density));
        b.setTextColor(Appearance.color(host,R.color.pb_accent));
        b.setOnClickListener(v->{if(picker==null || !picker.isShowing())action.run();});
        body.addView(b,-1,-2);
        return b;
    }

    private void update(){
        year.setText(fullYear()?text(R.string.pb_date_year)+"  "+first.getYear():text(R.string.pb_date_year));
        from.setText(text(R.string.pb_history_date_start_value,first.toString()));
        through.setText(text(R.string.pb_history_date_end_value,last.toString()));
    }

    private void chooseYear(){
        var builder=Appearance.dialog(host).setTitle(text(R.string.pb_date_year));
        NumberPicker years=new NumberPicker(builder.getContext());
        years.setMinValue(1970);
        years.setMaxValue(9999);
        years.setWrapSelectorWheel(false);
        years.setValue(Math.max(1970,first.getYear()));
        years.setDescendantFocusability(NumberPicker.FOCUS_BLOCK_DESCENDANTS);
        picker=AlbumPresentation.show(host,builder.setView(years).setNegativeButton(text(R.string.pb_action_cancel),null)
                .setPositiveButton(text(R.string.pb_action_done),(d,i)->{
                    entireYear(years.getValue());
                    update();
                }));
    }

    private void chooseDay(boolean start){
        var builder=Appearance.dialog(host).setTitle(text(start?R.string.pb_history_date_start:R.string.pb_history_date_end));
        var dates=new HistoryDatePicker(builder.getContext(),start?first:last,LocalDate.of(1970,1,1),LocalDate.of(9999,12,31));
        var scroll=new ScrollView(builder.getContext());
        scroll.addView(dates);
        picker=AlbumPresentation.show(host,builder.setView(scroll).setNegativeButton(text(R.string.pb_action_cancel),null)
                .setPositiveButton(text(R.string.pb_action_done),(d,i)->{
                    if(start){first=dates.selected();if(last.isBefore(first))last=first;}
                    else{last=dates.selected();if(first.isAfter(last))first=last;}
                    update();
                }));
    }

    void dismiss(){
        if(picker!=null)picker.dismiss();
        if(dialog!=null)dialog.dismiss();
    }
}
