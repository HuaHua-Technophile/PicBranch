package dev.picbranch;

import static dev.picbranch.AppLanguage.text;
import static android.view.View.GONE;
import static android.view.View.VISIBLE;
import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.os.Build;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.TextView;
import androidx.annotation.RequiresApi;
import dev.picbranch.core.Entry;
import dev.picbranch.source.SystemAlbum;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/** A scoped folder browser, or a single-choice list for MediaStore buckets. */
final class ExplorerMoveDialog {
    record Folder(String id,String name) {}
    interface FolderLoader { List<Entry> load(String parent) throws IOException; }
    interface AlbumLoader { List<SystemAlbum> load() throws IOException; }
    private interface Loader { List<Folder> load(String parent) throws IOException; }

    static AlertDialog show(BranchActivity host,List<Folder> initial,boolean copy,int count,
                            FolderLoader loader,Predicate<String> available,BiConsumer<String,String> selected,Runnable closed){
        return new ExplorerMoveDialog(host,initial,copy,count,parent->{
            List<Folder> rows=new ArrayList<>();
            for(Entry item:loader.load(parent))rows.add(new Folder(item.id,item.name));
            return rows;
        },available,selected,closed).dialog;
    }

    static AlertDialog media(BranchActivity host,boolean copy,int count,AlbumLoader loader,
                             BiConsumer<String,String> selected,Runnable closed){
        return new ExplorerMoveDialog(host,List.of(),copy,count,parent->{
            List<Folder> rows=new ArrayList<>();
            for(SystemAlbum album:loader.load())rows.add(new Folder(album.directory,album.label()));
            return rows;
        },parent->true,selected,closed).dialog;
    }

    private final BranchActivity host;
    private final boolean media;
    private final int sameFolder;
    private final List<Folder> path;
    private final Loader loader;
    private final Predicate<String> available;
    private final ExecutorService reader=Executors.newSingleThreadExecutor();
    private Future<?> pending;
    private int generation;
    private final AlertDialog dialog;
    private final Button commit;
    private final LinearLayout crumbs;
    private final HorizontalScrollView scroll;
    private final EditText search;
    private final TextView status,notice;
    private final ListView list;
    private final Rows rows=new Rows();
    private List<Folder> children=List.of();
    private Folder chosen;
    private boolean loaded;

