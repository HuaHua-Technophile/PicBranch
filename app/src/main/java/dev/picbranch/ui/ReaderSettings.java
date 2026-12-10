package dev.picbranch.ui;

import static dev.picbranch.AppLanguage.text;

import dev.picbranch.Appearance;
import dev.picbranch.UiSpacing;
import android.app.Activity;
import android.app.AlertDialog;
import android.text.InputFilter;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import dev.picbranch.R;
import dev.picbranch.InlineChoice;
import dev.picbranch.SettingsEditorRow;
import dev.picbranch.SettingsIllustrations;
import dev.picbranch.SettingsIcons;
import dev.picbranch.SettingsSwitch;
import dev.picbranch.SettingsToggleRow;
import android.graphics.drawable.Drawable;
import dev.picbranch.DialogChoice;
import java.util.Arrays;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.Predicate;

public final class ReaderSettings {
    private final Activity host;
    private final ReaderOptions p;
    private final Runnable changed;
    private final LinearLayout body;
    private TextView preview;
    private ReaderSettings(Activity a,ReaderOptions p,Runnable change) {
        host=a; this.p=p; changed=change; body=new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPaddingRelative(space(16),space(4),space(16),space(6));
    }
    public static AlertDialog show(Activity host,ReaderOptions prefs,Runnable changed) {
        return new ReaderSettings(host,prefs,changed).open();
    }
    public static AlertDialog singleTapChoice(Activity host,ReaderOptions prefs,Runnable changed){
        TapChoice choice=new TapChoice(host,prefs,true,changed);
        return DialogChoice.create(host,choice.title(),ReaderTapLayout.labels(),choice.selected(),choice.defaultIndex(),
                choice::apply,choice::preview);
    }
    private int space(int n){return UiSpacing.pxFor(host,n);}
    private AlertDialog open() {
        populate();
        ScrollView scroll=new ScrollView(host);scroll.addView(body);
        AlertDialog d=Appearance.dialog(host).setTitle(text(R.string.pb_settings_reader_title)).setView(scroll)
                .setNeutralButton(text(R.string.pb_action_reset),null).setPositiveButton(text(R.string.pb_action_done),null).create();
        d.show();
        d.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
            p.reset();populate();scroll.scrollTo(0,0);changed.run();
        });
        Appearance.styleSettingsDialog(host,d);return d;
    }

    private void populate(){
        body.removeAllViews();
        section(text(R.string.pb_settings_page_and_display),R.drawable.ic_settings_reader);
        body.addView(newToggle(text(R.string.pb_settings_keep_screen_on),p.keepScreenOn(),p::setKeepScreenOn),-1,-2);
        SettingsToggleRow.add(body,newToggle(text(R.string.pb_settings_bottom_filmstrip),"film",p.film()),
                newToggle(text(R.string.pb_settings_page_progress),"seek",p.seek()));
        String[] flows={"pages","vertical","horizontal"};
        inline(text(R.string.pb_settings_reading_layout),"flow",new String[]{text(R.string.pb_settings_flow_paged),text(R.string.pb_settings_flow_vertical),text(R.string.pb_settings_flow_horizontal)},flows,p.flow(),
                i->SettingsIllustrations.readerFlow(host,flows[i]));
        inline(text(R.string.pb_settings_boundary_action),"boundary",new String[]{text(R.string.pb_settings_do_nothing),text(R.string.pb_settings_boundary_ask),text(R.string.pb_settings_boundary_wrap),text(R.string.pb_settings_boundary_adjacent)},
                new String[]{"none","ask","wrap","folder"},p.boundary(),null);
        inlineStrip(text(R.string.pb_settings_page_transition),"transition",new String[]{text(R.string.pb_settings_no_transition),text(R.string.pb_settings_transition_flip),text(R.string.pb_settings_transition_fade),text(R.string.pb_settings_transition_slide)},
                new String[]{"none","flip","fade","slide"},p.transition());
        toggle(text(R.string.pb_settings_shuffle_pages),"random",p.random());
        inlineStrip(text(R.string.pb_settings_shuffle_back),"randomBack",new String[]{text(R.string.pb_settings_shuffle_draw_again),text(R.string.pb_settings_shuffle_history)},
                new String[]{"draw","history"},p.text("randomBack","draw"));
        label(text(R.string.pb_reader_keep_history_hint),12);
        section(text(R.string.pb_settings_touch),R.drawable.ic_settings_touch);
        addTapChoice(true);
        addTapChoice(false);
        section(text(R.string.pb_settings_slideshow),R.drawable.ic_display_video);
        input(text(R.string.pb_settings_seconds_per_picture),Integer.toString(p.seconds()),true,text(R.string.pb_reader_apply_interval),"300",field->{
            try{
                int seconds=Integer.parseInt(field.getText().toString().trim());
                if(seconds<1 || seconds>300)throw new NumberFormatException();
                p.put("seconds",seconds);changed.run();
                return true;
            }catch(NumberFormatException e){
                field.setError(text(R.string.pb_reader_interval_error));
                return false;
            }
        });
        toggle(text(R.string.pb_settings_loop_slideshow),"slideLoop",p.flag("slideLoop",false));
        toggle(text(R.string.pb_settings_slide_progress),"slideProgress",p.flag("slideProgress",true));
        toggle(text(R.string.pb_settings_shuffle_slideshow),"slideRandom",p.flag("slideRandom",true));
        section(text(R.string.pb_settings_immersive_caption),R.drawable.ic_display_caption);
        toggle(text(R.string.pb_settings_show_immersive_info),"caption",p.caption());
        String[] previews=new String[8];
        updateExamples(previews);
        DialogChoice templates=choices(text(R.string.pb_settings_info_template),previews,templateIndex(),0,i->{
            p.put("template",i); change();
        },null);
        EditText separator=input(text(R.string.pb_settings_folder_separator),p.separator(),false,text(R.string.pb_reader_apply_separator)," / ",field->{
            p.put("sep",field.getText().toString());
            updateExamples(previews);templates.select(templateIndex());change();
            return true;
        });
        input(text(R.string.pb_settings_custom_template),p.text("custom",ReaderCaption.PATTERNS[6]),false,text(R.string.pb_reader_use_custom_template),"${folder}",field->{
            p.put("sep",separator.getText().toString());p.put("custom",field.getText().toString());
            p.put("template",7);updateExamples(previews);templates.select(7);change();
            return true;
        });
        label(text(R.string.pb_reader_template_variables,
                "${folder}  ${file}  ${pathname}  ${page}  ${total}  ${width}  ${height}  ${filesize}  ${sep}"),12);
        preview=label("",14); updatePreview();
    }

    private int templateIndex(){return Math.max(0,Math.min(7,p.number("template",0)));}
    private void updateExamples(String[] previews){
        String separator=p.separator();
        for(int i=0;i<ReaderCaption.PATTERNS.length;i++)previews[i]=templateExample(ReaderCaption.PATTERNS[i],separator);
        previews[ReaderCaption.PATTERNS.length]=text(R.string.pb_settings_custom);
    }
    private void change(){updatePreview();changed.run();}
    private void updatePreview(){
        if(preview!=null)preview.setText(text(R.string.pb_reader_caption_preview,templateExample(p.template(),p.separator())));
    }
    private String templateExample(String template,String separator){
        return ReaderCaption.example(template,separator,text(R.string.pb_reader_sample_folder),text(R.string.pb_reader_sample_file));
    }
    private TextView label(String text,int sp) {
        TextView v=new TextView(host);v.setText(text);v.setTextSize(sp);v.setTextColor(Appearance.color(host,R.color.pb_text));
        v.setPadding(0,space(3),0,space(1));body.addView(v);return v;
    }
    private void section(String name,int icon){
        boolean first=body.getChildCount()==0;
        TextView title=label(name,17);
        title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        title.setPadding(0,first?0:space(12),0,space(3));
        SettingsIcons.heading(title,icon);
    }
    private void toggle(String name,String key,boolean init) {
        body.addView(newToggle(name,key,init),-1,-2);
    }
    private Switch newToggle(String name,String key,boolean init) {
        return newToggle(name,init,value->p.put(key,value));
    }
    private Switch newToggle(String name,boolean init,Consumer<Boolean> write) {
        Switch sw=SettingsSwitch.row(host,name,0);
        sw.setChecked(init);
        sw.setOnCheckedChangeListener((b,v)->{write.accept(v);changed.run();});
        return sw;
    }
    private void addTapChoice(boolean single){
        TapChoice choice=new TapChoice(host,p,single,changed);
        choices(choice.title(),ReaderTapLayout.labels(),choice.selected(),choice.defaultIndex(),choice::apply,choice::preview);
    }

    private record TapChoice(Activity host,ReaderOptions options,boolean single,Runnable changed){
        String title(){return text(single?R.string.pb_settings_single_tap_regions:R.string.pb_settings_double_tap);}
        String current(){return single?options.single():options.twice();}
        int selected(){return ReaderTapLayout.of(current()).ordinal();}
        int defaultIndex(){return (single?ReaderTapLayout.SIDES:ReaderTapLayout.ZOOM).ordinal();}
        void apply(int index){
            String key=ReaderTapLayout.at(index).key();
            if(key.equals(current()))return;
            options.put(single?"single":"double",key);
            changed.run();
        }
        Drawable preview(int index){return SettingsIllustrations.readerTap(host,ReaderTapLayout.at(index));}
    }
    private void inline(String title,String key,String[] names,String[] codes,String current,IntFunction<Drawable> previews){
        int index=Math.max(0,Arrays.asList(codes).indexOf(current));
        InlineChoice.add(body,title,names,index,previews,i->{p.put(key,codes[i]);changed.run();});
    }
    private void inlineStrip(String title,String key,String[] names,String[] codes,String current){
        int index=Math.max(0,Arrays.asList(codes).indexOf(current));
        InlineChoice.addHorizontal(body,title,names,index,null,i->{p.put(key,codes[i]);changed.run();});
    }
    private DialogChoice choices(String title,String[] names,int index,int defaultIndex,IntConsumer apply,IntFunction<Drawable> previews) {
        label(title,14);
        DialogChoice choice=new DialogChoice(host,title,names,index,defaultIndex,apply,previews);
        body.addView(choice,-1,-2);
        return choice;
    }
    private EditText input(String name,String val,boolean number,String action,String sample,Predicate<EditText> submit) {
        EditText field=new EditText(host);field.setContentDescription(name);
        field.setInputType(number?InputType.TYPE_CLASS_NUMBER:InputType.TYPE_CLASS_TEXT);
        field.setSingleLine(true);
        field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(number?10:350)});
        field.setText(val);body.addView(new SettingsEditorRow(field,name,action,sample,submit),-1,-2);return field;
    }
}
