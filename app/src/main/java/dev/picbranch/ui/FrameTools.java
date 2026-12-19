package dev.picbranch.ui;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.InputFilter;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import androidx.exifinterface.media.ExifInterface;
import dev.picbranch.R;
import java.util.Locale;

final class FrameTools {
    static final class Info {
        static final Info EMPTY=new Info("","","","");
        final String model, parameters, time, coordinates;
        Info(String model,String parameters,String time,String coordinates) {
            this.model=model;
            this.parameters=parameters;
            this.time=time;
            this.coordinates=coordinates;
        }

        static Info read(ExifInterface exif) {
            StringBuilder params=new StringBuilder();
            double focal=exif.getAttributeDouble(ExifInterface.TAG_FOCAL_LENGTH,0);
            double aperture=exif.getAttributeDouble(ExifInterface.TAG_F_NUMBER,0);
            double exposure=exif.getAttributeDouble(ExifInterface.TAG_EXPOSURE_TIME,0);
            int iso=exif.getAttributeInt(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY,0);
            if (focal>0 && focal<100000) params.append(number(focal)).append(" mm   ");
            if (aperture>0 && aperture<1000) params.append("ƒ/").append(number(aperture)).append("   ");
            if (exposure>0 && exposure<86400) params.append(exposure<.5 ? "1/"+Math.round(1/exposure) : number(exposure)).append(" s   ");
            if (iso>0) params.append("ISO ").append(iso);
            String time=text(exif,ExifInterface.TAG_DATETIME_ORIGINAL);

            double[] gps=exif.getLatLong();
            String coord=gps!=null && Math.abs(gps[0])<=90 && Math.abs(gps[1])<=180
                    ? String.format(Locale.ROOT,"%.5f°, %.5f°",gps[0],gps[1]) : "";
            return new Info(text(exif,ExifInterface.TAG_MODEL),params.toString().trim(),time,coord);
        }
        private static String number(double value) {
            return String.format(Locale.ROOT,"%.2f",value).replaceFirst("\\.?0+$","");
        }
        private static String text(ExifInterface exif,String key) {
            String value=exif.getAttribute(key);
            return value==null ? "" : value.substring(0,Math.min(64,value.length())).replaceAll("\\p{C}","").trim();
        }
    }

    private final EditorActivity host;
    private final Info info;
    private int mode,ratio,padding=12,edge,color,opacity=100,size=72,align;
    private boolean model,parameters,time,location;
    private String custom="";
    private Bitmap graphic;
    private boolean signed,closed,loading;
    private final String[] tabs,edges,alignment,ratios,colors;
    private LinearLayout row;


    static void open(EditorActivity host) { new FrameTools(host).build(); }

    private FrameTools(EditorActivity host) {
        this.host=host;
        host.onClose=()->closed=true;
        info=host.frameInfo;
        model=!info.model.isEmpty();
        parameters=!info.parameters.isEmpty();
        tabs=host.getResources().getStringArray(R.array.frame_tabs);
        edges=host.getResources().getStringArray(R.array.frame_edges);
        alignment=host.getResources().getStringArray(R.array.frame_align);
        colors=host.getResources().getStringArray(R.array.frame_colors);
        ratios=new String[]{host.getString(R.string.frame_original),"1:1","3:4","4:3","2:3","3:2","9:16","16:9","2.39:1"};
    }