    private ExplorerMoveDialog(BranchActivity host,List<Folder> initial,boolean copy,int count,Loader loader,
                               Predicate<String> available,BiConsumer<String,String> selected,Runnable closed){
        this.host=host;
        this.loader=loader;
        this.available=available;
        path=new ArrayList<>(initial);
        media=initial.isEmpty();
        sameFolder=count>1?R.string.pb_transfer_already_here:R.string.pb_source_move_same_folder;
        LinearLayout body=new LinearLayout(host);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setMinimumHeight(dp(280));
        body.setPaddingRelative(dp(14),dp(6),dp(14),0);
        body.setFocusableInTouchMode(true);
        scroll=new HorizontalScrollView(host);
        scroll.setHorizontalScrollBarEnabled(false);
        crumbs=row();
        scroll.addView(crumbs,WRAP_CONTENT,MATCH_PARENT);
        if(!media)body.addView(scroll,MATCH_PARENT,dp(48));

        LinearLayout field=row();
        GradientDrawable surface=new GradientDrawable();
        surface.setCornerRadius(dp(16));
        surface.setColor(host.ink(R.color.pb_soft));
        field.setBackground(surface);
        field.setPaddingRelative(dp(12),0,0,0);
        field.addView(icon(R.drawable.ic_search),dp(20),dp(20));
        search=new EditText(host);
        search.setId(R.id.pb_search_input);
        search.setBackground(null);
        search.setSingleLine(true);
        search.setTextSize(15);
        search.setHint(text(media?R.string.pb_home_search_system:R.string.pb_explorer_search_folder));
        search.setTextColor(host.ink(R.color.pb_text));
        search.setHintTextColor(host.ink(R.color.pb_secondary));
        search.setPaddingRelative(dp(10),0,0,0);
        search.setImeOptions(EditorInfo.IME_ACTION_SEARCH|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        search.setOnEditorActionListener((v,id,event)->{
            if(id!=EditorInfo.IME_ACTION_SEARCH)return false;
            hideKeyboard();
            return true;
        });
        field.addView(search,new LinearLayout.LayoutParams(0,dp(48),1));
        ChromeIconButton clear=new ChromeIconButton(host,R.drawable.ic_explorer_close,text(R.string.pb_search_clear),()->search.setText(""));
        clear.setVisibility(GONE);
        field.addView(clear,dp(48),dp(48));
        body.addView(field,MATCH_PARENT,WRAP_CONTENT);
        notice=label(13);
        notice.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        if(media){
            notice.setMaxLines(2);
            notice.setEllipsize(TextUtils.TruncateAt.END);
        }
        notice.setVisibility(GONE);
        notice.setPadding(dp(8),dp(8),dp(8),0);
        body.addView(notice,MATCH_PARENT,WRAP_CONTENT);
        status=label(15);
        status.setGravity(Gravity.CENTER);
        status.setMinHeight(dp(56));
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        body.addView(status,MATCH_PARENT,WRAP_CONTENT);
        list=new ListView(host);
        list.setDivider(null);
        list.setAdapter(rows);
        body.addView(list,new LinearLayout.LayoutParams(MATCH_PARENT,0,1));
        String title=text(copy?R.string.pb_selection_copy:R.string.pb_selection_move)+" · "+text(R.string.pb_settings_selected_count,count);
        dialog=Appearance.dialog(host).setTitle(title).setView(body)
                .setNegativeButton(text(R.string.pb_action_cancel),null)
                .setPositiveButton(text(copy?R.string.pb_selection_copy_here:R.string.pb_selection_move_here),null).create();
        dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
                |WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        dialog.show();
        Appearance.styleDisplayDialog(host,dialog);
        // Keep the action row next to short lists. Long lists still receive the safe window bound.
        dialog.getWindow().setLayout(dialog.getWindow().getAttributes().width,WRAP_CONTENT);
        body.requestFocus();
        commit=dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        commit.setOnClickListener(v->{
            if(!dialog.isShowing() || !commit.isEnabled() || chosen==null)return;
            commit.setEnabled(false);
            String target=chosen.id();
            String label=media?target:String.join(" / ",path.stream().map(Folder::name).collect(java.util.stream.Collectors.toList()));
            dialog.dismiss();
            AlbumPresentation.afterMenu(host,()->selected.accept(target,label));
        });
        search.addTextChangedListener(new TextWatcher(){
            @Override public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            @Override public void onTextChanged(CharSequence s,int start,int before,int count){}
            @Override public void afterTextChanged(Editable s){
                clear.setVisibility(s.length()==0?GONE:VISIBLE);
                if(loaded)filter();
            }
        });
        list.setOnItemClickListener((parent,view,index,id)->{
            if(!loaded || index>=rows.items.size() || view.getTag()!=rows.items.get(index))return;
            Folder next=rows.items.get(index);
            hideKeyboard();
            if(media){
                chosen=next;
                notice.setText(next.id());
                notice.setVisibility(VISIBLE);
                rows.notifyDataSetChanged();
                commit.setEnabled(true);
            }else{
                path.add(next);
                load();
            }
        });
        dialog.setOnKeyListener((d,key,event)->{
            if(key!=KeyEvent.KEYCODE_BACK)return false;
            if(event.getAction()==KeyEvent.ACTION_UP && !event.isCanceled())back();
            return true;
        });
        Runnable unregister=Build.VERSION.SDK_INT>=33?registerBack():()->{};
        dialog.setOnDismissListener(d->{unregister.run();reader.shutdownNow();closed.run();});
        load();
    }

    @RequiresApi(33)
    private Runnable registerBack(){
        var dispatcher=dialog.getOnBackInvokedDispatcher();
        android.window.OnBackInvokedCallback callback=this::back;
        dispatcher.registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,callback);
        return ()->dispatcher.unregisterOnBackInvokedCallback(callback);
    }

