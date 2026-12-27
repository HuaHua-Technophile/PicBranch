package dev.picbranch.ui;

import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;

import android.widget.TextView;
import dev.picbranch.R;
import java.util.function.IntConsumer;
import static dev.picbranch.ui.MarkupStroke.*;
import static dev.picbranch.ui.MarkupLabel.Style;

final class MarkupTools {
    private static final int GOLD=0xffffbb00;
    // Keep pixelation first and the rectangular mask beside it, before decorative patterns.
    private static final int MASK_INDEX=1;
    private static final int[] COLORS={0xffef4444,0xffff822e,0xffffd34d,0xff3bd671,0xff31dbef,
            0xff3686ff,0xffa474ed,0xffff71ad,Color.WHITE,Color.BLACK};
    private final EditorActivity host;
    private final String tool;
    private int color=Color.WHITE;
    private float x=.5f,y=.5f,scale=.084f,angle;
    private int alpha=255;
    private boolean bold;
    private Style style=Style.PLAIN;
    private String text="";
    private LabelView label;
    private android.graphics.Bitmap imported;
    private int generation;
    private int property;

    static void open(EditorActivity host,String tool) {
        MarkupTools tools=new MarkupTools(host,tool);
        if(tool.equals("draw") || tool.equals("mosaic")) tools.board();
        else tools.labels();
    }

    private MarkupTools(EditorActivity host,String tool){
        this.host=host;
        this.tool=tool;
    }

    private LinearLayout row(boolean scroll){
        LinearLayout row=new LinearLayout(host);
        row.setGravity(Gravity.CENTER_VERTICAL);
        if(scroll) {
            HorizontalScrollView hsv=new HorizontalScrollView(host);
            hsv.setHorizontalScrollBarEnabled(false);
            hsv.addView(row);
            host.panel.addView(hsv,-1,-2);
        } else host.panel.addView(row,-1,-2);
        return row;
    }

    private TextView item(LinearLayout row,String title,Runnable click) {
        TextView v=new TextView(host);
        v.setText(title);
        v.setTextColor(Color.WHITE);
        v.setTextSize(14);
        v.setGravity(Gravity.CENTER);
        v.setMinWidth(host.dp(48));
        v.setPadding(host.dp(10),0,host.dp(10),0);
        if(click!=null) v.setOnClickListener(t->click.run());
        row.addView(v,-2,host.dp(48));
        return v;
    }

    private void choose(LinearLayout row,int selected){
        for(int i=0;i<row.getChildCount();i++){
            TextView t=(TextView)row.getChildAt(i);
            if(t.getTag() instanceof Runnable) continue;
            t.setSelected(i==selected);
            t.setTextColor(Color.WHITE);
        }
    }

