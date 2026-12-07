package dev.picbranch;

import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.View;
import android.view.ViewOutlineProvider;

/** Short, low-contrast shadows for adjacent content surfaces. */
public final class CompactShadow {
    public static final int EDGE_DP=4;

    private CompactShadow(){}

    public static GradientDrawable edge(boolean above){
        return new GradientDrawable(above?GradientDrawable.Orientation.TOP_BOTTOM:GradientDrawable.Orientation.BOTTOM_TOP,
                new int[]{Color.TRANSPARENT,0x04000000,0x16000000});
    }

    public static void lift(View surface,int radiusDp){
        float density=surface.getResources().getDisplayMetrics().density;
        int radius=Math.round(radiusDp*density);
        boolean tintShadow=Build.VERSION.SDK_INT>=28;
        surface.setOutlineProvider(new ViewOutlineProvider(){
            @Override public void getOutline(View view,Outline outline){
                outline.setRoundRect(0,0,view.getWidth(),view.getHeight(),radius);
                outline.setAlpha(tintShadow?.60f:.22f);
            }
        });
        surface.setElevation(density);
        if(Build.VERSION.SDK_INT>=28){
            // Keep the surface translucent without letting its own shadow darken the face.
            surface.setOutlineAmbientShadowColor(0x52000000);
            surface.setOutlineSpotShadowColor(0x52000000);
        }
    }
}
