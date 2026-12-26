package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.app.AlertDialog;
import android.os.Build;
import dev.picbranch.core.Entry;
import dev.picbranch.source.MediaAlbumSource;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Shared action eligibility and dialogs for an identified set of files from one source. */
final class SelectionFileActions {
    private final BranchActivity host;
    private final Catalog catalog;
    private AlertDialog folders;
    private final java.util.function.Supplier<List<ExplorerMoveDialog.Folder>> trail;

    SelectionFileActions(BranchActivity host){
        this(host,List::of);
    }

    SelectionFileActions(BranchActivity host,java.util.function.Supplier<List<ExplorerMoveDialog.Folder>> trail){
        this.trail=trail;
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
        BiConsumer<String,String> accept=(target,path)->{
            if(!valid.getAsBoolean())return;
            ExplorerMutation.Change change=new ExplorerMutation.Change(
                    copy?ExplorerMutation.Batch.COPY:ExplorerMutation.Batch.MOVE,source,entries,target,List.of());
            if(copy){submit.accept(change);return;}
            AlbumPresentation.show(host,Appearance.dialog(host).setTitle(text(R.string.pb_selection_move))
                    .setMessage(text(R.string.pb_selection_move_confirm,entries.size(),path))
                    .setNegativeButton(text(R.string.pb_action_cancel),null)
                    .setPositiveButton(text(R.string.pb_selection_move),(dialog,which)->{
                        if(valid.getAsBoolean())submit.accept(change);
                    }));
        };
        if(MediaAlbumSource.isMedia(source)){
            if(Build.VERSION.SDK_INT>=30)
                folders=ExplorerMoveDialog.media(host,copy,entries.size(),
                        ()->new SystemSelectionFiles(host.getApplicationContext()).destinations(source,entries),
                        accept,()->folders=null);
            return;
        }
        List<ExplorerMoveDialog.Folder> initial=new ArrayList<>(trail.get());
        if(initial.isEmpty() || initial.get(0).id()!=null){
            String label=new AlbumPresentation(host).title(source,null,text(R.string.pb_visual_album_root));
            initial.add(0,new ExplorerMoveDialog.Folder(null,label));
        }
        folders=ExplorerMoveDialog.show(host,initial,copy,entries.size(),
                parent->copy?catalog.listCopyFolders(source,parent):catalog.listMoveFolders(source,parent),
                parent->entries.stream().noneMatch(entry->catalog.atMoveDestination(source,entry,parent)),
                accept,()->folders=null);
    }

    void close(){if(folders!=null)folders.dismiss();}
}
