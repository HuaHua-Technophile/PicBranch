package dev.picbranch.ui;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;

import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import dev.picbranch.App;
import dev.picbranch.BranchActivity;
import dev.picbranch.R;
import java.util.ArrayList;
import java.util.concurrent.*;
import java.util.function.Consumer;

/** The tool panel is a transaction. Cancel restores its entry point, including redo. */
public final class EditorActivity extends BranchActivity {
    static final int GOLD=0xffffd34d;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final ArrayList<EditorOp> history=new ArrayList<>(),redo=new ArrayList<>();
    private ArrayList<EditorOp> savedRedo;
    private int start;
    private EditorOp draft;
    private final ArrayList<EditorOp> lastGood=new ArrayList<>();
    private volatile int revision;
    private boolean editing,saving,ready;
    private EditorSource source;
    private Bitmap original,shown;
    private ImageView image,comparison;
    private FrameLayout area;
    private LinearLayout header,actions,tabs;
    private String active="";
    private Runnable afterReady;
    java.util.function.BooleanSupplier hasDraft=()->draft!=null;
    private boolean boardUndo,boardRedo;
    private ProgressBar spinner;
    private TextView undo,forward,save;
    private Consumer<Uri> cube;
    private String key,id;
    private boolean background,importing;
    void importing(boolean busy){
        importing=busy;spinner.setVisibility(busy?View.VISIBLE:View.GONE);update();
    }
    @Override protected void onStop(){
        background=true;super.onStop();
    }
    private void verifyAccess() throws java.io.IOException{
        if(!App.get(this).sources().canShowImport(key))throw new java.io.IOException();
        if(key.startsWith("media.") || key.startsWith("local.")){
            try(var input=App.get(this).catalog().open(key,id)){
                if(input.read()==-1)throw new java.io.IOException();
            }
        }
    }
    FrameLayout stage;
    LinearLayout panel;
    Runnable onApply,onClose;
    FrameTools.Info frameInfo=FrameTools.Info.EMPTY;

