package dev.picbranch;

import android.content.Context;
import android.graphics.Canvas;
import android.widget.RadioGroup;

/** Keeps RadioGroup's checked state and callbacks while drawing one moving selection. */
class AnimatedRadioGroup extends RadioGroup {
    private final SelectionPlate plate;
    private OnCheckedChangeListener listener;

    AnimatedRadioGroup(Context context,int insetDp){
        this(context,insetDp,insetDp);
    }

    AnimatedRadioGroup(Context context,int horizontalInsetDp,int verticalInsetDp){
        super(context);
        setWillNotDraw(false);
        plate=new SelectionPlate(this,horizontalInsetDp,verticalInsetDp,10);
        super.setOnCheckedChangeListener((group,id)->{
            plate.select(findViewById(id),true);
            if(listener!=null)listener.onCheckedChanged(group,id);
        });
    }

    @Override public void setOnCheckedChangeListener(OnCheckedChangeListener listener){
        this.listener=listener;
    }

    @Override protected void onLayout(boolean changed,int left,int top,int right,int bottom){
        super.onLayout(changed,left,top,right,bottom);
        layoutSelection();
    }

    /** Grid subclasses lay out their own cells. */
    final void layoutSelection(){plate.layout(findViewById(getCheckedRadioButtonId()));}

    final void replaySelectionFrom(int previous){
        var start=getChildAt(previous);
        var target=findViewById(getCheckedRadioButtonId());
        if(start==null || target==null || start==target)return;
        plate.select(start,false);
        plate.select(target,true);
    }

    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        plate.draw(canvas);
    }

    @Override protected void onDetachedFromWindow(){
        plate.detach();
        super.onDetachedFromWindow();
    }
}