    private android.graphics.drawable.Drawable card(boolean selected){
        GradientDrawable tile=new GradientDrawable();
        tile.setColor(0xff262626);
        tile.setCornerRadius(host.dp(12));
        android.graphics.drawable.InsetDrawable fill=new android.graphics.drawable.InsetDrawable(tile,host.dp(5));
        if(!selected)return fill;
        GradientDrawable ring=new GradientDrawable();
        ring.setStroke(host.dp(3),GOLD);
        ring.setCornerRadius(host.dp(17));
        return new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{ring,fill});
    }

    private void icon(TextView choice,int index) {
        if(tool.equals("sticker")) return;
        int w=host.dp(40),h=host.dp(26);
        android.graphics.Bitmap tile=android.graphics.Bitmap.createBitmap(w,h,android.graphics.Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(tile);
        if(tool.equals("draw")){
            Shape shape=Shape.values()[index];
            float[] path=shape==Shape.PEN || shape==Shape.HIGHLIGHT ?
                    new float[]{.13f,.8f,.3f,0,.43f,.5f,.57f,.95f,.87f,.18f} :
                    new float[]{.19f,.82f,.81f,.18f};
            new MarkupStroke(shape,Texture.NONE,shape==Shape.HIGHLIGHT?.24f:.08f,Color.WHITE,path).draw(c,null);
        }else if(tool.equals("mosaic")){
            String[] symbols={"▦","⬡","╱╱","◩","◉","⠿","♥","🥝","🍉","🌸","★","■"};
            android.graphics.Paint paint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            paint.setTextSize(h*.76f);
            paint.setColor(Color.WHITE);
            paint.setTextAlign(android.graphics.Paint.Align.CENTER);
            if(index==MASK_INDEX){
                c.drawRect(w*.08f,h*.12f,w*.92f,h*.88f,paint);
                paint.setColor(Color.BLACK);
                c.drawRect(w*.13f,h*.20f,w*.87f,h*.80f,paint);
            }else{
                int pattern=index>MASK_INDEX?index-1:index;
                c.drawText(symbols[pattern],w/2f,(h-paint.ascent()-paint.descent())/2,paint);
            }
        }else{
            new MarkupLabel("Aa",.5f,.5f,index==Style.REPEAT.ordinal()?.27f:.44f,
                    index==Style.REPEAT.ordinal()?-25:0,Color.WHITE,255,Style.values()[index],false).draw(c);
        }
        android.graphics.drawable.BitmapDrawable icon=new android.graphics.drawable.BitmapDrawable(host.getResources(),tile);
        icon.setBounds(0,0,w,h);
        choice.setCompoundDrawables(null,icon,null,null);
        choice.setCompoundDrawablePadding(host.dp(3));
    }

    private void choices(LinearLayout row,String[] titles,int active,IntConsumer onClick){
        for(int i=0;i<titles.length;i++){
            int index=i;
            TextView choice=item(row,titles[i],()->{
                choose(row,index);
                onClick.accept(index);
            });
            choice.setFocusable(true);
            choice.setMinWidth(host.dp(88));
            choice.setSingleLine();
            choice.setPadding(host.dp(14),0,host.dp(14),0);
            choice.setTextSize(13);
            LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-2,host.dp(74));
            params.setMargins(host.dp(1),host.dp(3),host.dp(1),host.dp(3));
            choice.setLayoutParams(params);
            android.graphics.drawable.StateListDrawable skin=new android.graphics.drawable.StateListDrawable();
            skin.addState(new int[]{android.R.attr.state_selected},card(true));
            skin.addState(new int[]{android.R.attr.state_focused},card(true));
            skin.addState(new int[]{android.R.attr.state_pressed},card(true));
            skin.addState(new int[]{},card(false));
            choice.setBackground(skin);
            icon(choice,index);
        }
        choose(row,active);
    }

    private void colors(LinearLayout row,IntConsumer consumer){
        String[] names=host.getResources().getStringArray(R.array.markup_colors);
        for(int i=0;i<COLORS.length;i++){
            int swatch=COLORS[i];
            TextView v=item(row,"",null);
            v.setContentDescription(names[i]);
            GradientDrawable dot=new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL);
            dot.setColor(swatch);
            dot.setSize(host.dp(28),host.dp(28));
            Runnable refresh=()->{
                dot.setStroke(host.dp(color==swatch?3:1),color==swatch?GOLD:0xff888888);
                v.setSelected(color==swatch);
            };
            refresh.run();
            v.setCompoundDrawablesWithIntrinsicBounds(dot,null,null,null);
            v.setTag(refresh);
            v.setOnClickListener(t->{
                color=swatch;
                for(int j=0;j<row.getChildCount();j++){
                    if(row.getChildAt(j).getTag() instanceof Runnable r) r.run();
                }
                consumer.accept(swatch);
            });
        }
    }

    private void slider(LinearLayout row,int title,int progress,int max,IntConsumer callback){
        PlaybackSeekBar bar=new PlaybackSeekBar(host);
        bar.setMax(max);
        bar.setProgress(progress);
        bar.setContentDescription(host.getString(title));
        bar.setProgressTintList(ColorStateList.valueOf(GOLD));
        bar.setThumbTintList(ColorStateList.valueOf(GOLD));
        int[] start={progress};
        bar.bind(()->start[0]=bar.getProgress(),callback,callback,()->{
            bar.setProgress(start[0]);
            callback.accept(start[0]);
        });
        row.addView(bar,new LinearLayout.LayoutParams(0,host.dp(48),1));
    }

    private void board(){
        boolean mosaic=tool.equals("mosaic");
        MarkupBoard board=new MarkupBoard(host);
        board.setContentDescription(host.getString(mosaic?R.string.markup_mosaic:R.string.markup_drawing));
        host.stage.addView(board,-1,-1);
        board.texture=mosaic?Texture.PIXEL:Texture.NONE;
        board.width=mosaic?.09f:.012f;
        color=board.color;
        LinearLayout controls=row(false);
        host.hasDraft=board::canUndo;
        board.changed=()->{
            host.boardControls(()->board.step(-1),()->board.step(1),board.canUndo(),board.canRedo());
        };
        board.changed.run();
        TextView size=item(controls,host.getString(R.string.markup_size),null);
        slider(controls,R.string.markup_size,mosaic?90:12,mosaic?350:100,v->board.width=Math.max(2,v)/1000f);
        View thickness=controls.getChildAt(controls.getChildCount()-1);
        TextView hint=new TextView(host);
        hint.setTextColor(Color.WHITE);
        hint.setTextSize(13);
        hint.setText(R.string.markup_mask_hint);
        hint.setVisibility(View.GONE);
        controls.addView(hint,new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout options=row(true);
        TextView erase=item(controls,host.getString(R.string.markup_eraser),null);
        erase.setOnClickListener(t->{
            board.cancelStroke();
            size.setVisibility(View.VISIBLE);
            thickness.setVisibility(View.VISIBLE);
            hint.setVisibility(View.GONE);
            board.texture=Texture.ERASE;
            board.shape=Shape.PEN;
            erase.setSelected(true);
            erase.setTextColor(GOLD);
            choose(options,-1);
        });
        var names=new java.util.ArrayList<>(java.util.Arrays.asList(
                host.getResources().getStringArray(mosaic?R.array.markup_patterns:R.array.markup_pens)));
        if(mosaic)names.add(MASK_INDEX,host.getString(R.string.markup_solid_mask));
        choices(options,names.toArray(new String[0]),0,i->{
            board.cancelStroke();
            boolean mask=mosaic && i==MASK_INDEX;
            int pattern=i>MASK_INDEX?i-1:i;
            board.texture=mask?Texture.BLACK:mosaic?Texture.values()[pattern+1]:Texture.NONE;
            board.shape=mask?Shape.FILL:mosaic?Shape.PEN:Shape.values()[i];
            size.setVisibility(mask?View.GONE:View.VISIBLE);
            thickness.setVisibility(mask?View.GONE:View.VISIBLE);
            hint.setVisibility(mask?View.VISIBLE:View.GONE);
            erase.setSelected(false);
            erase.setTextColor(Color.WHITE);
        });
        if(!mosaic) colors(row(true),v->board.color=v);
        host.onApply=()->{ if(board.canUndo()) host.commit(board.snapshot()); };
    }

    private MarkupLabel snapshot(){
        return new MarkupLabel(text,x,y,scale,angle,color,alpha,style,bold,imported);
    }

    private void labels(){
        boolean sticker=tool.equals("sticker");
        if(tool.equals("watermark")) {
            style=Style.REPEAT;
            angle=-28;
            alpha=105;
            scale=.05f;
        }
        label=new LabelView();
        label.setContentDescription(host.getString(R.string.markup_move));
        host.stage.addView(label,-1,-1);
        host.hasDraft=()->imported!=null || !text.trim().isEmpty();
        if(sticker){
            scale=.21f;
            String[] icons="❤️ ⭐ 🌟 🎉 🌸 ☀️ 🌙 ✨ 🔥 🌈 🎂 🍒 🍉 🥝 🍀 🐱 🐼 🐶 🐰 🦊 😊 😍 😂 😎 😭 🙈 👍 💯 👑 💬 🕶️ 🎀 📌 ✅ ❌ ❗ ❓".split(" ");

            LinearLayout stickers=row(true);
            LinearLayout ink=row(true);
            ink.setVisibility(View.GONE);
            colors(ink,v->label.invalidate());
            String[] entries=new String[icons.length+2];
            entries[0]="+";
            entries[1]="✍";
            System.arraycopy(icons,0,entries,2,icons.length);
            int[] active={-1};
            choices(stickers,entries,-1,i->{
                int revision=++generation;
                if(i==0){
                    choose(stickers,active[0]);
                    MarkupImport.pick(host,label,result->{
                        if(generation!=revision)return;
                        if(result!=null){
                            imported=result;
                            host.update();
                            ink.setVisibility(View.GONE);
                            choose(stickers,active[0]=0);
                            label.invalidate();
                        }
                    });
                }else if(i==1){
                    choose(stickers,active[0]);
                    FrameSignature.open(host,result->{
                        if(generation!=revision || result==null || !label.isAttachedToWindow())return;
                        imported=result;
                        host.update();
                        ink.setVisibility(View.VISIBLE);
                        choose(stickers,active[0]=1);
                        label.invalidate();
                    });
                }else{
                    active[0]=i;
                    ink.setVisibility(View.GONE);
                    imported=null;
                    text=icons[i-2];
                    host.update();
                    label.invalidate();
                }
            });
            stickers.getChildAt(0).setContentDescription(host.getString(R.string.markup_import));
            stickers.getChildAt(1).setContentDescription(host.getString(R.string.frame_signature));
            for(int i=0;i<stickers.getChildCount();i++) ((TextView)stickers.getChildAt(i)).setTextSize(26);
        } else {
            LinearLayout input=row(false);
            EditText field=new EditText(host);
            // Receiving focus from panel navigation must not open the IME.
            field.setShowSoftInputOnFocus(false);
            field.setOnFocusChangeListener((v,focused)->{
                if(!focused) field.setShowSoftInputOnFocus(false);
            });
            field.setOnClickListener(v->{
                field.setShowSoftInputOnFocus(true);
                field.requestFocus();
                InputMethodManager ime=host.getSystemService(InputMethodManager.class);
                if(ime!=null) ime.showSoftInput(field,0);
            });
            field.setTextColor(Color.WHITE);
            field.setHintTextColor(0xffababab);
            field.setHint(R.string.markup_type);
            field.setTextSize(16);
            field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(200)});
            field.setMaxLines(2);
            field.setText(text);
            field.setSelection(text.length());
            field.addTextChangedListener(new TextWatcher(){
                @Override public void beforeTextChanged(CharSequence s,int a,int b,int c){}
                @Override public void onTextChanged(CharSequence s,int a,int b,int c){}
                @Override public void afterTextChanged(Editable s){ text=s.toString(); label.invalidate(); host.update(); }
            });
            input.addView(field,new LinearLayout.LayoutParams(0,-2,1));
            TextView heavy=item(input,"B",null);
            heavy.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            heavy.setContentDescription(host.getString(R.string.markup_bold));
            heavy.setOnClickListener(t->{
                bold=!bold;
                heavy.setSelected(bold);
                heavy.setTextColor(bold?GOLD:Color.WHITE);
                label.invalidate();
            });
            LinearLayout styles=row(true);
            choices(styles,host.getResources().getStringArray(R.array.markup_styles),style.ordinal(),
                    i->{style=Style.values()[i];label.invalidate();});
            colors(styles,v->label.invalidate());
            host.onClose=()->{
                InputMethodManager ime=host.getSystemService(InputMethodManager.class);
                if(ime!=null) ime.hideSoftInputFromWindow(field.getWindowToken(),0);
            };
        }
        LinearLayout adjust=row(false);
        label.adjust=adjust;
        property(adjust);
        host.onApply=()->{if(imported!=null || !text.trim().isEmpty()) host.commit(snapshot());};
        host.update();
    }

    private void property(LinearLayout adjust){
        int[] names={R.string.markup_size,R.string.markup_angle,R.string.markup_alpha};
        int[] values={Math.round(scale*1000)-10,Math.round(angle)+180,alpha-1};
        int[] limits={590,360,254};
        adjust.removeAllViews();
        TextView switcher=item(adjust,host.getString(names[property])+" ▾",null);
        switcher.setTextColor(GOLD);
        switcher.setMaxWidth(host.dp(140));
        switcher.setOnClickListener(v->{
            android.widget.PopupMenu menu=new android.widget.PopupMenu(host,switcher);
            for(int i=0;i<names.length;i++) menu.getMenu().add(0,i,i,names[i]);
            menu.setOnMenuItemClickListener(option->{
                property=option.getItemId();
                property(adjust);
                return true;
            });
            menu.show();
        });
        slider(adjust,names[property],values[property],limits[property],v->{
            if(property==0) scale=(v+10)/1000f;
            else if(property==1) angle=v-180;
            else alpha=v+1;
            label.invalidate();
        });
    }

    private final class LabelView extends View {
        float oldX,oldY,oldAngle,oldScale,initialSpan,initialDirection;
        boolean pinched;
        LinearLayout adjust;
        LabelView(){
            super(host);
            setLayerType(View.LAYER_TYPE_SOFTWARE,null);
        }

        @Override protected void onDraw(Canvas c){
            snapshot().draw(c);
        }

        private float span(MotionEvent e){
            return Math.max(1,(float)Math.hypot(e.getX(1)-e.getX(),e.getY(1)-e.getY()));
        }
        private float direction(MotionEvent e){
            return (float)Math.toDegrees(Math.atan2(e.getY(1)-e.getY(),e.getX(1)-e.getX()));
        }
        private void place(float px,float py){
            x=Math.max(0,Math.min(1,px/getWidth()));
            y=Math.max(0,Math.min(1,py/getHeight()));
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN -> {
                    oldX=x;
                    oldY=y;
                    oldAngle=angle;
                    oldScale=scale;
                    pinched=false;
                    getParent().requestDisallowInterceptTouchEvent(true);
                    place(e.getX(),e.getY());
                }
                case MotionEvent.ACTION_POINTER_DOWN -> {
                    if(e.getPointerCount()==2){
                        initialSpan=span(e);
                        initialDirection=direction(e);
                        pinched=true;
                    }
                }
                case MotionEvent.ACTION_CANCEL -> {
                    x=oldX;
                    y=oldY;
                    angle=oldAngle;
                    scale=oldScale;
                    if(pinched) property(adjust);
                }
                case MotionEvent.ACTION_UP -> {
                    if(pinched) property(adjust);
                    else {
                        place(e.getX(),e.getY());
                        performClick();
                    }
                }
                case MotionEvent.ACTION_MOVE -> {
                    if(!pinched) place(e.getX(),e.getY());
                    else if(e.getPointerCount()==2){
                        place((e.getX()+e.getX(1))/2,(e.getY()+e.getY(1))/2);
                        scale=Math.max(.01f,Math.min(.6f,oldScale*span(e)/initialSpan));
                        angle=(oldAngle+direction(e)-initialDirection+540)%360-180;
                    }
                }
            }
            invalidate();
            return true;
        }
        @Override public boolean performClick(){
            super.performClick();
            return true;
        }
    }
}
