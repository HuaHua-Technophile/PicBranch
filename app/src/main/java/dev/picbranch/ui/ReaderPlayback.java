package dev.picbranch.ui;

import static dev.picbranch.AppLanguage.text;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.widget.Toast;
import dev.picbranch.R;
import dev.picbranch.Catalog;
import dev.picbranch.Appearance;
import dev.picbranch.core.Entry;
import java.util.concurrent.Executor;

/** One navigation path for taps, swipes, controls and slideshow ticks. */
final class ReaderPlayback {
    interface Host {
        int index(); int count(); Entry selected(); boolean viewing(); void jump(int index,int direction);
        int position(String id); boolean ordered();
        void playbackUi(boolean running,int progress);
        Catalog.AlbumTarget adjacentAlbum(int direction);
        void openAlbum(Catalog.AlbumTarget album);
    }
    private final Activity activity;
    private final String key;
    private final Catalog catalog;
    private final ReaderOptions options;
    private final Host host;
    private final Executor io;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final RandomReading deck;
    private long deadline,interval;
    private int token;
    private int prependAt=-1;
    private boolean playing,foreground,focus,stopped;
    private boolean awaitingSelection=true,lookupPending;
    private AlertDialog question;
    ReaderPlayback(Activity a,String key,Catalog catalog,ReaderOptions options,Host host,Executor io,RandomReading deck) {
        activity=a;this.key=key;this.catalog=catalog;this.options=options;this.host=host;this.io=io;this.deck=deck;
    }
    boolean playing(){return playing;}
    boolean canStep(int direction){
        int count=host.count();
        if(count==0)return false;
        if(options.random())return count>1;
        int target=host.index()+direction;
        if(target>=0 && target<count)return true;
        return switch(options.boundary()){
            case "folder" -> key.startsWith("media.") || count>1 && !host.ordered();
            case "wrap","ask" -> count>1;
            default -> false;
        };
    }
    void foreground(boolean value){foreground=value;if(!value)cancelLookup();schedule();}
    void focus(boolean value){focus=value;if(!value)cancelLookup();schedule();}
    void selectionStarted(){
        cancelLookup();
        prependAt=-1;
        awaitingSelection=true;
        schedule();
    }
    void selected(Entry entry,boolean changedPhoto){
        if(options.random()){
            if(prependAt==host.index())deck.prepend(entry.id);
            else deck.visit(entry.id);
        }
        prependAt=-1;
        boolean restart=awaitingSelection || changedPhoto;
        awaitingSelection=false;
        if(restart)schedule();
    }
    void toggle(){if(playing)stop();else if(host.count()>0){playing=true;schedule();}}
    void stop(){playing=false;cancelLookup();main.removeCallbacks(tick);host.playbackUi(false,0);}
    void close(){stopped=true;stop();if(question!=null)question.dismiss();main.removeCallbacksAndMessages(null);}
    void refreshTimer(){schedule();}
    private void schedule(){
        main.removeCallbacks(tick);
        if(stopped || !playing || !foreground || !focus || !host.viewing())return;
        host.playbackUi(true,0);
        if(awaitingSelection || lookupPending)return;
        interval=1000L*options.seconds();
        deadline=SystemClock.uptimeMillis()+interval;
        main.postDelayed(tick,options.flag("slideProgress",true)?100:interval);
    }
    private final Runnable tick=new Runnable(){
        public void run(){
            if(!playing || !foreground || !focus || !host.viewing() || stopped || awaitingSelection || lookupPending)return;
            long left=deadline-SystemClock.uptimeMillis();
            if(left<=0){step(1,true);return;}
            host.playbackUi(true,(int)(1000-1000*left/interval));
            main.postDelayed(this,Math.min(left,options.flag("slideProgress",true)?100:left));
        }
    };
    // A direct selection has no turn direction. A random destination can lie on either side.
    void direct(int index){direct(index,0,false);}
    private void direct(int index,int direction,boolean prepend){
        if(index<0 || index>=host.count() || !host.viewing())return;
        selectionStarted();
        prependAt=prepend?index:-1;
        host.jump(index,direction);
    }
    void step(int direction,boolean automatic){
        if(!host.viewing() || host.count()==0)return;
        cancelLookup();
        int request=token,index=host.index(),count=host.count();
        Entry selected=host.selected();
        boolean random=options.random() && (!automatic || options.flag("slideRandom",true));
        if(random){
            if(selected==null){schedule();return;}
            if(!deck.startsAt(selected.id))deck.reset(count,index,selected.id);
            boolean historical=!automatic && options.text("randomBack","draw").equals("history");
            String history=historical?deck.peekHistory(direction):null;
            if(history!=null){
                waitForLookup();
                io.execute(()->{
                    int value;
                    try{value=host.position(history);}catch(RuntimeException e){value=-1;}
                    int found=value;
                    main.post(()->{
                        if(!finishLookup(request,index,selected.id))return;
                        if(found>=0 && found<host.count()){
                            deck.history(direction);direct(found,direction,false);
                        }
                        else {
                            deck.reset(host.count(),index,selected.id);
                            if(direction>0)step(direction,automatic);
                            else {hint(text(R.string.pb_reader_photo_removed_from_album));schedule();}
                        }
                    });
                });return;
            }
            // Random manual navigation has no spatial first/last position. Both directions
            // can start another shuffle once the current no-repeat deck is exhausted.
            boolean loop=!automatic || options.flag("slideLoop",false);
            int next=deck.draw(count,index,loop);
            if(next>=0){
                direct(next,direction,historical && direction<0);return;
            }
            if(automatic){stop();return;}
            hint(text(R.string.pb_reader_no_other_photos));
            schedule();
            return;
        }
        int target=index+direction;
        boolean atAlbumEdge=target<0 || target>=count;
        if(options.boundary().equals("folder") && !automatic && selected!=null
                && (!host.ordered() || key.startsWith("media.") && atAlbumEdge)){
            waitForLookup();
            io.execute(()->{
                int resolved;
                try{
                    if(host.ordered())resolved=-1;
                    else{
                        int near=catalog.neighborInFolder(key,selected.id,direction);
                        resolved=near>=0?near:catalog.adjacentFolder(key,selected.id,direction);
                    }
                }catch(RuntimeException e){resolved=-1;}
                int folderTarget=resolved;
                Catalog.AlbumTarget neighboring=null;
                if(folderTarget<0 && key.startsWith("media.")) {
                    try{neighboring=host.adjacentAlbum(direction);}catch(RuntimeException ignored){}
                }
                Catalog.AlbumTarget album=neighboring;
                main.post(()->{
                    if(!finishLookup(request,index,selected.id))return;
                    if(folderTarget>=0 && folderTarget<host.count())direct(folderTarget,direction,false);
                    else if(album!=null){stop();host.openAlbum(album);}
                    else {
                        boolean albumSource=key.startsWith("media.");
                        int message=direction>0
                                ? (albumSource?R.string.pb_reader_last_album:R.string.pb_reader_last_folder)
                                : (albumSource?R.string.pb_reader_first_album:R.string.pb_reader_first_folder);
                        hint(text(message));
                        schedule();
                    }
                });
            });return;
        }
        if(target>=0 && target<count) {direct(target,direction,false);return;}
        int wrap=direction>0?0:count-1;
        if(automatic){
            if(options.flag("slideLoop",false) && count>1)direct(wrap);else stop();
            return;
        }
        switch(options.boundary()){
            case "wrap": if(count>1){direct(wrap);return;}break;
            case "ask": if(count>1)ask(()->direct(wrap));break;
            default: break;
        }
        schedule();
    }

    private void cancelLookup(){token++;lookupPending=false;}

    private void waitForLookup(){lookupPending=true;schedule();}

    private boolean finishLookup(int request,int index,String id){
        if(request!=token)return false;
        lookupPending=false;
        Entry current=host.selected();
        boolean valid=!stopped && foreground && focus && host.viewing() && host.index()==index && current!=null && id.equals(current.id);
        if(!valid)schedule();
        return valid;
    }
    private void ask(Runnable wrap){
        if(question!=null && question.isShowing())return;
        question=Appearance.dialog(activity).setTitle(text(R.string.pb_reader_album_end)).setMessage(text(R.string.pb_reader_wrap_question))
            .setPositiveButton(text(R.string.pb_reader_continue_browsing), (d,w)->wrap.run()).setNegativeButton(text(R.string.pb_action_cancel),null).create();
        question.show();
        Appearance.styleDialog(activity,question);
    }
    private void hint(String text){Toast.makeText(activity,text,Toast.LENGTH_SHORT).show();}
}
