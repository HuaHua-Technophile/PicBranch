package dev.picbranch.ui;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import dev.picbranch.R;
import java.io.*;
import java.util.*;

/** A panel owns mutable controls. Only immutable snapshots reach the renderer. */
final class ToneTools {
    private static final int GOLD=0xffffbb00;
    private static final int LIGHT=0, EXP=1, BRIGHT=2, CONTRAST=3, HIGH=4, LOW=5, WHITE=6, BLACK=7,
            TEMP=8, TINT=9, SAT=10, VIB=11, SHARP=12, CLARITY=13, FADE=14, VIGNETTE=15,
            GRAIN=16, SIZE=17, ROUGH=18, GLINT=19, LUMA=20, CHROMA=21, DISP=22, SHIFT=23,
            ANGLE=24, HI_HUE=25, HI_SAT=26, LO_HUE=27, LO_SAT=28, HSL=29, MIX=53;
    private static final int[] START={LIGHT,TEMP,SAT,SHARP,FADE,GRAIN,LUMA,DISP,HI_HUE,HSL,MIX};
    private static final int[] SWATCH={0xffff4545,0xffff9132,0xffffd900,0xff4ac967,
            0xff12cdcd,0xff337aff,0xffa563ff,0xffff50cd};
    private static final int[] CURVE_COLORS={-1,SWATCH[0],SWATCH[3],SWATCH[5]};
    private final EditorActivity host;
    private final boolean filters;
    private final int[] value=new int[MIX+1];
    private final int[][] anchors=new int[4][256];
    private final String[] labels,groups;
    private final LinearLayout tabs,row,slider;
    private final PlaybackSeekBar bar;
    private final TextView number;
    private int current,group,channel,band,selected=-1;
    private Curve graph;
    private LinearLayout swatches;
    private static final java.util.concurrent.ExecutorService library=java.util.concurrent.Executors.newSingleThreadExecutor();
    private static final java.util.concurrent.ExecutorService thumbnails=java.util.concurrent.Executors.newSingleThreadExecutor();
    private volatile int generation;
    private boolean busy=true;
    private final SharedPreferences favorites;
    private final Map<String,Cube> cubes=new LinkedHashMap<>();
    private String custom;
    private final Bitmap thumb;
    private final int[] autoLight;

    static void open(EditorActivity host,boolean filters) { new ToneTools(host,filters); }

    private ToneTools(EditorActivity host,boolean filters){
        this.host=host;
        this.filters=filters;
        host.panel.setBackgroundColor(0xff000000);
        Bitmap sample=host.thumbnail();
        thumb=filters?sample:null;
        if(filters)autoLight=null;
        else{
            // Freeze the adjustment before the first preview. Replaying it must not
            // remeasure a different histogram at export resolution.
            int w=sample.getWidth(),h=sample.getHeight();
            int[] pixels=new int[w*h];
            sample.getPixels(pixels,0,w,0,0,w,h);
            autoLight=ToneAutoLight.curve(pixels);
            if(sample!=host.current())sample.recycle();
        }
        favorites=host.getSharedPreferences("photo.filters",0);
        labels=host.getResources().getStringArray(R.array.tone_labels);
        groups=host.getResources().getStringArray(filters?R.array.tone_filters:R.array.tone_groups);
        value[MIX]=filters?100:0;
        for(int[] a:anchors) resetCurve(a);
        slider=new LinearLayout(host);
        slider.setGravity(Gravity.CENTER_VERTICAL);
        bar=new PlaybackSeekBar(host);
        bar.setProgressDrawable(new Ticks());
        bar.setSplitTrack(false);
        GradientDrawable pointer=rounded(GOLD,1);
        pointer.setSize(host.dp(2),host.dp(24));
        bar.setThumb(pointer);
        bar.setThumbTintList(android.content.res.ColorStateList.valueOf(GOLD));
        bar.setThumbOffset(host.dp(1));
        bar.setPadding(host.dp(18),0,host.dp(12),0);
        slider.addView(bar,new LinearLayout.LayoutParams(0,host.dp(48),1));
        number=new TextView(host);
        number.setTextColor(GOLD);
        number.setMinWidth(host.dp(48));
        slider.addView(number);
        host.panel.addView(slider);
        int[] before={0};
        bar.bind(()->before[0]=value[current],this::change,this::change,()->{
            change(before[0]);
            sync();
        });
        row=strip();
        tabs=strip();
        for(int i=0;i<groups.length;i++){
            int index=i;
            button(tabs,groups[i],()->show(index));
        }
        show(filters?2:0);
        host.onClose=()->generation++;
        if(filters) loadCubes();
    }

    private LinearLayout strip(){
        HorizontalScrollView scroll=new HorizontalScrollView(host);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout line=new LinearLayout(host);
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.setPadding(host.dp(8),0,host.dp(8),0);
        scroll.addView(line);
        host.panel.addView(scroll);
        return line;
    }

