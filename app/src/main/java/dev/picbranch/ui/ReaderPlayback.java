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
import java.io.IOException;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicLong;

/** One navigation path for taps, swipes, controls and slideshow ticks. */
final class ReaderPlayback {
    private static final AtomicLong ORDER_REVISIONS=new AtomicLong();
    interface Host {
        int index(); int count(); Entry selected(); boolean viewing(); void jump(int index,int direction);
        default Entry at(int position){return null;}
        int position(String id)throws IOException; boolean ordered();
        default boolean queueOrder(){return false;}
        void playbackUi(boolean running,int progress);
        default void navigationChanged() {}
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
    private long orderRevision=ORDER_REVISIONS.incrementAndGet();
    private int token;
    private boolean randomMode;
    private RandomReading.Visit replay;
    private int replayDirection;
    private Runnable queuedReplayStep;
    private boolean playing,foreground,focus,stopped;
    private boolean awaitingSelection=true,lookupPending;
    private AlertDialog question;
    ReaderPlayback(Activity a,String key,Catalog catalog,ReaderOptions options,Host host,Executor io,RandomReading deck) {
        activity=a;this.key=key;this.catalog=catalog;this.options=options;this.host=host;this.io=io;this.deck=deck;
        randomMode=options.random() && !host.queueOrder();
    }
    boolean playing(){return playing;}
    boolean canStep(int direction){
        int count=host.count();
        if(count==0)return false;
        if(host.queueOrder()){
            int target=host.index()+direction;
            return target>=0 && target<count;
        }
        if(options.random())return direction<0?deck.relative(previousOffset(host.selected()))!=null:count>1;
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
        awaitingSelection=true;
        schedule();
    }
    void updateMode(){
        boolean next=options.random() && !host.queueOrder();
        if(randomMode==next)return;
        randomMode=next;
        cancelLookup();
        replay=null;
        queuedReplayStep=null;
        deck.clear();
    }
    void orderChanged(){
        orderRevision=ORDER_REVISIONS.incrementAndGet();
        cancelLookup();
        deck.resetOrder();
    }
    void selected(Entry entry,boolean changedPhoto){
        boolean replayed=randomMode && deck.replay(replay,replayDirection,entry.id,host.index(),orderRevision);
        if(randomMode && replay==null)
            deck.visit(entry.id,host.index(),orderRevision);
        replay=null;
        Runnable queued=queuedReplayStep;
        queuedReplayStep=null;
        boolean restart=awaitingSelection || changedPhoto;
        awaitingSelection=false;
        if(restart)schedule();
        if(replayed && queued!=null){
            int request=token;
            main.post(()->{
                Entry current=host.selected();
                if(request==token && foreground && focus && host.viewing()
                        && current!=null && entry.id.equals(current.id))queued.run();
            });
        }
    }
    void photoFailed(){replay=null;queuedReplayStep=null;}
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
    void direct(int index){direct(index,0);}
    private void direct(int index,int direction){jump(index,direction,null,0);}

    private void jump(int index,int direction,RandomReading.Visit history,int offset){
        if(index<0 || index>=host.count() || !host.viewing())return;
        selectionStarted();
        queuedReplayStep=null;
        replay=history;replayDirection=offset;
        host.jump(index,direction);
    }

    private int previousOffset(Entry selected){
        RandomReading.Visit last=deck.current();
        // A page whose photo never arrived did not advance the history.
        return selected!=null && last!=null && !selected.id.equals(last.id())?0:-1;
    }

    int nextToWarm(){
        if(!randomMode || !foreground || !host.viewing() || awaitingSelection || playing && !options.flag("slideRandom",true))
            return -1;
        RandomReading.Visit ahead=deck.relative(1);
        if(ahead!=null)return ahead.positionAt(orderRevision);
        return deck.next(host.count(),host.index(),!playing || options.flag("slideLoop",false),false);
    }

    void step(int direction,boolean automatic){
        step(direction,automatic,options.random() && (!automatic || options.flag("slideRandom",true)));
    }

    void nextOnce(boolean random){
        if(replay!=null){queuedReplayStep=()->nextOnce(random);return;}
        if(!random){step(1,false,false);return;}
        if(!host.viewing() || host.count()==0 || host.selected()==null)return;
        int next=deck.next(host.count(),host.index(),true,true);
        if(next>=0)direct(next,1);
        else hint(text(R.string.pb_reader_no_other_photos));
    }

    private void step(int direction,boolean automatic,boolean random){
        if(!host.viewing() || host.count()==0)return;
        updateMode();
        if(replay!=null){
            if(!automatic)queuedReplayStep=()->step(direction,false);
            return;
        }
        cancelLookup();
        int request=token,index=host.index(),count=host.count();
        if(host.queueOrder()){
            int next=index+direction;
            if(next>=0 && next<count)direct(next,direction);
            else if(automatic)stop();
            return;
        }
        Entry selected=host.selected();
        if(random){
            if(selected==null){schedule();return;}
            int offset=direction<0?previousOffset(selected):direction;
            RandomReading.Visit history=deck.relative(offset);
            if(history!=null){
                int remembered=history.positionAt(orderRevision);
                Entry cached=remembered>=0 && remembered<count?host.at(remembered):null;
                if(cached!=null && history.id().equals(cached.id)){
                    jump(remembered,direction,history,offset);
                    return;
                }
                waitForLookup();
                io.execute(()->{
                    int value;
                    try{value=host.position(history.id());}catch(IOException | RuntimeException unavailable){value=-2;}
                    int found=value;
                    main.post(()->{
                        if(!finishLookup(request,index,selected.id))return;
                        if(found>=0 && found<host.count()){
                            jump(found,direction,history,offset);
                        }else if(found!=-1){
                            // A temporarily unavailable source is not evidence that the photo was removed.
                            hint(text(R.string.pb_reader_photo_removed_from_album));
                            if(automatic)stop();else schedule();
                        }else if(deck.discard(history,offset)){
                            host.navigationChanged();
                            if(direction>0 || deck.relative(previousOffset(selected))!=null){
                                step(direction,automatic);
                                return;
                            }
                            hint(text(R.string.pb_reader_photo_removed_from_album));
                            schedule();
                        }
                    });
                });return;
            }
            if(direction<0){schedule();return;}
            boolean loop=!automatic || options.flag("slideLoop",false);
            int next=deck.next(count,index,loop,true);
            if(next>=0){
                direct(next,direction);return;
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
                    if(folderTarget>=0 && folderTarget<host.count())direct(folderTarget,direction);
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
        if(target>=0 && target<count) {direct(target,direction);return;}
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
