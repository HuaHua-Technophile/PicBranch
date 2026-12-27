package dev.picbranch.ui;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import dev.picbranch.R;
import dev.picbranch.ui.EditorExport.Choice;
import dev.picbranch.ui.EditorExport.Format;
import dev.picbranch.ui.EditorExport.Options;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** Choices live only for this copy. Size labels describe the rendered image after all edits. */
final class EditorExportOptions {
    private final EditorActivity host;
    private final Bitmap preview;
    private final EditorSource source;
    private final List<EditorOp> steps;
    private final ExecutorService worker;
    private final LinearLayout body;
    private final TextView estimate;
    private final LinearLayout jpeg;
    private final LinearLayout sizes;
    private Format format;
    private int quality=90,background=Color.WHITE;
    private Choice choice;
    private final HashMap<Encoding,Double> samples=new HashMap<>();
    private Encoding requested;
    private volatile int revision;
    private record Encoding(Format format,int quality,int background){}

    EditorExportOptions(EditorActivity host,EditorSource source,Bitmap preview,List<EditorOp> steps,
                        ExecutorService worker,Consumer<Options> save){
        this.host=host;
        this.source=source;
        this.preview=preview;
        this.steps=List.copyOf(steps);
        this.worker=worker;
        body=column();
        body.setPadding(host.dp(20),host.dp(8),host.dp(20),0);
        TextView notice=new TextView(host);
        notice.setText(R.string.ed_notice);
        body.addView(notice,-1,-2);
        format=preview.hasAlpha()?Format.PNG:Format.JPEG;
        String[] formats=Build.VERSION.SDK_INT>=30?
                new String[]{"JPEG","PNG",host.getString(R.string.ed_export_webp)}:new String[]{"JPEG","PNG"};
        row(body,R.string.ed_export_format,formats,format.ordinal(),n->{
            format=Format.values()[n];
            refreshSizes();
        });
        jpeg=column();
        body.addView(jpeg,-1,-2);
        int[] levels={75,90,95,100};
        row(jpeg,R.string.ed_export_quality,new String[]{"75%","90%","95%","100%"},1,n->{
            quality=levels[n];refreshEstimate();
        });
        if(preview.hasAlpha())row(jpeg,R.string.ed_export_background,
                new String[]{host.getString(R.string.ed_export_white),host.getString(R.string.ed_export_black)},0,n->{
                    background=n==0?Color.WHITE:Color.BLACK;refreshEstimate();
                });
        sizes=column();
        body.addView(sizes,-1,-2);
        estimate=new TextView(host);
        estimate.setTextSize(15);
        estimate.setPadding(0,host.dp(8),0,host.dp(6));
        body.addView(estimate,-1,-2);
        ScrollView scroller=new ScrollView(host);
        scroller.addView(body,-1,-2);
        AlertDialog dialog=new AlertDialog.Builder(host).setTitle(R.string.ed_copy)
                .setView(scroller)
                .setNegativeButton(R.string.pb_action_cancel,null)
                .setPositiveButton(R.string.ed_save,(d,i)->save.accept(options())).create();
        dialog.setOnDismissListener(d->revision++);
        refreshSizes();
        dialog.show();
    }

    private LinearLayout column(){
        LinearLayout layout=new LinearLayout(host);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private void row(LinearLayout parent,int label,String[] values,int current,IntConsumer choose){
        TextView title=new TextView(host);
        title.setText(label);title.setTextSize(14);
        title.setPadding(0,host.dp(6),0,0);
        parent.addView(title,-1,-2);
        HorizontalScrollView scroll=new HorizontalScrollView(host);
        RadioGroup group=new RadioGroup(host);
        group.setOrientation(LinearLayout.HORIZONTAL);
        for(int i=0;i<values.length;i++){
            RadioButton option=new RadioButton(host);
            option.setId(View.generateViewId());
            option.setSingleLine(true);option.setTextSize(14);
            option.setGravity(Gravity.CENTER_VERTICAL);
            option.setText(values[i]);option.setMinHeight(host.dp(48));
            option.setPaddingRelative(0,0,host.dp(9),0);
            group.addView(option,-2,-2);
            if(i==current)group.check(option.getId());
        }
        group.setOnCheckedChangeListener((g,id)->{
            View checked=g.findViewById(id);
            if(checked!=null)choose.accept(g.indexOfChild(checked));
        });
        scroll.addView(group,-2,-2);
        parent.addView(scroll,-1,-2);
    }

    private void refreshSizes(){
        jpeg.setVisibility(format==Format.JPEG?View.VISIBLE:View.GONE);
        var choices=EditorExport.sizes(source.width,source.height,steps,format);
        int selected=0;
        String[] labels=new String[choices.size()];
        for(int i=0;i<choices.size();i++){
            Choice size=choices.get(i);
            if(choice!=null && size.edge()==choice.edge())selected=i;
            labels[i]=i==0?host.getString(size.edge()==Math.max(source.width,source.height)
                    ?R.string.ed_export_full:R.string.ed_export_max):dimensions(size);
        }
        choice=choices.get(selected);
        sizes.removeAllViews();
        row(sizes,R.string.ed_export_size,labels,selected,n->{choice=choices.get(n);refreshEstimate();});
        refreshEstimate();
    }

    private static String dimensions(Choice size){
        return size.result().getWidth()+" × "+size.result().getHeight()+" px";
    }

    private Options options(){
        return new Options(format,format==Format.JPEG?quality:format==Format.PNG?100:70,background,choice.edge());
    }

    private void refreshEstimate(){
        Options options=options();
        Encoding encoding=new Encoding(format,options.quality(),format==Format.JPEG?background:0);
        Double bytes=samples.get(encoding);
        String size=dimensions(choice);
        estimate.setText(bytes==null?size:size+"  ·  ≈ "+android.text.format.Formatter.formatShortFileSize(host,
                Math.round(bytes*(double)choice.result().getWidth()*choice.result().getHeight())));
        if(encoding.equals(requested))return;
        requested=encoding;
        int token=++revision;
        if(bytes!=null)return;
        worker.execute(()->{
            if(token!=revision)return;
            try{
                double amount=measure(preview,options);
                host.runOnUiThread(()->{
                    if(token!=revision || host.isDestroyed() || host.isFinishing())return;
                    samples.put(encoding,amount);
                    refreshEstimate();
                });
            }catch(Exception | OutOfMemoryError ignored){/* The pixel size remains available. */}
        });
    }

    private static final class Counter extends OutputStream {
        long size;
        @Override public void write(int b){size++;}
        @Override public void write(byte[] b,int offset,int length){size+=length;}
    }

    private static double measure(Bitmap preview,Options options)throws java.io.IOException{
        int w=preview.getWidth(),h=preview.getHeight();
        var size=EditorSource.dimensions(w,h,640);
        Bitmap sample=Bitmap.createScaledBitmap(preview,size.getWidth(),size.getHeight(),true);
        try{
            if(sample.hasAlpha() && options.format()==Format.JPEG){
                if(sample==preview || !sample.isMutable()){
                    Bitmap copy=sample.copy(Bitmap.Config.ARGB_8888,true);
                    if(copy==null)throw new java.io.IOException();
                    if(sample!=preview)sample.recycle();
                    sample=copy;
                }
                EditorExport.flattenOwned(sample,options);
            }
            Counter bytes=new Counter();
            if(!sample.compress(options.format().encoder(),options.quality(),bytes))throw new java.io.IOException();
            return (double)bytes.size/sample.getWidth()/sample.getHeight();
        }finally{if(sample!=preview)sample.recycle();}
    }
}
