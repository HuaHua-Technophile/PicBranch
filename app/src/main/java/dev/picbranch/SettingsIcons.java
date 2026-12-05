package dev.picbranch;

import android.graphics.drawable.Drawable;
import android.widget.TextView;
import androidx.core.view.ViewCompat;

/** Adds a decorative icon without splitting a setting label into separate accessibility nodes. */
final class SettingsIcons {
    private SettingsIcons() {}

    static void heading(TextView label,int iconResource){
        attach(label,iconResource);
        ViewCompat.setAccessibilityHeading(label,true);
    }

    static void action(TextView label,int iconResource){
        attach(label,iconResource);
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