    private void back(){
        if(search.length()>0)search.setText("");
        else if(path.size()>1)jump(path.size()-2);
        else dialog.cancel();
    }

    private void hideKeyboard(){
        search.clearFocus();
        host.getSystemService(InputMethodManager.class).hideSoftInputFromWindow(search.getWindowToken(),0);
    }

    private void jump(int level){
        path.subList(level+1,path.size()).clear();
        hideKeyboard();
        load();
    }

    private void renderPath(){
        crumbs.removeAllViews();
        for(int i=0;i<path.size();i++){
            if(i>0)crumbs.addView(icon(R.drawable.ic_explorer_path_separator),dp(14),dp(14));
            int index=i;
            boolean current=i==path.size()-1;
            String name=path.get(i).name();
            TextView segment=label(15);
            segment.setText(name);
            segment.setGravity(Gravity.CENTER);
            segment.setSingleLine();
            segment.setMinWidth(dp(48));
            segment.setTooltipText(name);
            segment.setContentDescription(text(current?R.string.pb_explorer_path_here:R.string.pb_explorer_path_back,name));
            if(current){
                GradientDrawable marker=new GradientDrawable();
                marker.setCornerRadius(dp(10));
                marker.setColor(androidx.core.graphics.ColorUtils.setAlphaComponent(host.ink(R.color.pb_accent),24));
                segment.setBackground(new InsetDrawable(marker,0,dp(7),0,dp(7)));
                androidx.core.view.ViewCompat.setAccessibilityHeading(segment,true);
                segment.setTextColor(host.ink(R.color.pb_accent));
                segment.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
            }else{
                segment.setBackground(Appearance.optionRipple(host,dp(10),null));
                segment.setFocusable(true);
                segment.setOnClickListener(v->jump(index));
            }
            segment.setPaddingRelative(dp(8),0,dp(8),0);
            crumbs.addView(segment,WRAP_CONTENT,MATCH_PARENT);
        }
        scroll.post(()->{
            scroll.setSmoothScrollingEnabled(ValueAnimator.areAnimatorsEnabled());
            scroll.fullScroll(View.FOCUS_RIGHT);
        });
    }

    private void load(){
        int request=++generation;
        if(pending!=null)pending.cancel(true);
        list.animate().cancel();
        list.setAlpha(1);
        loaded=false;
        chosen=null;
        commit.setEnabled(false);
        notice.setVisibility(GONE);
        search.setText("");
        rows.items.clear();
        rows.notifyDataSetChanged();
        if(!media)renderPath();
        Folder here=media?null:path.get(path.size()-1);
        status.setVisibility(VISIBLE);
        status.setText(text(R.string.pb_explorer_loading));
        status.setOnClickListener(null);
        status.setClickable(false);
        status.setFocusable(false);
        pending=reader.submit(()->{
            try{
                String parent=media?null:here.id();
                List<Folder> result=loader.load(parent);
                boolean allowed=available.test(parent);
                host.runOnUiThread(()->{
                    if(!dialog.isShowing() || generation!=request)return;
                    loaded=true;
                    children=result;
                    chosen=allowed?here:null;
                    filter();
                    if(!rows.items.isEmpty() && list.isShown() && ValueAnimator.areAnimatorsEnabled()){
                        list.setAlpha(.55f);
                        list.animate().alpha(1).setDuration(145).start();
                    }
                });
            }catch(IOException | RuntimeException failure){
                host.runOnUiThread(()->{
                    if(!dialog.isShowing() || generation!=request)return;
                    status.setText(text(R.string.pb_explorer_retry));
                    status.setFocusable(true);
                    status.setOnClickListener(v->load());
                });
            }
        });
    }

