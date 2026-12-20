package dev.picbranch;

import android.app.Application;
import android.util.AtomicFile;

import java.io.*;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.concurrent.*;

/** Local event codes only. Neither exception messages nor dynamic strings enter the journal. */
public final class Diagnostics {
    public enum Event {
        START, BROWSE, READER, VIDEO, SCAN, HOME_SCAN, MEDIA_SCAN, SCAN_OK, SCAN_CANCELLED,
        SCAN_FAILED, INDEX_FAILED, METADATA_FAILED, DIRECTORY_FAILED, FILE_OP_FAILED,
        SMB_CONNECT_FAILED, SMB_IO_FAILED, IMAGE_READ_FAILED, PREVIEW_FAILED, IMAGE_FAILED,
        VIDEO_OPEN_FAILED, PLAYBACK_FAILED, CRASH, PRIOR_ANR, PRIOR_LOW_MEMORY, EXIF_RESTORED, EXIF_RECOVERY_UNCERTAIN
    }

    enum Reason {
        NONE, ACCESS, TIMEOUT, NETWORK, MISSING, IO, MEMORY, STATE, ARGUMENT, NULL, BOUNDS, OTHER;

        static Reason of(Throwable t) {
            if (t == null) return NONE;
            if (t instanceof SecurityException) return ACCESS;
            if (t instanceof java.net.SocketTimeoutException) return TIMEOUT;
            if (t instanceof java.net.SocketException || t instanceof java.net.UnknownHostException) return NETWORK;
            if (t instanceof FileNotFoundException) return MISSING;
            if (t instanceof IOException) return IO;
            if (t instanceof OutOfMemoryError) return MEMORY;
            if (t instanceof IllegalStateException) return STATE;
            if (t instanceof IllegalArgumentException) return ARGUMENT;
            if (t instanceof NullPointerException) return NULL;
            if (t instanceof IndexOutOfBoundsException) return BOUNDS;
            return OTHER;
        }
    }

    record Entry(long seconds, Event event, Reason reason) {
        String line() {
            return Instant.ofEpochSecond(seconds) + " " + event + (reason == Reason.NONE ? "" : " " + reason);
        }
    }

    static final class Journal {
        private static final int LIMIT = 64;
        private final ArrayDeque<Entry> events = new ArrayDeque<>();

        synchronized void add(Entry e) {
            Entry last = events.peekLast();
            if (last != null && last.seconds > e.seconds) events.clear();
            if (last != null && last.event == e.event && last.reason == e.reason
                    && e.seconds >= last.seconds && e.seconds - last.seconds < 3) return;
            if (events.size() == LIMIT) events.removeFirst();
            events.addLast(e);
        }

        synchronized Entry[] recent(long now) {
            events.removeIf(e -> e.seconds < now - 86400);
            return events.toArray(new Entry[0]);
        }

        void restore(DataInputStream in, long now) throws IOException {
            Journal prior = new Journal();
            int size = in.readUnsignedByte();
            if (size > LIMIT) throw new IOException();
            for (int i = 0; i < size; i++) {
                prior.add(new Entry(in.readLong(), Event.valueOf(in.readUTF()), Reason.valueOf(in.readUTF())));
            }
            // Never hold the live journal lock during disk I/O. Startup may have
            // already logged events in a later second than the restore timestamp.
            synchronized (this) {
                Entry[] current = recent(now);
                events.clear();
                for (Entry e : prior.recent(now)) if (e.seconds <= now) add(e);
                for (Entry e : current) add(e);
            }
        }

        synchronized void priorExit(long seconds,long now,Event kind){
            if(seconds<now-86400 || seconds>now)return;
            Entry[] copy=recent(now);
            for(Entry e:copy)if(e.seconds==seconds && e.event==kind)return;
            events.clear();
            boolean inserted=false;
            for(Entry e:copy){
                if(!inserted && e.seconds>=seconds){
                    add(new Entry(seconds,kind,Reason.NONE));
                    inserted=true;
                }
                add(e);
            }
            if(!inserted)add(new Entry(seconds,kind,Reason.NONE));
        }

        void write(DataOutputStream out, long now) throws IOException {
            Entry[] copy = recent(now);
            out.writeByte(copy.length);
            for (Entry e : copy) {
                out.writeLong(e.seconds);
                out.writeUTF(e.event.name());
                out.writeUTF(e.reason.name());
            }
        }
    }

    private static final Journal journal = new Journal();
    private static final ScheduledExecutorService io = Executors.newSingleThreadScheduledExecutor();
    private static AtomicFile file;
    private static boolean active, pending;
    private Diagnostics() {}

    static synchronized void install(Application app) {
        if (active) return;
        active = true;
        io.execute(() -> {
            try {
                file = new AtomicFile(new File(app.getNoBackupFilesDir(), "events-v1"));
                try (DataInputStream in = new DataInputStream(new BufferedInputStream(file.openRead()))) {
                    journal.restore(in, now());
                }
            } catch (IOException | RuntimeException ignored) {
                // Missing, unreadable or invalid history never blocks startup.
            }
            if(android.os.Build.VERSION.SDK_INT>=30){
                try{
                    // Read only our own exit category and time. Never store traces or descriptions.
                    var manager=app.getSystemService(android.app.ActivityManager.class);
                    var exits=manager.getHistoricalProcessExitReasons(app.getPackageName(),0,8);
                    for(var exit:exits){
                        Event kind=switch(exit.getReason()){
                            case android.app.ApplicationExitInfo.REASON_ANR -> Event.PRIOR_ANR;
                            case android.app.ApplicationExitInfo.REASON_LOW_MEMORY -> Event.PRIOR_LOW_MEMORY;
                            default -> null;
                        };
                        if(kind!=null)journal.priorExit(exit.getTimestamp()/1000,now(),kind);
                    }
                }catch(RuntimeException unavailable){ /* Optional OEM exit history. */ }
            }
        });
        log(Event.START);
        Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        if (previous != null) Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            try {
                log(Event.CRASH, error);
                io.submit(Diagnostics::flush).get(200, TimeUnit.MILLISECONDS);
            } catch (Throwable ignored) {
                // Best effort, including when memory is exhausted.
            } finally {
                previous.uncaughtException(thread, error);
            }
        });
    }

    private static long now() { return System.currentTimeMillis() / 1000; }

    public static void log(Event event) { log(event, null); }

    public static synchronized void log(Event event, Throwable error) {
        if (!active) return;
        journal.add(new Entry(now(), event, Reason.of(error)));
        if (!pending) {
            pending = true;
            io.schedule(Diagnostics::flush, 500, TimeUnit.MILLISECONDS);
        }
    }

    private static void flush() {
        synchronized (Diagnostics.class) { pending = false; }
        if (file == null) return;
        FileOutputStream stream = null;
        try {
            stream = file.startWrite();
            DataOutputStream out = new DataOutputStream(new BufferedOutputStream(stream));
            journal.write(out, now());
            out.flush();
            file.finishWrite(stream);
        } catch (IOException | RuntimeException ignored) {
            if (stream != null) file.failWrite(stream);
        }
    }

    public static String snapshot() {
        StringBuilder result = new StringBuilder();
        for (Entry e : journal.recent(now())) {
            if (result.length() > 0) result.append('\n');
            result.append(e.line());
        }
        return result.toString();
    }
}
