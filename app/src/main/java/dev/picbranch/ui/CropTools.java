package dev.picbranch.ui;

import android.graphics.*;
import android.view.KeyEvent;
import android.view.MotionEvent;
import androidx.core.view.ViewCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat;
import android.view.View;
import android.widget.*;
import dev.picbranch.R;

/** Map a normalized quadrilateral into the destination before trimming and rotating. */
final class CropTools extends View {
    private final EditorActivity host;
    private final RectF box=new RectF(0,0,1,1);
    private static final float[] UNIT={0,0,1,0,1,1,0,1};
    private final float[] points=UNIT.clone();
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF before=new RectF();
    private final float[] old=new float[8];
    private float ratio,x,y;
    private int handle,mode;
    private boolean free;
    private static final int AMBER=0xffffba00;
    private Ruler slider;
    private TextView value,ratioButton,freeRatio;
    private View ratios;
    private final View[] cards=new View[5];
    private final int[] values=new int[3];
    private boolean touching;
    private final int[] labels={R.string.crop_ratio,R.string.ed_rotate,R.string.ed_horizontal,R.string.ed_vertical,R.string.ed_warp};
    private int corner;
    private final String[] corners;

    private CropTools(EditorActivity host){
        super(host);
        this.host=host;
        corners=getResources().getStringArray(R.array.crop_corners);
        setFocusable(true);
        setClickable(true);
        setContentDescription(host.getString(R.string.ed_crop));
        ViewCompat.replaceAccessibilityAction(this,AccessibilityActionCompat.ACTION_CLICK,
                host.getString(R.string.crop_next_corner),(view,args)->performClick());
        moveAction(R.string.crop_left,-1,0);
        moveAction(R.string.crop_right,1,0);
        moveAction(R.string.pb_settings_move_up,0,-1);
        moveAction(R.string.pb_settings_move_down,0,1);
    }

    private void moveAction(int label,int dx,int dy){
        ViewCompat.addAccessibilityAction(this,host.getString(label),(view,args)->nudge(dx,dy));
    }

    private float cornerX(){return free?points[corner]:box.left+UNIT[corner]*box.width();}
    private float cornerY(){return free?points[corner+1]:box.top+UNIT[corner+1]*box.height();}

    private void describeCorner(){
        ViewCompat.setStateDescription(this,host.getString(R.string.crop_position,
                corners[corner/2],Math.round(100*cornerX()),Math.round(100*cornerY())));
    }

    @Override public boolean performClick(){
        if(touching)return false;
        corner=(corner+2)%8;
        describeCorner();
        invalidate();
        super.performClick();
        return true;
    }

    @Override public boolean onKeyDown(int key,KeyEvent event){
        // At a hard edge hand the key back to focus navigation.
        return switch(key){
            case KeyEvent.KEYCODE_DPAD_LEFT -> nudge(-1,0);
            case KeyEvent.KEYCODE_DPAD_RIGHT -> nudge(1,0);
            case KeyEvent.KEYCODE_DPAD_UP -> nudge(0,-1);
            case KeyEvent.KEYCODE_DPAD_DOWN -> nudge(0,1);
            default -> super.onKeyDown(key,event);
        };
    }