    private void filter(){
        SearchQuery query=new SearchQuery(search.getText().toString());
        rows.items.clear();
        for(Folder item:children)if(query.matches(item.name(),media?item.id():null))rows.items.add(item);
        if(!media){
            notice.setVisibility(chosen!=null && query.isEmpty()?GONE:VISIBLE);
            if(notice.getVisibility()==VISIBLE)
                notice.setText(text(chosen==null?sameFolder:R.string.pb_transfer_clear_filter));
        }else if(!rows.items.contains(chosen)){
            chosen=null;
            notice.setVisibility(GONE);
        }
        commit.setEnabled(chosen!=null && (media || query.isEmpty()));
        rows.notifyDataSetChanged();
        list.setSelection(0);
        status.setVisibility(rows.items.isEmpty()?VISIBLE:GONE);
        status.setText(text(!query.isEmpty()?R.string.pb_explorer_no_results:
                media?R.string.pb_selection_no_media_destination:R.string.pb_selection_no_subfolders));
    }

    private final class Rows extends BaseAdapter {
        final List<Folder> items=new ArrayList<>();
        @Override public int getCount(){return items.size();}
        @Override public Folder getItem(int index){return items.get(index);}
        @Override public long getItemId(int index){return index;}
        @Override public View getView(int index,View recycled,ViewGroup parent){
            LinearLayout line=(LinearLayout)recycled;
            if(line==null){
                line=media?new LinearLayout(host){
                    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){
                        super.onInitializeAccessibilityNodeInfo(info);
                        info.setClassName(RadioButton.class.getName());
                        info.setCheckable(true);
                        info.setChecked(isActivated());
                    }
                }:new LinearLayout(host);
                line.setGravity(Gravity.CENTER_VERTICAL);
                line.setMinimumHeight(dp(56));
                line.setPaddingRelative(dp(8),dp(6),dp(8),dp(6));
                line.addView(icon(R.drawable.ic_home_folder),dp(24),dp(24));
                LinearLayout labels=new LinearLayout(host);
                labels.setOrientation(LinearLayout.VERTICAL);
                labels.setPaddingRelative(dp(12),0,dp(8),0);
                TextView title=label(16);
                title.setMaxLines(2);
                title.setEllipsize(TextUtils.TruncateAt.END);
                title.setTextColor(host.ink(R.color.pb_text));
                labels.addView(title);
                if(media){
                    labels.addView(label(13));
                    labels.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
                }
                line.addView(labels,new LinearLayout.LayoutParams(0,WRAP_CONTENT,1));
                if(media){
                    RadioButton radio=new RadioButton(host);
                    radio.setFocusable(false);
                    radio.setClickable(false);
                    radio.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                    radio.setButtonTintList(ColorStateList.valueOf(host.ink(R.color.pb_accent)));
                    line.addView(radio);
                }else line.addView(icon(R.drawable.ic_explorer_path_separator),dp(18),dp(18));
            }
            Folder item=getItem(index);
            line.setTag(item);
            LinearLayout labels=(LinearLayout)line.getChildAt(1);
            ((TextView)labels.getChildAt(0)).setText(item.name());
            if(media){
                ((TextView)labels.getChildAt(1)).setText(item.id());
                boolean checked=item.equals(chosen);
                line.setActivated(checked);
                line.setBackgroundColor(checked?host.ink(R.color.pb_soft):0);
                RadioButton button=(RadioButton)line.getChildAt(2);
                line.setContentDescription(item.name()+text(R.string.pb_explorer_accessibility_separator)+item.id());
                button.setChecked(checked);
            }
            return line;
        }
    }

    private LinearLayout row(){
        LinearLayout row=new LinearLayout(host);
        row.setGravity(Gravity.CENTER_VERTICAL);
        return row;
    }
    private TextView label(int sp){
        TextView label=new TextView(host);
        label.setTextSize(sp);
        label.setTextColor(host.ink(R.color.pb_secondary));
        return label;
    }
    private ImageView icon(int res){
        ImageView icon=new ImageView(host);
        icon.setImageResource(res);
        icon.setImageTintList(ColorStateList.valueOf(host.ink(R.color.pb_accent)));
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return icon;
    }
    private int dp(int value){return Math.round(host.getResources().getDisplayMetrics().density*value);}
}
