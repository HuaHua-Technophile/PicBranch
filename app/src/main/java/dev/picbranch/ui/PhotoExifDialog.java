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
import dev.picbranch.source.ExifTarget;
import dev.picbranch.R;
import dev.picbranch.core.HomePhotoId;
import java.io.InterruptedIOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.FutureTask;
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
    static final int WRITE_REQUEST=741, LEGACY_WRITE=742, LOCATION=743;
    private boolean locationPending;
    private boolean saving;
    private Map<String,String> pending;
    private final boolean legacyMedia;
    private final Runnable reloadOriginal;
    private FutureTask<Void> readTask;
    private volatile boolean dismissed;

    PhotoExifDialog(Activity activity,HomePhotoId item,String name,Executor executor,BooleanSupplier current,Runnable closed){
        this.activity=activity;
        this.current=current;
        legacyMedia=item.source().startsWith("media.") && android.os.Build.VERSION.SDK_INT<29;
        body=new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        int padding=Math.round(24*activity.getResources().getDisplayMetrics().density);
        body.setPadding(padding,0,padding,padding/2);
        scroll=new ScrollView(activity);
        scroll.addView(body,-1,-2);
        dialog=Appearance.dialog(activity).setTitle(text(R.string.pb_reader_exif_info))
                .setView(scroll).setNegativeButton(text(R.string.pb_action_close),null)
                .setPositiveButton(text(R.string.pb_exif_edit),null).show();
        dialog.setOnDismissListener(d->{cancelRead();closed.run();});
        Appearance.styleDialog(activity,dialog);
        action=dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        close=dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
        reloadOriginal=()->load(item,name,executor,true);
        load(item,name,executor,false);
    }

    private void load(HomePhotoId item,String name,Executor executor,boolean afterPermission){
        body.removeAllViews();
        action.setVisibility(View.GONE);
        line(text(R.string.pb_reader_photo_loading),false);
        Context app=activity.getApplicationContext();
        readTask=new FutureTask<>(()->{
            try{
                PhotoExif snapshot=PhotoExif.open(app,item.source(),item.id(),()->{
                    if(dismissed)throw new InterruptedIOException();
                });
                activity.runOnUiThread(()->{
                    if(!active())return;
                    if(!afterPermission && !current.getAsBoolean()){dismiss();return;}
                    data=snapshot;
                    details(name);
                    if(afterPermission && snapshot.editable && !snapshot.needsOriginal)edit();
                });
            }catch(Exception | OutOfMemoryError failure){
                if(dismissed)return;
                activity.runOnUiThread(()->{
                    if(!active())return;
                    body.removeAllViews();
                    line(text(R.string.pb_exif_read),false);
                });
            }
        },null);
        executor.execute(readTask);
    }

    // Only cancel the snapshot. The worker owns its stream, and commits run independently.
    private void cancelRead(){
        dismissed=true;
        if(readTask!=null)readTask.cancel(true);
    }

    private boolean active(){return dialog.isShowing() && !activity.isDestroyed() && !activity.isFinishing();}
    void dismiss(){cancelRead();dialog.dismiss();}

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
        if(data.needsOriginal)line(text(R.string.pb_exif_location),false);
        action.setOnClickListener(v->{
            if(!data.needsOriginal){edit();return;}
            if(android.os.Build.VERSION.SDK_INT<29){fail(false);return;}
            if(activity.checkSelfPermission(android.Manifest.permission.ACCESS_MEDIA_LOCATION)
                    ==android.content.pm.PackageManager.PERMISSION_GRANTED){fail(false);return;}
            locationPending=true;
            activity.requestPermissions(new String[]{android.Manifest.permission.ACCESS_MEDIA_LOCATION},LOCATION);
        });
    }

    private void edit(){
        dialog.setTitle(text(R.string.pb_exif_edit));
        body.removeAllViews();
        line(text(R.string.pb_exif_note),false);
        action.setText(R.string.pb_exif_save);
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
        if(legacyMedia && activity.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                !=android.content.pm.PackageManager.PERMISSION_GRANTED){
            pending=edits;
            activity.requestPermissions(new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE},LEGACY_WRITE);
        }else commit(edits,true);
    }

    boolean awaitingConsent(){return pending!=null || locationPending;}

    void locationResult(boolean granted){
        locationPending=false;
        if(!active() || !granted)return;
        // Never reuse a digest or values read through a redacted descriptor.
        reloadOriginal.run();
    }

    void consentResult(boolean approved){
        var edits=pending;
        pending=null;
        if(edits==null || !active())return;
        if(!approved){busy(false);return;}
        // The system dialog pauses the reader. Keep the exact original ID and recheck its bytes.
        commit(edits,false);
    }

    private void fail(boolean uncertain){
        if(active()){
            if(uncertain)dismiss();
            else busy(false);
        }
        Toast.makeText(activity.getApplicationContext(),uncertain?R.string.pb_exif_recovery:
                R.string.pb_exif_failed,Toast.LENGTH_LONG).show();
    }

    private void commit(Map<String,String> edits,boolean mayPrompt){
        Context app=activity.getApplicationContext();
        new Thread(()->{
            try{
                data.saveOriginal(app,edits);
                activity.runOnUiThread(()->{
                    if(active())dismiss();
                    Toast.makeText(app,R.string.pb_exif_saved,Toast.LENGTH_SHORT).show();
                });
            }catch(ExifTarget.Consent request){
                activity.runOnUiThread(()->{
                    if(!active())return;
                    if(!mayPrompt || !current.getAsBoolean()){fail(false);return;}
                    pending=edits;
                    try{
                        activity.startIntentSenderForResult(request.sender,WRITE_REQUEST,null,0,0,0);
                    }catch(android.content.IntentSender.SendIntentException | RuntimeException failure){
                        pending=null;
                        fail(false);
                    }
                });
            }catch(Exception | OutOfMemoryError failure){
                activity.runOnUiThread(()->fail(failure instanceof ExifTarget.Uncertain));
            }
        },"EXIF write").start();
    }
}