    private boolean nudge(int dx,int dy){
        if(touching || getWidth()==0 || getHeight()==0)return false;
        before.set(box);
        System.arraycopy(points,0,old,0,8);
        float step=.01f;
        adjustCorner(corner,cornerX()+dx*step,cornerY()+dy*step,true,dy!=0);
        if(before.equals(box) && java.util.Arrays.equals(points,old))return false;
        refresh();
        remember();
        return true;
    }
    static void open(EditorActivity host){new CropTools(host).build();}
    private void build(){
        host.stage.addView(this,-1,-1);
        LinearLayout line=host.row();
        line.setPadding(host.dp(8),0,host.dp(8),0);
        host.panel.addView(line,-1,host.dp(48));
        line.addView(new Control(5,R.string.ed_mirror,()->transform(0)),host.dp(48),-1);
        value=host.button(line,"",()->{values[mode]=0;refresh();remember();});
        value.setLayoutParams(new LinearLayout.LayoutParams(0,-1,1));
        value.setContentDescription(host.getString(R.string.ed_reset));
        value.setTextColor(AMBER);
        Control rotate=new Control(6,R.string.ed_rotate,()->transform(-90));
        rotate.setOnLongClickListener(v->{transform(90);return true;});
        rotate.setTooltipText(host.getString(R.string.crop_reverse));
        line.addView(rotate,host.dp(48),-1);
        slider=new Ruler();
        host.panel.addView(slider,-1,host.dp(52));
        LinearLayout row=host.strip();
        ratios=(View)row.getParent();
        ratios.setLayoutParams(new LinearLayout.LayoutParams(-1,host.dp(52)));
        freeRatio=ratioButton=ratio(row,host.getString(R.string.ed_free),0);
        ratioButton.setSelected(true);
        ratioButton.setTextColor(AMBER);
        ratio(row,host.getString(R.string.ed_original),-1);
        for(int[] pair:new int[][]{{1,1},{3,4},{4,3},{2,3},{3,2},{9,16},{16,9},{4,5},{5,4},{2,1},{21,9}}){
            ratio(row,pair[0]+":"+pair[1],(float)pair[0]/pair[1]);
        }
        var metrics=getResources().getDisplayMetrics();
        ratio(row,host.getString(R.string.ed_full),(float)metrics.widthPixels/metrics.heightPixels);
        ratio(row,host.getString(R.string.ed_landscape),(float)metrics.heightPixels/metrics.widthPixels);
        ratio(row,host.getString(R.string.ed_movie),2.39f);
        LinearLayout tools=host.strip();
        tools.setPadding(host.dp(7),0,host.dp(7),0);
        for(int i=0;i<5;i++){
            int k=i;
            cards[i]=new Control(i,labels[i],()->select(k));
            tools.addView(cards[i],host.dp(89),host.dp(76));
        }
        host.button(tools,R.string.ed_reset,()->{
            host.resetTool();
            past.clear();future.clear();committed=0;last=null;
            clear();select(1);remember();
        });
        host.hasDraft=this::changed;
        host.onApply=()->{if(changed())host.commit(snapshot());};
        select(1);remember();
    }
    // One history entry per completed gesture. Rotating a pending crop may commit
    // two bitmap operations; undo treats that as one action and restores its handles.
    private final java.util.ArrayDeque<State> past=new java.util.ArrayDeque<>();
    private final java.util.ArrayDeque<State> future=new java.util.ArrayDeque<>();
    private int committed;
    private State last;

