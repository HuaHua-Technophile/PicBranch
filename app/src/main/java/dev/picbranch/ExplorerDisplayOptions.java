package dev.picbranch;

import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import androidx.core.view.ViewCompat;
import dev.picbranch.ExplorerDisplay.Density;
import dev.picbranch.ExplorerDisplay.Field;
import java.util.EnumSet;
import java.util.StringJoiner;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

/** Edits geometry and metadata display with layout and typography previews. */
final class ExplorerDisplayOptions {
    static final String TITLE="资源管理器显示";

    private final BranchActivity host;
    private final ExplorerDisplay display;
    private final EnumSet<Field> selected=EnumSet.noneOf(Field.class);
    private final TextView sampleName,sampleDetails;
    private int titleSize,detailSize,thumbnailColumns;
    private Density density;

    private ExplorerDisplayOptions(BranchActivity host){
        this.host=host;
        display=new ExplorerDisplay(host);
        selected.addAll(display.fields());
        titleSize=display.titleSp();
        detailSize=display.detailSp();
        thumbnailColumns=display.thumbnailColumns();
        density=display.density();
        sampleName=text("海岸 · 冬日.webp",titleSize,R.color.pb_text);
        sampleName.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        sampleDetails=text("",detailSize,R.color.pb_secondary);
    }

    static AlertDialog show(BranchActivity host,Runnable onChanged){
        return new ExplorerDisplayOptions(host).dialog(onChanged);
    }

