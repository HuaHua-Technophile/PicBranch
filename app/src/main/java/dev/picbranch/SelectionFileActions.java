package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.app.AlertDialog;
import android.os.Build;
import dev.picbranch.core.Entry;
import dev.picbranch.source.MediaAlbumSource;
import dev.picbranch.source.SystemAlbum;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Shared action eligibility and dialogs for an identified set of files from one source. */
final class SelectionFileActions {
    private static final Executor FOLDERS=Executors.newSingleThreadExecutor();
    private final BranchActivity host;
    private final Catalog catalog;
    private AlertDialog folders;

    SelectionFileActions(BranchActivity host){
        this.host=host;
        catalog=App.get(host).catalog();
    }

    List<SelectionBar.Action> actions(String source,List<Entry> entries,BooleanSupplier valid,
                                     Consumer<ExplorerMutation.Change> submit){
        if(entries.isEmpty() || entries.stream().anyMatch(entry->entry.directory))return List.of();
        boolean system=MediaAlbumSource.isMedia(source);
        boolean editableMedia=system && Build.VERSION.SDK_INT>=30;
        List<SelectionBar.Action> actions=new ArrayList<>();
        if(entries.size()>1 && (editableMedia || catalog.canOfferMove(source))){
            actions.add(new SelectionBar.Action(R.drawable.ic_visual_rename,R.string.pb_selection_rename_batch,()->{
                if(valid.getAsBoolean())SelectionRename.show(host,entries,names->{
                    if(valid.getAsBoolean())submit.accept(new ExplorerMutation.Change(
                            ExplorerMutation.Batch.RENAME,source,entries,null,names));
                });
            }));
        }
        boolean systemTransfer=editableMedia && entries.stream().allMatch(entry->entry.isVideo()==entries.get(0).isVideo());
        if(systemTransfer || catalog.canOfferMove(source))
            actions.add(new SelectionBar.Action(R.drawable.ic_selection_move,R.string.pb_selection_move,
                    ()->choose(source,entries,false,valid,submit)));
        if(systemTransfer || catalog.canOfferCopy(source))
            actions.add(new SelectionBar.Action(R.drawable.ic_selection_copy,R.string.pb_selection_copy,
                    ()->choose(source,entries,true,valid,submit)));
        return actions;
    }

    private void choose(String source,List<Entry> entries,boolean copy,BooleanSupplier valid,
                        Consumer<ExplorerMutation.Change> submit){
        if(!valid.getAsBoolean() || folders!=null)return;
        if(MediaAlbumSource.isMedia(source)){
            if(Build.VERSION.SDK_INT>=30)chooseMedia(source,entries,copy,valid,submit);
            return;
        }
        String fallback=text(R.string.pb_visual_album_root);
        String label=new AlbumPresentation(host).title(source,null,fallback);
        folders=ExplorerMoveDialog.show(host,catalog,source,label,copy,
                parent->entries.stream().noneMatch(entry->catalog.atMoveDestination(source,entry,parent)),
                (target,path)->confirm(source,entries,copy,target,path,valid,submit),()->folders=null);
    }

    @androidx.annotation.RequiresApi(30)
    private void chooseMedia(String source,List<Entry> entries,boolean copy,BooleanSupplier valid,
                             Consumer<ExplorerMutation.Change> submit){
        FOLDERS.execute(()->{
            try{
                List<SystemAlbum> albums=new SystemSelectionFiles(host.getApplicationContext()).destinations(source,entries);
                host.runOnUiThread(()->{
                    if(!available(valid))return;
                    int action=copy?R.string.pb_selection_copy:R.string.pb_selection_move;
                    if(albums.isEmpty()){
                        AlbumPresentation.show(host,Appearance.dialog(host).setTitle(text(action))
                                .setMessage(text(R.string.pb_selection_no_media_destination))
                                .setPositiveButton(text(R.string.pb_action_close),null));
                        return;
                    }
                    List<String> labels=new ArrayList<>();
                    List<Runnable> commands=new ArrayList<>();
                    for(SystemAlbum album:albums){
                        labels.add(album.label()+" · "+album.directory);
                        commands.add(()->confirm(source,entries,copy,album.directory,album.label(),valid,submit));
                    }
                    folders=AlbumPresentation.actions(host,text(action),labels,commands);
                    folders.setOnDismissListener(dialog->folders=null);
                });
            }catch(IOException | RuntimeException failure){
                host.runOnUiThread(()->{
                    if(available(valid))android.widget.Toast.makeText(host,AppLanguage.error(failure,
                            R.string.pb_error_file_operation),android.widget.Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private boolean available(BooleanSupplier valid){
        return !host.isDestroyed() && !host.isFinishing() && folders==null && valid.getAsBoolean();
    }

    private void confirm(String source,List<Entry> entries,boolean copy,String target,String label,
                         BooleanSupplier valid,Consumer<ExplorerMutation.Change> submit){
        if(!valid.getAsBoolean())return;
        int action=copy?R.string.pb_selection_copy:R.string.pb_selection_move;
        int prompt=copy?R.string.pb_selection_copy_confirm:R.string.pb_selection_move_confirm;
        AlbumPresentation.show(host,Appearance.dialog(host).setTitle(text(action))
                .setMessage(text(prompt,entries.size(),label)).setNegativeButton(text(R.string.pb_action_cancel),null)
                .setPositiveButton(text(action),(dialog,which)->{
                    if(valid.getAsBoolean())submit.accept(new ExplorerMutation.Change(
                            copy?ExplorerMutation.Batch.COPY:ExplorerMutation.Batch.MOVE,source,entries,target,List.of()));
                }));
    }

    void close(){if(folders!=null)folders.dismiss();}
}