    private final class State {
        final int count=committed;
        final RectF rect=new RectF(box);
        final float[] quad=points.clone();
        final int[] levels=values.clone();
        final float aspect=ratio;
        final TextView button=ratioButton;
        boolean current(){
            return count==committed && rect.equals(box) && aspect==ratio && button==ratioButton
                    && java.util.Arrays.equals(quad,points) && java.util.Arrays.equals(levels,values);
        }
        void restore(){
            while(committed>count){host.moveCommitted(false);committed--;}
            while(committed<count){host.moveCommitted(true);committed++;}
            box.set(rect);
            System.arraycopy(quad,0,points,0,8);
            System.arraycopy(levels,0,values,0,3);
            ratio=aspect;
            ratioButton.setTextColor(Color.WHITE);
            ratioButton.setSelected(false);
            ratioButton=button;
            ratioButton.setTextColor(AMBER);
            ratioButton.setSelected(true);
            refresh();
        }
    }
    private void remember(){
        if(last!=null && !last.current()){
            past.push(last);
            future.clear();
            host.clearRedo();
        }
        last=new State();
        controls();
    }
    private void controls(){
        host.boardControls(()->step(false),()->step(true),!past.isEmpty(),!future.isEmpty());
    }
    private void step(boolean next){
        if(touching || slider.isPressed())return;
        var from=next?future:past;
        var to=next?past:future;
        if(!from.isEmpty()){
            to.push(last);
            last=from.pop();
            last.restore();
        }else if(next ? host.hasRedo() : host.historySinceOpen()){
            host.moveCommitted(next);
            committed+=next?1:-1;
            last=new State();
        }
        controls();
    }
    private boolean changed(){
        return !box.equals(new RectF(0,0,1,1)) || warped();
    }
    private boolean warped(){
        return !java.util.Arrays.equals(points,UNIT) || values[0]!=0 || values[1]!=0 || values[2]!=0;
    }
    private TextView ratio(LinearLayout row,String title,float r){
        TextView button=host.button(row,title,()->{});
        button.setOnClickListener(v->{
            ratioButton.setTextColor(Color.WHITE);
            ratioButton.setSelected(false);
            ratioButton=button;
            button.setSelected(true);
            button.setTextColor(AMBER);
            aspect(r<0?(float)getWidth()/getHeight():r);
            remember();
        });
        return button;
    }
    private void select(int index){
        for(int i=0;i<cards.length;i++){
            cards[i].setSelected(i==index);
            cards[i].invalidate();
        }
        mode=Math.max(0,Math.min(2,index-1));
        free=index==4;
        ratios.setVisibility(index==0?VISIBLE:GONE);
        slider.setVisibility(index==0?GONE:free?INVISIBLE:VISIBLE);
        slider.setContentDescription(host.getString(index==1?R.string.ed_angle:labels[index]));
        refresh();
    }
    private void transform(int degrees){
        committed+=changed()?2:1;
        host.onApply.run();clear();
        host.commit(new Turn(degrees));
        select(1);remember();
    }
    private record Turn(int degrees) implements EditorOp {
        @Override public Bitmap apply(Bitmap input){
            Matrix m=new Matrix();
            if(degrees==0)m.setScale(-1,1);else m.setRotate(degrees);
            return Bitmap.createBitmap(input,0,0,input.getWidth(),input.getHeight(),m,true);
        }
        @Override public android.util.Size outputSize(android.util.Size input){
            return degrees==0?input:new android.util.Size(input.getHeight(),input.getWidth());
        }
    }
    private void clear(){
        box.set(0,0,1,1);ratio=0;free=false;
        System.arraycopy(UNIT,0,points,0,8);java.util.Arrays.fill(values,0);
        ratioButton.setSelected(false);
        ratioButton.setTextColor(Color.WHITE);
        ratioButton=freeRatio;
        ratioButton.setSelected(true);
        ratioButton.setTextColor(AMBER);
        ratios.scrollTo(0,0);
    }
    private void aspect(float wanted){
        if(getHeight()==0 || getWidth()==0)return;
        ratio=wanted;
        float r=ratio>0?ratio*getHeight()/getWidth():1;
        float w=Math.min(1,r),h=Math.min(1,1/r);
        box.set((1-w)/2,(1-h)/2,(1+w)/2,(1+h)/2);
        refresh();
    }
    private void refresh(){
        describeCorner();
        slider.setProgress(values[mode]+100);
        value.setVisibility(slider.getVisibility()==VISIBLE && values[mode]!=0 ? VISIBLE:INVISIBLE);
        value.setText(mode==0?String.format(java.util.Locale.getDefault(),"%.2f°",values[0]*.45f):String.valueOf(values[mode]));
        host.preview(!free && warped()?new Transform(points,values,new RectF(0,0,1,1)):null);
        invalidate();
    }
    private final class Ruler extends SeekBar {
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        private int initial;
        private float down;
        Ruler(){
            super(host);
            setMax(200);setProgress(100);setKeyProgressIncrement(1);
            setBackground(null);setThumb(null);setProgressDrawable(null);
            setOnSeekBarChangeListener(new OnSeekBarChangeListener(){
                public void onStartTrackingTouch(SeekBar s){}
                public void onStopTrackingTouch(SeekBar s){}
                public void onProgressChanged(SeekBar s,int p,boolean user){
                    if(user){change(p);remember();}
                }
            });
        }
        private void change(int progress){
            int next=Math.max(0,Math.min(200,progress))-100;
            if(next!=values[mode]){values[mode]=next;refresh();}
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN -> {down=e.getX();initial=getProgress();setPressed(true);}
                case MotionEvent.ACTION_MOVE -> change(initial+Math.round((down-e.getX())/host.dp(5)));
                case MotionEvent.ACTION_UP -> {setPressed(false);remember();performClick();}
                case MotionEvent.ACTION_CANCEL -> {setPressed(false);change(initial);}
            }
            CropTools.this.invalidate();
            return true;
        }
        @Override public boolean performClick(){super.performClick();return true;}
        @Override protected synchronized void onDraw(Canvas canvas){
            float mid=getWidth()/2f,unit=getResources().getDisplayMetrics().density;
            float y=getHeight()/2f+unit*9;
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(1.4f*unit);
            for(int i=-100;i<=100;i+=2){
                float x=mid+(i-values[mode])*unit*4.8f;
                if(x<0||x>getWidth())continue;
                paint.setColor(i==0?AMBER:0xff999999);
                paint.setAlpha((int)(255*clamp(Math.min(x,getWidth()-x)/(unit*50),0,1)));
                canvas.drawLine(x,y-11*unit,x,y,paint);
            }
            paint.setColor(AMBER);paint.setStrokeWidth(2*unit);
            canvas.drawLine(mid,y-21*unit,mid,y+2*unit,paint);
        }
    }
    private final class Control extends View {
        private final int type;
        private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path=new Path();
        Control(int type,int label,Runnable click){
            super(host);
            this.type=type;
            setContentDescription(host.getString(label));
            setFocusable(true);
            setOnClickListener(v->click.run());
        }
        @Override protected void onDraw(Canvas c){
            float unit=getResources().getDisplayMetrics().density;
            c.translate(getWidth()/2f,getHeight()/2f);
            c.scale(unit,unit);
            if(type<5){
                pen.setColor(isPressed()?0xff414141:0xff272727);
                pen.setStyle(Paint.Style.FILL);
                c.drawRoundRect(-40,-32,40,32,12,12,pen);
                if(isSelected()||isFocused()){
                    pen.setColor(isSelected()?AMBER:Color.WHITE);
                    pen.setStrokeWidth(2.7f);pen.setStyle(Paint.Style.STROKE);
                    c.drawRoundRect(-43,-35,43,35,16,16,pen);
                }
                pen.setColor(0xfff1f1f1);pen.setStyle(Paint.Style.FILL);
                pen.setTextAlign(Paint.Align.CENTER);pen.setTextSize(12);
                String title=getContentDescription().toString();
                if(pen.measureText(title)>75)pen.setTextSize(12*75/pen.measureText(title));
                c.drawText(title,0,18,pen);
                c.translate(0,-12);
            }
            pen.setColor(isFocused()||isPressed()?AMBER:0xfff2f2f2);
            pen.setStrokeWidth(1.8f);pen.setStyle(Paint.Style.STROKE);
            pen.setStrokeCap(Paint.Cap.ROUND);pen.setStrokeJoin(Paint.Join.ROUND);
            path.reset();
            switch(type){
                case 0 -> {
                    c.drawRoundRect(-9,-9,9,9,3,3,pen);
                    path.moveTo(-9,0);path.lineTo(-2,0);path.quadTo(0,0,0,2);path.lineTo(0,9);
                }
                case 1 -> {
                    c.drawArc(-10,-10,10,10,18,144,false,pen);
                    c.drawArc(-10,-10,10,10,198,144,false,pen);
                    c.drawLine(-11,0,11,0,pen);
                }
                case 2,3 -> {
                    if(type==3)c.rotate(-90);
                    c.drawLine(-11,0,11,0,pen);
                    for(int sign:new int[]{-1,1}){
                        path.moveTo(-8,sign*3);path.lineTo(-8,sign*6);
                        path.quadTo(-8,sign*7,-6,sign*7.5f);path.lineTo(6,sign*9);
                        path.quadTo(8,sign*9,8,sign*7);path.lineTo(8,sign*3);
                    }
                }
                case 4 -> {
                    path.moveTo(-9,-7);path.lineTo(8,-10);path.lineTo(10,8);path.lineTo(-8,10);path.close();
                    for(int i=0;i<8;i+=2)c.drawCircle(UNIT[i]*18-9,UNIT[i+1]*18-9,1.8f,pen);
                }
                case 5 -> {
                    c.drawLine(0,-10,0,10,pen);
                    for(int sign:new int[]{-1,1}){
                        path.moveTo(sign*9,-4);path.lineTo(sign*4,0);path.lineTo(sign*9,4);path.close();
                    }
                }
                case 6 -> {
                    c.drawRoundRect(-10,-4,5,11,3,3,pen);
                    path.moveTo(10,0);path.quadTo(10,-9,2,-9);path.lineTo(-1,-9);
                    path.moveTo(2,-11);path.lineTo(-1,-9);path.lineTo(2,-7);
                }
            }
            c.drawPath(path,pen);
        }
    }
    private EditorOp snapshot(){return new Transform(points,values,box);}
    static final class Transform implements EditorOp {
        final float[] corners;
        final int[] values;
        final RectF box;
        Transform(float[] corners,int[] values,RectF box){
            this.corners=corners.clone();this.values=values.clone();this.box=new RectF(box);
        }
        @Override public android.util.Size outputSize(android.util.Size input){
            return new android.util.Size(Math.max(1,Math.round(box.width()*input.getWidth())),
                    Math.max(1,Math.round(box.height()*input.getHeight())));
        }
        @Override public Bitmap apply(Bitmap in){
            int w=in.getWidth(),h=in.getHeight();
            float[] src=corners.clone(),dst=UNIT.clone();
            for(int i=0;i<8;i+=2){
                float dx=values[1]*.003f,dy=values[2]*.003f;
                src[i]*=w;src[i+1]*=h;
                dst[i]=w*(UNIT[i]+(2*UNIT[i]-1)*Math.max(0,dy*(2*UNIT[i+1]-1)));
                dst[i+1]=h*(UNIT[i+1]+(2*UNIT[i+1]-1)*Math.max(0,dx*(2*UNIT[i]-1)));
            }
            Matrix m=new Matrix();
            if(!m.setPolyToPoly(src,0,dst,0,4))throw new IllegalArgumentException();
            float deg=values[0]*.45f;
            double rad=Math.toRadians(deg);
            float zoom=(float)(Math.cos(rad)+Math.abs(Math.sin(rad))*Math.max((float)w/h,(float)h/w));
            m.postRotate(deg,w/2f,h/2f);m.postScale(zoom,zoom,w/2f,h/2f);
            m.postTranslate(-box.left*w,-box.top*h);
            Bitmap result=Bitmap.createBitmap(Math.max(1,Math.round(box.width()*w)),
                    Math.max(1,Math.round(box.height()*h)),Bitmap.Config.ARGB_8888);
            new Canvas(result).drawBitmap(in,m,new Paint(Paint.FILTER_BITMAP_FLAG|Paint.ANTI_ALIAS_FLAG));
            return result;
        }
    }
    @Override protected void onDraw(Canvas canvas){
        int w=getWidth(),h=getHeight();
        if(isFocused() || isAccessibilityFocused()){
            ink.setColor(AMBER);
            ink.setStyle(Paint.Style.FILL);
            canvas.drawCircle(cornerX()*w,cornerY()*h,host.dp(14),ink);
        }
        ink.setStyle(Paint.Style.STROKE);ink.setStrokeWidth(host.dp(1));ink.setColor(Color.WHITE);
        if(free){
            for(int i=0;i<8;i+=2){
                int n=(i+2)%8;
                canvas.drawLine(points[i]*w,points[i+1]*h,points[n]*w,points[n+1]*h,ink);
                canvas.drawCircle(points[i]*w,points[i+1]*h,host.dp(10),ink);
            }
            return;
        }
        RectF r=new RectF(box.left*w,box.top*h,box.right*w,box.bottom*h);
        int save=canvas.save();canvas.clipOutRect(r);canvas.drawColor(0x99000000);canvas.restoreToCount(save);
        canvas.drawRect(r,ink);ink.setColor(0x90ffffff);
        if(touching || slider.isPressed())for(int i=1;i<3;i++){
            float a=r.left+r.width()*i/3,b=r.top+r.height()*i/3;
            canvas.drawLine(a,r.top,a,r.bottom,ink);canvas.drawLine(r.left,b,r.right,b,ink);
        }
        ink.setStrokeWidth(host.dp(3));ink.setColor(Color.WHITE);
        float inset=ink.getStrokeWidth()/2;
        for(int i=0;i<8;i+=2){
            float a=UNIT[i]==0?r.left+inset:r.right-inset,b=UNIT[i+1]==0?r.top+inset:r.bottom-inset;
            canvas.drawLine(a,b,a+(1-2*UNIT[i])*host.dp(16),b,ink);
            canvas.drawLine(a,b,a,b+(1-2*UNIT[i+1])*host.dp(16),ink);
        }
    }
    static boolean convex(float[] points){
        for(int i=0;i<8;i+=2){
            int j=(i+2)%8,k=(i+4)%8;
            if((points[j]-points[i])*(points[k+1]-points[j+1])
                    -(points[j+1]-points[i+1])*(points[k]-points[j])<.01f)return false;
        }
        return true;
    }
    private static float clamp(float n,float low,float high){return Math.max(low,Math.min(high,n));}
    // The touch handle and the accessible cursor share the same crop constraints.
    private void adjustCorner(int index,float a,float b,boolean discrete,boolean vertical){
        if(free){
            float u=points[index],v=points[index+1];
            points[index]=clamp(a,UNIT[index]*.51f,UNIT[index]*.51f+.49f);
            points[index+1]=clamp(b,UNIT[index+1]*.51f,UNIT[index+1]*.51f+.49f);
            if(!convex(points)){points[index]=u;points[index+1]=v;}
            return;
        }
        boolean left=UNIT[index]==0,top=UNIT[index+1]==0;
        float u=left?before.right:before.left,v=top?before.bottom:before.top;
        float maxW=left?u:1-u,maxH=top?v:1-v;
        float w=clamp(left?u-a:a-u,.04f,maxW),h=clamp(top?v-b:b-v,.04f,maxH);
        if(ratio>0){
            float r=ratio*getHeight()/getWidth();
            float desired=discrete?(vertical?h*r:w):Math.max(w,h*r);
            w=Math.min(Math.min(maxW,maxH*r),Math.max(desired,Math.max(.04f,.04f*r)));
            h=w/r;
        }
        box.set(left?u-w:u,top?v-h:v,left?u:u+w,top?v:v+h);
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        float a=e.getX()/getWidth(),b=e.getY()/getHeight();
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN -> {
                touching=true;invalidate();x=a;y=b;before.set(box);System.arraycopy(points,0,old,0,8);
                handle=-1;float best=host.dp(36);
                for(int i=0;i<8;i+=2){
                    float u=free?points[i]:box.left+UNIT[i]*box.width();
                    float v=free?points[i+1]:box.top+UNIT[i+1]*box.height();
                    float d=(float)Math.hypot((a-u)*getWidth(),(b-v)*getHeight());
                    if(d<best){handle=i;best=d;}
                }
            }
            case MotionEvent.ACTION_MOVE -> {
                if(handle>=0){
                    corner=handle;
                    adjustCorner(handle,a,b,false,false);
                }else if(!free){
                    box.offsetTo(clamp(before.left+a-x,0,1-before.width()),clamp(before.top+b-y,0,1-before.height()));
                }
                invalidate();
            }
            case MotionEvent.ACTION_UP -> {touching=false;super.performClick();refresh();remember();}
            case MotionEvent.ACTION_CANCEL -> {touching=false;box.set(before);System.arraycopy(old,0,points,0,8);describeCorner();invalidate();}
        }
        return true;
    }
}
