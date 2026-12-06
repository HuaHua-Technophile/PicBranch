package dev.picbranch;

import android.graphics.drawable.Drawable;
import android.widget.TextView;
import androidx.core.view.ViewCompat;

/** Adds a decorative icon without splitting a setting label into separate accessibility nodes. */
public final class SettingsIcons {
    private SettingsIcons() {}

    public static void heading(TextView label,int iconResource){
        attach(label,iconResource);
        ViewCompat.setAccessibilityHeading(label,true);
    }

    static void action(TextView label,int iconResource){
        attach(label,iconResource);
    }

    static void centeredAction(TextView label,int iconResource){
        attach(label,iconResource);
        int minimum=Math.max(label.getPaddingStart(),label.getPaddingEnd());
        label.addOnLayoutChangeListener((view,left,top,right,bottom,oldLeft,oldTop,oldRight,oldBottom)->{
            if(right-left==oldRight-oldLeft)return;
            int iconSpace=label.getCompoundPaddingStart()-label.getPaddingStart();
            int textWidth=(int)Math.ceil(label.getPaint().measureText(label.getText().toString()));
            int padding=Math.max(minimum,(label.getWidth()-iconSpace-textWidth)/2);
            if(padding!=label.getPaddingStart() || padding!=label.getPaddingEnd())
                label.setPaddingRelative(padding,label.getPaddingTop(),padding,label.getPaddingBottom());
        });
    }

    private static void attach(TextView label,int iconResource){
        Drawable icon=label.getContext().getDrawable(iconResource).mutate();
        int size=dp(label,16);
        icon.setBounds(0,0,size,size);
        icon.setTintList(label.getTextColors());
        label.setCompoundDrawablePadding(UiSpacing.pxFor(label.getContext(),6));
        label.setCompoundDrawablesRelative(icon,null,null,null);
    }

    private static int dp(TextView view,int value){
        return Math.round(value*view.getResources().getDisplayMetrics().density);
    }
}
