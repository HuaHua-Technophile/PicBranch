package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.FrameLayout;
import dev.picbranch.core.BrowseOrder;
import java.util.List;
import java.util.function.Consumer;

public final class AlbumPresentation {
    record Order(BrowseOrder field,boolean descending){
        boolean usesStats(){return field!=BrowseOrder.DEFAULT && field!=BrowseOrder.NAME;}
    }
    static final String PICK_COVER="pickCover", COVER_FOLDER="coverFolder";
    public static final String SORT="browseSort", DESC="browseDescending", SCOPE="browseParent";
    public static final String DIRECT="browseDirectPhotos";
    private final SharedPreferences preferences;
    AlbumPresentation(Context context){preferences=context.getSharedPreferences("album-presentation",Context.MODE_PRIVATE);}
    private String item(String key,String folder){return folder==null?key:key+"/"+folder;}
    String title(String key,String folder,String fallback){return preferences.getString("title."+item(key,folder),fallback);}
    void setTitle(String key,String folder,String value){write("title."+item(key,folder),value);}
    String cover(String key,String folder){return preferences.getString("cover."+item(key,folder),null);}
    void setCover(String key,String folder,String id){write("cover."+item(key,folder),id);}
    boolean hidden(String key){return preferences.getBoolean("hide."+key,false);}
    void hide(String key,boolean value){preferences.edit().putBoolean("hide."+key,value).apply();}
    void hide(List<String> keys,boolean value){
        SharedPreferences.Editor editor=preferences.edit();
        for(String key:keys)editor.putBoolean("hide."+key,value);
        editor.apply();
    }
    BrowseOrder order(String key){return storedOrder("",key).field();}
    boolean descending(String key){return storedOrder("",key).descending();}
    void sort(String key,BrowseOrder order,boolean descending){
        saveOrder("",key,order,descending);
    }
    Order shelfOrder(boolean system){
        return storedOrder("shelf.",system?"system":"custom");
    }
    void sortShelf(boolean system,BrowseOrder order,boolean descending){
        saveOrder("shelf.",system?"system":"custom",order,descending);
    }
    void resetShelfOrder(){
        preferences.edit().remove("shelf.order.system").remove("shelf.desc.system")
                .remove("shelf.order.custom").remove("shelf.desc.custom").apply();
    }
    private Order storedOrder(String prefix,String key){
        String field=preferences.getString(prefix+"order."+key,null);
        boolean descending=preferences.getBoolean(prefix+"desc."+key,false);
        if("original".equals(field))return new Order(BrowseOrder.DEFAULT,descending);
        BrowseOrder order=BrowseOrder.read(field);
        return order==BrowseOrder.DEFAULT?new Order(BrowseOrder.TAKEN,true):new Order(order,descending);
    }
    private void saveOrder(String prefix,String key,BrowseOrder field,boolean descending){
        preferences.edit().putString(prefix+"order."+key,field==BrowseOrder.DEFAULT?"original":field.name())
                .putBoolean(prefix+"desc."+key,descending).apply();
    }
    void carryFolder(String key,String oldId,String newId,boolean pathIds){
        if(oldId.equals(newId))return;
        String titlePrefix="title."+key+"/",coverPrefix="cover."+key;
        SharedPreferences.Editor updated=preferences.edit();
        for(java.util.Map.Entry<String,?> entry:preferences.getAll().entrySet()){
            String field=entry.getKey();
            if(!field.startsWith(titlePrefix) && !field.equals(coverPrefix) && !field.startsWith(coverPrefix+"/"))continue;
            boolean cover=field.startsWith(coverPrefix);
            String prefix=cover?coverPrefix+"/":titlePrefix;
            String target=field;
            if(field.startsWith(prefix)){
                String item=field.substring(prefix.length());
                if(item.equals(oldId)||pathIds && item.startsWith(oldId+"/"))target=prefix+newId+item.substring(oldId.length());
            }
            String value=(String)entry.getValue();
            if(cover && pathIds && value.startsWith(oldId+"/"))value=newId+value.substring(oldId.length());
            if(!field.equals(target))updated.remove(field);
            updated.putString(target,value);
        }
        updated.apply();
    }
    void carryCover(String key,String oldId,String newId){
        if(oldId.equals(newId))return;
        SharedPreferences.Editor updated=preferences.edit();
        for(java.util.Map.Entry<String,?> entry:preferences.getAll().entrySet()){
            String k=entry.getKey(), prefix="cover."+key;
            if((k.equals(prefix)||k.startsWith(prefix+"/")) && oldId.equals(entry.getValue())){
                if(newId==null)updated.remove(k);else updated.putString(k,newId);
            }
        }
        updated.apply();
    }
    private void write(String key,String value){
        SharedPreferences.Editor change=preferences.edit();
        if(value==null || value.isEmpty())change.remove(key);else change.putString(key,value);
        change.apply();
    }
    static AlertDialog show(Activity host,AlertDialog.Builder builder){
        AlertDialog dialog=builder.show();Appearance.styleDialog(host,dialog);return dialog;
    }
    static AlertDialog actions(Activity host,String title,List<String> labels,List<Runnable> commands){
        return show(host,Appearance.dialog(host).setTitle(title)
                .setItems(labels.toArray(new String[0]),(d,which)->afterMenu(host,commands.get(which)))
                .setNegativeButton(text(R.string.pb_action_cancel),null));
    }
    public record VisualAction(int icon,String title,Runnable action) {}

