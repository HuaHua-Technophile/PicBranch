package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckedTextView;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

/** A compact selection control backed by the application's themed dialog. */
public final class DialogChoice extends Button {
    private final String[] labels;
    private int selected;
    private AlertDialog popup;

    public DialogChoice(Activity host,String title,String[] labels,int index,int defaultIndex,IntConsumer changed){
        this(host,title,labels,index,defaultIndex,changed,null);
    }

    public DialogChoice(Activity host,String title,String[] labels,int index,int defaultIndex,IntConsumer changed,IntFunction<Drawable> previews){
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
            popup=create(host,title,labels,selected,defaultIndex,choose,previews);
            show(host,popup);
        });
    }

    public static AlertDialog create(Activity host,String title,String[] labels,int selected,int defaultIndex,
                                     IntConsumer choose,IntFunction<Drawable> previews){
        AlertDialog.Builder builder=Appearance.dialog(host).setTitle(title).setNegativeButton(text(R.string.pb_action_cancel),null)
                .setNeutralButton(SettingsDefaults.label(),(dialog,button)->choose.accept(defaultIndex));
        return options(builder,labels,selected,(dialog,next)->{
            dialog.dismiss();
            choose.accept(next);
        },previews).create();
    }

    public static void show(Activity host,AlertDialog dialog){
        dialog.show();
        Appearance.styleSettingsDialog(host,dialog);
    }

    private static AlertDialog.Builder options(AlertDialog.Builder builder,String[] labels,int selected,
                                                DialogInterface.OnClickListener changed,IntFunction<Drawable> previews){
        if(previews==null)return builder.setSingleChoiceItems(labels,selected,changed);
        var context=builder.getContext();
        Drawable[] icons=new Drawable[labels.length];
        for(int i=0;i<icons.length;i++)icons[i]=previews.apply(i);
        int gap=Math.round(8*context.getResources().getDisplayMetrics().density);
        int height=Math.round(58*context.getResources().getDisplayMetrics().density);
        ArrayAdapter<String> rows=new ArrayAdapter<>(context,android.R.layout.select_dialog_singlechoice,labels){
            @Override public View getView(int position,View reusable,ViewGroup parent){
                CheckedTextView row=(CheckedTextView)super.getView(position,reusable,parent);
                row.setSingleLine(false);
                row.setEllipsize(null);
                row.setCompoundDrawablePadding(gap);
                row.setCompoundDrawablesRelativeWithIntrinsicBounds(icons[position],null,null,null);
                row.setMinHeight(height);
                return row;
            }
        };
        return builder.setSingleChoiceItems(rows,selected,changed);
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
