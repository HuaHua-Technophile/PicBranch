package dev.picbranch.ui;

import static dev.picbranch.AppLanguage.text;

import dev.picbranch.Appearance;
import dev.picbranch.DefaultZoomChoice;
import dev.picbranch.UiSpacing;
import android.app.Activity;
import android.app.AlertDialog;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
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
    public enum Panel {
        ALL(R.string.pb_settings_reader_title),
        NAVIGATION(R.string.pb_reader_navigation),
        SCREEN(R.string.pb_reader_screen),
        SLIDESHOW(R.string.pb_settings_slideshow);

        private final int titleId;
        Panel(int titleId){this.titleId=titleId;}
        public int titleId(){return titleId;}
    }

    private final Panel panel;
    private final Activity host;
    private final ReaderOptions p;
    private final Runnable changed;
    private final LinearLayout body;
    private ReaderCaptionView captionPreview;
    private FrameLayout captionScene;
    private TextView captionLabel;
    private int captionFirst,captionEnd;
    private ReaderSettings(Activity a,ReaderOptions p,Runnable change,Panel panel) {
        this.panel=panel;
        host=a; this.p=p; changed=change; body=new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPaddingRelative(space(16),space(4),space(16),space(6));
    }
    public static AlertDialog show(Activity host,ReaderOptions prefs,Runnable changed) {
        return show(host,prefs,changed,Panel.ALL);
    }
    public static AlertDialog show(Activity host,ReaderOptions prefs,Runnable changed,Panel panel) {
        return new ReaderSettings(host,prefs,changed,panel).open();
    }
    public static AlertDialog singleTapChoice(Activity host,ReaderOptions prefs,Runnable changed){
        TapChoice choice=new TapChoice(host,prefs,true,changed);
        return choice.create();
    }
    private int space(int n){return UiSpacing.pxFor(host,n);}
    private AlertDialog open() {
        populate();
        ScrollView scroll=new ScrollView(host);scroll.addView(body);
        AlertDialog d=Appearance.dialog(host).setTitle(text(panel.titleId())).setView(scroll)
                .setNeutralButton(text(R.string.pb_action_reset),null).setPositiveButton(text(R.string.pb_action_done),null).create();
        d.show();
        d.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
            switch(panel){
                case ALL -> p.reset();
                case NAVIGATION -> p.resetNavigation();
                case SCREEN -> p.resetScreen();
                case SLIDESHOW -> p.resetSlideshow();
            }
            populate();scroll.scrollTo(0,0);changed.run();
        });
        Appearance.styleSettingsDialog(host,d);return d;
    }

    private void populate(){
        body.removeAllViews();
        if(panel==Panel.ALL){
            section(text(R.string.pb_settings_page_and_display),R.drawable.ic_settings_reader);
            DefaultZoomChoice.addTo(body,changed);
        }
        if(panel==Panel.ALL || panel==Panel.SCREEN){
            body.addView(newToggle(text(R.string.pb_settings_keep_screen_on),p.keepScreenOn(),p::setKeepScreenOn),-1,-2);
            if(panel==Panel.SCREEN)displayControls(body,()->{});
        }
        if(panel==Panel.ALL || panel==Panel.NAVIGATION){
            pageOptions();
            section(text(R.string.pb_settings_touch),R.drawable.ic_settings_touch);
            addTapChoice(true);
            addTapChoice(false);
        }
        if(panel==Panel.ALL)section(text(R.string.pb_settings_slideshow),R.drawable.ic_display_video);
        if(panel==Panel.ALL || panel==Panel.SLIDESHOW)slideshowOptions();
        if(panel==Panel.ALL || panel==Panel.SCREEN)captionOptions();
    }

    private void slideshowOptions(){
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
    }

    private void captionOptions(){
        section(text(R.string.pb_settings_immersive_caption),R.drawable.ic_display_caption);
        body.addView(newToggle(text(R.string.pb_settings_show_immersive_info),p.caption(),enabled->{
            p.put("caption",enabled);
            updatePreview();
        }),-1,-2);
        captionFirst=body.getChildCount();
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
        captionEnd=body.getChildCount();
        captionLabel=label(text(R.string.pb_visual_caption_sample),12);
        captionScene=new FrameLayout(host);
        captionScene.setId(R.id.pb_visual_caption_sample);
        ImageView picture=new ImageView(host);
        picture.setImageResource(R.drawable.pb_preview_malaspina);
        picture.setScaleType(ImageView.ScaleType.CENTER_CROP);
        picture.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        captionScene.addView(picture,-1,-1);
        captionPreview=new ReaderCaptionView(host);
        captionScene.addView(captionPreview,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM|Gravity.START));
        body.addView(captionScene,-1,dp(84));
        updatePreview();
    }

    private void pageOptions(){
        LinearLayout filmAndProgress=new LinearLayout(host);
        filmAndProgress.setOrientation(LinearLayout.VERTICAL);
        if(panel==Panel.ALL)body.addView(filmAndProgress,-1,-2);
        LinearLayout transitionRow=new LinearLayout(host);
        transitionRow.setOrientation(LinearLayout.VERTICAL);
        ReaderTransitionPreview transitionSample=new ReaderTransitionPreview(host);
        transitionSample.setId(R.id.pb_visual_transition_sample);
        String[] flows={"pages","vertical","horizontal"};
        RadioGroup flow=InlineChoice.add(body,text(R.string.pb_settings_reading_layout),
                new String[]{text(R.string.pb_settings_flow_paged),text(R.string.pb_settings_flow_vertical),text(R.string.pb_settings_flow_horizontal)},
                selected(flows,p.flow()),i->flowIllustration(flows[i]),i->{
                    p.put("flow",flows[i]);
                    transitionRow.setVisibility(p.continuous()?View.GONE:View.VISIBLE);
                    transitionSample.update(p.transition(),!p.continuous(),false);
                    changed.run();
                });
        Runnable refreshFlow=()->{
            for(int i=0;i<flows.length;i++){
                RadioButton option=(RadioButton)flow.getChildAt(i);
                option.setCompoundDrawablesWithIntrinsicBounds(null,flowIllustration(flows[i]),null,null);
            }
        };
        if(panel==Panel.ALL)displayControls(filmAndProgress,refreshFlow);
        String[] boundary={"none","ask","wrap","folder"};
        InlineChoice.add(body,text(R.string.pb_settings_boundary_action),
                new String[]{text(R.string.pb_settings_do_nothing),text(R.string.pb_settings_boundary_ask),
                        text(R.string.pb_settings_boundary_wrap),text(R.string.pb_settings_boundary_adjacent)},
                selected(boundary,p.boundary()),i->SettingsIllustrations.readerBoundary(host,boundary[i]),i->{
                    p.put("boundary",boundary[i]);changed.run();
                });
        String[] transitions={"none","flip","fade","slide"};
        body.addView(transitionRow,-1,-2);
        transitionRow.setVisibility(p.continuous()?View.GONE:View.VISIBLE);
        InlineChoice.addHorizontal(transitionRow,text(R.string.pb_settings_page_transition),
                new String[]{text(R.string.pb_settings_no_transition),text(R.string.pb_settings_transition_flip),
                        text(R.string.pb_settings_transition_fade),text(R.string.pb_settings_transition_slide)},
                selected(transitions,p.transition()),null,i->{
                    p.put("transition",transitions[i]);
                    transitionSample.update(p.transition(),!p.continuous(),true);
                    changed.run();
                });
        transitionRow.addView(transitionSample,-1,dp(43));
        transitionSample.update(p.transition(),!p.continuous(),false);

        LinearLayout randomBack=new LinearLayout(host);
        randomBack.setId(R.id.pb_visual_random_back);
        randomBack.setOrientation(LinearLayout.VERTICAL);
        body.addView(newToggle(text(R.string.pb_settings_shuffle_pages),p.random(),enabled->{
            p.put("random",enabled);
            randomBack.setVisibility(enabled?View.VISIBLE:View.GONE);
        }),-1,-2);
        TextView example=label(randomBack,text(R.string.pb_visual_shuffle_example,"2 → 8 → 5"),12);
        example.setCompoundDrawablesRelativeWithIntrinsicBounds(null,null,SettingsIllustrations.readerShuffleBack(host),null);
        example.setCompoundDrawablePadding(space(8));
        label(randomBack,text(R.string.pb_reader_keep_history_hint),12);
        randomBack.setVisibility(p.random()?View.VISIBLE:View.GONE);
        body.addView(randomBack,-1,-2);
    }

    private void displayControls(LinearLayout parent,Runnable refreshFlow){
        SettingsToggleRow.add(parent,newToggle(text(R.string.pb_settings_bottom_filmstrip),p.film(),
                        enabled->{p.put("film",enabled);refreshFlow.run();}),
                newToggle(text(R.string.pb_settings_page_progress),p.seek(),
                        enabled->{p.put("seek",enabled);refreshFlow.run();}));
        parent.addView(newToggle(text(R.string.pb_immersive_film),"immersiveFilm",p.immersiveFilm()),-1,-2);
        InlineChoice.add(parent,text(R.string.pb_landscape_turn),
                new String[]{text(R.string.pb_settings_off),text(R.string.pb_reader_turn_left),text(R.string.pb_reader_turn_right)},
                p.landscapeTurn(),null,i->{p.put("landscapeTurn",i);changed.run();});
    }

    private Drawable flowIllustration(String flow){
        return SettingsIllustrations.readerFlow(host,flow,p.film(),p.seek());
    }

    private int dp(int n){return Math.round(host.getResources().getDisplayMetrics().density*n);}

    private int templateIndex(){return Math.max(0,Math.min(7,p.number("template",0)));}
    private void updateExamples(String[] previews){
        String separator=p.separator();
        for(int i=0;i<ReaderCaption.PATTERNS.length;i++)previews[i]=templateExample(ReaderCaption.PATTERNS[i],separator);
        previews[ReaderCaption.PATTERNS.length]=text(R.string.pb_settings_custom);
    }
    private void change(){updatePreview();changed.run();}
    private void updatePreview(){
        if(captionPreview==null)return;
        int visibility=p.caption()?View.VISIBLE:View.GONE;
        // The full Settings panel keeps the editors addressable by search, even when hidden in the viewer.
        if(panel==Panel.SCREEN){
            for(int i=captionFirst;i<captionEnd;i++)body.getChildAt(i).setVisibility(visibility);
        }
        captionScene.setVisibility(visibility);
        captionLabel.setVisibility(visibility);
        String folder="Glaciers",file="06 Malaspina Glacier.webp";
        captionPreview.show(ReaderCaption.content(p.template(),p.separator(),folder,file,
                "Earth Atlas/03 Mountains/"+folder+"/"+file,2,10,1024,768,123456));
    }
    private String templateExample(String template,String separator){
        return ReaderCaption.example(template,separator,text(R.string.pb_reader_sample_folder),text(R.string.pb_reader_sample_file));
    }
    private TextView label(String text,int sp) {
        return label(body,text,sp);
    }
    private TextView label(LinearLayout parent,String text,int sp){
        TextView v=new TextView(host);v.setText(text);v.setTextSize(sp);v.setTextColor(Appearance.color(host,R.color.pb_text));
        v.setPadding(0,space(3),0,space(1));parent.addView(v);return v;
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
        label(choice.title(),14);
        DialogChoice button=new DialogChoice(host,choice.title(),ReaderTapLayout.labels(),choice.selected(),
                choice.defaultIndex(),choice::apply,choice::preview);
        button.setOnClickListener(v->DialogChoice.show(host,new TapChoice(host,p,single,()->{
            button.select(choice.selected());changed.run();
        }).create()));
        body.addView(button,-1,-2);
    }

    private record TapChoice(Activity host,ReaderOptions options,boolean single,Runnable changed){
        String title(){return text(single?R.string.pb_settings_single_tap_regions:R.string.pb_settings_double_tap);}
        String current(){return single?options.single():options.twice();}
        int selected(){return ReaderTapLayout.of(current()).ordinal();}
        int defaultIndex(){return (single?ReaderTapLayout.SIDES:ReaderTapLayout.ZOOM).ordinal();}
        AlertDialog create(){
            return DialogChoice.create(host,title(),ReaderTapLayout.labels(),selected(),defaultIndex(),
                    this::apply,this::preview);
        }
        void apply(int index){
            if(ReaderTapLayout.at(index)==ReaderTapLayout.CUSTOM){
                TapGrid.show(host,title(),current(),single,this::save);
                return;
            }
            String key=ReaderTapLayout.at(index).key();
            save(key);
        }
        void save(String key){
            if(key.equals(current()))return;
            options.put(single?"single":"double",key);
            changed.run();
        }
        Drawable preview(int index){return SettingsIllustrations.readerTap(host,ReaderTapLayout.at(index),current());}
    }
    private static int selected(String[] values,String current){
        return Math.max(0,Arrays.asList(values).indexOf(current));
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