    int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
    Bitmap current(){return shown;}
    Bitmap thumbnail(){
        float scale=Math.min(1f,128f/Math.max(shown.getWidth(),shown.getHeight()));
        return Bitmap.createScaledBitmap(shown,Math.max(1,Math.round(shown.getWidth()*scale)),
                Math.max(1,Math.round(shown.getHeight()*scale)),true);
    }

    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        key=getIntent().getStringExtra("key");id=getIntent().getStringExtra("id");
        if(key==null || id==null){finish();return;}
        ScrollView tools=new ScrollView(this);
        tools.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        HorizontalScrollView nav=new HorizontalScrollView(this);
        LinearLayout root=new LinearLayout(this){
            @Override protected void onMeasure(int widthSpec,int heightSpec){
                // Keep the natural tool height whenever the preview fits. In short windows
                // scroll the controls between the fixed header and tool tabs.
                var params=tools.getLayoutParams();
                params.height=LayoutParams.WRAP_CONTENT;
                super.onMeasure(widthSpec,heightSpec);
                if(MeasureSpec.getMode(heightSpec)!=MeasureSpec.EXACTLY)return;
                int room=MeasureSpec.getSize(heightSpec)-getPaddingTop()-getPaddingBottom()
                        -header.getMeasuredHeight()-nav.getMeasuredHeight();
                // Split the last few rows of space instead of giving every pixel to controls.
                int limit=Math.max(0,Math.min(room/2,dp(60)));
                limit=Math.max(limit,room-dp(96));
                if(tools.getMeasuredHeight()>limit){
                    params.height=limit;
                    super.onMeasure(widthSpec,heightSpec);
                }
            }
        };
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);
        root.setOnApplyWindowInsetsListener((v,insets)->{
            v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            return insets;
        });
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                |View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        header=row();root.addView(header,-1,-2);
        area=new FrameLayout(this){
            @Override protected void onMeasure(int widthSpec,int heightSpec){
                // The weighted area has its final dimensions before its children are measured.
                // Fit here so a shorter window never displays a frame at the previous height.
                if(MeasureSpec.getMode(widthSpec)==MeasureSpec.EXACTLY
                        && MeasureSpec.getMode(heightSpec)==MeasureSpec.EXACTLY)
                    fitStage(MeasureSpec.getSize(widthSpec),MeasureSpec.getSize(heightSpec));
                super.onMeasure(widthSpec,heightSpec);
            }
        };
        root.addView(area,new LinearLayout.LayoutParams(-1,0,1));
        stage=new FrameLayout(this);
        image=new ImageView(this);
        image.setScaleType(ImageView.ScaleType.FIT_XY);
        stage.addView(image,-1,-1);
        area.addView(stage,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));
        comparison=new ImageView(this);
        comparison.setVisibility(View.GONE);
        area.addView(comparison,-1,-1);
        spinner=new ProgressBar(this);
        area.addView(spinner,new FrameLayout.LayoutParams(dp(36),dp(36),Gravity.CENTER));
        LinearLayout toolRows=new LinearLayout(this);
        toolRows.setOrientation(LinearLayout.VERTICAL);
        tools.addView(toolRows,-1,-2);
        root.addView(tools,-1,-2);
        actions=row();toolRows.addView(actions,-1,-2);
        panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);
        toolRows.addView(panel,-1,-2);
        nav.setHorizontalScrollBarEnabled(false);nav.setFillViewport(true);
        tabs=row();nav.addView(tabs,-2,-2);root.addView(nav,-1,-2);
        setContentView(root);
        worker.execute(()->{
            try {
                EditorSource loaded=EditorSource.open(getApplicationContext(),key,id);
                Bitmap preview=loaded.decode(getApplicationContext(),1440);
                runOnUiThread(()->{
                    if(isDestroyed() || isFinishing())return;
                    source=loaded;frameInfo=source.info;original=preview;
                    comparison.setImageBitmap(original);
                    show(original);mainTools();open("crop",R.string.ed_crop);
                });
            }catch(Exception | OutOfMemoryError e){
                runOnUiThread(()->{if(!isDestroyed()){message(R.string.ed_failed);finish();}});
            }
        });
    }

    @Override protected void onResume(){
        super.onResume();
        if(key!=null && !checkAlbumAccess(App.get(this).catalog(),key))return;
        if(key!=null && key.startsWith("media.") && App.get(this).sources().libraryAccess()
                ==dev.picbranch.source.Sources.LibraryAccess.NONE){finish();return;}
        if(background && key!=null){
            background=false;
            var decor=getWindow().getDecorView();
            decor.setVisibility(View.INVISIBLE);
            restoreAccess(decor);
        }
    }

    private void restoreAccess(View decor){
        worker.execute(()->{
            try{verifyAccess();runOnUiThread(()->decor.setVisibility(View.VISIBLE));}
            catch(Exception denied){runOnUiThread(()->{
                if(!isFinishing() && !isDestroyed())new AlertDialog.Builder(this)
                        .setMessage(R.string.ed_failed).setCancelable(false)
                        .setPositiveButton(R.string.pb_action_retry,(d,i)->restoreAccess(decor))
                        .setNegativeButton(android.R.string.cancel,(d,i)->finish()).show();
            });}
        });
    }

    LinearLayout row(){
        LinearLayout r=new LinearLayout(this);
        r.setGravity(Gravity.CENTER);r.setPadding(dp(4),dp(2),dp(4),dp(2));return r;
    }
    LinearLayout strip(){
        HorizontalScrollView scroller=new HorizontalScrollView(this);
        scroller.setHorizontalScrollBarEnabled(false);scroller.setFillViewport(true);
        LinearLayout r=row();scroller.addView(r,-2,-2);panel.addView(scroller,-1,-2);return r;
    }
    TextView button(LinearLayout row,String name,Runnable run){
        TextView b=new TextView(this);b.setText(name);b.setGravity(Gravity.CENTER);
        b.setTextColor(Color.WHITE);b.setTextSize(14);b.setMinHeight(dp(48));b.setMinWidth(dp(48));
        b.setPadding(dp(10),dp(4),dp(10),dp(4));
        android.util.TypedValue attr=new android.util.TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackground,attr,true);
        b.setBackgroundResource(attr.resourceId);
        b.setFocusable(true);b.setOnClickListener(v->{if(!saving && !importing)run.run();});
        row.addView(b,-2,-2);return b;
    }
    TextView button(LinearLayout row,int name,Runnable run){return button(row,getString(name),run);}
    private void spacer(LinearLayout row){row.addView(new Space(this),new LinearLayout.LayoutParams(0,1,1));}
    private void pill(TextView button,int color,boolean edge){
        android.graphics.drawable.GradientDrawable shape=new android.graphics.drawable.GradientDrawable();
        shape.setCornerRadius(dp(32));shape.setColor(color);
        if(edge)shape.setStroke(Math.max(1,dp(1)),0xff343434);
        button.setBackground(shape);
    }
    private TextView icon(LinearLayout parent,int label,int drawable,Runnable click){
        TextView b=button(parent,"",click);
        b.setContentDescription(getString(label));
        var glyph=getDrawable(drawable).mutate();
        glyph.setBounds(0,0,dp(24),dp(24));
        b.setPadding(dp(12),0,dp(12),0);b.setCompoundDrawables(glyph,null,null,null);
        pill(b,0xff191919,true);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(48),dp(48));
        p.setMargins(dp(2),0,dp(2),0);b.setLayoutParams(p);
        return b;
    }
    private void mainTools(){
        editing=false;active="";start=0;
        header.removeAllViews();actions.removeAllViews();panel.removeAllViews();tabs.removeAllViews();
        header.setPadding(dp(10),dp(8),dp(10),dp(4));
        icon(header,android.R.string.cancel,R.drawable.ic_ed_close,this::onBackPressed);
        undo=icon(header,R.string.ed_undo,R.drawable.ic_ed_undo,()->move(false));
        forward=icon(header,R.string.ed_redo,R.drawable.ic_ed_redo,()->move(true));
        spacer(header);
        save=button(header,R.string.ed_save,this::saveCurrent);
        save.setMaxLines(1);save.setEllipsize(android.text.TextUtils.TruncateAt.END);
        save.setMaxWidth(dp(100));save.setMinWidth(dp(64));save.setTextColor(Color.BLACK);
        pill(save,GOLD,false);
        icon(header,R.string.pb_action_more,R.drawable.ic_ed_more,this::more);
        TextView compare=icon(actions,R.string.ed_compare,R.drawable.ic_ed_compare,()->compare(comparison.getVisibility()!=View.VISIBLE));
        compare.setOnTouchListener((v,e)->{
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN)compare(true);
            if(e.getActionMasked()==MotionEvent.ACTION_CANCEL || e.getActionMasked()==MotionEvent.ACTION_UP)compare(false);
            return true;
        });
        spacer(actions);
        tool(tabs,R.string.ed_crop,"crop",R.drawable.ic_ed_crop);
        tool(tabs,R.string.ed_adjust,"adjust",R.drawable.ic_ed_adjust);
        tool(tabs,R.string.ed_filter,"filters",R.drawable.ic_ed_filter);
        tool(tabs,R.string.ed_watermark,"frame",R.drawable.ic_ed_frame);
        tool(tabs,R.string.ed_mark,"mark",R.drawable.ic_selection_edit);
        update();
    }
    private void saveCurrent(){
        if(editing){
            afterReady=()->{if(!history.isEmpty())exportOptions();};
            close(true);
        }else exportOptions();
    }
    private void more(){
        if(shown==null || saving)return;
        new AlertDialog.Builder(this).setTitle(source.width+" × "+source.height+" px")
                .setItems(new String[]{getString(R.string.ed_copy),getString(R.string.ed_reset)},(dialog,index)->{
                    if(index==0){if(save.isEnabled())saveCurrent();else exportOptions();}
                    else {
                        if(editing)close(false);
                        redo.clear();
                        while(!history.isEmpty())redo.add(history.remove(history.size()-1));
                        render();
                    }
                }).show();
    }
    private void tool(LinearLayout row,int name,String tool,int icon){
        TextView b=button(row,name,()->open(tool,name));
        b.setTag(tool);
        var drawable=getDrawable(icon).mutate();drawable.setTint(0xffb5b5b5);
        drawable.setBounds(0,0,dp(23),dp(23));b.setCompoundDrawables(null,drawable,null,null);
        b.setCompoundDrawablePadding(dp(5));b.setMinWidth(dp(66));b.setMinHeight(dp(56));
        b.setTextSize(12);b.setTextColor(0xffb5b5b5);
    }
    private void highlight(String selected){
        for(int i=0;i<tabs.getChildCount();i++){
            TextView item=(TextView)tabs.getChildAt(i);
            boolean picked=selected.equals(item.getTag());
            int tint=picked?Color.WHITE:0xff999999;
            item.setSelected(picked);item.setTextColor(tint);
            item.getCompoundDrawables()[1].setTint(tint);
            pill(item,picked?0xff262626:Color.TRANSPARENT,false);
            if(picked)item.post(()->item.requestRectangleOnScreen(new android.graphics.Rect(0,0,item.getWidth(),item.getHeight())));
        }
    }
    void boardControls(Runnable undoAction,Runnable redoAction,boolean canUndo,boolean canRedo){
        boardUndo=canUndo;boardRedo=canRedo;
        undo.setOnClickListener(v->undoAction.run());
        forward.setOnClickListener(v->redoAction.run());
        update();
    }
    private void compare(boolean pressed){
        comparison.setVisibility(pressed?View.VISIBLE:View.GONE);
        stage.setVisibility(pressed?View.INVISIBLE:View.VISIBLE);
    }
    private void open(String tool,int name){
        if(saving || importing)return;if(active.equals(tool)){afterReady=null;return;}
        if(!ready){afterReady=()->open(tool,name);return;}
        if(editing){
            afterReady=()->open(tool,name);
            close(true);
            return;
        }
        active=tool;
        if(tool.equals("mark")){
            highlight(tool);
            panel.removeAllViews();
            LinearLayout marks=strip();
            button(marks,"‹",this::mainTools).setContentDescription(getString(android.R.string.cancel));
            String[] types={"draw","mosaic","text","sticker","watermark"};
            int[] labels={R.string.ed_draw,R.string.ed_mosaic,R.string.ed_text,R.string.ed_sticker,R.string.ed_watermark};
            for(int i=0;i<types.length;i++){int k=i;button(marks,labels[i],()->open(types[k],labels[k]));}
            return;
        }
        compare(false);editing=true;start=history.size();savedRedo=new ArrayList<>(redo);redo.clear();
        panel.removeAllViews();
        highlight(switch(tool){case "draw","mosaic","text","sticker","watermark"->"mark";default->tool;});
        TextView apply=icon(actions,android.R.string.ok,R.drawable.ic_ed_ok,()->close(true));
        apply.getCompoundDrawables()[0].setTint(GOLD);
        update();
        switch(tool){
            case "crop" -> CropTools.open(this);
            case "filters","adjust" -> ToneTools.open(this,tool.equals("filters"));
            case "frame" -> FrameTools.open(this);
            default -> MarkupTools.open(this,tool);
        }
    }
    private void close(boolean apply){
        if(apply){
            if(onApply!=null)onApply.run();
            else if(draft!=null)commit(draft);
        }else history.subList(start,history.size()).clear();
        if(history.size()==start){redo.clear();redo.addAll(savedRedo);}
        if(onClose!=null)onClose.run();
        onApply=null;onClose=null;draft=null;savedRedo=null;boardUndo=false;boardRedo=false;hasDraft=()->draft!=null;
        stage.removeViews(1,stage.getChildCount()-1);
        compare(false);mainTools();render();
    }
    boolean historySinceOpen(){return history.size()>start;}
    void resetTool(){history.subList(start,history.size()).clear();redo.clear();draft=null;render();}
    void preview(EditorOp op){draft=op;render();}
    void commit(EditorOp op){
        if(op==null)return;
        draft=null;history.add(op);redo.clear();render();
    }
    void moveCommitted(boolean next){move(next);}
    boolean hasRedo(){return !redo.isEmpty();}
    void clearRedo(){redo.clear();}
    private void move(boolean next){
        if(next && !redo.isEmpty())history.add(redo.remove(redo.size()-1));
        else if(!next && history.size()>start)redo.add(history.remove(history.size()-1));
        render();
    }
    void update(){
        if(save==null)return;
        enable(save,ready && !saving && !importing && (!history.isEmpty() || hasDraft.getAsBoolean() || boardUndo && !active.equals("crop")));
        enable(undo,(history.size()>start || boardUndo) && !saving);
        enable(forward,(!redo.isEmpty() || boardRedo) && !saving);
    }
    private static void enable(View v,boolean enabled){v.setEnabled(enabled);v.setAlpha(enabled?1:.34f);}
    private void render(){
        int request=++revision;ready=false;update();
        var ops=new ArrayList<>(history);
        if(draft!=null)ops.add(draft);
        if(ops.isEmpty()){show(original);return;}
        Bitmap base=original;
        worker.execute(()->{
            if(request!=revision)return;
            try{
                Bitmap out=EditorSource.render(base.copy(Bitmap.Config.ARGB_8888,true),ops);
                runOnUiThread(()->{if(request==revision)show(out);else out.recycle();});
            }catch(Exception | OutOfMemoryError e){
                runOnUiThread(()->{if(request==revision){
                    afterReady=null;message(R.string.ed_failed);
                    if(onClose!=null)onClose.run();
                    onApply=null;onClose=null;draft=null;savedRedo=null;
                    boardUndo=false;boardRedo=false;hasDraft=()->draft!=null;
                    stage.removeViews(1,stage.getChildCount()-1);
                    history.clear();history.addAll(lastGood);redo.clear();
                    mainTools();show(lastGoodImage==null?original:lastGoodImage);
                }});
            }
        });
    }
    private Bitmap lastGoodImage;
    private void show(Bitmap bitmap){
        if(!editing && draft==null){
            lastGood.clear();lastGood.addAll(history);lastGoodImage=bitmap;
        }
        shown=bitmap;image.setImageBitmap(bitmap);area.requestLayout();
        ready=true;spinner.setVisibility(View.GONE);update();
        Runnable task=afterReady;afterReady=null;
        if(task!=null)task.run();
    }
    private void fitStage(int width,int height){
        if(shown==null)return;
        float s=Math.min((float)(width-dp(44))/shown.getWidth(),(float)(height-dp(12))/shown.getHeight());
        var params=stage.getLayoutParams();
        params.width=Math.max(1,Math.round(shown.getWidth()*s));
        params.height=Math.max(1,Math.round(shown.getHeight()*s));
    }
    private void message(int res){Toast.makeText(this,res,Toast.LENGTH_LONG).show();}
    void pickCube(Consumer<Uri> result){pickDocument("*/*",result);}
    void pickDocument(String mime,Consumer<Uri> result){
        cube=result;
        try {startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType(mime).addCategory(Intent.CATEGORY_OPENABLE),17);}
        catch(android.content.ActivityNotFoundException e){cube=null;result.accept(null);}
    }
    @Override protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if(code==17 && cube!=null){
            var callback=cube;cube=null;callback.accept(result==RESULT_OK && data!=null?data.getData():null);
        }
    }
    @Override public void onBackPressed(){
        if(saving)return;
        if(importing)importing(false);afterReady=null;if(editing){close(false);return;}if(active.equals("mark")){mainTools();return;}
        if(history.isEmpty()){finish();return;}
        new AlertDialog.Builder(this).setMessage(R.string.ed_discard).setNegativeButton(android.R.string.cancel,null)
                .setPositiveButton(android.R.string.ok,(d,i)->finish()).show();
    }
    @Override protected void onDestroy(){
        revision++;worker.shutdownNow();
        if(onClose!=null)onClose.run();
        super.onDestroy();
    }
    private static final class Counter extends java.io.OutputStream {
        long size;
        @Override public void write(int b){size++;}
        @Override public void write(byte[] b,int offset,int length){size+=length;}
    }
    private void exportOptions(){
        if(!ready || saving)return;
        if(Build.VERSION.SDK_INT<29 && checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                !=PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE},18);return;
        }
        LinearLayout options=new LinearLayout(this);options.setOrientation(LinearLayout.VERTICAL);
        options.setPadding(dp(20),dp(8),dp(20),0);
        Spinner format=new Spinner(this),size=new Spinner(this);
        format.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,
                new String[]{"JPEG · 100%","JPEG · 90%","JPEG · 75%","PNG"}));
        format.setSelection(shown.hasAlpha()?3:1);
        options.addView(format,-1,dp(52));
        int edge=Math.max(source.width,source.height);
        ArrayList<Integer> edges=new ArrayList<>();ArrayList<String> sizes=new ArrayList<>();
        for(int n:new int[]{edge,4096,2560,1920,1280,720}){
            if(n>edge || edges.contains(n) || (double)source.width*source.height*n/edge*n/edge>32_000_000)continue;
            edges.add(n);sizes.add(n==edge?getString(R.string.ed_original):n+" px");
        }
        size.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,sizes));
        options.addView(size,-1,dp(52));
        TextView estimate=new TextView(this);options.addView(estimate,-1,-2);
        AdapterView.OnItemSelectedListener changes=new AdapterView.OnItemSelectedListener(){
            @Override public void onNothingSelected(AdapterView<?> parent){}
            @Override public void onItemSelected(AdapterView<?> parent,View view,int position,long item){
                int n=edges.get(size.getSelectedItemPosition());
                float scale=(float)n/edge;
                android.util.Size dimensions=new android.util.Size(Math.max(1,Math.round(source.width*scale)),
                        Math.max(1,Math.round(source.height*scale)));
                for(EditorOp step:history)dimensions=step.outputSize(dimensions);
                int w=dimensions.getWidth(),h=dimensions.getHeight();
                double areaRatio=(double)w*h/shown.getWidth()/shown.getHeight();
                estimate.setText("≈ "+w+" × "+h+" px");
                int fmt=format.getSelectedItemPosition();
                Bitmap sample=shown;
                worker.execute(()->{
                    try{
                        var bytes=new Counter();
                        if(sample.compress(fmt==3?Bitmap.CompressFormat.PNG:Bitmap.CompressFormat.JPEG,quality(fmt),bytes)){
                            String value=android.text.format.Formatter.formatShortFileSize(getApplicationContext(),
                                    (long)(bytes.size*areaRatio));
                            runOnUiThread(()->{if(!isDestroyed() && estimate.isAttachedToWindow())
                                estimate.setText("≈ "+w+" × "+h+" px · "+value);});
                        }
                    }catch(RuntimeException | OutOfMemoryError ignored){ /* Size estimate is optional. */ }
                });
            }
        };
        format.setOnItemSelectedListener(changes);size.setOnItemSelectedListener(changes);
        new AlertDialog.Builder(this).setTitle(R.string.ed_copy).setView(options)
            .setMessage(R.string.ed_notice).setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(R.string.ed_save,(d,i)->export(edges.get(size.getSelectedItemPosition()),format.getSelectedItemPosition())).show();
    }
    private static int quality(int fmt){return fmt==1?90:fmt==2?75:100;}
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] grants){
        super.onRequestPermissionsResult(code,permissions,grants);
        if(code==18 && grants.length>0 && grants[0]==PackageManager.PERMISSION_GRANTED)exportOptions();
    }
    private void export(int edge,int format){
        if(saving)return;
        saving=true;spinner.setVisibility(View.VISIBLE);update();
        var steps=new ArrayList<>(history);
        worker.execute(()->{
            try {
                Bitmap output=EditorSource.render(source.decode(getApplicationContext(),edge),steps);
                try {verifyAccess();EditorExport.publish(getApplicationContext(),output,format==3,quality(format));}
                finally {output.recycle();}
                runOnUiThread(()->{if(!isDestroyed()){message(R.string.ed_done);setResult(RESULT_OK);finish();}});
            }catch(Exception | OutOfMemoryError e){
                runOnUiThread(()->{if(!isDestroyed()){
                    saving=false;spinner.setVisibility(View.GONE);update();message(R.string.ed_failed);
                }});
            }
        });
    }
}
