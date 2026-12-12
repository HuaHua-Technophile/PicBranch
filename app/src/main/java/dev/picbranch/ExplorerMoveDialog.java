package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.app.AlertDialog;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import dev.picbranch.core.Entry;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/** Selects a destination inside the source that already owns the selected files. */
final class ExplorerMoveDialog {
    private record Folder(String id,String name) {}

    static AlertDialog show(BranchActivity host,Catalog catalog,String key,String root,boolean copy,
                            Predicate<String> available,BiConsumer<String,String> selected,Runnable closed){
        ArrayList<Folder> path=new ArrayList<>();
        path.add(new Folder(null,root));
        ExecutorService reader=Executors.newSingleThreadExecutor();
        ArrayAdapter<String> names=new ArrayAdapter<>(host,android.R.layout.simple_list_item_1);
        ListView list=new ListView(host);
        list.setAdapter(names);
        TextView status=new TextView(host);
        int padding=UiSpacing.pxFor(host,16);
        status.setPaddingRelative(padding,padding,padding,padding);
        list.addFooterView(status,null,true);
        AlertDialog dialog=AlbumPresentation.show(host,Appearance.dialog(host)
                .setTitle(root).setView(list)
                .setNeutralButton(text(R.string.pb_action_back),null)
                .setNegativeButton(text(R.string.pb_action_cancel),null)
                .setPositiveButton(text(copy?R.string.pb_selection_copy_here:R.string.pb_selection_move_here),null));
        class Destination {
            List<Entry> children=List.of();
            int request;
            boolean retry;

            void load(){
                Folder current=path.get(path.size()-1);
                int lookup=++request;
                children=List.of();
                names.clear();
                retry=false;
                dialog.setTitle(pathLabel());
                dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setEnabled(path.size()>1);
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
                status.setVisibility(View.VISIBLE);
                status.setText(text(R.string.pb_explorer_loading));
                reader.execute(()->{
                    try{
                        List<Entry> loaded=copy?catalog.listCopyFolders(key,current.id()):catalog.listMoveFolders(key,current.id());
                        host.runOnUiThread(()->{
                            if(!dialog.isShowing() || request!=lookup)return;
                            children=loaded;
                            names.addAll(loaded.stream().map(entry->entry.name).collect(java.util.stream.Collectors.toList()));
                            status.setVisibility(loaded.isEmpty()?View.VISIBLE:View.GONE);
                            status.setText(text(R.string.pb_selection_no_subfolders));
                            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(available.test(current.id()));
                        });
                    }catch(IOException | RuntimeException failure){
                        host.runOnUiThread(()->{
                            if(!dialog.isShowing() || request!=lookup)return;
                            status.setText(text(R.string.pb_explorer_retry));
                            retry=true;
                        });
                    }
                });
            }

            String pathLabel(){
                return String.join(" / ",path.stream().map(Folder::name).collect(java.util.stream.Collectors.toList()));
            }
        }
        Destination destination=new Destination();
        dialog.setOnDismissListener(ignored->{reader.shutdownNow();closed.run();});
        list.setOnItemClickListener((parent,view,position,id)->{
            if(position<destination.children.size()){
                Entry child=destination.children.get(position);
                path.add(new Folder(child.id,child.name));
                destination.load();
            }else if(destination.retry)destination.load();
        });
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(view->{
            if(path.size()<=1)return;
            path.remove(path.size()-1);
            destination.load();
        });
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view->{
            String parent=path.get(path.size()-1).id();
            String label=destination.pathLabel();
            dialog.dismiss();
            AlbumPresentation.afterMenu(host,()->selected.accept(parent,label));
        });
        destination.load();
        return dialog;
    }
}