    public static AlertDialog actions(Activity host,String title,List<VisualAction> actions){
        return actions(host,title,actions,null);
    }

    public static AlertDialog actions(Activity host,String title,List<VisualAction> actions,View titleView){
        AlertDialog.Builder builder=Appearance.dialog(host).setTitle(title)
                .setNegativeButton(text(R.string.pb_action_cancel),null);
        if(titleView!=null)builder.setCustomTitle(titleView);
        return show(host,withActions(host,builder,actions));
    }

    static AlertDialog.Builder withActions(Activity host,AlertDialog.Builder builder,List<VisualAction> actions){
        List<VisualAction> stable=List.copyOf(actions);
        List<String> titles=stable.stream().map(VisualAction::title).collect(java.util.stream.Collectors.toList());
        ArrayAdapter<String> rows=new ArrayAdapter<>(builder.getContext(),android.R.layout.simple_list_item_1,titles){
            @Override public View getView(int index,View recycled,ViewGroup parent){
                TextView row=(TextView)super.getView(index,recycled,parent);
                row.setSingleLine(false);
                row.setTextColor(Appearance.color(host,R.color.pb_text));
                row.setMinHeight(Math.round(48*row.getResources().getDisplayMetrics().density));
                SettingsIcons.action(row,stable.get(index).icon());
                return row;
            }
        };
        return builder.setAdapter(rows,(dialog,which)->afterMenu(host,stable.get(which).action()));
    }

    static void afterMenu(Activity host,Runnable command){
        host.getWindow().getDecorView().post(()->{if(!host.isFinishing()&&!host.isDestroyed())command.run();});
    }
    static void edit(Activity host,String title,String value,boolean file,Consumer<String> save){
        AlertDialog.Builder builder=Appearance.dialog(host).setTitle(title);
        EditText input=new EditText(builder.getContext());
        input.setSingleLine(true);input.setText(value);input.setSelectAllOnFocus(true);
        input.setHint(file?text(R.string.pb_home_new_file_name_hint):text(R.string.pb_home_album_title_hint));
        FrameLayout slot=new FrameLayout(builder.getContext());
        int margin=UiSpacing.pxFor(host,22);
        slot.setPadding(margin,0,margin,0);
        slot.addView(input,new FrameLayout.LayoutParams(-1,-2));
        AlertDialog dialog=show(host,builder.setView(slot).setNegativeButton(text(R.string.pb_action_cancel),null).setPositiveButton(text(R.string.pb_action_save),null));
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String name=input.getText().toString().trim();
            if(file && (name.isEmpty()||name.equals(".")||name.equals("..")||name.indexOf('/')>=0
                    ||name.indexOf('\\')>=0||name.chars().anyMatch(Character::isISOControl))){
                input.setError(text(R.string.pb_home_invalid_name));return;
            }
            dialog.dismiss();save.accept(name);
        });
    }
}
