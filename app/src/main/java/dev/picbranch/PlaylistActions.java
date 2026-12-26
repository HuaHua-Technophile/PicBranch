package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.app.AlertDialog;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;
import dev.picbranch.PlaylistStore.Summary;
import dev.picbranch.SelectionPlayback.Track;
import dev.picbranch.core.Entry;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Serialize edits with reads, including the first reload after navigating away. */
final class PlaylistActions {
    private static final ExecutorService IO=Executors.newSingleThreadExecutor();

    private static final ExecutorService READERS=Executors.newFixedThreadPool(2);

    private PlaylistActions(){}

    static <T> void run(BranchActivity host,Supplier<T> work,Consumer<T> done,Consumer<RuntimeException> failed){
        IO.execute(task(host,work,done,failed));
    }

    // Wait for prior writes, then resolve media without blocking the next edit.
    static <T> void read(BranchActivity host,Supplier<T> work,Consumer<T> done,Consumer<RuntimeException> failed){
        IO.execute(()->READERS.execute(task(host,work,done,failed)));
    }

    private static <T> Runnable task(BranchActivity host,Supplier<T> work,Consumer<T> done,Consumer<RuntimeException> failed){
        return ()->{
            try{
                T value=work.get();
                host.runOnUiThread(()->{if(alive(host))done.accept(value);});
            }catch(RuntimeException failure){
                host.runOnUiThread(()->{if(alive(host))failed.accept(failure);});
            }
        };
    }

    static void maintain(Runnable update){
        IO.execute(()->{
            try{update.run();}
            catch(RuntimeException error){Diagnostics.log(Diagnostics.Event.FILE_OP_FAILED,error);}
        });
    }

    private static boolean alive(BranchActivity host){
        return !host.isFinishing() && !host.isDestroyed();
    }

    static void error(BranchActivity host){
        Toast.makeText(host,text(R.string.pb_playlist_failed),Toast.LENGTH_LONG).show();
    }

    private static void added(BranchActivity host,String name,int count,Runnable finished){
        Toast.makeText(host,count==0?text(R.string.pb_playlist_duplicate):text(R.string.pb_playlist_added,name,count),
                Toast.LENGTH_SHORT).show();
        finished.run();
    }

    static void add(BranchActivity host,String key,List<Entry> entries,BooleanSupplier valid,Runnable finished){
        List<Track> tracks=SelectionPlayback.tracks(key,entries);
        if(tracks.isEmpty()){error(host);return;}
        PlaylistStore store=PlaylistStore.get(host);
        run(host,store::lists,lists->{
            if(!valid.getAsBoolean() || !host.hasWindowFocus())return;
            Runnable saved=()->{if(valid.getAsBoolean())finished.run();};
            Runnable create=()->{if(valid.getAsBoolean())edit(host,null,tracks,valid,saved);};
            if(lists.isEmpty()){create.run();return;}
            List<AlbumPresentation.VisualAction> choices=new ArrayList<>();
            choices.add(new AlbumPresentation.VisualAction(R.drawable.ic_home_add,text(R.string.pb_playlist_create),create));
            for(Summary list:lists){
                choices.add(new AlbumPresentation.VisualAction(R.drawable.ic_playlist,
                        list.name()+"  ·  "+list.count(),()->{
                    if(valid.getAsBoolean())run(host,()->store.add(list.id(),tracks),
                            count->added(host,list.name(),count,saved),failure->error(host));
                }));
            }
            AlbumPresentation.actions(host,text(R.string.pb_playlist_add),choices);
        },failure->error(host));
    }

    static void edit(BranchActivity host,Summary previous,List<Track> initial,BooleanSupplier valid,Runnable saved){
        PlaylistStore store=PlaylistStore.get(host);
        var builder=Appearance.dialog(host);
        EditText input=new EditText(builder.getContext());
        input.setSingleLine(true);
        input.setId(R.id.pb_playlist_name);
        input.setHint(text(R.string.pb_playlist_name));
        if(previous!=null){input.setText(previous.name());input.selectAll();}
        FrameLayout content=new FrameLayout(host);
        int inset=UiSpacing.pxFor(host,20);
        content.setPaddingRelative(inset,0,inset,0);
        content.addView(input,-1,-2);
        AlertDialog dialog=builder.setTitle(text(previous==null?R.string.pb_playlist_create:R.string.pb_playlist_rename))
                .setView(content).setNegativeButton(text(R.string.pb_action_cancel),null)
                .setPositiveButton(text(R.string.pb_action_save),null).create();
        dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
                |WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        dialog.show();
        Appearance.styleSettingsDialog(host,dialog);
        var save=dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        save.setOnClickListener(v->{
            if(!dialog.isShowing() || !save.isEnabled())return;
            if(!valid.getAsBoolean()){dialog.dismiss();return;}
            String name;
            try{name=PlaylistStore.cleanName(input.getText().toString());}
            catch(IllegalArgumentException invalid){input.setError(text(R.string.pb_playlist_invalid));return;}
            save.setEnabled(false);
            dialog.setCancelable(false);
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(false);
            run(host,()->{
                if(previous==null)store.create(name,initial);
                else if(!store.rename(previous.id(),name))throw new IllegalStateException();
                return name;
            },value->{
                dialog.dismiss();
                if(initial.isEmpty())saved.run();
                else added(host,value,initial.size(),saved);
            },failure->{
                dialog.setCancelable(true);
                dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(true);
                save.setEnabled(true);
                input.setError(text(failure instanceof IllegalArgumentException?R.string.pb_playlist_invalid:R.string.pb_playlist_failed));
            });
        });
    }
}
