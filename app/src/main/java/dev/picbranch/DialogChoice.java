package dev.picbranch;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.Button;
import java.util.function.IntConsumer;

/** A compact selection control backed by the application's themed dialog. */
public final class DialogChoice extends Button {
    private final String[] labels;
    private int selected;
    private AlertDialog popup;

    public DialogChoice(Activity host,String title,String[] labels,int index,int defaultIndex,IntConsumer changed){
        super(host,null,android.R.attr.borderlessButtonStyle);
        this.labels=labels;
        setAllCaps(false);
        setTextSize(14);
        setTextColor(Appearance.color(host,R.color.pb_accent));
        setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        setMinHeight(dp(host,48));
        setMaxLines(2);
        setEllipsize(TextUtils.TruncateAt.END);
        setContentDescription(title);
        Drawable arrow=host.getDrawable(R.drawable.ic_chevron_down).mutate();
        int icon=dp(host,18);
        arrow.setBounds(0,0,icon,icon);
        arrow.setTint(Appearance.color(host,R.color.pb_accent));
        setCompoundDrawablesRelative(null,null,arrow,null);
        setCompoundDrawablePadding(dp(host,5));
        select(index);
        IntConsumer choose=next->{if(next!=selected){select(next);changed.accept(next);}};
        setOnClickListener(v->{
            if(popup!=null && popup.isShowing())return;
            popup=Appearance.dialog(host).setTitle(title).setNegativeButton("取消",null)
                    .setNeutralButton(SettingsDefaults.LABEL,(d,button)->choose.accept(defaultIndex))
                    .setSingleChoiceItems(labels,selected,(d,next)->{
                        d.dismiss();
                        choose.accept(next);
                    }).show();
            Appearance.styleDialog(host,popup);
        });
    }

    public void select(int index){
        selected=index;
        setText(labels[index]);
        androidx.core.view.ViewCompat.setStateDescription(this,labels[index]);
    }

    @Override protected void onDetachedFromWindow(){
        if(popup!=null){popup.dismiss();popup=null;}
        super.onDetachedFromWindow();
    }
    private static int dp(Activity a,int value){return Math.round(a.getResources().getDisplayMetrics().density*value);}
}
