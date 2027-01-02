package dev.picbranch;

import static dev.picbranch.AppLanguage.text;
import android.app.Activity;
import android.app.AlertDialog;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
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
        TextView preview=BrowseVisual.label(context,16);
        preview.setId(R.id.pb_pixel_summary);
        preview.setBackground(GlassPane.panel(preview,12));
        preview.setPaddingRelative(gap*2,gap,gap*2,gap);
        preview.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);
        body.addView(preview,-1,-2);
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
        class Preview implements TextWatcher {
            @Override public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            @Override public void onTextChanged(CharSequence s,int start,int before,int count){}
            @Override public void afterTextChanged(Editable s){update(false);}

            void update(boolean apply){
                for(EditText field:fields)if(field.getError()!=null)field.setError(null);
                for(int i=0;i<fields.length;i++){
                    EditText field=fields[i];
                    try{
                        values[i]=field.length()==0?0:Integer.parseInt(field.getText().toString());
                        if(values[i]<0)throw new NumberFormatException();
                    }catch(NumberFormatException invalid){
                        error(i,R.string.pb_pixel_invalid,apply);
                        return;
                    }
                    if(i%2==1 && values[i]!=0 && values[i]<values[i-1]){
                        error(i,R.string.pb_pixel_inverted,apply);
                        return;
                    }
                }
                Pixels range=new Pixels(values[0],values[1],values[2],values[3]);
                preview.setText(TopSearch.summary(range));
                BrowseVisual.icon(preview,R.drawable.ic_search_pixels);
                if(apply){
                    dialog.dismiss();
                    submit.accept(values[0]==0 && values[1]==0 && values[2]==0 && values[3]==0?null:range);
                }
            }

            void error(int index,int message,boolean apply){
                preview.setText(text(R.string.pb_pixel_error,text(labels[index]),text(message)));
                BrowseVisual.icon(preview,R.drawable.ic_visual_alert);
                if(apply){
                    fields[index].setError(text(message));
                    fields[index].requestFocus();
                }
            }
        }
        Preview watcher=new Preview();
        for(EditText field:fields)field.addTextChangedListener(watcher);
        watcher.update(false);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->watcher.update(true));
        return dialog;
    }
}