    private final class Ticks extends Drawable {
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        Ticks(){
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(host.dp(1));
        }
        @Override public void draw(Canvas canvas){
            android.graphics.Rect r=getBounds();
            int n=Math.max(2,r.width()/host.dp(10));
            float mid=r.exactCenterY();
            for(int i=0;i<=n;i++){
                float x=r.left+i*r.width()/(float)n;
                paint.setColor(Math.min(i,n-i)<2?0xff555555:0xff999999);
                canvas.drawLine(x,mid-host.dp(5),x,mid+host.dp(5),paint);
            }
        }
        @Override public void setAlpha(int alpha){}
        @Override public void setColorFilter(android.graphics.ColorFilter filter){}
        @Override public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}
    }

    private GradientDrawable rounded(int color,int radius){
        GradientDrawable d=new GradientDrawable();
        d.setColor(color);d.setCornerRadius(host.dp(radius));
        return d;
    }

    private Drawable card(boolean tool){
        int radius=tool?12:24;
        StateListDrawable states=new StateListDrawable();
        GradientDrawable edge=rounded(0x00000000,radius+5);
        edge.setStroke(host.dp(2),GOLD);
        Drawable fill=new InsetDrawable(rounded(0xff262626,radius),host.dp(5));
        states.addState(new int[]{android.R.attr.state_pressed},new InsetDrawable(rounded(0xff444444,radius),host.dp(5)));
        states.addState(new int[]{android.R.attr.state_selected},new LayerDrawable(new Drawable[]{edge,fill}));
        states.addState(new int[]{android.R.attr.state_focused},new InsetDrawable(rounded(0xff555555,radius),host.dp(5)));
        states.addState(new int[0],tool?new InsetDrawable(rounded(0xff262626,radius),host.dp(5))
                :new android.graphics.drawable.ColorDrawable(0));
        return states;
    }

    private Drawable glyph(int id){
        int size=host.dp(24);
        Bitmap bitmap=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(bitmap);
        c.scale(size/24f,size/24f);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(1.7f);
        p.setColor(0xfff3f3f3);
        switch(id){
            case MIX -> {
                c.drawLine(3,21,15,9,p);
                c.drawLine(4,5,10,5,p);c.drawLine(7,2,7,8,p);
                c.drawLine(15,16,21,16,p);c.drawLine(18,13,18,19,p);
                c.drawLine(17,4,21,4,p);c.drawLine(19,2,19,6,p);
            }
            case LIGHT,BRIGHT,HIGH,LOW,WHITE,BLACK,CONTRAST -> {
                float radius=id==BRIGHT||id==LIGHT?5:10;
                c.drawCircle(12,12,radius,p);
                if(radius==5)for(int i=0;i<8;i++){
                    c.drawLine(12,1,12,3,p);c.rotate(45,12,12);
                }
                if(id!=BRIGHT){
                    p.setStyle(Paint.Style.FILL);
                    int angle=id==HIGH?180:id==LOW?0:90;
                    c.drawArc(12-radius,12-radius,12+radius,12+radius,angle,id==BLACK?360:id==WHITE?0:180,true,p);
                }
            }
            case EXP -> {
                c.drawRoundRect(2,2,22,22,4,4,p);
                c.drawLine(4,20,20,4,p);
                c.drawLine(6,8,10,8,p);c.drawLine(8,6,8,10,p);
                c.drawLine(14,16,18,16,p);
            }
            case TEMP -> {
                c.drawRoundRect(9,2,15,16,3,3,p);
                c.drawCircle(12,18,4,p);c.drawLine(12,8,12,18,p);
                c.drawLine(18,6,21,6,p);c.drawLine(18,11,20,11,p);
            }
            case SHARP,CLARITY,VIB -> {
                android.graphics.Path triangle=new android.graphics.Path();
                triangle.moveTo(12,2);triangle.lineTo(2,21);triangle.lineTo(22,21);triangle.close();
                c.drawPath(triangle,p);
                if(id==CLARITY)c.drawLine(12,3,12,20,p);
                if(id==VIB)c.drawCircle(12,15,3,p);
            }
            case GRAIN,SIZE,ROUGH,GLINT,LUMA,CHROMA -> {
                for(int i=0;i<4;i++)for(int j=0;j<4;j++){
                    p.setStrokeWidth(.8f+(i*3+j*5+id)%4);
                    c.drawPoint(3+6*i,3+6*j,p);
                }
            }
            case VIGNETTE,FADE -> {
                c.drawRoundRect(2,3,22,21,4,4,p);
                if(id==VIGNETTE)c.drawCircle(12,12,6,p);
                else for(int x=6;x<21;x+=4)c.drawLine(x,8,x,16,p);
            }
            default -> {
                for(int i=0;i<3;i++){
                    p.setColor(SWATCH[(id+2*i)%8]);
                    c.drawCircle(12,7.5f,5.5f,p);c.rotate(120,12,12);
                }
            }
        }
        BitmapDrawable icon=new BitmapDrawable(host.getResources(),bitmap);
        icon.setBounds(0,0,size,size);
        return icon;
    }

    private Button button(LinearLayout parent,String label,Runnable action){
        Button b=new Button(host,null,android.R.attr.borderlessButtonStyle);
        boolean tool=parent==row;
        b.setBackground(card(tool));
        b.setStateListAnimator(null);
        b.setText(label);
        b.setAllCaps(false);
        b.setSingleLine();
        b.setTextSize(tool?12:13);
        int width=host.dp(tool?90:48);
        b.setMinWidth(width);
        b.setMinimumWidth(width);
        b.setMinHeight(host.dp(tool?72:48));
        b.setCompoundDrawablePadding(host.dp(4));
        int side=host.dp(parent==swatches?6:13);
        int vertical=host.dp(tool?9:5);
        b.setPadding(side,vertical,side,vertical);
        b.setTextColor(-1);
        b.setOnClickListener(v->action.run());
        parent.addView(b);
        return b;
    }

    private static void mark(LinearLayout line,Object tag){
        for(int i=0;i<line.getChildCount();i++){
            Button b=(Button)line.getChildAt(i);
            boolean active=tag.equals(b.getTag());
            b.setSelected(active);
            b.setTextColor(active?0xfff8f8f8:0xffcccccc);
        }
    }

    private void show(int index){
        generation++;
        group=index;
        for(int i=0;i<tabs.getChildCount();i++) tabs.getChildAt(i).setTag(i);
        mark(tabs,index);
        row.removeAllViews();
        ((View)row.getParent()).scrollTo(0,0);
        if(graph!=null){host.panel.removeView(graph);graph=null;}
        if(swatches!=null){host.panel.removeView((View)swatches.getParent());swatches=null;}
        slider.setVisibility(View.VISIBLE);
        if(filters){ presets(); return; }
        if(index==START.length-1){
            slider.setVisibility(View.GONE);
            graph=new Curve();
            host.panel.addView(graph,0,new LinearLayout.LayoutParams(-1,host.dp(125)));
            for(int i=0;i<4;i++){
                int c=i;
                button(row,new String[]{"RGB","R","G","B"}[i],()->{
                    channel=c; graph.invalidate();mark(row,c);
                }).setTag(i);
            }
            mark(row,channel);
            button(row,"X / Y",this::pointDialog);
            button(row,labels[35],()->{resetCurve(anchors[channel]);graph.invalidate();render();});
            return;
        }
        int start=START[index],end=START[index+1];
        if(start==LIGHT){
            Button auto=button(row,host.getString(R.string.ed_auto_light),()->{
                boolean turnOff=current==MIX && value[MIX]>0;
                select(MIX);
                if(turnOff || value[MIX]==0){change(turnOff?0:100);sync();}
            });
            auto.setTag(MIX);
            auto.setCompoundDrawables(null,glyph(MIX),null,null);
        }
        if(start==HSL){
            swatches=strip();
            View wrap=(View)swatches.getParent();
            host.panel.removeView(wrap);
            host.panel.addView(wrap,1);
            start+=band*3;
            end=start+3;
            for(int i=0;i<8;i++){
                int which=i;
                Button b=button(swatches,"●",()->{band=which;select(HSL+band*3+(current-HSL)%3);});
                b.setTextSize(22);
                b.setContentDescription(labels[36+i]);
                b.setTag(-i-1);
            }
        }
        for(int i=start;i<end;i++){
            int id=i<HSL?i:HSL+i-start;
            Button b=button(row,labels[id],()->select(id<HSL?id:id+band*3));
            b.setTag(id);
            b.setCompoundDrawables(null,glyph(id),null,null);
        }
        button(row,labels[35],()->{
            Arrays.fill(value,START[group],START[group+1],0);
            if(START[group]==LIGHT)value[MIX]=0;
            sync();render();
        });
        select(start);
    }

    private void select(int id){
        current=id;
        if(!filters)mark(row,id<HSL||id==MIX?id:id-band*3);
        if(id>=HSL&&id<MIX){
            for(int i=0;i<8;i++){
                Button b=(Button)swatches.getChildAt(i);
                b.setSelected(i==band);
                b.setText(i==band?"◉":"●");
                b.setTextColor(SWATCH[i]);
            }
        }
        boolean angle=id==ANGLE||id==HI_HUE||id==LO_HUE;
        bar.setMin((id<SHARP || id==CLARITY || id==VIGNETTE || id>=HSL&&id<MIX)?-100:0);
        bar.setMax(angle?360:100);
        bar.setContentDescription(id==MIX&&!filters?host.getString(R.string.ed_auto_light):
                labels[id==MIX?32:id<HSL?id:id-band*3]);
        sync();
    }

    private void sync(){
        bar.setProgress(value[current]);
        number.setText(Integer.toString(value[current]));
    }

    private void change(int n){
        if(n==value[current])return;
        value[current]=n;
        number.setText(Integer.toString(n));
        render();
    }

    private void render(){
        if(filters){
            Cube cube=cubes.get(custom);
            int amount=value[MIX];
            host.preview(amount==0?null:cube!=null?input->cube.apply(input,amount)
                    :selected<0?null:profile(selected,amount));
            return;
        }
        boolean changed=value[MIX]!=0;
        for(int i=0;i<MIX;i++)changed|=value[i]!=0;
        for(int[] curve:anchors) for(int i=0;i<256;i++)changed|=curve[i]>=0&&curve[i]!=i;
        host.preview(changed?new Recipe(value,anchors,autoLight,value[MIX]):null);
    }

    static void resetCurve(int[] a){
        Arrays.fill(a,-1);a[0]=0;a[255]=255;
    }

    static int[] lut(int[] a){
        int[] out=new int[256];
        int left=0;
        for(int i=1;i<256;i++)if(a[i]>=0){
            for(int x=left;x<=i;x++)out[x]=Math.round(a[left]+(a[i]-a[left])*(x-left)/(float)(i-left));
            left=i;
        }
        return out;
    }

    private void pointDialog(){
        int[] points=anchors[channel];
        int[] shape=lut(points);
        LinearLayout fields=new LinearLayout(host);
        fields.setOrientation(LinearLayout.VERTICAL);
        fields.setPadding(host.dp(20),0,host.dp(20),0);
        TextView coordinates=new TextView(host);
        fields.addView(coordinates);
        PlaybackSeekBar x=new PlaybackSeekBar(host),y=new PlaybackSeekBar(host);
        for(PlaybackSeekBar axis:new PlaybackSeekBar[]{x,y}){
            axis.setContentDescription(axis==x?"X":"Y");
            axis.setMax(255);
            fields.addView(axis,-1,host.dp(48));
        }
        x.setProgress(128);
        y.setProgress(shape[128]);
        Runnable update=()->coordinates.setText("X "+x.getProgress()+"   Y "+y.getProgress());
        update.run();
        java.util.function.IntConsumer move=v->{y.setProgress(shape[v]);update.run();};
        int[] before=new int[2];
        x.bind(()->{before[0]=x.getProgress();before[1]=y.getProgress();},move,move,
                ()->{x.setProgress(before[0]);y.setProgress(before[1]);update.run();});
        y.bind(()->before[1]=y.getProgress(),v->update.run(),v->update.run(),
                ()->{y.setProgress(before[1]);update.run();});
        new AlertDialog.Builder(host).setTitle(groups[group]).setView(fields)
                .setPositiveButton(android.R.string.ok,(dialog,which)->{
                    points[x.getProgress()]=y.getProgress();graph.invalidate();render();
                }).setNegativeButton(android.R.string.cancel,null)
                .setNeutralButton(labels[45],(dialog,which)->{
                    int i=x.getProgress();
                    points[i]=i==0||i==255?i:-1;
                    graph.invalidate();render();
                }).show();
    }

    private final class Curve extends View {
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        int active;
        int[] saved;
        boolean remove;
        Curve(){super(host);setContentDescription(groups[group]);}
        @Override protected void onDraw(Canvas c){
            float dx=(getWidth()-host.dp(20))/255f,dy=(getHeight()-host.dp(20))/255f;
            c.translate(host.dp(10),host.dp(10));
            paint.setStrokeWidth(host.dp(1));
            paint.setColor(0xff555555);
            for(int i=0;i<=4;i++){
                float t=255*i/4f;
                c.drawLine(t*dx,0,t*dx,255*dy,paint);
                c.drawLine(0,t*dy,255*dx,t*dy,paint);
            }
            paint.setColor(CURVE_COLORS[channel]);
            int last=0;
            int[] a=anchors[channel];
            for(int i=0;i<256;i++)if(a[i]>=0){
                c.drawLine(last*dx,(255-a[last])*dy,i*dx,(255-a[i])*dy,paint);
                c.drawCircle(i*dx,(255-a[i])*dy,host.dp(5),paint);
                last=i;
            }
        }
        @Override public boolean performClick(){super.performClick();return true;}
        @Override public boolean onTouchEvent(MotionEvent e){
            int x=clip(255*(e.getX()-host.dp(10))/Math.max(1,getWidth()-host.dp(20)));
            int y=clip(255-255*(e.getY()-host.dp(10))/Math.max(1,getHeight()-host.dp(20)));
            int[] a=anchors[channel];
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    saved=a.clone();
                    active=x;remove=false;
                    for(int i=0;i<256;i++)if(a[i]>=0&&Math.abs(i-x)<8&&Math.abs(a[i]-y)<24){
                        active=i;remove=i!=0&&i!=255;
                        return true;
                    }
                    break;
                case MotionEvent.ACTION_CANCEL: anchors[channel]=saved;invalidate();render();return true;
                case MotionEvent.ACTION_MOVE:
                    if(remove&&Math.abs(active-x)<3&&Math.abs(a[active]-y)<6)return true;
                    remove=false;
                    if(active>0&&active<255&&a[x]<0){a[active]=-1;active=x;}
                    break;
                case MotionEvent.ACTION_UP:
                    if(remove)a[active]=-1;
                    performClick();invalidate();render();return true;
                default:return true;
            }
            a[active]=y;invalidate();render();return true;
        }
    }

    static int clip(float n){return Math.min(255,Math.max(0,(int)(n+0.5f)));}
    private static float unit(float n){return Math.max(0,Math.min(1,n));}
    private static float hue(float h){return unit(Math.abs((h+6)%6-3)-1);}

    static final class Recipe implements EditorOp {
        final float[] p=new float[MIX];
        final int[][] maps=new int[3][256];
        final float[][] split=new float[2][3];
        final float[] light=new float[256];
        final boolean hsl,neighbor,lookupOnly;
        final int grainSize;

        Recipe(int[] v,int[][] curves){
            this(v,curves,null,0);
        }

        Recipe(int[] v,int[][] curves,int[] autoLight,int strength){
            boolean color=false,lookup=true;
            for(int i=0;i<MIX;i++){
                p[i]=v[i]*.01f;
                if(i>=HSL&&v[i]!=0)color=true;
                if(v[i]!=0 && i!=EXP && i!=CONTRAST && i!=FADE)lookup=false;
            }
            lookupOnly=lookup;
            hsl=color;
            neighbor=v[SHARP]!=0||v[CLARITY]!=0||v[LUMA]!=0||v[CHROMA]!=0;
            grainSize=1+v[SIZE]/15;
            float exposure=(float)Math.pow(2,2*p[EXP]);
            for(int i=0;i<256;i++){
                float t=i/255f,u=1-t;
                light[i]=p[BRIGHT]*80 + p[LIGHT]*(180*t*u+30)
                        + 100*(p[HIGH]*t*t+p[LOW]*u*u + p[WHITE]*t*t*t*t+p[BLACK]*u*u*u*u);
            }
            int[] master=curves==null?null:lut(curves[0]);
            for(int c=0;c<3;c++){
                int[] channel=curves==null?null:lut(curves[c+1]);
                for(int i=0;i<256;i++){
                    float input=autoLight==null?i:i+(autoLight[i]-i)*strength*.01f;
                    int n=clip(((input*exposure-127.5f)*(1+p[CONTRAST])+127.5f)*(1-.42f*p[FADE])+62*p[FADE]);
                    maps[c][i]=curves==null?n:channel[master[n]];
                }
                split[0][c]=p[LO_SAT]*(hue(v[LO_HUE]/60f-2*c)-.5f)*130;
                split[1][c]=p[HI_SAT]*(hue(v[HI_HUE]/60f-2*c)-.5f)*130;
            }
        }

        @Override public Bitmap apply(Bitmap image){
            int w=image.getWidth(),h=image.getHeight();
            if(lookupOnly){
                int lines=Math.min(h,Math.min(32,Math.max(1,65536/w)));
                int[] pixels=new int[w*lines];
                int[] red=maps[0],green=maps[1],blue=maps[2];
                for(int y=0;y<h;y+=lines){
                    if(Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException();
                    int rows=Math.min(lines,h-y);
                    image.getPixels(pixels,0,w,0,y,w,rows);
                    for(int i=0;i<w*rows;i++){
                        int c=pixels[i];
                        pixels[i]=(c&0xff000000)|(red[c>>>16&255]<<16)|(green[c>>>8&255]<<8)|blue[c&255];
                    }
                    image.setPixels(pixels,0,w,0,y,w,rows);
                }
                return image;
            }
            int[] prev=new int[w],row=new int[w],next=new int[w],out=new int[w];
            image.getPixels(row,0,w,0,0,w,1);
            System.arraycopy(row,0,prev,0,w);
            int step=Math.max(1,Math.round((.001f+.04f*p[SHIFT])*w));
            float mix=p[DISP],turn=p[ANGLE]*100/60;
            float mr=mix*(hue(turn)-hue(turn+3)),mg=mix*(hue(turn-2)-hue(turn+1)),
                    mb=mix*(hue(turn-4)-hue(turn-1));
            for(int y=0;y<h;y++){
                if(Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException();
                image.getPixels(next,0,w,0,Math.min(y+1,h-1),w,1);
                float dy=(y+.5f)*2/h-1;
                for(int x=0;x<w;x++){
                    int c=row[x];
                    float r=(c>>16)&255,g=(c>>8)&255,b=c&255;
                    if(neighbor){
                        int left=row[Math.max(0,x-1)],right=row[Math.min(w-1,x+1)];
                        float dr=r-mean(left,right,prev[x],next[x],16);
                        float dg=g-mean(left,right,prev[x],next[x],8);
                        float db=b-mean(left,right,prev[x],next[x],0);
                        float d=.2126f*dr+.7152f*dg+.0722f*db;
                        float common=d*(p[CLARITY]*2-p[LUMA]+p[CHROMA]);
                        float edges=1.6f*p[SHARP]-p[CHROMA];
                        r+=common+edges*dr;g+=common+edges*dg;b+=common+edges*db;
                    }
                    if(mix!=0){
                        int left=row[Math.max(0,x-step)],right=row[Math.min(w-1,x+step)];
                        r+=( ((mr>0?left:right)>>16&255)-r)*Math.abs(mr);
                        g+=( ((mg>0?left:right)>>8&255)-g)*Math.abs(mg);
                        b+=( ((mb>0?left:right)&255)-b)*Math.abs(mb);
                    }
                    float dx=(x+.5f)*2/w-1;
                    out[x]=pixel(c,r,g,b,dx*dx+dy*dy,x/grainSize,y/grainSize);
                }
                image.setPixels(out,0,w,0,y,w,1);
                int[] tmp=prev;prev=row;row=next;next=tmp;
            }
            return image;
        }
        private static float mean(int a,int b,int c,int d,int shift){
            return ((a>>shift&255)+(b>>shift&255)+(c>>shift&255)+(d>>shift&255))*.25f;
        }

        int pixel(int original,float r,float g,float b,float dist,int x,int y){
            float l=.2126f*r+.7152f*g+.0722f*b,t=unit(l/255);
            float sat=1+p[SAT]+p[VIB]*unit(1-(Math.max(r,Math.max(g,b))-Math.min(r,Math.min(g,b)))/255);
            float offset=light[clip(l)]-p[VIGNETTE]*unit(dist-.22f)*110;
            if(p[GRAIN]!=0){
                int seed=x*73856093^y*19349663;
                seed=(seed^(seed>>>16))*0x45d9f3b;
                float noise=(seed^(seed>>>16))/2147483648f;
                offset+=noise*(32+42*p[ROUGH])*p[GRAIN]*(1-t*(1-p[GLINT]));
            }
            float base=l+offset;
            r=base+(r-l)*sat+44*p[TEMP]+18*p[TINT]+split[0][0]*(1-t)+split[1][0]*t;
            g=base+(g-l)*sat-34*p[TINT]+split[0][1]*(1-t)+split[1][1]*t;
            b=base+(b-l)*sat-44*p[TEMP]+18*p[TINT]+split[0][2]*(1-t)+split[1][2]*t;
            if(hsl){
                float max=Math.max(r,Math.max(g,b)),min=Math.min(r,Math.min(g,b)),d=max-min;
                if(d>.01f){
                    float h=max==r?(g-b)/d:max==g?2+(b-r)/d:4+(r-g)/d;
                    if(h<0)h+=6;
                    float band=h<1?2*h:h<4?h+1:h<5?5+(h-4)*1.5f:6.5f+(h-5)*1.5f;
                    int a=(int)band%8;
                    float f=band-(int)band;
                    int i=HSL+3*a,j=HSL+3*((a+1)%8);
                    h+=p[i]*(1-f)+p[j]*f;
                    float mid=(max+min)*.5f+(p[i+2]*(1-f)+p[j+2]*f)*Math.min(d,100);
                    d*=1+p[i+1]*(1-f)+p[j+1]*f;
                    r=mid+d*(hue(h)-.5f);g=mid+d*(hue(h-2)-.5f);b=mid+d*(hue(h-4)-.5f);
                }
            }
            int result=(maps[0][clip(r)]<<16)|(maps[1][clip(g)]<<8)|maps[2][clip(b)];
            return (original&0xff000000)|result;
        }
    }

    // Group, brightness, contrast, saturation, temperature, tint and fade. Original local grades.
    private static final int[][] GRADES={
        {8,-16,-21,-20,0,0,12}, // black_mist
        {8,19,-22,-15,3,0,13}, // white_mist
        {4,-8,23,-20,-7,4,14}, // besson
        {4,2,12,34,24,28,6}, // chinese_red
        {4,-5,12,-12,42,9,24}, // desert_brown
        {4,13,-4,25,10,16,22}, // flowers_dream
        {4,2,10,-35,-10,-8,24}, // freehand
        {4,13,-9,-16,15,13,29}, // korean_rubber
        {4,6,11,9,13,-4,15}, // kyoto
        {4,-2,21,-17,-24,-8,20}, // le_mans
        {4,7,-7,-15,8,-21,14}, // light_tea_green
        {4,1,10,-30,-22,-12,13}, // monsoon
        {4,-9,17,-32,-27,-14,16}, // mountain_cyan
        {4,0,16,-47,31,5,31}, // old_alley
        {4,-1,6,-24,16,7,42}, // old_style
        {4,11,-14,-10,6,3,16}, // relaxation
        {4,-5,24,26,-17,10,9}, // reversal
        {4,8,15,16,-24,-12,17}, // seaside
        {4,3,8,25,32,31,18}, // sunset_red
        {4,-4,21,-100,0,0,24}, // taichi_ink
        {4,4,-12,-33,14,-5,31}, // zhi_xian
        {2,-13,33,-39,-26,-5,2}, // blackice
        {2,0,5,-100,0,0,0}, // blackwhite
        {2,6,13,30,16,3,3}, // delicious
        {2,-5,29,14,-4,2,0}, // df
        {2,17,-8,27,7,9,19}, // fairytale
        {2,1,17,17,0,-8,9}, // greenorange
        {2,18,-10,-21,-8,-9,21}, // japanese
        {2,-3,17,-14,0,4,7}, // lilt
        {2,2,4,7,0,0,2}, // nature
        {2,10,-9,-6,5,23,17}, // pink
        {2,-4,17,-100,0,0,4}, // portrait
        {2,10,6,-7,5,5,10}, // rise
        {2,9,9,10,-18,-13,10}, // softdrink
        {2,1,13,30,0,0,0}, // vivid
        {2,8,7,8,31,3,8}, // warm
        {9,-5,18,-100,-21,3,12}, // blue
        {9,-3,15,-100,0,0,6}, // monochrome
        {9,-7,39,-100,0,0,0}, // monochrome_high_contrast
        {9,-1,11,-5,4,1,3}, // natural
        {9,-1,13,-100,33,5,13}, // sepia
        {9,1,19,21,3,4,1}, // vivid
        {7,5,-9,-20,-12,-3,19}, // hazy
        {7,3,11,17,19,16,16}, // mellow
        {7,-6,9,-21,24,5,37}, // memoire
        {7,13,5,-15,-6,-3,12}, // rise
        {7,-7,-4,-36,-9,7,27}, // somber
        {5,5,13,16,39,7,9}, // amber
        {5,5,-7,-12,11,2,23}, // art
        {5,-7,32,-54,-3,1,7}, // bbp
        {5,-17,29,-49,36,2,3}, // blackglod
        {5,-9,27,-25,-12,-9,4}, // central
        {5,-1,17,-16,6,2,9}, // classic
        {5,-14,39,52,-43,51,5}, // cyberpunk
        {5,-6,15,-37,18,9,36}, // dustdream
        {5,7,7,10,16,5,16}, // encounter
        {5,6,16,19,-16,19,16}, // fantasy
        {5,8,4,-13,-8,-14,21}, // fengyin
        {5,0,16,13,11,2,26}, // film
        {5,10,7,17,4,19,14}, // flower_field
        {5,-2,9,-73,2,0,24}, // gray
        {5,12,8,7,-12,7,23}, // koizora
        {5,-4,25,25,29,3,11}, // latin
        {5,-13,12,-47,-14,-9,20}, // lost
        {5,-7,44,-100,1,0,18}, // moriyama
        {5,-14,21,-15,-15,22,12}, // mystery
        {5,11,3,-33,-17,1,12}, // nordic
        {5,4,20,-100,0,0,15}, // portrait
        {5,-10,32,21,-7,18,8}, // prosperousangle
        {5,-18,31,16,-36,-13,8}, // qingye
        {5,-3,-3,-22,-12,-6,18}, // quiet
        {5,12,-4,7,14,17,24}, // romantic
        {5,4,16,-10,20,7,20}, // rome
        {5,9,10,12,-15,-7,15}, // sea_town
        {5,11,14,9,18,-3,12}, // south_france
        {5,10,11,21,10,-6,6}, // summer
        {5,-2,27,24,-4,-7,12}, // to
        {5,-5,26,-13,33,10,19}, // west
        {5,11,16,29,-8,14,23}, // wonderful
        {3,-3,16,-12,8,-23,19}, // agave
        {3,8,12,11,16,8,18}, // akita
        {3,3,15,24,29,2,13}, // autumn
        {3,-11,36,-100,0,0,3}, // blackred
        {3,7,-4,15,-35,11,18}, // bluedream
        {3,-7,18,10,-32,1,5}, // blues
        {3,7,19,29,2,1,0}, // bright
        {3,-7,13,-22,29,8,17}, // coffee
        {3,-1,2,-31,-21,-4,24}, // coldsmoke
        {3,12,45,64,-2,9,4}, // comic
        {3,-5,16,-41,-17,-11,19}, // cyan
        {3,6,17,16,3,-18,7}, // cyan_yellow
        {3,-16,15,-33,6,3,14}, // dark_elegant
        {3,-6,24,16,-5,-31,7}, // forest_green
        {3,4,11,-7,9,3,26}, // french
        {3,11,6,15,-29,-7,15}, // fresh_blue
        {3,9,16,19,7,-5,7}, // freshfood
        {3,4,12,15,32,1,18}, // gingertea
        {3,-3,21,-54,27,0,14}, // grey_gold
        {3,12,9,15,4,-11,16}, // haruno
        {3,-2,17,-16,10,-12,18}, // hill
        {3,-4,21,-23,12,4,9}, // humanity
        {3,16,10,-28,-23,3,8}, // icesnow
        {3,8,7,6,-11,-11,26}, // kamakura
        {3,-13,34,43,-56,20,4}, // klein_blue
        {3,8,4,-19,21,6,19}, // light_brown
        {3,10,12,27,26,-4,11}, // mango
        {3,14,-9,-12,5,-15,23}, // milk_green
        {3,4,-9,-48,4,2,29}, // morandi
        {3,-14,28,-6,-36,4,11}, // navy
        {3,0,0,0,0,0,0}, // negative
        {3,6,16,13,9,-18,16}, // open_country
        {3,15,-7,-16,6,7,10}, // pearl
        {3,10,7,17,8,-16,18}, // pinellia
        {3,5,18,-13,13,13,34}, // polaroid
        {3,-3,23,18,-6,4,7}, // positive
        {3,-5,12,15,-23,31,12}, // purple
        {3,9,16,17,-9,-14,6}, // qing_summer
        {3,9,8,-17,13,24,31}, // retro_powder
        {3,12,4,-9,11,-9,12}, // shallow_summer
        {3,4,7,-7,-15,4,9}, // slightly_blue
        {3,14,11,14,-14,6,8}, // summercloud
        {3,-5,20,25,38,18,9}, // sunset
        {3,1,22,26,46,4,11}, // sunset_gold
        {3,8,9,17,7,-21,13}, // wakakusa
        {3,6,8,5,7,-13,16}, // warm_green
        {3,5,15,19,33,7,12}, // warm_orange
        {3,13,3,12,-7,-8,14}, // windchime
        {3,5,8,-19,-8,3,16}, // wintersun
        {3,10,12,25,4,8,11}, // youth
        {6,11,10,13,-14,-10,8}, // bright_blue
        {6,12,14,21,8,2,4}, // bright_shining
        {6,15,-16,-13,15,7,13}, // butter
        {6,4,16,9,-2,1,0}, // clearness
        {6,18,-4,-21,-16,4,9}, // cold_white
        {6,13,-6,-6,-5,-6,14}, // freshness
        {6,4,8,-41,5,2,16}, // greyish
        {6,12,6,10,6,-9,13}, // haruno
        {6,5,11,-100,0,0,7}, // hint
        {6,8,16,19,16,6,14}, // holiday
        {6,14,-7,-9,-7,1,9}, // light_oxygen
        {6,9,8,6,-10,-16,13}, // mint
        {6,16,-14,-20,-11,5,25}, // mist
        {6,6,14,14,-6,-17,10}, // mojito
        {6,5,4,6,4,2,3}, // nature
        {6,3,3,-6,0,0,2}, // neutral
        {6,-2,17,31,11,7,11}, // painting
        {6,13,3,12,20,15,16}, // pink_orange
        {6,1,2,4,1,1,3}, // protist
        {6,6,9,10,1,-14,8}, // shallots
        {6,17,4,-17,1,1,5}, // whitening
        {10,-18,24,-17,2,1,5}, // shadow
        {11,7,9,14,14,8,22}, // charlotte
    };

    static Recipe profile(int id,int amount){
        int[] settings=new int[MIX];
        int[] grade=GRADES[id];
        int[] keys={BRIGHT,CONTRAST,SAT,TEMP,TINT,FADE};
        for(int i=0;i<keys.length;i++)settings[keys[i]]=Math.round(grade[i+1]*amount*.01f);
        if(grade[0]==4)settings[GRAIN]=amount/5;
        if(grade[0]==8)settings[LUMA]=amount;
        if(grade[0]==7||grade[0]==9)settings[VIGNETTE]=amount/5;
        if(id==26||id==76){settings[HI_HUE]=34;settings[HI_SAT]=amount/2;settings[LO_HUE]=190;settings[LO_SAT]=amount/2;}
        if(id==31||id==67||id==82||id==137){
            settings[SAT]=0;
            for(int i=id==82?1:2;i<8;i++)settings[HSL+i*3+1]=-amount;
        }
        Recipe recipe=new Recipe(settings,null);
        if(id==109)for(int[] map:recipe.maps)for(int i=0;i<256;i++)map[i]=clip(i+(255-2*i)*amount*.01f);
        return recipe;
    }

    private void presets(){
        select(MIX);
        String[] titles=host.getResources().getStringArray(R.array.tone_names);
        tile(labels[33],-1,null);
        if(group==1)button(row,labels[34],()->host.pickDocument("*/*",uri->{
            if(uri==null||busy||cubes.size()>=12)return;
            busy=true;
            if(group==1)show(1);
            library.execute(()->{
                File part=null;
                try(InputStream stream=host.getContentResolver().openInputStream(uri)){
                    Cube cube=Cube.read(stream);
                    File[] files=folder().listFiles(f->f.getName().endsWith(".bin"));
                    if(files==null||files.length>=12)throw new IOException();
                    part=File.createTempFile("LUT-", ".part",folder());
                    File file=new File(folder(),part.getName().replace(".part",".bin"));
                    try(DataOutputStream out=new DataOutputStream(new BufferedOutputStream(new FileOutputStream(part)))){
                        out.writeInt(cube.n);out.write(cube.data);
                    }
                    if(!part.renameTo(file))throw new IOException();
                    part=null;
                    host.runOnUiThread(()->{
                        cubes.put(file.getName(),cube);
                    });
                }catch(Exception ex){host.runOnUiThread(()->Toast.makeText(host,labels[44],Toast.LENGTH_SHORT).show());}
                finally{
                    if(part!=null)part.delete();
                    host.runOnUiThread(()->{
                        busy=false;
                        if(group==1&&tabs.isAttachedToWindow())show(1);
                    });
                }
            });
        })).setEnabled(!busy&&cubes.size()<12);
        for(Map.Entry<String,Cube> entry:cubes.entrySet()){
            String name=entry.getKey();
            if(group==1||group==0&&favorites.getBoolean(name,false))tile("LUT "+name.substring(4,8),-1,name);
        }
        for(int i=0;i<GRADES.length;i++)if(GRADES[i][0]==group||group==0&&favorites.getBoolean("p"+i,false))
            tile(titles[i],i,null);
        mark(row,custom==null?selected:custom);
    }

    private void tile(String title,int id,String filename){
        boolean original=id<0&&filename==null;
        String key=filename==null?"p"+id:filename;
        Button b=button(row,title,()->{
            selected=id;custom=filename;
            mark(row,custom==null?selected:custom);
            render();
        });
        b.setTag(filename==null?id:filename);
        if(thumb!=null){
            int sequence=generation;
            Cube cube=cubes.get(filename);
            previewIcon(b,thumb);
            if(!original)thumbnails.execute(()->{
                if(generation!=sequence)return;
                Bitmap sample=thumb.copy(Bitmap.Config.ARGB_8888,true);
                if(cube!=null)cube.apply(sample,100);
                else profile(id,100).apply(sample);
                host.runOnUiThread(()->{if(generation==sequence)previewIcon(b,sample);});
            });
        }
        if(original)return;
        if(favorites.getBoolean(key,false))b.setText("★ "+title);
        b.setOnLongClickListener(v->{
            boolean star=favorites.getBoolean(key,false);
            String like=star?"− ★":"+ ★";
            new AlertDialog.Builder(host).setTitle(title)
                    .setItems(filename==null?new String[]{like}:new String[]{like,labels[45]},(d,option)->{
                        if(option==0)favorites.edit().putBoolean(key,!star).apply();
                        else if(new File(folder(),filename).delete()){
                            cubes.remove(key);favorites.edit().remove(key).apply();
                            if(key.equals(custom)){custom=null;render();}
                        }
                        show(group);
                    }).show();
            return true;
        });
    }

    private void previewIcon(Button b,Bitmap sample){
        BitmapDrawable icon=new BitmapDrawable(host.getResources(),sample);
        int w=sample.getWidth(),h=sample.getHeight(),size=host.dp(48);
        icon.setBounds(0,0,Math.max(1,size*w/Math.max(w,h)),Math.max(1,size*h/Math.max(w,h)));
        b.setCompoundDrawables(null,icon,null,null);
    }

    private File folder(){return host.getDir("color-luts",0);}

    private void loadCubes(){
        library.execute(()->{
            Map<String,Cube> loaded=new TreeMap<>();
            File[] files=folder().listFiles();
            if(files==null)files=new File[0];
            for(File f:files){
                if(loaded.size()>=12||!f.getName().matches("LUT-[0-9]{4,}\\.bin"))continue;
                try(DataInputStream in=new DataInputStream(new BufferedInputStream(new FileInputStream(f)))){
                    Cube c=new Cube(in.readInt());
                    in.readFully(c.data);
                    loaded.put(f.getName(),c);
                }catch(IOException ignored){ /* Ignore truncated imports. */ }
            }
            host.runOnUiThread(()->{
                busy=false;
                cubes.putAll(loaded);
                if(group<2&&tabs.isAttachedToWindow())show(group);
            });
        });
    }

    static final class Cube {
        final int n;
        final byte[] data;
        Cube(int n)throws IOException{
            if(n<2||n>65)throw new IOException();
            this.n=n;
            data=new byte[n*n*n*3];
        }

        static Cube read(InputStream stream)throws IOException{
            Cube cube=null;
            int count=0;
            try(BufferedReader reader=new BufferedReader(new InputStreamReader(new FilterInputStream(stream){
                int remaining=16*1024*1024,lineBytes;
                @Override public int read(byte[] b,int off,int len)throws IOException{
                    if(remaining<=0)throw new IOException();
                    int bytes=super.read(b,off,Math.min(len,remaining));
                    if(bytes>0){
                        remaining-=bytes;
                        for(int i=off;i<off+bytes;i++){
                            if(b[i]==10 || b[i]==13)lineBytes=0;
                            else if(++lineBytes>16384)throw new IOException();
                        }
                    }
                    return bytes;
                }
            },java.nio.charset.StandardCharsets.UTF_8))){
                for(String line;(line=reader.readLine())!=null;){
                    if(line.length()>4096)throw new IOException();
                    int hash=line.indexOf('#');
                    line=(hash<0?line:line.substring(0,hash)).trim();
                    if(line.isEmpty()||line.startsWith("TITLE "))continue;
                    String[] cols=line.split("\\s+");
                    if(cols[0].equals("LUT_3D_SIZE")&&cols.length==2&&cube==null){
                        cube=new Cube(Integer.parseInt(cols[1]));
                    }else if(cols.length==4&&(cols[0].equals("DOMAIN_MIN")||cols[0].equals("DOMAIN_MAX"))){
                        for(int i=1;i<4;i++)if(Float.parseFloat(cols[i])!=(cols[0].endsWith("MIN")?0:1))
                            throw new IOException();
                    }else{
                        if(cols.length!=3||cube==null||count>=cube.data.length)throw new IOException();
                        for(String col:cols){
                            float v=Float.parseFloat(col);
                            if(!Float.isFinite(v))throw new IOException();
                            cube.data[count++]=(byte)clip(v*255);
                        }
                    }
                }
            }catch(NumberFormatException ex){throw new IOException(ex);}
            if(cube==null||count!=cube.data.length)throw new IOException();
            return cube;
        }

        Bitmap apply(Bitmap image,int amount){
            int w=image.getWidth();
            int[] row=new int[w];
            for(int y=0;y<image.getHeight();y++){
                if(Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException();
                image.getPixels(row,0,w,0,y,w,1);
                for(int x=0;x<w;x++)row[x]=map(row[x],amount);
                image.setPixels(row,0,w,0,y,w,1);
            }
            return image;
        }

        int map(int color,int amount){
            float scale=(n-1)/255f;
            float r=(color>>16&255)*scale,g=(color>>8&255)*scale,b=(color&255)*scale;
            int x=Math.min(n-2,(int)r),y=Math.min(n-2,(int)g),z=Math.min(n-2,(int)b);
            int base=3*(x+n*(y+n*z));
            int result=color&0xff000000;
            for(int c=0;c<3;c++){
                float low=plane(base+c,r-x,g-y),high=plane(base+c+3*n*n,r-x,g-y);
                int shift=16-8*c,old=(color>>shift)&255;
                result|=clip(old+(low+(high-low)*(b-z)-old)*amount*.01f)<<shift;
            }
            return result;
        }

        private float plane(int i,float x,float y){
            int j=i+3*n;
            return ((1-x)*(data[i]&255)+x*(data[i+3]&255))*(1-y)
                    +((1-x)*(data[j]&255)+x*(data[j+3]&255))*y;
        }
    }
}
