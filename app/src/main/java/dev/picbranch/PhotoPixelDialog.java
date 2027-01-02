package dev.picbranch;

import static dev.picbranch.AppLanguage.text;
import android.app.Activity;
import android.app.AlertDialog;
import android.text.InputType;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import dev.picbranch.core.PhotoSearch.Pixels;
import java.util.function.Consumer;

final class PhotoPixelDialog {
    private PhotoPixelDialog(){}

    static AlertDialog show(Activity host,Pixels current,Consumer<Pixels> submit){
        var builder=Appearance.dialog(host).setTitle(text(R.string.pb_search_pixels));
        var context=builder.getContext();
        var body=new LinearLayout(context);
        body.setOrientation(LinearLayout.VERTICAL);
        int gap=UiSpacing.pxFor(host,8);
        body.setPadding(2*gap,gap,2*gap,gap);
        int[] labels={R.string.pb_pixel_min_width,R.string.pb_pixel_max_width,
                R.string.pb_pixel_min_height,R.string.pb_pixel_max_height};
        int[] ids={R.id.pb_pixel_min_width,R.id.pb_pixel_max_width,R.id.pb_pixel_min_height,R.id.pb_pixel_max_height};
        int[] values=current==null?new int[4]:new int[]{current.minWidth(),current.maxWidth(),current.minHeight(),current.maxHeight()};
        var fields=new EditText[4];
        var config=context.getResources().getConfiguration();
        boolean stack=config.screenWidthDp<320 || config.fontScale>1.3f;
        LinearLayout row=body;
        for(int i=0;i<fields.length;i++){
            if(!stack && i%2==0){
                row=new LinearLayout(context);
                body.addView(row,-1,-2);
            }
            var cell=new LinearLayout(context);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setPadding(gap/2,0,gap/2,gap);
            if(stack)body.addView(cell,-1,-2);
            else row.addView(cell,new LinearLayout.LayoutParams(0,-2,1));
            TextView label=BrowseVisual.label(context,14);
            label.setText(text(labels[i]));
            label.setLabelFor(ids[i]);
            cell.addView(label,-1,-2);
            EditText field=fields[i]=new EditText(context);
            field.setId(ids[i]);
            field.setSingleLine(true);
            field.setInputType(InputType.TYPE_CLASS_NUMBER);
            field.setHint(text(R.string.pb_pixel_any));
            field.setMinHeight(Math.round(48*context.getResources().getDisplayMetrics().density));
            field.setImeOptions((i==3?EditorInfo.IME_ACTION_DONE:EditorInfo.IME_ACTION_NEXT)
                    |EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
            if(values[i]>0)field.setText(String.format(AppLanguage.locale(),"%d",values[i]));
            cell.addView(field,-1,-2);
        }
        TextView hint=BrowseVisual.label(context,13);
        hint.setText(text(R.string.pb_pixel_hint));
        hint.setTextColor(Appearance.color(host,R.color.pb_secondary));
        body.addView(hint,-1,-2);
        ScrollView scroll=new ScrollView(context);
        scroll.addView(body);
        var dialog=AlbumPresentation.show(host,builder.setView(scroll)
                .setNeutralButton(text(R.string.pb_pixel_clear),(d,i)->submit.accept(null))
                .setNegativeButton(text(R.string.pb_action_cancel),null)
                .setPositiveButton(text(R.string.pb_action_apply),null));
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            for(int i=0;i<fields.length;i++){
                EditText field=fields[i];
                field.setError(null);
                try{
                    values[i]=field.length()==0?0:Integer.parseInt(field.getText().toString());
                    if(values[i]<0)throw new NumberFormatException();
                }catch(NumberFormatException invalid){
                    field.setError(text(R.string.pb_pixel_invalid));
                    field.requestFocus();
                    return;
                }
                if(i%2==1 && values[i]!=0 && values[i]<values[i-1]){
                    field.setError(text(R.string.pb_pixel_inverted));
                    field.requestFocus();
                    return;
                }
            }
            dialog.dismiss();
            submit.accept(values[0]==0 && values[1]==0 && values[2]==0 && values[3]==0?null:
                    new Pixels(values[0],values[1],values[2],values[3]));
        });
        return dialog;
    }
}