    private boolean initial=true;
    private void build() {
        host.panel.removeAllViews();
        scrollRow();
        for(int i=0;i<tabs.length;i++){
            int next=i;
            chip(tabs[i],mode==i,()->{
                if(mode==next)return;
                mode=next;
                color=mode==3 ? 1 : 0;
                int offset=host.panel.getChildAt(0).getScrollX();
                build();
                View tabsView=host.panel.getChildAt(0);
                tabsView.post(()->tabsView.scrollTo(offset,0));
            });
        }
        scrollRow();
        if(mode!=1) {
            for(int i=0;i<ratios.length;i++){
                int next=i;
                chip(ratios[i],ratio==i,()->{ratio=next; refresh();});
            }
        }
        if(mode!=0) {
            chip(host.getString(R.string.frame_text),!custom.isEmpty(),this::editText);
            chip(host.getString(R.string.frame_signature),graphic!=null && signed,
                    ()->FrameSignature.open(host,b->{signed=true;graphic=b;refresh();})).setEnabled(!loading);
            chip(host.getString(R.string.frame_image),graphic!=null && !signed,this::image).setEnabled(!loading);
            chip(edges[edge],false,()->{edge=(edge+1)%4; refresh();});
            chip(alignment[align],false,()->{align=(align+1)%3; refresh();});
            toggle(R.string.frame_model,info.model,model,()->model=!model);
            toggle(R.string.frame_params,info.parameters,parameters,()->parameters=!parameters);
            toggle(R.string.frame_time,info.time,time,()->time=!time);
            toggle(R.string.frame_coords,info.coordinates,location,()->location=!location);
            chip(host.getString(R.string.frame_size),false,()->slider(R.string.frame_size,size,20,v->size=v));
            chip(host.getString(R.string.frame_alpha),false,()->slider(R.string.frame_alpha,opacity,5,v->opacity=v));
        }
        scrollRow();
        if(mode!=1) {
            TextView label=chip(host.getString(R.string.frame_width),false,null);
            PlaybackSeekBar seek=new PlaybackSeekBar(host);
            seek.setContentDescription(label.getText());
            seek.setMax(60);
            seek.setProgress(padding);
            listen(seek,v->{padding=v; update();});
            row.addView(seek,host.dp(144),host.dp(48));
        }
        for(int i=0;i<(mode==1 ? 10 : colors.length);i++) {
            int next=i;
            TextView sample=chip("",color==i,()->{color=next; refresh();});
            sample.setContentDescription(colors[i]);
            GradientDrawable dot=new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL);
            int value=FrameRender.COLORS[i];
            dot.setColor(value);
            if(i>=10 && i<14) dot.setColors(new int[]{value,Color.rgb(Color.red(value)*3/4,Color.green(value)*3/4,Color.blue(value)*3/4)});
            dot.setStroke(host.dp(2),color==i ? 0xffffd34d : 0xff555555);
            sample.setForeground(new android.graphics.drawable.InsetDrawable(dot,host.dp(9)));
        }
        TextView hint=new TextView(host);
        hint.setText(R.string.frame_limit);
        hint.setGravity(Gravity.CENTER);
        hint.setTextSize(12);
        hint.setTextColor(0xffcccccc);
        host.panel.addView(hint,-1,-2);
        if(initial)initial=false;else update();
    }

    private void refresh() {
        int[] offsets=new int[host.panel.getChildCount()];
        for(int i=0;i<offsets.length;i++) offsets[i]=host.panel.getChildAt(i).getScrollX();
        build();
        for(int i=0;i<offsets.length;i++){
            View v=host.panel.getChildAt(i);
            int x=offsets[i];
            v.post(()->v.scrollTo(x,0));
        }
    }

    private void toggle(int id,String value,boolean active,Runnable change) {
        TextView b=chip(host.getString(id),active,()->{change.run();refresh();});
        b.setEnabled(!value.isEmpty());
        if(value.isEmpty()) b.setAlpha(.45f);
    }

    private void update() {
        String title=custom;
        if(model) title=join(title,info.model);
        String detail=parameters ? info.parameters : "";
        if(time) detail=join(detail,info.time);
        if(location) detail=join(detail,info.coordinates);
        if(graphic==null && title.isEmpty() && detail.isEmpty()) title="PicBranch";
        host.preview(new FrameRender(mode,ratio,padding,edge,color,opacity,size,align,title,detail,graphic));
    }

    private static String join(String a,String b) { return a.isEmpty() ? b : a+"   ·   "+b; }

    private void image() {
        if(graphic!=null && !signed){graphic=null;refresh();return;}
        loading=true;
        refresh();
        MarkupImport.pick(host,host.panel,result->{
            loading=false;
            if(closed)return;
            if(result!=null){signed=false;graphic=result;}
            refresh();
        });
    }

    private void editText() {
        EditText text=new EditText(host);
        text.setSingleLine();
        text.setFilters(new InputFilter[]{new InputFilter.LengthFilter(72)});
        text.setText(custom);
        text.setHint("PicBranch");
        new AlertDialog.Builder(host).setTitle(R.string.frame_text).setView(text)
                .setNegativeButton(android.R.string.cancel,null)
                .setPositiveButton(android.R.string.ok,(d,w)->{custom=text.getText().toString().trim(); refresh();}).show();
    }

    private interface Change {void set(int v);}

    private static void listen(PlaybackSeekBar seek,Change change) {
        int[] before={seek.getProgress()};
        seek.bind(()->before[0]=seek.getProgress(),change::set,change::set,()->{
            seek.setProgress(before[0]);
            change.set(before[0]);
        });
    }

    private void slider(int id,int start,int min,Change change) {
        PlaybackSeekBar seek=new PlaybackSeekBar(host);
        seek.setMin(min);
        seek.setMax(100);
        seek.setProgress(start);
        seek.setContentDescription(host.getString(id));
        listen(seek,v->{change.set(v);update();});
        new AlertDialog.Builder(host).setTitle(id).setView(seek)
                .setNegativeButton(android.R.string.cancel,(d,w)->{change.set(start);update();})
                .setOnCancelListener(d->{change.set(start);update();})
                .setPositiveButton(android.R.string.ok,null).show();
    }

    private HorizontalScrollView scrollRow() {
        HorizontalScrollView scroll=new HorizontalScrollView(host);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setFillViewport(true);
        row=new LinearLayout(host);
        row.setGravity(Gravity.CENTER);
        scroll.addView(row);
        host.panel.addView(scroll,-1,-2);
        return scroll;
    }

    private TextView chip(String text,boolean selected,Runnable click) {
        TextView t=new TextView(host);
        t.setText(text);
        t.setTextSize(14);
        t.setTextColor(selected ? 0xffffd34d : Color.WHITE);
        t.setSelected(selected);
        t.setSingleLine();
        t.setMinWidth(host.dp(48));
        t.setMinHeight(host.dp(48));
        t.setGravity(Gravity.CENTER);
        t.setPadding(host.dp(10),0,host.dp(10),0);
        if(click!=null){
            t.setFocusable(true);
            t.setBackgroundResource(android.R.drawable.list_selector_background);
            t.setOnClickListener(v->click.run());
        }
        row.addView(t,-2,-2);
        return t;
    }
}
