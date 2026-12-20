package dev.picbranch;

import android.widget.Toast;
import dev.picbranch.core.BrowseOrder;
import dev.picbranch.core.Entry;
import dev.picbranch.core.HomePhotoId;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.function.BooleanSupplier;

/** A mixed selection only adds missing favorites. Never toggle each item independently. */
final class FavoriteSelection {
    private static final java.util.concurrent.ExecutorService worker=Executors.newSingleThreadExecutor();
    private record Scope(String source,String parent) {}

    static void add(List<SelectionBar.Action> actions,BranchActivity host,Prefs prefs,String source,
                    List<Entry> entries,BooleanSupplier valid,Runnable done){
        List<HomePhotoId> photos=new ArrayList<>();
        List<Scope> folders=new ArrayList<>();
        for(Entry entry:entries){
            if(entry.directory)folders.add(new Scope(source,entry.id));
            else if(entry.isImage() || entry.isVideo()){
                HomePhotoId id=Catalog.homeFeed(source)?HomePhotoId.unpack(entry.id):new HomePhotoId(source,entry.id);
                if(id==null)return;
                photos.add(id);
            }
        }
        if(!folders.isEmpty())actions.add(expand(host,prefs,photos,folders,valid,done));
        else if(!photos.isEmpty()){
            boolean remove=all(prefs,photos);
            actions.add(new SelectionBar.Action(remove?R.drawable.ic_reader_marked:R.drawable.ic_reader_mark,
                    remove?R.string.pb_reader_unmark:R.string.pb_reader_mark,()->{
                if(!valid.getAsBoolean())return;
                prefs.markAll(photos,!remove);
                done.run();
            }));
        }
    }

    static SelectionBar.Action albums(MainActivity host,Prefs prefs,List<String> keys,BooleanSupplier valid){
        List<Scope> folders=new ArrayList<>();
        for(String source:keys)folders.add(new Scope(source,null));
        return expand(host,prefs,List.of(),folders,valid,host::finishFavorites);
    }

    private static boolean all(Prefs prefs,List<HomePhotoId> photos){
        return photos.stream().allMatch(photo->prefs.marked(photo.source(),photo.id()));
    }

    private static SelectionBar.Action expand(BranchActivity host,Prefs prefs,List<HomePhotoId> photos,
                                               List<Scope> folders,BooleanSupplier valid,Runnable done){
        Catalog catalog=App.get(host).catalog();
        boolean videos=App.get(host).sources().showSystemVideos();
        BooleanSupplier active=()->!host.isDestroyed() && !host.isFinishing() && valid.getAsBoolean();
        return new SelectionBar.Action(R.drawable.ic_reader_mark,R.string.pb_reader_mark,()->{
            if(!active.getAsBoolean())return;
            worker.execute(()->{
                Set<HomePhotoId> found=new LinkedHashSet<>(photos);
                try{
                    for(Scope scope:folders){
                        int count=catalog.explorerCount(scope.source,scope.parent,true,videos);
                        for(int offset=0;offset<count;){
                            List<Entry> page=catalog.explorerPage(scope.source,scope.parent,true,videos,
                                    BrowseOrder.DEFAULT,true,offset,Math.min(256,count-offset));
                            if(page.isEmpty())throw new IllegalStateException("Selection changed");
                            for(Entry entry:page)if(entry.isImage() || entry.isVideo())
                                found.add(new HomePhotoId(scope.source,entry.id));
                            offset+=page.size();
                        }
                    }
                }catch(RuntimeException failure){
                    host.runOnUiThread(()->{
                        if(active.getAsBoolean())Toast.makeText(host,AppLanguage.text(R.string.pb_error_file_operation),Toast.LENGTH_SHORT).show();
                    });
                    return;
                }
                List<HomePhotoId> items=List.copyOf(found);
                boolean remove=all(prefs,items);
                host.runOnUiThread(()->{
                    if(!active.getAsBoolean())return;
                    if(items.isEmpty()){
                        Toast.makeText(host,AppLanguage.text(R.string.pb_explorer_no_media),Toast.LENGTH_SHORT).show();
                        return;
                    }
                    int label=remove?R.string.pb_reader_unmark:R.string.pb_reader_mark;
                    AlbumPresentation.show(host,Appearance.dialog(host)
                            .setTitle(AppLanguage.text(label))
                            .setMessage(AppLanguage.text(R.string.pb_reader_mark_scope,items.size()))
                            .setNegativeButton(AppLanguage.text(R.string.pb_action_cancel),null)
                            .setPositiveButton(AppLanguage.text(label),(dialog,which)->{
                                if(!active.getAsBoolean())return;
                                worker.execute(()->{
                                    prefs.markAll(items,!remove);
                                    host.runOnUiThread(()->{if(active.getAsBoolean())done.run();});
                                });
                            }));
                });
            });
        });
    }
}
