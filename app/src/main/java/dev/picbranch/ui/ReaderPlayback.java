package dev.picbranch.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.widget.Toast;
import dev.picbranch.Catalog;
import dev.picbranch.Appearance;
import dev.picbranch.core.Entry;
import java.util.concurrent.Executor;

/** One navigation path for taps, swipes, controls and slideshow ticks. */
final class ReaderPlayback {
    interface Host {
        int index(); int count(); Entry selected(); boolean viewing(); void jump(int index,boolean smooth);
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
    private long deadline;
    private int token;
    private int prependAt=-1;
    private boolean playing,foreground,focus,stopped;
    private AlertDialog question;
    ReaderPlayback(Activity a,String key,Catalog catalog,ReaderOptions options,Host host,Executor io,RandomReading deck) {
        activity=a;this.key=key;this.catalog=catalog;this.options=options;this.host=host;this.io=io;this.deck=deck;
    }
    boolean playing(){return playing;}
    void foreground(boolean value){foreground=value;if(!value)token++;schedule();}
    void focus(boolean value){focus=value;if(!value)token++;schedule();}
    void selected(Entry entry) {
        if(entry==null || !options.random())return;
        if(prependAt==host.index()) {deck.prepend(entry.id);prependAt=-1;}
        else deck.visit(entry.id);
    }
    void toggle(){if(playing)stop();else if(host.count()>0){playing=true;schedule();}}
    void stop(){playing=false;token++;main.removeCallbacks(tick);host.playbackUi(false,0);}
    void close(){stopped=true;stop();if(question!=null)question.dismiss();main.removeCallbacksAndMessages(null);}
    void refreshTimer(){schedule();}
    private void schedule(){
        main.removeCallbacks(tick);
        if(stopped || !playing || !foreground || !focus || !host.viewing())return;
        deadline=SystemClock.uptimeMillis()+1000L*options.seconds();
        host.playbackUi(true,0);main.postDelayed(tick,options.flag("slideProgress",true)?100:1000L*options.seconds());
    }
    private final Runnable tick=new Runnable(){
        public void run(){
            if(!playing || !foreground || !focus || !host.viewing() || stopped)return;
            long left=deadline-SystemClock.uptimeMillis();
            if(left<=0){step(1,true);return;}
            host.playbackUi(true,(int)(1000-1000*left/(1000L*options.seconds())));
            main.postDelayed(this,Math.min(left,options.flag("slideProgress",true)?100:left));
        }
    };
    void direct(int index,boolean smooth){token++;host.jump(index,smooth);schedule();}
    void step(int direction,boolean automatic){
        if(!host.viewing() || host.count()==0)return;
        int request=++token, index=host.index(),count=host.count();
        Entry selected=host.selected();
        boolean random=options.random() && (!automatic || options.flag("slideRandom",true));
        if(random){
            if(selected==null){schedule();return;}
            if(!deck.startsAt(selected.id))deck.reset(count,index,selected.id);
            boolean historical=!automatic && options.text("randomBack","draw").equals("history");
            String history=historical?deck.peekHistory(direction):null;
            if(history!=null){
                io.execute(()->{
                    int value;
                    try{value=host.position(history);}catch(RuntimeException e){value=-1;}
                    int found=value;
                    main.post(()->{
                        if(!valid(request,index,selected.id))return;
                        if(found>=0 && found<host.count()){
                            deck.history(direction);prependAt=-1;direct(found,false);
                        }
                        else {deck.reset(host.count(),index,selected.id);if(direction>0)step(direction,automatic);else hint("这张图片已移出画册");}
                    });
                });return;
            }
            // Random manual navigation has no spatial first/last position. Both directions
            // can start another shuffle once the current no-repeat deck is exhausted.
            boolean loop=!automatic || options.flag("slideLoop",false);
            int next=deck.draw(count,index,loop);
            if(next>=0){
                prependAt=historical && direction<0?next:-1;direct(next,true);return;
            }
            if(automatic){stop();return;}
            hint("画册中没有其他图片");
            return;
        }
        int target=index+direction;
        boolean atAlbumEdge=target<0 || target>=count;
        if(options.boundary().equals("folder") && !automatic && selected!=null
                && (!host.ordered() || key.startsWith("media.") && atAlbumEdge)){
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
                    if(!valid(request,index,selected.id))return;
                    if(folderTarget>=0 && folderTarget<host.count())direct(folderTarget,true);
                    else if(album!=null){stop();host.openAlbum(album);}
                    else hint((direction>0?"已是最后一个":"已是第一个")+(key.startsWith("media.")?"相册":"文件夹"));
                });
            });return;
        }
        if(target>=0 && target<count) {direct(target,true);return;}
        int wrap=direction>0?0:count-1;
        if(automatic){
            if(options.flag("slideLoop",false) && count>1)direct(wrap,false);else stop();
        } else switch(options.boundary()){
            case "wrap": if(count>1)direct(wrap,false);break;
            case "ask": if(count>1)ask(()->direct(wrap,false));break;
            default: break;
        }
    }
    private boolean valid(int request,int index,String id){
        Entry current=host.selected();
        return !stopped && foreground && focus && request==token && host.viewing() && host.index()==index && current!=null && id.equals(current.id);
    }
    private void ask(Runnable wrap){
        if(question!=null && question.isShowing())return;
        question=Appearance.dialog(activity).setTitle("已到画册边界").setMessage("从画册另一端继续浏览？")
            .setPositiveButton("继续", (d,w)->wrap.run()).setNegativeButton("取消",null).create();
        question.show();
        Appearance.styleDialog(activity,question);
    }
    private void hint(String text){Toast.makeText(activity,text,Toast.LENGTH_SHORT).show();}
}
