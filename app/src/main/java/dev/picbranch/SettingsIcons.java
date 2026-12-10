package dev.picbranch;

import android.graphics.drawable.Drawable;
import android.view.View;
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

    /**
     * A compact icon that stays glued to its label inside a stretched control.
     *
     * <p>A compound drawable is not part of the centred text run: in a segment that is stretched
     * wider than its content, the glyph pins to the left edge while the word centres in what is
     * left, leaving a visible gap. Equalising the side padding re-centres the pair instead.
     */
    static void compactCenteredAction(TextView label,int iconResource){
        attach(label,iconResource,14,3);
        centerPair(label);
    }

    /** A trailing affordance such as the chevron of a row that opens another panel. */
    static void trailing(TextView label,int iconResource){
        attach(label,iconResource,16,6,true);
    }

    static void centeredAction(TextView label,int iconResource){
        attach(label,iconResource);
        centerPair(label);
    }

    /** Keeps the glyph next to its word by splitting the leftover width into equal padding. */
    private static void centerPair(TextView label){
        int minimum=Math.max(label.getPaddingStart(),label.getPaddingEnd());
        label.setTag(R.id.pb_centered_label_padding,minimum);
        label.addOnLayoutChangeListener((view,left,top,right,bottom,oldLeft,oldTop,oldRight,oldBottom)->{
            if(right-left==oldRight-oldLeft)return;
            int iconSpace=label.getCompoundPaddingStart()-label.getPaddingStart();
            int textWidth=(int)Math.ceil(label.getPaint().measureText(label.getText().toString()));
            int padding=Math.max(minimum,(label.getWidth()-iconSpace-textWidth)/2);
            if(padding!=label.getPaddingStart() || padding!=label.getPaddingEnd())
                label.setPaddingRelative(padding,label.getPaddingTop(),padding,label.getPaddingBottom());
        });
    }

    static int horizontalPadding(View label){
        Object base=label.getTag(R.id.pb_centered_label_padding);
        return base instanceof Integer inset?2*inset:label.getPaddingStart()+label.getPaddingEnd();
    }

    // Leave visual centering padding out of the next intrinsic measurement.
    static int naturalWidth(TextView label){
        int text=(int)Math.ceil(label.getPaint().measureText(label.getText().toString()));
        int icon=label.getCompoundPaddingStart()-label.getPaddingStart();
        return text+icon+horizontalPadding(label);
    }

    private static void attach(TextView label,int iconResource){
        attach(label,iconResource,16,6,false);
    }

    private static void attach(TextView label,int iconResource,int sizeDp,int gapDp){
        attach(label,iconResource,sizeDp,gapDp,false);
    }

    private static void attach(TextView label,int iconResource,int sizeDp,int gapDp,boolean trailing){
        Drawable icon=label.getContext().getDrawable(iconResource).mutate();
        int size=dp(label,sizeDp);
        icon.setBounds(0,0,size,size);
        icon.setTintList(label.getTextColors());
        label.setCompoundDrawablePadding(UiSpacing.pxFor(label.getContext(),gapDp));
        if(trailing)label.setCompoundDrawablesRelative(null,null,icon,null);
        else label.setCompoundDrawablesRelative(icon,null,null,null);
    }

    private static int dp(TextView view,int value){
        return Math.round(value*view.getResources().getDisplayMetrics().density);
    }
}
