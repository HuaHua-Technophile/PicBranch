package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.app.AlertDialog;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import dev.picbranch.core.Entry;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

final class SelectionRename {
    private SelectionRename(){}

    static List<String> names(String prefix,List<Entry> entries){
        String stem=prefix.trim();
        if(stem.isEmpty() || stem.equals(".") || stem.equals("..")
                || stem.codePoints().anyMatch(value->Character.isISOControl(value) || "/\\:*?\"<>|".indexOf(value)>=0))
            return List.of();
        int width=Math.max(2,Integer.toString(entries.size()).length());
        List<String> result=new ArrayList<>(entries.size());
        for(Entry entry:entries){
            int dot=entry.name.lastIndexOf('.');
            String suffix=dot>0?entry.name.substring(dot):"";
            String name=stem+"-"+String.format(Locale.ROOT,"%0"+width+"d",result.size()+1)+suffix;
            if(name.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>255)return List.of();
            result.add(name);
        }
        return List.copyOf(result);
    }

    static void show(BranchActivity host,List<Entry> entries,Consumer<List<String>> apply){
        LinearLayout form=new LinearLayout(host);
        form.setOrientation(LinearLayout.VERTICAL);
        int padding=UiSpacing.pxFor(host,18);
        form.setPaddingRelative(padding,0,padding,padding);
        EditText input=new EditText(host);
        input.setSingleLine();
        input.setHint(text(R.string.pb_selection_rename_prefix));
        form.addView(input,-1,-2);
        TextView preview=new TextView(host);
        preview.setPaddingRelative(0,padding/2,0,0);
        form.addView(preview,-1,-2);
        AlertDialog dialog=AlbumPresentation.show(host,Appearance.dialog(host)
                .setTitle(text(R.string.pb_selection_rename_batch)).setView(form)
                .setNegativeButton(text(R.string.pb_action_cancel),null)
                .setPositiveButton(text(R.string.pb_action_save),null));
        Runnable refresh=()->{
            List<String> proposed=names(input.getText().toString(),entries);
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(!proposed.isEmpty());
            if(proposed.isEmpty())preview.setText(text(R.string.pb_selection_rename_rule));
            else preview.setText(text(R.string.pb_selection_rename_preview,proposed.get(0),proposed.get(proposed.size()-1)));
        };
        input.addTextChangedListener(new TextWatcher(){
            @Override public void beforeTextChanged(CharSequence value,int start,int count,int after){}
            @Override public void onTextChanged(CharSequence value,int start,int before,int count){refresh.run();}
            @Override public void afterTextChanged(Editable value){}
        });
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view->{
            List<String> proposed=names(input.getText().toString(),entries);
            if(proposed.isEmpty())return;
            dialog.dismiss();
            AlbumPresentation.afterMenu(host,()->apply.accept(proposed));
        });
        refresh.run();
    }
}
