package dev.picbranch;

import java.io.IOException;
import java.util.ArrayList;
import java.util.WeakHashMap;
import java.util.concurrent.Executor;

/** Main-thread state shared across settings windows. Only a status survives dismissal. */
final class FeedbackSession {
    interface Transport { int send(String content) throws IOException; }
    interface Listener { boolean show(int status); }

    private final WeakHashMap<Listener,Boolean> windows = new WeakHashMap<>();
    private int status;

    boolean pending(){ return status == R.string.pb_fb_pending; }

    void attach(Listener listener){
        windows.put(listener,Boolean.TRUE);
        if(status != 0 && listener.show(status) && !pending()) status = 0;
    }

    void detach(Listener listener){
        windows.remove(listener);
    }

    boolean submit(String draft, Transport transport, Executor worker, Executor main){
        if(pending() || !AuthorFeedback.canSend(draft)) return false;
        String content = AuthorFeedback.normalize(draft);
        status = R.string.pb_fb_pending;
        notifyWindows(status);
        worker.execute(() -> {
            int result = deliver(transport, content);
            main.execute(() -> {
                status = result;
                if(notifyWindows(result)) status = 0;
            });
        });
        return true;
    }

    private boolean notifyWindows(int result){
        boolean shown=false;
        for(Listener listener:new ArrayList<>(windows.keySet())) shown |= listener.show(result);
        return shown;
    }

    private static int deliver(Transport transport, String content){
        try {
            return transport.send(content);
        } catch(IOException | RuntimeException ignored){
            return R.string.pb_fb_error;
        }
    }
}
