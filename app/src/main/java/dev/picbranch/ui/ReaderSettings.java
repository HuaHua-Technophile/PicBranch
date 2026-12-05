package dev.picbranch.ui;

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
import dev.picbranch.SettingsDefaults;
import dev.picbranch.SettingsEditorRow;
import dev.picbranch.SettingsIllustrations;
import dev.picbranch.SettingsToggleRow;
import android.graphics.drawable.Drawable;
import dev.picbranch.DialogChoice;
import java.util.Arrays;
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
        body.setPadding(space(18),space(4),space(18),space(12));
    }
    public static AlertDialog show(Activity host,ReaderOptions prefs,Runnable changed) {
        return new ReaderSettings(host,prefs,changed).open();
    }
    private int dp(int n) {return Math.round(n*host.getResources().getDisplayMetrics().density);}
    private int space(int n){return UiSpacing.pxFor(host,n);}
    private AlertDialog open() {
        populate();
        ScrollView scroll=new ScrollView(host);scroll.addView(body);
        AlertDialog d=Appearance.dialog(host).setTitle("阅读与导航").setView(scroll)
                .setNeutralButton(SettingsDefaults.LABEL,null).setPositiveButton("完成",null).create();
        d.show();
        d.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
            p.reset();populate();scroll.scrollTo(0,0);changed.run();
        });
        Appearance.styleDialog(host,d);return d;
    }

    private void populate(){
        body.removeAllViews();
        section("翻页与显示");
        SettingsToggleRow.add(body,newToggle("底部胶片带","film",p.film()),
                newToggle("翻页进度条","seek",p.seek()));
        String[] flows={"pages","vertical","horizontal"};
        inline("阅读排版","flow",new String[]{"分页","纵向连续滚动","横向连续滚动"},flows,p.flow(),
                i->SettingsIllustrations.readerFlow(host,flows[i]));
        inline("首尾翻页","boundary",new String[]{"无操作","询问是否循环","首尾循环","相邻文件夹或系统相册"},
                new String[]{"none","ask","wrap","folder"},p.boundary(),null);
        inlineStrip("分页转场","transition",new String[]{"无效果","翻转","淡出","滑动"},
                new String[]{"none","flip","fade","slide"},p.transition());
        toggle("随机顺序翻页","random",p.random());
        inlineStrip("随机后退","randomBack",new String[]{"也随机抽取","回看随机历史"},
                new String[]{"draw","history"},p.text("randomBack","draw"));
        label("回看历史时，已经看过的上一张可以按原路返回。历史开头会再随机抽取一张。",12);
        toggle("允许阅读时自动息屏","sleep",p.flag("sleep",true));
        section("触控");
        String[] names={"左右翻页，中央工具","左侧前翻，其余后翻","左侧后翻，右侧前翻","上下翻页，中央工具","切换工具栏","缩放","下一张","上一张","无操作"};
        String[] codes={"sides","forward","reverse","vertical","tools","zoom","next","prev","none"};
        pick("单击分区","single",names,codes,p.single());
        pick("双击操作","double",names,codes,p.twice(),5);
        section("幻灯片");
        input("每张停留秒数",Integer.toString(p.seconds()),true,"应用间隔","300",field->{
            try{
                int seconds=Integer.parseInt(field.getText().toString().trim());
                if(seconds<1 || seconds>300)throw new NumberFormatException();
                p.put("seconds",seconds);changed.run();
                return true;
            }catch(NumberFormatException e){
                field.setError("请输入 1–300 秒");
                return false;
            }
        });
        toggle("播放完毕后循环","slideLoop",p.flag("slideLoop",false));
        toggle("显示每张播放进度","slideProgress",p.flag("slideProgress",true));
        toggle("幻灯片遵循随机顺序","slideRandom",p.flag("slideRandom",true));
        section("沉浸文字");
        toggle("沉浸时显示图片信息","caption",p.caption());
        String[] previews=new String[8];
        updateExamples(previews);
        DialogChoice templates=choices("信息模板",previews,templateIndex(),0,i->{
            p.put("template",i); change();
        });
        EditText separator=input("文件夹分隔符",p.separator(),false,"应用分隔符"," / ",field->{
            p.put("sep",field.getText().toString());
            updateExamples(previews);templates.select(templateIndex());change();
            return true;
        });
        input("自定义模板",p.text("custom",ReaderCaption.PATTERNS[6]),false,"采用自定义模板","${folder}",field->{
            p.put("sep",separator.getText().toString());p.put("custom",field.getText().toString());
            p.put("template",7);updateExamples(previews);templates.select(7);change();
            return true;
        });
        label("可用变量  ${folder}  ${file}  ${pathname}  ${page}  ${total}  ${width}  ${height}  ${filesize}  ${sep}",12);
        preview=label("",14); updatePreview();
    }

    private int templateIndex(){return Math.max(0,Math.min(7,p.number("template",0)));}
    private void updateExamples(String[] previews){
        String separator=p.separator();
        for(int i=0;i<ReaderCaption.PATTERNS.length;i++)previews[i]=ReaderCaption.example(ReaderCaption.PATTERNS[i],separator);
        previews[ReaderCaption.PATTERNS.length]="自定义";
    }
    private void change(){updatePreview();changed.run();}
    private void updatePreview(){if(preview!=null)preview.setText("预览　"+ReaderCaption.example(p.template(),p.separator()));}
    private TextView label(String text,int sp) {
        TextView v=new TextView(host);v.setText(text);v.setTextSize(sp);v.setTextColor(Appearance.color(host,R.color.pb_text));
        v.setPadding(0,space(4),0,space(2));body.addView(v);return v;
    }
    private void section(String name){TextView t=label(name,17);t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);t.setPadding(0,space(15),0,space(4));}
    private void toggle(String name,String key,boolean init) {
        body.addView(newToggle(name,key,init),-1,-2);
    }
    private Switch newToggle(String name,String key,boolean init) {
        Switch sw=new Switch(host);sw.setText(name);sw.setMinHeight(dp(48));sw.setChecked(init);
        sw.setTextColor(Appearance.color(host,R.color.pb_text));
        sw.setOnCheckedChangeListener((b,v)->{p.put(key,v);changed.run();});
        return sw;
    }
    private void pick(String title,String key,String[] names,String[] codes,String current) {
        pick(title,key,names,codes,current,0);
    }
    private void pick(String title,String key,String[] names,String[] codes,String current,int defaultIndex) {
        int idx=Math.max(0,Arrays.asList(codes).indexOf(current));
        choices(title,names,idx,defaultIndex,i->{p.put(key,codes[i]);changed.run();});
    }
    private void inline(String title,String key,String[] names,String[] codes,String current,IntFunction<Drawable> previews){
        int index=Math.max(0,Arrays.asList(codes).indexOf(current));
        InlineChoice.add(body,title,names,index,previews,i->{p.put(key,codes[i]);changed.run();});
    }
    private void inlineStrip(String title,String key,String[] names,String[] codes,String current){
        int index=Math.max(0,Arrays.asList(codes).indexOf(current));
        InlineChoice.addHorizontal(body,title,names,index,null,i->{p.put(key,codes[i]);changed.run();});
    }
    private DialogChoice choices(String title,String[] names,int index,int defaultIndex,IntConsumer apply) {
        label(title,14);
        DialogChoice choice=new DialogChoice(host,title,names,index,defaultIndex,apply);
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
