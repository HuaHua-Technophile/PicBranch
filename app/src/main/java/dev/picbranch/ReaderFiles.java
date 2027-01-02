package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.app.Activity;
import android.content.IntentSender;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;
import dev.picbranch.core.Entry;
import dev.picbranch.core.HomePhotoId;
import dev.picbranch.source.MediaAlbumSource;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/** Retained by the reader session. A pending permission always belongs to the original item. */
public final class ReaderFiles {
    private static final int WRITE=4821, LEGACY_WRITE=4822;
    private static final Executor WORK=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    private BranchActivity host;
    private Supplier<Entry> selected;
    private BiConsumer<String,String> renamed;
    private Runnable deferred;
    private Target permission;
    private String proposed;
    private boolean busy;
    private boolean writing;
    public boolean writing(){return writing;}

    private record Target(String key,Entry entry,boolean aggregate){
        String readerId(String id){return aggregate?new HomePhotoId(key,id).packed():id;}
    }

    public void attach(BranchActivity activity,Supplier<Entry> selection,BiConsumer<String,String> changed){
        host=activity;
        selected=selection;
        renamed=changed;
        if(deferred!=null){
            Runnable action=deferred;
            deferred=null;
            action.run();
        }
    }

    public void detach(BranchActivity activity){
        if(host==activity){host=null;selected=null;renamed=null;}
    }

    private void deliver(Runnable action){
        main.post(()->{
            if(host==null || host.isFinishing() || host.isDestroyed())deferred=action;
            else action.run();
        });
    }

    public boolean busy(){return busy;}

    private Target target(String key){
        if(host==null || busy)return null;
        Entry item=selected.get();
        if(item==null || !item.isImage())return null;
        var tracks=SelectionPlayback.tracks(key,List.of(item));
        if(tracks.isEmpty())return null;
        var track=tracks.get(0);
        return new Target(track.source(),track.entry(),Catalog.homeFeed(key));
    }

    private boolean current(Target target){
        Entry now=selected.get();
        return now!=null && target.readerId(target.entry.id).equals(now.id);
    }

    private void notice(String message){Toast.makeText(host,message,Toast.LENGTH_SHORT).show();}

    public void send(String key){
        Target target=target(key);
        if(target==null)return;
        busy=true;
        App app=App.get(host);
        if(target.key.startsWith("smb.") || target.entry.size>8388608)notice(text(R.string.pb_reader_photo_loading));
        WORK.execute(()->{
            try{
                File copy=ReaderShareProvider.copy(app,target.key,target.entry);
                deliver(()->{
                    busy=false;
                    if(!current(target) || !host.hasWindowFocus()){
                        ReaderShareProvider.discard(copy);
                        notice(text(R.string.pb_reader_share_cancelled));
                        return;
                    }
                    try{host.startActivity(ReaderShareProvider.chooser(app,target.entry,copy));}
                    catch(RuntimeException unavailable){
                        ReaderShareProvider.discard(copy);
                        notice(text(R.string.pb_reader_share_failed));
                    }
                });
            }catch(IOException | RuntimeException unavailable){
                deliver(()->{busy=false;notice(text(R.string.pb_reader_share_failed));});
            }
        });
    }

    public void rename(String key){
        Target target=target(key);
        if(target==null)return;
        AlbumPresentation.edit(host,text(R.string.pb_reader_rename),target.entry.name,true,name->{
            if(host!=null && !busy && current(target) && !target.entry.name.equals(name))submit(target,name,false);
        });
    }

    private void submit(Target target,String name,boolean approved){
        busy=true;
        if(!approved && android.os.Build.VERSION.SDK_INT<29 && MediaAlbumSource.isMedia(target.key)
                && host.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                   !=android.content.pm.PackageManager.PERMISSION_GRANTED){
            permission=target;
            proposed=name;
            host.requestPermissions(new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE},LEGACY_WRITE);
            return;
        }
        App app=App.get(host);
        writing=!MediaAlbumSource.isMedia(target.key);
        WORK.execute(()->{
            try{
                Catalog catalog=app.catalog();
                Entry item=target.entry;
                String key=target.key;
                String id;
                if(MediaAlbumSource.isMedia(key)){
                    IntentSender consent=catalog.renameMedia(key,item.id,name,approved);
                    if(consent!=null){
                        deliver(()->{writing=false;request(target,name,consent);});
                        return;
                    }
                    id=item.id;
                }else{
                    if(app.sources().hasPathIds(key)){
                        String[] updated=new String[1];
                        catalog.renameIndexedFiles(key,List.of(item),List.of(name),(entry,result)->updated[0]=result);
                        id=updated[0];
                    }else id=catalog.renameIndexed(key,item,name);
                    new AlbumPresentation(app).carryCover(key,item.id,id);
                }
                SelectionPlayback.renamed(key,item,id,name);
                deliver(()->{
                    writing=false;
                    busy=false;
                    renamed.accept(target.readerId(item.id),target.readerId(id));
                    notice(text(R.string.pb_notice_file_renamed));
                });
            }catch(IOException | RuntimeException failure){
                deliver(()->{
                    writing=false;
                    busy=false;
                    renamed.accept(target.readerId(target.entry.id),null);
                    notice(AppLanguage.error(failure,R.string.pb_source_rename_permissions));
                });
            }
        });
    }

    private void request(Target target,String name,IntentSender consent){
        if(!current(target)){busy=false;return;}
        permission=target;
        proposed=name;
        try{host.startIntentSenderForResult(consent,WRITE,null,0,0,0);}
        catch(IntentSender.SendIntentException | RuntimeException failure){
            result(WRITE,Activity.RESULT_CANCELED);
            notice(text(R.string.pb_source_photo_write_permission));
        }
    }

    public boolean permissions(int request,int[] grants){
        if(request!=LEGACY_WRITE)return false;
        boolean granted=grants.length>0 && grants[0]==android.content.pm.PackageManager.PERMISSION_GRANTED;
        if(!granted && host!=null)notice(text(R.string.pb_source_photo_write_permission));
        return result(WRITE,granted?Activity.RESULT_OK:Activity.RESULT_CANCELED);
    }

    public boolean result(int request,int result){
        if(request!=WRITE)return false;
        Target original=permission;
        String name=proposed;
        permission=null;
        proposed=null;
        if(original!=null){
            busy=false;
            if(result==Activity.RESULT_OK && host!=null && current(original))submit(original,name,true);
        }
        return true;
    }
}
