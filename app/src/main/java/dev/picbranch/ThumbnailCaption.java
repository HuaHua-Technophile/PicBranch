package dev.picbranch;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Shared by live thumbnails and previews. The first visible line sets the fade boundary. */
class ThumbnailCaption extends LinearLayout {
    private boolean shaded;
    private Paint shade;
    private int start=-1,end=-1;

    ThumbnailCaption(Context context){
        super(context);
        setOrientation(VERTICAL);
    }

    static int albumBottomDp(boolean narrow){return narrow?2:3;}

    final void setShaded(boolean enabled){
        if(shaded==enabled)return;
        shaded=enabled;
        invalidate();
    }

    @Override protected void dispatchDraw(Canvas canvas){
        if(shaded){
            for(int i=0;i<getChildCount();i++){
                if(!(getChildAt(i) instanceof TextView label) || label.getVisibility()!=VISIBLE
                        || label.getHeight()==0 || label.length()==0)continue;
                int top=label.getTop()+Math.max(0,label.getBaseline()+(int)Math.floor(label.getPaint().ascent()));
                int bottom=getHeight();
                if(top>=bottom)break;
                if(shade==null)shade=new Paint();
                if(start!=top || end!=bottom){
                    start=top;
                    end=bottom;
                    shade.setShader(new LinearGradient(0,top,0,bottom,0,0xb3000000,Shader.TileMode.CLAMP));
                }
                canvas.drawRect(0,top,getWidth(),bottom,shade);
                break;
            }
        }
        super.dispatchDraw(canvas);
    }
}