    private AlertDialog dialog(Runnable onChanged){
        LinearLayout content=new LinearLayout(host);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPaddingRelative(dp(20),dp(12),dp(20),dp(8));
        ScrollView viewport=new ScrollView(host);
        viewport.setFillViewport(true);
        viewport.addView(content);

        heading(content,"缩略图列数");
        choice(content,new String[]{"2 列","3 列","4 列"},thumbnailColumns-2,
                i->new LayoutDiagram(i+2,null),i->thumbnailColumns=i+2);
        heading(content,"详情列表密度");
        Density[] densities=Density.values();
        choice(content,new String[]{densities[0].label,densities[1].label,densities[2].label},density.ordinal(),
                i->new LayoutDiagram(0,densities[i]),i->density=densities[i]);

        LinearLayout preview=new LinearLayout(host);
        preview.setOrientation(LinearLayout.VERTICAL);
        preview.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        preview.setPaddingRelative(dp(12),dp(10),dp(12),dp(10));
        preview.setBackground(GlassPane.surface(host,12,GlassPane.Layer.CONTROL));
        preview.addView(sampleName,new LinearLayout.LayoutParams(-1,-2));
        preview.addView(sampleDetails,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout.LayoutParams sampleSpace=new LinearLayout.LayoutParams(-1,-2);
        sampleSpace.topMargin=dp(12);
        content.addView(preview,sampleSpace);
        updatePreview();

        addSizeControl(content,"名称字号",true,ExplorerDisplay.TITLE_MIN,ExplorerDisplay.TITLE_MAX);
        addSizeControl(content,"详情字号",false,ExplorerDisplay.DETAIL_MIN,ExplorerDisplay.DETAIL_MAX);

        heading(content,"文件详情");
        TextView coverage=text("用于缩略图和文件列表。来源未提供的字段会隐藏。",13,R.color.pb_secondary);
        coverage.setPadding(0,0,0,dp(5));
        content.addView(coverage,new LinearLayout.LayoutParams(-1,-2));

        Field[] fields=Field.values();
        var configuration=host.getResources().getConfiguration();
        int columns=configuration.screenWidthDp>=360 && configuration.fontScale<=1.2f?2:1;
        for(int first=0;first<fields.length;first+=columns){
            LinearLayout row=new LinearLayout(host);
            content.addView(row,new LinearLayout.LayoutParams(-1,-2));
            for(int i=first;i<Math.min(first+columns,fields.length);i++){
                Field field=fields[i];
                CheckBox check=new CheckBox(host);
                check.setText(field.label());
                check.setTextColor(host.ink(R.color.pb_text));
                check.setTextSize(14);
                check.setMinHeight(dp(48));
                check.setChecked(selected.contains(field));
                check.setOnCheckedChangeListener((view,checked)->{
                    if(checked)selected.add(field);else selected.remove(field);
                    updatePreview();
                });
                row.addView(check,new LinearLayout.LayoutParams(0,-2,1));
            }
            if(columns==2 && first+1==fields.length)row.addView(new View(host),new LinearLayout.LayoutParams(0,0,1));
        }

        Switch videos=new Switch(host);
        videos.setText("画册显示视频");
        videos.setTextColor(host.ink(R.color.pb_text));
        videos.setTextSize(15);
        videos.setMinHeight(dp(48));
        videos.setChecked(display.includeVideos());
        content.addView(videos,new LinearLayout.LayoutParams(-1,-2));
        TextView videoScope=text("开启后，遍历结果和系统相册会显示可访问的视频。",13,R.color.pb_secondary);
        content.addView(videoScope,new LinearLayout.LayoutParams(-1,-2));

        AlertDialog dialog=Appearance.dialog(host).setTitle(TITLE).setView(viewport)
                .setNegativeButton("取消",null).setPositiveButton("应用",(d,button)->{
                    if(selected.equals(display.fields()) && titleSize==display.titleSp() && detailSize==display.detailSp()
                            && videos.isChecked()==display.includeVideos() && thumbnailColumns==display.thumbnailColumns()
                            && density==display.density())return;
                    display.save(selected,titleSize,detailSize,videos.isChecked(),thumbnailColumns,density);
                    if(onChanged!=null)onChanged.run();
                }).create();
        dialog.show();
        Appearance.styleDialog(host,dialog);
        return dialog;
    }

    private void heading(LinearLayout content,String value){
        TextView title=text(value,15,R.color.pb_text);
        title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        title.setPadding(0,dp(9),0,dp(5));
        ViewCompat.setAccessibilityHeading(title,true);
        content.addView(title,-1,-2);
    }
    private void choice(LinearLayout content,String[] labels,int selected,IntFunction<Drawable> previews,IntConsumer onSelected){
        RadioGroup row=new RadioGroup(host);
        row.setOrientation(LinearLayout.HORIZONTAL);
        int[] ids=new int[labels.length];
        for(int i=0;i<labels.length;i++){
            RadioButton button=new RadioButton(host);
            ids[i]=View.generateViewId();button.setId(ids[i]);
            button.setButtonDrawable((Drawable)null);
            button.setText(labels[i]);
            button.setContentDescription(labels[i]);
            button.setTextColor(host.ink(R.color.pb_text));
            button.setTextSize(13);
            button.setGravity(Gravity.CENTER);
            button.setMinHeight(dp(48));
            button.setPadding(dp(3),dp(6),dp(3),dp(6));
            button.setCompoundDrawablePadding(dp(3));
            button.setCompoundDrawablesWithIntrinsicBounds(null,previews.apply(i),null,null);
            StateListDrawable background=new StateListDrawable();
            background.addState(new int[]{android.R.attr.state_checked},GlassPane.surface(host,10,GlassPane.Layer.SELECTED));
            background.addState(new int[]{android.R.attr.state_focused},GlassPane.surface(host,10,GlassPane.Layer.SELECTED));
            background.addState(new int[0],GlassPane.surface(host,10,GlassPane.Layer.CONTROL));
            button.setBackground(new RippleDrawable(ColorStateList.valueOf(host.ink(R.color.pb_ripple)),background,null));
            RadioGroup.LayoutParams space=new RadioGroup.LayoutParams(0,-2,1);
            if(i>0)space.setMarginStart(dp(6));
            row.addView(button,space);
        }
        row.check(ids[selected]);
        row.setOnCheckedChangeListener((group,id)->{
            for(int i=0;i<ids.length;i++)if(ids[i]==id){onSelected.accept(i);return;}
        });
        content.addView(row,-1,-2);
    }

    private final class LayoutDiagram extends Drawable {
        private final int columns;
        private final Density density;
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int accent=host.ink(R.color.pb_accent),soft=host.ink(R.color.pb_soft);
        private int alpha=255;
        LayoutDiagram(int columns,Density density){this.columns=columns;this.density=density;}
        @Override public int getIntrinsicWidth(){return dp(54);}
        @Override public int getIntrinsicHeight(){return dp(38);}
        @Override public void draw(Canvas canvas){
            int saved=canvas.save();
            canvas.translate(getBounds().left,getBounds().top);
            canvas.scale(getBounds().width()/54f,getBounds().height()/38f);
            if(columns>0){
                float width=(48-3f*(columns-1))/columns;
                for(int row=0;row<2;row++){
                    color(row==0?accent:soft);
                    for(int i=0;i<columns;i++){
                        float x=3+i*(width+3),y=4+16*row;
                        canvas.drawRoundRect(x,y,x+width,y+13,2,2,paint);
                    }
                }
            }else{
                float rowHeight=density.rowDp*.21f,thumb=density.thumbnailDp*.2f;
                for(int i=0;i<2;i++){
                    float y=1+i*(rowHeight+2),center=y+rowHeight/2;
                    color(soft);canvas.drawRoundRect(3,y,51,y+rowHeight,3,3,paint);
                    color(accent);
                    canvas.drawRoundRect(6,center-thumb/2,6+thumb,center+thumb/2,2,2,paint);
                    canvas.drawRoundRect(25,center-3,46,center-1,1,1,paint);
                    canvas.drawRoundRect(25,center+1,41,center+3,1,1,paint);
                }
            }
            canvas.restoreToCount(saved);
        }
        private void color(int value){paint.setColor(value);paint.setAlpha(android.graphics.Color.alpha(value)*alpha/255);}
        @Override public void setAlpha(int alpha){this.alpha=alpha;invalidateSelf();}
        @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);invalidateSelf();}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }

    private void addSizeControl(LinearLayout content,String name,boolean title,int min,int max){
        var configuration=host.getResources().getConfiguration();
        boolean stack=configuration.fontScale>1.4f || configuration.screenWidthDp<330;
        LinearLayout control=new LinearLayout(host);
        control.setOrientation(stack?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        control.setGravity(Gravity.CENTER_VERTICAL);
        TextView label=text(name,14,R.color.pb_text);
        label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        control.addView(label,new LinearLayout.LayoutParams(-2,-2));

        LinearLayout row=new LinearLayout(host);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(48));
        control.addView(row,new LinearLayout.LayoutParams(stack?-1:0,-2,stack?0:1));
        SeekBar range=new SeekBar(host);
        range.setMin(min);
        range.setMax(max);
        range.setProgress(title?titleSize:detailSize);
        range.setKeyProgressIncrement(1);
        range.setContentDescription(name);
        ViewCompat.setStateDescription(range,range.getProgress()+" sp");
        range.setMinimumHeight(dp(48));
        row.addView(range,new LinearLayout.LayoutParams(0,-2,1));
        TextView value=text(range.getProgress()+" sp",13,R.color.pb_secondary);
        value.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
        value.setMinimumWidth(dp(39));
        value.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(value,new LinearLayout.LayoutParams(-2,-2));
        range.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            @Override public void onProgressChanged(SeekBar bar,int progress,boolean fromUser){
                if(title)titleSize=progress;else detailSize=progress;
                value.setText(progress+" sp");
                ViewCompat.setStateDescription(bar,progress+" sp");
                updatePreview();
            }
            @Override public void onStartTrackingTouch(SeekBar bar){}
            @Override public void onStopTrackingTouch(SeekBar bar){}
        });
        content.addView(control,new LinearLayout.LayoutParams(-1,-2));
    }

    private void updatePreview(){
        sampleName.setTextSize(TypedValue.COMPLEX_UNIT_SP,titleSize);
        sampleDetails.setTextSize(TypedValue.COMPLEX_UNIT_SP,detailSize);
        StringJoiner details=new StringJoiner(" · ");
        for(Field field:selected)details.add(switch(field){
            case TYPE -> "图片";
            case EXTENSION -> "WEBP";
            case SIZE -> "2.4 MB";
            case MODIFIED -> "修改 2026/12/02";
            case TAKEN -> "拍摄 2026/11/28";
            case CREATED -> "创建 2026/11/29";
            case ACCESSED -> "访问 2026/12/03";
            case CHANGED -> "属性更改 2026/12/02";
            case LOCATION -> "海岸 / 冬季";
        });
        sampleDetails.setText(details.toString());
        sampleDetails.setVisibility(details.length()==0?View.GONE:View.VISIBLE);
    }

    private TextView text(String value,int sp,int color){
        TextView text=new TextView(host);
        text.setText(value);
        text.setTextSize(sp);
        text.setTextColor(host.ink(color));
        return text;
    }

    private int dp(int size){return Math.round(size*host.getResources().getDisplayMetrics().density);}
}
