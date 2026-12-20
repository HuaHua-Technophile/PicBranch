package dev.picbranch.ui;

import static dev.picbranch.AppLanguage.text;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.format.Formatter;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import dev.picbranch.Appearance;
import dev.picbranch.R;
import dev.picbranch.core.HomePhotoId;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.function.BooleanSupplier;

/** A single photo snapshot. Never redirect pending edits when the reader changes pages. */
final class PhotoExifDialog {
    private final Activity activity;
    private final BooleanSupplier current;
    private final AlertDialog dialog;
    private final LinearLayout body;
    private final ScrollView scroll;
    private final Map<String,EditText> inputs=new LinkedHashMap<>();
    private final Button action,close;
    private PhotoExif data;
    private boolean saving;

    PhotoExifDialog(Activity activity,HomePhotoId item,String name,Executor executor,BooleanSupplier current,Runnable closed){
        this.activity=activity;
        this.current=current;
        body=new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        int padding=Math.round(24*activity.getResources().getDisplayMetrics().density);
        body.setPadding(padding,0,padding,padding/2);
        scroll=new ScrollView(activity);
        scroll.addView(body,-1,-2);
        dialog=Appearance.dialog(activity).setTitle(text(R.string.pb_reader_exif_info))
                .setView(scroll).setNegativeButton(text(R.string.pb_action_close),null)
                .setPositiveButton(text(R.string.pb_exif_edit),null).show();
        dialog.setOnDismissListener(d->closed.run());
        Appearance.styleDialog(activity,dialog);
        action=dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        close=dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
        action.setVisibility(View.GONE);
        line(text(R.string.pb_reader_photo_loading),false);
        Context app=activity.getApplicationContext();
        executor.execute(()->{
            try{
                PhotoExif snapshot=PhotoExif.open(app,item.source(),item.id());
                activity.runOnUiThread(()->{
                    if(!active())return;
                    if(!current.getAsBoolean()){dismiss();return;}
                    data=snapshot;
                    details(name);
                });
            }catch(Exception | OutOfMemoryError failure){
                activity.runOnUiThread(()->{
                    if(!active())return;
                    body.removeAllViews();
                    line(text(R.string.pb_exif_read),false);
                });
            }
        });
    }

    private boolean active(){return dialog.isShowing() && !activity.isDestroyed() && !activity.isFinishing();}
    void dismiss(){dialog.dismiss();}

    private TextView line(String value,boolean title){
        TextView view=new TextView(activity);
        view.setText(value);
        view.setTextSize(title?13:16);
        view.setTextColor(Appearance.color(activity,title?R.color.pb_accent:R.color.pb_text));
        view.setPadding(0,Math.round((title?12:3)*activity.getResources().getDisplayMetrics().density),0,0);
        view.setTextIsSelectable(!title);
        body.addView(view,-1,-2);
        return view;
    }

    private static String label(String tag){
        int id=switch(tag){
            case "DateTimeOriginal" -> R.string.pb_exif_date;
            case "Make" -> R.string.pb_exif_make;
            case "Model" -> R.string.pb_exif_model;
            case "LensModel" -> R.string.pb_exif_lens;
            case "Artist" -> R.string.pb_exif_artist;
            case "Copyright" -> R.string.pb_exif_copyright;
            case "ImageDescription" -> R.string.pb_exif_description;
            case "ExposureTime" -> R.string.pb_exif_exposure;
            case "FNumber" -> R.string.pb_exif_aperture;
            case "FocalLength" -> R.string.pb_exif_focal;
            case "GPSLatitude" -> R.string.pb_exif_lat;
            case "GPSLongitude" -> R.string.pb_exif_lon;
            case "GPSAltitude" -> R.string.pb_exif_alt;
            default -> 0;
        };
        if(tag.equals("PhotographicSensitivity"))return "ISO";
        return id==0?tag:text(id);
    }

    private void details(String name){
        body.removeAllViews();
        line(name,false);
        line(data.width+" × "+data.height+"  ·  "+Formatter.formatFileSize(activity,data.size)
                +"  ·  "+data.mime,true);
        if(data.fields.isEmpty())line(text(R.string.pb_exif_empty),false);
        data.fields.forEach((tag,value)->{
            line(label(tag),true);
            line(value,false);
        });
        if(!data.editable){line(text(R.string.pb_exif_readonly),false);return;}
        action.setVisibility(View.VISIBLE);
        action.setOnClickListener(v->edit());
    }

    private void edit(){
        dialog.setTitle(text(R.string.pb_exif_edit));
        body.removeAllViews();
        line(text(R.string.pb_exif_note),false);
        action.setText(R.string.ed_copy);
        action.setEnabled(false);
        close.setText(R.string.pb_action_cancel);
        for(String tag:PhotoExif.EDITABLE){
            TextView title=line(label(tag),true);
            EditText field=new EditText(activity);
            field.setId(View.generateViewId());
            title.setLabelFor(field.getId());
            field.setSingleLine(true);
            field.setTextColor(Appearance.color(activity,R.color.pb_text));
            field.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
            if(tag.equals("DateTimeOriginal"))field.setHint("yyyy:MM:dd HH:mm:ss");
            field.setText(data.fields.getOrDefault(tag,""));
            inputs.put(tag,field);
            body.addView(field,-1,-2);
            field.addTextChangedListener(new TextWatcher(){
                public void beforeTextChanged(CharSequence s,int start,int count,int after){}
                public void onTextChanged(CharSequence s,int start,int before,int count){}
                public void afterTextChanged(Editable s){action.setEnabled(!saving && !changes().isEmpty());}
            });
        }
        dialog.getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
        scroll.scrollTo(0,0);
        action.setOnClickListener(v->save());
    }

    private Map<String,String> changes(){
        Map<String,String> edits=new LinkedHashMap<>();
        inputs.forEach((tag,input)->{
            String value=input.getText().toString();
            if(!value.equals(data.fields.getOrDefault(tag,"")))edits.put(tag,value);
        });
        return edits;
    }

    private void busy(boolean value){
        saving=value;
        dialog.setCancelable(!value);
        action.setEnabled(!value);
        close.setEnabled(!value);
        for(EditText field:inputs.values())field.setEnabled(!value);
    }

    private void save(){
        if(saving)return;
        Map<String,String> edits=changes();
        if(edits.isEmpty())return;
        for(var edit:edits.entrySet()){
            String tag=edit.getKey();
            if(!PhotoExif.valid(tag,edit.getValue())){
                EditText field=inputs.get(tag);
                field.requestFocus();
                field.setError(tag.equals("DateTimeOriginal")?"yyyy:MM:dd HH:mm:ss":text(R.string.pb_exif_invalid));
                return;
            }
        }
        if(!current.getAsBoolean()){
            Toast.makeText(activity,R.string.pb_reader_select_photo_again,Toast.LENGTH_SHORT).show();
            dismiss();
            return;
        }
        busy(true);
        Context app=activity.getApplicationContext();
        new Thread(()->{
            try{
                data.saveCopy(app,edits);
                activity.runOnUiThread(()->{
                    if(active())dismiss();
                    Toast.makeText(app,R.string.ed_done,Toast.LENGTH_SHORT).show();
                });
            }catch(Exception | OutOfMemoryError failure){
                activity.runOnUiThread(()->{
                    if(active())busy(false);
                    Toast.makeText(app,R.string.pb_exif_failed,Toast.LENGTH_LONG).show();
                });
            }
        },"EXIF export").start();
    }
}
