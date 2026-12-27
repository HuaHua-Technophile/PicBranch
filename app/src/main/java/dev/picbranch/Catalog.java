package dev.picbranch;

import dev.picbranch.core.LocalizedIOException;

import android.os.CancellationSignal;
import android.os.Handler;
import android.content.IntentSender;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import dev.picbranch.core.Entry;
import dev.picbranch.core.AlbumStats;
import dev.picbranch.core.BrowseOrder;
import dev.picbranch.core.PhotoTimeline;
import dev.picbranch.core.HomePhotoId;
import dev.picbranch.core.Source;
import dev.picbranch.core.SourceUnavailableException;
import dev.picbranch.index.Index;
import dev.picbranch.source.Sources;
import dev.picbranch.source.MediaAlbumSource;
import dev.picbranch.source.SystemAlbum;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Collections;
import java.util.ArrayList;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ExecutionException;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/** Owns directory scans and separate capture-time enrichment across Activity recreation. */
public final class Catalog {
    public static final String SYSTEM_FEED="homefeed.system", CUSTOM_FEED="homefeed.custom", FAVORITES="homefeed.favorites";
    public static final String HOME_SEARCH="homeFeedSearch";

    private static boolean customFeed(String key){return CUSTOM_FEED.equals(key) || FAVORITES.equals(key);}
    public static boolean homeFeed(String key){return SYSTEM_FEED.equals(key) || customFeed(key);}

    public static final class State {
        public final int count;
        public final int statusId;
        public String status(){return AppLanguage.text(statusId);}
        public final boolean scanning,complete;
        public final boolean capturePending;
        public final long revision, generation;

        State(int count, int status, boolean scanning, boolean complete, long revision, long generation) {
            this(count,status,scanning,complete,false,revision,generation);
        }

        State(int count,int status,boolean scanning,boolean complete,boolean capturePending,long revision,long generation) {
            this.count = count;
            this.statusId = status;
            this.scanning = scanning;
            this.complete = complete;
            this.capturePending=capturePending;
            this.revision = revision;
            this.generation = generation;
        }
    }

    private static final class Run {
        final String key;
        final long generation;
        boolean recheckCapture;
        volatile boolean cancelled;
        volatile String importKey;
        final AtomicReference<Source> source=new AtomicReference<>();
        long lastCountUpdate;
        Run(String key, long generation) { this.key = key; this.generation = generation; }
        void check() throws InterruptedIOException {
            if (cancelled) throw new InterruptedIOException("扫描已取消");
        }
    }

    private final Sources sources;
    private final Index index;
    private final ExecutorService writer = Executors.newSingleThreadExecutor();
    private final ExecutorService captureReader = Executors.newSingleThreadExecutor();
    private final ExecutorService closer = Executors.newCachedThreadPool();
    private final SourceReaderPool readers;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final CopyOnWriteArraySet<Runnable> listeners = new CopyOnWriteArraySet<>();
    private final CopyOnWriteArraySet<Runnable> libraryListeners = new CopyOnWriteArraySet<>();
    private final AtomicBoolean notificationPending = new AtomicBoolean();
    private final Map<String, State> states = new HashMap<>();
    private final Map<String, Run> runs = new HashMap<>();
    private final Map<String,Integer> indexedDeletes=new HashMap<>();
    private final Set<String> indexReviews=new HashSet<>();
    private final Set<String> captureReviews=new HashSet<>();
    private Run active;
    private Run enriching;
    private long generation = UUID.randomUUID().getMostSignificantBits();
    private long revision;
    private final IntSupplier scanThreads;
    private final PhotoEpochs epochs;
    private final Prefs preferences;
    private final ReadingProgress reading;
    private final ViewingHistory history;
    private final PlaylistStore playlists;
    private String currentKey;
    private final Runnable updateMedia=()->{
        synchronized(this){
            if(MediaAlbumSource.isMedia(currentKey) || SYSTEM_FEED.equals(currentKey))refresh(currentKey);
            else updateFeedRevision(SYSTEM_FEED);
            favoritesMediaChanged();
        }
        for(Runnable listener:libraryListeners) listener.run();
    };

    Catalog(Sources sources,Index index,IntSupplier threads,PhotoEpochs epochs,ReadingProgress reading,ViewingHistory history,Prefs preferences,
            PlaylistStore playlists) {
        this.playlists=playlists;
        sources.onImportRemoved(key->PlaylistActions.maintain(()->playlists.removeSource(key)));
        this.preferences=preferences;
        this.sources=sources;this.index=index;this.scanThreads=threads;this.epochs=epochs;this.reading=reading;this.history=history;
        readers=new SourceReaderPool(sources::connect,source->closer.execute(()->closeQuietly(source)));
        sources.onImportChanged(this::invalidateImport);
        sources.onMediaChanged(()->{main.removeCallbacks(updateMedia);main.postDelayed(updateMedia,180);});
    }
    public synchronized State state(String key) { return states.get(key); }
    /** Unversioned album covers share the same process-local monotonic clock as gallery refreshes. */
    public synchronized long nextCoverGeneration(){return ++generation;}
    public void listen(Runnable callback) { listeners.add(callback); }
    public void unlisten(Runnable callback) { listeners.remove(callback); }
    public void listenLibrary(Runnable callback){libraryListeners.add(callback);}
    public void unlistenLibrary(Runnable callback){libraryListeners.remove(callback);}

    public synchronized void enter(String key) {
        currentKey=key;
        if(indexedDeletes.containsKey(key))return;
        if (active != null && active.key.equals(key) && !active.cancelled) return;
        if (enriching != null && enriching.key.equals(key) && !enriching.cancelled) return;
        refresh(key);
    }

    /** Match the same identities as the aggregate feed. Only invalidate metadata here:
     * neither grant access nor propagate a write or a bookmark to a different account. */
    static Map<String,String> captureAliases(String source,String id,List<Sources.HomeImport> grants){
        Map<String,String> affected=new HashMap<>();
        affected.put(source,id);
        for(var original:grants){
            if(!source.equals(original.key()))continue;
            String path=original.prefix()+id;
            for(var alias:grants){
                if(original.area().equals(alias.area()) && path.startsWith(alias.prefix())
                        && path.length()>alias.prefix().length())
                    affected.put(alias.key(),path.substring(alias.prefix().length()));
            }
            break;
        }
        return affected;
    }

    /** A same-length EXIF edit may leave the provider timestamp unchanged. */
    public void exifChanged(String source,String id){
        writer.execute(()->{
            Map<String,String> targets=captureAliases(source,id,
                    source.startsWith("smb.")?sources.homeImports():List.of());
            for(var alias:sources.otherSafRoots(source,id,false))targets.put(alias.key(),id);
            Set<String> affected=targets.keySet();
            for(String key:affected){
                try{index.invalidateCapture(key,targets.get(key));}
                catch(android.database.sqlite.SQLiteException failure){
                    synchronized(this){indexReviews.add(key);}
                }
            }
            synchronized(this){
                indexReviews.addAll(affected);
                if(affected.contains(currentKey) || homeFeed(currentKey))refresh(currentKey);
            }
        });
    }

    public void refreshOriginals(String key){
        // Do not invalidate unrelated albums or discard warm previews on normal navigation.
        if(!homeFeed(key))epochs.refreshPixels(key);
        refresh(key,!homeFeed(key) && !MediaAlbumSource.isMedia(key));
    }

    public void refresh(String key){refresh(key,false);}

    private synchronized void refresh(String key,boolean recheckCapture) {
        if(indexedDeletes.containsKey(key)){indexReviews.add(key);return;}
        indexReviews.remove(key);
        captureReviews.remove(key);
        if (active != null) stop(active);
        if (enriching != null) stop(enriching);
        // A new connection sees current credentials and recovers after a transport loss.
        retireReader();
        Run run = new Run(key, ++generation);
        run.recheckCapture=recheckCapture;
        currentKey=key;
        active = run;
        runs.put(key, run);
        State prior = states.get(key);
        publish(run, prior == null || MediaAlbumSource.isMedia(key) ? 0 : prior.count, R.string.pb_scan_read_index, true, false);
        writer.execute(() -> scan(run));
    }

    synchronized boolean needsIndexReview(String key){return indexReviews.contains(key);}

    public synchronized void cancel(String key) {
        captureReviews.remove(key);
        Run run = runs.get(key);
        if (run != null) stop(run);
    }

    synchronized void invalidateImport(String key){
        cancel(key);
        for(String feed:List.of(CUSTOM_FEED,FAVORITES)){
            Run home=runs.get(feed);
            if(home!=null && key.equals(home.importKey))stop(home);
        }
        readers.retireSource(key);
    }

    /** Recheck before binding cached thumbnails, including on foreground return. */
    public boolean canShowAlbum(String key){
        if(sources.canShowImport(key))return true;
        invalidateImport(key);
        return false;
    }

    private void stop(Run run) {
        if (run.cancelled) return;
        run.cancelled = true;
        closeRunSource(run);
        State cached = states.get(run.key);
        if(enriching==run){
            if(cached!=null)publish(run,cached.count,R.string.pb_scan_complete,false,cached.complete);
        }else publish(run, cached == null ? 0 : cached.count, R.string.pb_scan_cancelling, true, false);
    }

    private void scan(Run run) {
        Diagnostics.log(homeFeed(run.key) ? Diagnostics.Event.HOME_SCAN :
                MediaAlbumSource.isMedia(run.key) ? Diagnostics.Event.MEDIA_SCAN : Diagnostics.Event.SCAN);
        try {
            if(homeFeed(run.key))scanHome(run);
            else scanSource(run);
        } finally {
            if(run.cancelled)Diagnostics.log(Diagnostics.Event.SCAN_CANCELLED);
        }
    }

    private void scanSource(Run run) {
        int status = R.string.pb_scan_complete;
        int count = 0;
        boolean media=MediaAlbumSource.isMedia(run.key);
        boolean complete=false;
        Source source=null;
        String token=null;
        int threads=1;
        try {
            run.check();
            if(media) {
                if(sources.libraryAccess()!=Sources.LibraryAccess.NONE)count=media(run.key).count();
                else if(!sources.showSystemVideos() || sources.videoAccess()==Sources.LibraryAccess.NONE)
                    throw new SourceUnavailableException(R.string.pb_source_media_access);
                complete=true;
                return;
            }
            count = index.count(run.key);
            publish(run, count, R.string.pb_scan_running, true, false);
            source=sources.connect(run.key);
            run.source.set(source);
            run.check();
            threads=scanThreads.getAsInt();
            boolean[] awaitingFirstPhoto={count==0};
            token=scanCurrentEntries(run,run.key,source,committed-> {
                boolean firstPhoto=awaitingFirstPhoto[0] && committed>0;
                if(firstPhoto)awaitingFirstPhoto[0]=false;
                if(timeForUpdate(run,firstPhoto))publish(run,committed,R.string.pb_scan_running,true,false);
            },threads);
            complete=true;
        } catch (IOException | RuntimeException e) {
            if(!run.cancelled)Diagnostics.log(Diagnostics.Event.SCAN_FAILED,e);
            status = R.string.pb_scan_incomplete;
        } finally {
            try { if(!media)count = index.count(run.key); }
            catch (RuntimeException failure) {
                Diagnostics.log(Diagnostics.Event.INDEX_FAILED,failure);
                status = R.string.pb_scan_index_error;
                complete=false;
            }
            if(complete && !run.cancelled)Diagnostics.log(Diagnostics.Event.SCAN_OK);
            if(!finishEnumeration(run,count,status,complete,source,token,threads))closeRunSource(run);
        }
    }

    private void scanHome(Run run){
        int count=0;
        boolean complete=false;
        Map<String,String> deferred=new java.util.LinkedHashMap<>();
        try{
            run.check();
            if(SYSTEM_FEED.equals(run.key)){
                count=sources.homeSystemPhotos().count();
                complete=true;
                return;
            }
            List<Sources.HomeImport> imports=sources.homeImports();
            count=homeCount(run.key,null,null);
            final int cachedCount=count;
            publish(run,cachedCount,R.string.pb_scan_running,true,false);
            boolean allRead=true;
            for(Sources.HomeImport entry:imports){
                run.check();
                if(!scanHomeImport(run,entry.key(),cachedCount,deferred))allRead=false;
            }
            run.check();
            if(FAVORITES.equals(run.key) || preferences.includeFavorites())resolveLegacyFavorites(run);
            count=homeCount(run.key,null,null);
            complete=allRead;
        }catch(IOException | RuntimeException unavailable){
            if(!run.cancelled)Diagnostics.log(Diagnostics.Event.SCAN_FAILED,unavailable);
        }
        finally{
            if(complete && !run.cancelled)Diagnostics.log(Diagnostics.Event.SCAN_OK);
            finishHomeScan(run,count,complete,deferred);
        }
    }

    private boolean scanHomeImport(Run run,String key,int cachedCount,Map<String,String> deferred){
        try{
            run.importKey=key;
            synchronized(this){
                run.check();
                if(indexedDeletes.containsKey(key))return false;
            }
            Source source=sources.connect(key);
            run.source.set(source);
            run.check();
            String token=scanCurrentEntries(run,key,source,committed->{
                if(timeForUpdate(run,false))publish(run,cachedCount,R.string.pb_scan_running,true,false);
            },scanThreads.getAsInt());
            if(source.supportsPhotoMetadata())deferred.put(key,token);
            publish(run,cachedCount,R.string.pb_scan_running,true,false);
            return true;
        }catch(IOException | RuntimeException unavailable){
            if(!run.cancelled)Diagnostics.log(Diagnostics.Event.SCAN_FAILED,unavailable);
            return false;
        }finally{
            closeRunSource(run);
            run.importKey=null;
        }
    }

    private String scanCurrentEntries(Run run,String key,Source source,IntConsumer committed,int threads)throws IOException{
        try{return index.scanEntries(key,source,run::check,committed,threads);}
        catch(Index.ScanSupersededException superseded){
            // A confirmed deletion can invalidate a SAF listing. Requery once if this run still owns the screen.
            run.check();
            return index.scanEntries(key,source,run::check,committed,threads);
        }
    }

    private synchronized void finishHomeScan(Run run,int count,boolean complete,Map<String,String> deferred){
        if(active==run)active=null;
        if(runs.get(run.key)!=run)return;
        if(!run.cancelled && !deferred.isEmpty()){
            enriching=run;
            publish(run,count,R.string.pb_scan_reading_capture,false,complete,true);
            captureReader.execute(()->enrichHome(run,count,complete,deferred));
            return;
        }
        publish(run,count,run.cancelled?R.string.pb_scan_cancelled:complete?R.string.pb_scan_complete:R.string.pb_scan_incomplete,false,complete);
        runs.remove(run.key,run);
        startCaptureReview(currentKey);
    }

    private void enrichHome(Run run,int count,boolean complete,Map<String,String> deferred){
        int status=complete?R.string.pb_scan_complete:R.string.pb_scan_incomplete;
        try{
            for(var entry:deferred.entrySet()){
                run.check();
                String key=entry.getKey();
                synchronized(this){
                    run.check();
                    if(indexedDeletes.containsKey(key))continue;
                    run.importKey=key;
                }
                try{
                    Source source=sources.connect(key);
                    run.source.set(source);
                    run.check();
                    index.enrichCaptureTimes(key,entry.getValue(),source,run::check,()->{
                        if(timeForUpdate(run,false))publish(run,count,R.string.pb_scan_reading_capture,false,complete,true);
                    },scanThreads.getAsInt());
                }catch(IOException | RuntimeException unavailable){
                    if(!run.cancelled)Diagnostics.log(Diagnostics.Event.METADATA_FAILED,unavailable);
                    if(complete)status=R.string.pb_scan_capture_partial;
                }
                finally{
                    closeRunSource(run);
                    run.importKey=null;
                }
            }
        }catch(IOException cancelled){/* Replacement or manual stop owns the state. */}
        finally{
            synchronized(this){
                if(enriching==run)enriching=null;
                if(!run.cancelled)publish(run,count,status,false,complete);
                runs.remove(run.key,run);
                startCaptureReview(currentKey);
            }
        }
    }

    private static boolean timeForUpdate(Run run,boolean immediate){
        long now=SystemClock.elapsedRealtime();
        if(!immediate && run.lastCountUpdate!=0 && now-run.lastCountUpdate<120)return false;
        run.lastCountUpdate=now;
        return true;
    }

    private synchronized boolean finishEnumeration(Run run,int count,int status,boolean complete,
                                                    Source source,String token,int threads){
        if(active==run)active=null;
        if(run.cancelled && !complete)status=R.string.pb_scan_cancelled;
        if(complete && !run.cancelled && count>0 && source!=null && token!=null && source.supportsPhotoMetadata()
                && runs.get(run.key)==run){
            enriching=run;
            publish(run,count,R.string.pb_scan_reading_capture,false,true,true);
            captureReader.execute(()->enrich(run,count,source,token,threads));
            return true;
        }
        publish(run,count,status,false,complete);
        runs.remove(run.key,run);
        startCaptureReview(currentKey);
        return false;
    }

    private void enrich(Run run,int count,Source source,String token,int threads){
        int status=R.string.pb_scan_complete;
        try{
            run.check();
            if(source==null){
                // Deletion changed the index token. Resume only the missing metadata on the new one.
                token=index.pendingCaptureToken(run.key);
                if(token==null)return;
                source=sources.connect(run.key);
                run.source.set(source);
                run.check();
                threads=scanThreads.getAsInt();
            }
            index.enrichCaptureTimes(run.key,token,source,run::check,()->{
                if(timeForUpdate(run,false))publish(run,count,R.string.pb_scan_reading_capture,false,true,true);
            },threads,run.recheckCapture);
        }catch(IOException | RuntimeException failure){
            if(!run.cancelled){
                Diagnostics.log(Diagnostics.Event.METADATA_FAILED,failure);
                status=R.string.pb_scan_capture_partial;
            }
        }finally{
            closeRunSource(run);
            synchronized(this){
                if(!run.cancelled)publish(run,count,status,false,true);
                runs.remove(run.key,run);
                if(enriching==run)enriching=null;
                startCaptureReview(currentKey);
            }
        }
    }

    private void startCaptureReview(String key){
        if(active!=null || enriching!=null || runs.containsKey(key) || indexedDeletes.containsKey(key) || indexReviews.contains(key)
                || !captureReviews.remove(key))return;
        State state=states.get(key);
        if(state==null || !state.complete || state.count==0)return;
        Run run=new Run(key,++generation);
        enriching=run;
        runs.put(key,run);
        publish(run,state.count,R.string.pb_scan_reading_capture,false,true,true);
        captureReader.execute(()->enrich(run,state.count,null,null,1));
    }

    private void closeRunSource(Run run){
        Source source=run.source.getAndSet(null);
        if(source!=null)closer.execute(()->closeQuietly(source));
    }

    private synchronized void publish(Run run, int count, int message, boolean scanning, boolean complete) {
        publish(run,count,message,scanning,complete,false);
    }

    private synchronized void publish(Run run,int count,int message,boolean scanning,boolean complete,boolean capturePending) {
        if (runs.get(run.key) != run) return;
        if(capturePending && run.cancelled)return;
        states.put(run.key,new State(count,message,scanning,complete,capturePending,++revision,run.generation));
        notifyListeners();
    }
    private void notifyListeners() {
        if (notificationPending.compareAndSet(false, true)) main.post(() -> {
            notificationPending.set(false);
            for (Runnable listener : listeners) listener.run();
        });
    }

    private MediaAlbumSource media(String key) throws IOException {
        if(sources.libraryAccess()==Sources.LibraryAccess.NONE)throw new SourceUnavailableException(R.string.pb_source_photo_access);
        return sources.media(key);
    }
    public List<Entry> page(String key, int offset, int limit) {
        return page(key,offset,limit,null);
    }
    public List<Entry> page(String key,int offset,int limit,CancellationSignal signal){
        if(!MediaAlbumSource.isMedia(key))return index.page(key,offset,limit,signal);
        try{return media(key).page(offset,limit,BrowseOrder.DEFAULT,true,null,signal);}
        catch(IOException e){return Collections.emptyList();}
    }
    public int position(String key, String id) {
        if(id==null)return -1;
        if(MediaAlbumSource.isMedia(key))try{return media(key).position(id);}catch(IOException e){return -1;}
        return index.position(key,id);
    }
    public int indexedCount(String key) {
        if(MediaAlbumSource.isMedia(key))try{return media(key).count();}catch(IOException e){return 0;}
        return index.count(key);
    }
    AlbumStats indexedAlbumStats(String key){return index.albumStats(key);}
    Index.AlbumPreview indexedAlbumPreview(String key,String selected,boolean includeVideos){
        return index.albumPreview(key,selected,includeVideos);
    }
    public List<Entry> children(String key, String parent, int offset, int limit) {
        if(MediaAlbumSource.isMedia(key))return parent==null?page(key,offset,limit):Collections.emptyList();
        return index.children(key,parent,offset,limit);
    }
    public int childCount(String key,String parent){
        if(MediaAlbumSource.isMedia(key))return parent==null?indexedCount(key):0;
        return index.childCount(key,parent);
    }
    public int childPosition(String key,String parent,String id,boolean folder){
        if(id==null)return -1;
        if(MediaAlbumSource.isMedia(key))return parent==null&&!folder?position(key,id):-1;
        return index.childPosition(key,parent,id,folder);
    }
    public List<Entry> browse(String key,String parent,boolean flat,BrowseOrder order,boolean desc,int offset,int limit){
        if(!MediaAlbumSource.isMedia(key))return index.browse(key,parent,flat,order,desc,offset,limit);
        try{return media(key).page(offset,limit,order,desc);}catch(IOException e){return Collections.emptyList();}
    }
    List<Entry> browseWithLocations(String key,String parent,BrowseOrder order,boolean desc,int offset,int limit){
        return MediaAlbumSource.isMedia(key)?browse(key,parent,true,order,desc,offset,limit)
                :index.browseWithLocations(key,parent,order,desc,offset,limit);
    }
    List<Entry> explorerPage(String key,String parent,boolean flat,boolean includeVideos,BrowseOrder order,boolean desc,
                             int offset,int limit){
        return explorerPage(key,parent,flat,includeVideos,order,desc,offset,limit,null);
    }
    List<Entry> explorerPage(String key,String parent,boolean flat,boolean includeVideos,BrowseOrder order,boolean desc,
                             int offset,int limit,String query){
        return explorerPage(key,parent,flat,includeVideos,order,desc,offset,limit,query,null);
    }
    List<Entry> explorerPage(String key,String parent,boolean flat,boolean includeVideos,BrowseOrder order,boolean desc,
                             int offset,int limit,String query,CancellationSignal signal){
        if(customFeed(key))return index.homePhotos(sources.homeImports(),order,desc,query,offset,limit,signal,favorites(key,true,signal));
        if(homeFeed(key))return homePage(key,order,desc,offset,limit,query,signal);
        if(!MediaAlbumSource.isMedia(key))return index.explorerPage(key,parent,flat,includeVideos,order,desc,offset,limit,query,signal);
        try{return sources.explorerMedia(key,includeVideos).page(offset,limit,order,desc,query,signal);}
        catch(IOException e){throw mediaExplorerFailure(e,signal);}
    }
    Map<String,Index.FolderPreview> explorerFolderPreviews(String key,Map<String,String> choices,CancellationSignal signal){
        return index.explorerFolderPreviews(key,choices,signal);
    }
    List<Entry> containingFolders(String key,String id,boolean video,CancellationSignal signal){
        // A MediaStore key already identifies the exact volume, bucket and directory.
        // Its selected row is revalidated by the regular album query before display.
        return MediaAlbumSource.isMedia(key)?List.of():index.containingFolders(key,id,video,signal);
    }
    int explorerCount(String key,String parent,boolean flat,boolean includeVideos){
        return explorerCount(key,parent,flat,includeVideos,null);
    }
    int explorerCount(String key,String parent,boolean flat,boolean includeVideos,String query){
        return explorerCount(key,parent,flat,includeVideos,query,null);
    }
    int explorerCount(String key,String parent,boolean flat,boolean includeVideos,String query,CancellationSignal signal){
        if(customFeed(key))return index.homePhotoCount(sources.homeImports(),query,signal,favorites(key,true,signal));
        if(homeFeed(key))return homeCount(key,query,signal);
        if(!MediaAlbumSource.isMedia(key))return index.explorerCount(key,parent,flat,includeVideos,query,signal);
        try{return sources.explorerMedia(key,includeVideos).count(query,signal);}
        catch(IOException e){throw mediaExplorerFailure(e,signal);}
    }
    int explorerPosition(String key,String parent,boolean flat,boolean includeVideos,BrowseOrder order,boolean desc,
                         String id,boolean directory){
        return explorerPosition(key,parent,flat,includeVideos,order,desc,id,directory,null);
    }
    int explorerPosition(String key,String parent,boolean flat,boolean includeVideos,BrowseOrder order,boolean desc,
                         String id,boolean directory,String query){
        return explorerPosition(key,parent,flat,includeVideos,order,desc,id,directory,query,null);
    }
    int explorerPosition(String key,String parent,boolean flat,boolean includeVideos,BrowseOrder order,boolean desc,
                         String id,boolean directory,String query,CancellationSignal signal){
        if(id==null)return -1;
        if(customFeed(key)){
            HomePhotoId photo=HomePhotoId.unpack(id);
            return directory || photo==null?-1:index.homePhotoPosition(sources.homeImports(),order,desc,query,photo,signal,favorites(key,true,signal));
        }
        if(homeFeed(key))return directory?-1:homePosition(key,order,desc,id,query,signal);
        if(!MediaAlbumSource.isMedia(key))return index.explorerPosition(key,parent,flat,includeVideos,order,desc,id,directory,query,signal);
        if(directory)return -1;
        try{return sources.explorerMedia(key,includeVideos).position(id,order,desc,query,signal);}
        catch(IOException e){throw mediaExplorerFailure(e,signal);}
    }
    private static java.io.UncheckedIOException mediaExplorerFailure(IOException failure,CancellationSignal signal){
        if(signal!=null)signal.throwIfCanceled();
        return new java.io.UncheckedIOException(failure);
    }

    private void resolveLegacyFavorites(Run run)throws IOException{
        var keys=preferences.legacyMarks();
        if(keys.isEmpty())return;
        for(int offset=0;!keys.isEmpty();offset+=256){
            run.check();
            List<Entry> page=homePage(SYSTEM_FEED,BrowseOrder.DEFAULT,false,offset,256,null,null);
            for(Entry item:page)preferences.resolveMark(keys,HomePhotoId.unpack(item.id));
            if(page.size()<256)break;
        }
        for(var root:sources.homeImports()){
            for(int offset=0;!keys.isEmpty();offset+=256){
                run.check();
                List<Entry> page=index.homePhotos(List.of(root),BrowseOrder.DEFAULT,false,null,offset,256,null);
                for(Entry item:page)preferences.resolveMark(keys,HomePhotoId.unpack(item.id));
                if(page.size()<256)break;
            }
        }
    }

    private Index.FavoriteScope favorites(String key,boolean videos,CancellationSignal signal){
        boolean only=FAVORITES.equals(key);
        if(!only && !preferences.includeFavorites())return null;
        var local=new java.util.ArrayList<HomePhotoId>();
        var wanted=new java.util.HashSet<String>();
        boolean photos=sources.libraryAccess()!=Sources.LibraryAccess.NONE;
        boolean clips=videos && sources.videoAccess()!=Sources.LibraryAccess.NONE;
        for(HomePhotoId item:preferences.favorites()){
            if(!MediaAlbumSource.isMedia(item.source()))local.add(item);
            else if(item.id().contains("/video/")?clips:photos)wanted.add(item.packed());
        }
        List<Entry> media=List.of();
        if(!wanted.isEmpty()){
            try{media=sources.favoriteMedia(clips).favorites(wanted,signal);}
            catch(IOException | SecurityException changed){if(signal!=null)signal.throwIfCanceled();}
        }
        if(!only && media.isEmpty() && (!videos || local.isEmpty()))return null;
        return new Index.FavoriteScope(only,videos,local,media);
    }

    PhotoTimeline homeTimeline(String key,BrowseOrder order,boolean descending,String query,CancellationSignal signal){
        if(!customFeed(key))throw new IllegalArgumentException("Expected a custom feed");
        return index.homeTimeline(sources.homeImports(),order,descending,query,signal,favorites(key,true,signal));
    }

    PhotoTimeline timeline(String key,String scope,boolean videos,BrowseOrder order,boolean desc,String query,CancellationSignal signal){
        if(!sources.canShowImport(key))return PhotoTimeline.NONE;
        return index.timeline(key,scope,videos,order,desc,query,signal);
    }

    public List<Entry> homePage(String key,BrowseOrder order,boolean desc,int offset,int limit,String query,CancellationSignal signal){
        if(customFeed(key))return index.homePhotos(sources.homeImports(),order,desc,query,offset,limit,signal,favorites(key,false,signal));
        if(!SYSTEM_FEED.equals(key) || sources.libraryAccess()==Sources.LibraryAccess.NONE)return List.of();
        try{return sources.homeSystemPhotos().page(offset,limit,order,desc,query,signal);}
        catch(IOException unavailable){throw mediaExplorerFailure(unavailable,signal);}
    }

    public int homeCount(String key,String query,CancellationSignal signal){
        if(customFeed(key))return index.homePhotoCount(sources.homeImports(),query,signal,favorites(key,false,signal));
        if(!SYSTEM_FEED.equals(key) || sources.libraryAccess()==Sources.LibraryAccess.NONE)return 0;
        try{return sources.homeSystemPhotos().count(query,signal);}
        catch(IOException unavailable){throw mediaExplorerFailure(unavailable,signal);}
    }

    public int homePosition(String key,BrowseOrder order,boolean desc,String id,String query,CancellationSignal signal){
        HomePhotoId photo=HomePhotoId.unpack(id);
        if(photo==null)return -1;
        if(customFeed(key))return index.homePhotoPosition(sources.homeImports(),order,desc,query,photo,signal,favorites(key,false,signal));
        if(!SYSTEM_FEED.equals(key) || sources.libraryAccess()==Sources.LibraryAccess.NONE)return -1;
        try{return sources.homeSystemPhotos().position(id,order,desc,query,signal);}
        catch(IOException unavailable){throw mediaExplorerFailure(unavailable,signal);}
    }

    /** An overlapping imported root may win after the next scan batch. */
    public boolean sameHomePhoto(String key,String before,String now){
        if(Objects.equals(before,now))return true;
        if(!customFeed(key))return false;
        HomePhotoId old=HomePhotoId.unpack(before),current=HomePhotoId.unpack(now);
        if(old==null || current==null)return false;
        Sources.HomeImport oldRoot=null,currentRoot=null;
        for(Sources.HomeImport root:sources.homeImports()){
            if(root.key().equals(old.source()))oldRoot=root;
            if(root.key().equals(current.source()))currentRoot=root;
        }
        return oldRoot!=null && currentRoot!=null && oldRoot.area().equals(currentRoot.area())
                && (oldRoot.prefix()+old.id()).equals(currentRoot.prefix()+current.id());
    }
    public List<Entry> browsePhotos(String key,String parent,boolean direct,BrowseOrder order,boolean desc,int offset,int limit){
        return browsePhotos(key,parent,direct,order,desc,offset,limit,null);
    }
    public List<Entry> browsePhotos(String key,String parent,boolean direct,BrowseOrder order,boolean desc,
                                   int offset,int limit,CancellationSignal signal){
        if(!MediaAlbumSource.isMedia(key))return index.browsePhotos(key,parent,direct,order,desc,offset,limit,signal);
        try{return media(key).page(offset,limit,order,desc,null,signal);}
        catch(IOException e){return Collections.emptyList();}
    }
    public int browseCount(String key,String parent,boolean flat){
        return MediaAlbumSource.isMedia(key)?indexedCount(key):index.browseCount(key,parent,flat);
    }
    public int browsePhotoCount(String key,String parent,boolean direct){
        return browsePhotoCount(key,parent,direct,null);
    }
    public int browsePhotoCount(String key,String parent,boolean direct,CancellationSignal signal){
        if(!MediaAlbumSource.isMedia(key))return index.browsePhotoCount(key,parent,direct,signal);
        try{return media(key).count(null,signal);}catch(IOException unavailable){return 0;}
    }
    public int browsePosition(String key,String parent,boolean flat,BrowseOrder order,boolean desc,String id,boolean folder){
        if(id==null)return -1;
        if(!MediaAlbumSource.isMedia(key))return index.browsePosition(key,parent,flat,order,desc,id,folder);
        if(folder)return -1;
        try{return media(key).position(id,order,desc);}catch(IOException e){return -1;}
    }
    public int browsePhotoPosition(String key,String parent,boolean direct,BrowseOrder order,boolean desc,String id){
        return browsePhotoPosition(key,parent,direct,order,desc,id,null);
    }
    public int browsePhotoPosition(String key,String parent,boolean direct,BrowseOrder order,boolean desc,String id,
                                   CancellationSignal signal){
        if(id==null)return -1;
        if(!MediaAlbumSource.isMedia(key))return index.browsePhotoPosition(key,parent,direct,order,desc,id,signal);
        try{return media(key).position(id,order,desc,null,signal);}catch(IOException unavailable){return -1;}
    }
    /** A null order keeps discovery order on local sources and MediaStore's original album order. */
    public List<Entry> readerPage(String key,String parent,boolean direct,BrowseOrder order,boolean desc,
                                  int offset,int limit,CancellationSignal signal){
        if(order==null && MediaAlbumSource.isMedia(key))return page(key,offset,limit,signal);
        return browsePhotos(key,parent,direct,order==null?BrowseOrder.DEFAULT:order,order!=null && desc,offset,limit,signal);
    }
    /** A confirmed missing image is distinct from a source that could not answer the lookup. */
    public int readerPosition(String key,String parent,boolean direct,BrowseOrder order,boolean desc,String id)throws IOException{
        if(id==null)return -1;
        if(MediaAlbumSource.isMedia(key)){
            MediaAlbumSource source=media(key);
            return order==null?source.position(id):source.position(id,order,desc);
        }
        return index.browsePhotoPosition(key,parent,direct,order==null?BrowseOrder.DEFAULT:order,order!=null && desc,id);
    }
    Entry systemCover(String key,String id,Entry fallback){
        if(id==null || fallback!=null && id.equals(fallback.id))return fallback;
        try{
            Entry cover=media(key).lookup(id);
            return cover==null?fallback:cover;
        }catch(IOException unavailable){return fallback;}
    }
    IntentSender renameMedia(String key,String id,String name,boolean approved) throws IOException {
        IntentSender request=sources.renameMedia(key,id,name,approved);
        if(request==null){
            // Providers may disambiguate a name. Never guess the new label after a successful write.
            try{
                Entry updated=sources.explorerMedia(key,id.contains("/video/")).lookup(id);
                if(updated!=null){
                    PlaylistActions.maintain(()->playlists.renamed(key,updated,id,updated.name));
                    history.relocate(key,id,id,updated.name);
                }
            }catch(IOException | RuntimeException unavailable){Diagnostics.log(Diagnostics.Event.FILE_OP_FAILED,unavailable);}
            main.post(updateMedia);
        }
        return request;
    }
    String renameIndexed(String key,Entry item,String name) throws IOException {
        validateIndexed(key,item);
        String renamed=sources.renameIndexed(key,item,name);
        if(!item.directory){
            List<Sources.SafRoot> aliases=sources.otherSafRoots(key,item.id,false);
            renamePlaylistEntries(key,item,renamed,name,aliases);
            updateRenamedIdentity(key,item.id,renamed,name);
            for(var alias:aliases)
                updateRenamedIdentity(alias.key(),item.id,renamed,name);
        }else if(!item.id.equals(renamed) && sources.hasPathIds(key)){
            carryFolderRecords(key,item.id,renamed);
            for(var alias:sources.otherSafRoots(key,item.id,true)){
                // A grant rooted inside the renamed directory may no longer authorize the new path.
                if(!alias.insideDeletedDirectory())carryFolderRecords(alias.key(),item.id,renamed);
                else PlaylistActions.maintain(()->playlists.relocatedTree(alias.key(),item.id,key,renamed));
            }
        }
        refresh(key);
        return renamed;
    }

    private void renamePlaylistEntries(String key,Entry item,String renamed,String name,List<Sources.SafRoot> aliases){
        PlaylistActions.maintain(()->{
            playlists.renamed(key,item,renamed,name);
            for(var alias:aliases)playlists.renamed(alias.key(),item,renamed,name);
        });
    }

    void renameIndexedFiles(String key,List<Entry> files,List<String> names,
                            java.util.function.BiConsumer<Entry,String> completed) throws IOException {
        if(!canOfferMove(key) || files.size()!=names.size())
            throw new LocalizedIOException(R.string.pb_source_no_rename);
        try(Source source=sources.connect(key)){
            Set<String> affected=new HashSet<>();
            affected.add(key);
            Map<String,Set<String>> reservedNames=new HashMap<>();
            for(int i=0;i<files.size();i++){
                Entry item=files.get(i);
                if(item.directory || !(item.isImage()?index.contains(key,item.id,false):index.containsFile(key,item.id)))
                    throw new LocalizedIOException(R.string.pb_source_item_gone);
                sources.otherSafRoots(key,item.id,false).forEach(alias->affected.add(alias.key()));
                String parent=item.parentId==null || item.parentId.isEmpty()?source.root():item.parentId;
                Set<String> reserved=reservedNames.get(parent);
                if(reserved==null){
                    Set<String> existing=new HashSet<>();
                    source.list(parent,child->existing.add(moveName(child.name)),()->{});
                    reservedNames.put(parent,existing);
                    reserved=existing;
                }
                if(!item.name.equals(names.get(i)) && !reserved.add(moveName(names.get(i))))
                    throw new LocalizedIOException(R.string.pb_source_move_conflict,names.get(i));
            }
            affected.forEach(this::beginIndexedDelete);
            try{
                for(int i=0;i<files.size();i++){
                    Entry item=files.get(i);
                    String proposed=names.get(i);
                    if(item.name.equals(proposed)){completed.accept(item,item.id);continue;}
                    String renamed=source.renameSelected(item,proposed);
                    List<Sources.SafRoot> aliases=sources.otherSafRoots(key,item.id,false);
                    renamePlaylistEntries(key,item,renamed,proposed,aliases);
                    try{
                        if(!item.id.equals(renamed))index.removeAfterDelete(key,item.id,false,aliases);
                        updateRenamedIdentity(key,item.id,renamed,proposed);
                        for(var alias:aliases)updateRenamedIdentity(alias.key(),item.id,renamed,proposed);
                    }finally{
                        completed.accept(item,renamed);
                    }
                }
            }finally{
                try{
                    index.requireRefresh(affected);
                    publishIndexedDeletion(affected,false);
                }finally{affected.forEach(sourceKey->finishIndexedDelete(sourceKey,true));}
            }
        }
    }

    boolean canOfferMove(String key){return sources.canOfferMove(key);}
    boolean canOfferCopy(String key){return sources.canOfferCopy(key);}

    boolean atMoveDestination(String key,Entry file,String destination){
        return sources.atMoveDestination(key,file,destination);
    }

    List<Entry> listMoveFolders(String key,String parent) throws IOException {
        return listDestinationFolders(key,parent,false);
    }

    List<Entry> listCopyFolders(String key,String parent) throws IOException {
        return listDestinationFolders(key,parent,true);
    }

    private List<Entry> listDestinationFolders(String key,String parent,boolean copying) throws IOException {
        if(copying? !canOfferCopy(key): !canOfferMove(key))
            throw new LocalizedIOException(copying?R.string.pb_source_copy_unavailable:R.string.pb_source_move_unavailable);
        try(Source source=sources.connect(key)){
            String folder=parent==null?source.root():parent;
            if(copying)source.checkCopyFolder(folder);
            else source.checkMoveFolder(folder);
            List<Entry> folders=new ArrayList<>();
            source.list(folder,item->{if(item.directory)folders.add(item);},()->{});
            folders.sort(java.util.Comparator.comparing(item->item.name,String.CASE_INSENSITIVE_ORDER));
            return List.copyOf(folders);
        }
    }

    void copyIndexedFiles(String key,List<Entry> files,String destination,
                          java.util.function.BiConsumer<Entry,String> completed) throws IOException {
        if(files.isEmpty())return;
        if(!canOfferCopy(key))throw new LocalizedIOException(R.string.pb_source_copy_unavailable);
        try(Source source=sources.connect(key)){
            String target=destination==null?source.root():destination;
            source.checkCopyFolder(target);
            Set<String> destinationNames=new HashSet<>();
            source.list(target,item->destinationNames.add(moveName(item.name)),()->{});
            for(Entry file:files){
                if(file.directory || !(file.isImage()?index.contains(key,file.id,false):index.containsFile(key,file.id)))
                    throw new LocalizedIOException(R.string.pb_source_item_gone);
                if(atMoveDestination(key,file,destination) || !destinationNames.add(moveName(file.name)))
                    throw new LocalizedIOException(R.string.pb_source_move_conflict,file.name);
            }
            Set<String> affected=new HashSet<>();
            affected.add(key);
            for(Sources.SafRoot alias:sources.otherSafRoots(key,target,false))affected.add(alias.key());
            affected.forEach(this::beginIndexedDelete);
            try{
                for(Entry file:files)completed.accept(file,source.copyFile(file,target));
            }finally{
                try{
                    index.requireRefresh(affected);
                    publishIndexedDeletion(affected,false);
                }catch(RuntimeException unavailable){Log.w("PicBranch","Could not mark copied files for index refresh");}
                finally{affected.forEach(sourceKey->finishIndexedDelete(sourceKey,true));}
            }
        }
    }

    void moveIndexedFiles(String key,List<Entry> files,String destination,
                          java.util.function.BiConsumer<Entry,String> completed) throws IOException {
        if(!canOfferMove(key))throw new LocalizedIOException(R.string.pb_source_move_unavailable);
        try(Source source=sources.connect(key)){
            String target=destination==null?source.root():destination;
            source.checkMoveFolder(target);
            Set<String> destinationNames=new HashSet<>();
            source.list(target,item->destinationNames.add(moveName(item.name)),()->{});
            for(Entry file:files){
                if(file.directory || !(file.isImage()?index.contains(key,file.id,false):index.containsFile(key,file.id)))
                    throw new LocalizedIOException(R.string.pb_source_item_gone);
                if(atMoveDestination(key,file,destination))throw new LocalizedIOException(R.string.pb_source_move_same_folder);
                if(!destinationNames.add(moveName(file.name)))
                    throw new LocalizedIOException(R.string.pb_source_move_conflict,file.name);
            }

            Set<String> affected=new HashSet<>();
            affected.add(key);
            List<Sources.SafRoot> targetAliases=sources.otherSafRoots(key,target,false);
            targetAliases.forEach(alias->affected.add(alias.key()));
            for(Entry file:files)sources.otherSafRoots(key,file.id,false).forEach(alias->affected.add(alias.key()));
            for(String sourceKey:affected)beginIndexedDelete(sourceKey);
            try{
                for(Entry file:files){
                    String moved=source.moveFile(file,target);
                    try{recordIndexedMove(key,file,moved,target,targetAliases);}
                    finally{completed.accept(file,moved);}
                }
            }finally{
                try{
                    index.requireRefresh(affected);
                    publishIndexedDeletion(affected,false);
                }catch(RuntimeException unavailable){Log.w("PicBranch","Could not mark moved files for index refresh");}
                finally{affected.forEach(sourceKey->finishIndexedDelete(sourceKey,true));}
            }
        }
    }

    private static String moveName(String name){return name.toLowerCase(java.util.Locale.ROOT);}

    private void recordIndexedMove(String key,Entry entry,String moved,String target,List<Sources.SafRoot> targetAliases){
        try{
            List<Sources.SafRoot> oldAliases=sources.otherSafRoots(key,entry.id,false);
            PlaylistActions.maintain(()->{
                playlists.relocated(key,entry.id,key,moved,null);
                for(var alias:oldAliases){
                    if(targetAliases.contains(alias))playlists.relocated(alias.key(),entry.id,alias.key(),moved,null);
                    else playlists.relocated(alias.key(),entry.id,key,moved,null);
                }
            });
            updateMovedIdentity(key,entry.id,moved,target);
            for(var alias:oldAliases){
                if(targetAliases.contains(alias))updateMovedIdentity(alias.key(),entry.id,moved,target);
                else if(sources.hasPathIds(alias.key()) && alias.movedOutside(entry.id,moved)){
                    // The old child grant cannot follow this move. Do not transfer its records
                    // into the wider grant or let a new file at the old path inherit them.
                    forgetFileIdentity(alias.key(),entry.id);
                }
            }
            if(!entry.id.equals(moved))index.removeAfterDelete(key,entry.id,false,oldAliases);
        }catch(RuntimeException unavailable){Log.w("PicBranch","Could not update the saved state for a moved file");}
    }

    private void carryFolderRecords(String key,String from,String to){
        if(sources.hasPathIds(key)){
            try{preferences.moveFolderRotations(key,from,to,visit->index.forEachPathPhoto(key,from,visit));}
            catch(RuntimeException unavailable){Diagnostics.log(Diagnostics.Event.FILE_OP_FAILED,unavailable);}
        }
        PlaylistActions.maintain(()->playlists.renamedTree(key,from,to));
        reading.renamedFolder(key,from,to);
        history.renamedFolder(key,from,to);
        for(HomePhotoId mark:preferences.favorites()){
            if(mark.source().equals(key) && mark.id().startsWith(from+"/"))
                preferences.moveMark(key,mark.id(),to+mark.id().substring(from.length()));
        }
        epochs.refreshPixels(key);
    }

    private void updateRenamedIdentity(String key,String oldId,String newId,String name){
        preferences.moveRotation(key,oldId,key,newId);
        preferences.moveMark(key,oldId,newId);
        epochs.removed(key,oldId);
        reading.renamed(key,oldId,newId);
        history.relocate(key,oldId,newId,name);
    }

    private void updateMovedIdentity(String key,String oldId,String newId,String target){
        preferences.moveRotation(key,oldId,key,newId);
        preferences.moveMark(key,oldId,newId);
        epochs.removed(key,oldId);
        reading.relocate(key,oldId,newId,target);
        history.relocate(key,oldId,newId);
    }
    void deleteFolder(String key,Entry item) throws IOException {
        validateIndexed(key,item);
        deleteIndexed(key,item);
    }
    public void deleteIndexedFile(String key,Entry item) throws IOException {
        if(item.directory || MediaAlbumSource.isMedia(key)
                || (item.isImage()?!index.contains(key,item.id,false):!index.containsFile(key,item.id)))
            throw new LocalizedIOException(R.string.pb_source_item_gone);
        deleteIndexed(key,item);
    }

    void deleteIndexedBatch(String key,List<Entry> entries,java.util.function.Consumer<Entry> completed) throws IOException {
        if(MediaAlbumSource.isMedia(key))throw new LocalizedIOException(R.string.pb_source_batch_delete_permission);
        try(Source source=sources.connect(key)){
            beginIndexedDelete(key);
            try{
                for(Entry item:entries){
                    if(item.directory || item.isImage())validateIndexed(key,item);
                    else if(!index.containsFile(key,item.id))throw new LocalizedIOException(R.string.pb_source_item_gone);
                    deleteIndexed(key,item.id,item.directory,()->source.deleteSelected(item),()->completed.accept(item));
                }
            }finally{finishIndexedDelete(key,false);}
        }
    }
    private void validateIndexed(String key,Entry item) throws IOException {
        if(!index.contains(key,item.id,item.directory))throw new LocalizedIOException(R.string.pb_source_item_gone);
    }
    public String displayPath(String key,String fileId) {
        if(fileId==null)return "";
        if(homeFeed(key)){
            HomePhotoId photo=HomePhotoId.unpack(fileId);
            if(photo==null)return "";
            return displayPath(photo.source(),photo.id());
        }
        if(MediaAlbumSource.isMedia(key))try{return media(key).displayPath(fileId);}catch(IOException e){return "";}
        return index.displayPath(key,fileId);
    }
    public int adjacentFolder(String key,String fileId,int direction) {
        return MediaAlbumSource.isMedia(key)?-1:index.visibleAdjacentFolder(key,fileId,direction);
    }
    public static final class AlbumTarget {
        public final String key,label,id;
        public final int position;
        AlbumTarget(SystemAlbum album,Entry picture,int position){
            this.key=album.key;this.label=album.label();this.id=picture.id;this.position=position;
        }
    }
    public AlbumTarget adjacentSystemAlbum(String key,int direction,BrowseOrder order,boolean descending){
        if(!MediaAlbumSource.isMedia(key))return null;
        try{
            List<SystemAlbum> albums=sources.systemAlbums();
            for(int i=0;i<albums.size();i++)if(albums.get(i).key.equals(key)){
                int step=direction<0?-1:1;
                for(int j=i+step;j>=0 && j<albums.size();j+=step){
                    SystemAlbum candidate=albums.get(j);
                    MediaAlbumSource source=media(candidate.key);
                    int pos=direction<0?source.count()-1:0;
                    if(pos<0)continue;
                    List<Entry> page=order==null?source.page(pos,1):source.page(pos,1,order,descending);
                    if(!page.isEmpty())return new AlbumTarget(candidate,page.get(0),pos);
                }
                break;
            }
        }catch(IOException unavailable){return null;}
        return null;
    }
    public int folderBoundary(String key,String fileId,int direction) {
        if(MediaAlbumSource.isMedia(key))return position(key,fileId)<0?-1:direction<0?0:indexedCount(key)-1;
        return index.folderBoundary(key,fileId,direction);
    }
    public int neighborInFolder(String key,String fileId,int direction) {
        if(MediaAlbumSource.isMedia(key)){
            int at=position(key,fileId),to=at+(direction<0?-1:1);
            return at>=0 && to>=0 && to<indexedCount(key)?to:-1;
        }
        return index.visibleNeighborInFolder(key,fileId,direction);
    }

    /** Prepare system consent without deleting the file. Null means an app confirmation is needed. */
    public IntentSender prepareMediaDelete(String key,String imageId) throws IOException {
        return sources.prepareMediaDelete(key,imageId);
    }
    /** Call on an I/O thread after the app's confirmation for this particular image. */
    public void deleteConfirmed(String key,String imageId) throws IOException {
        if(imageId==null || !MediaAlbumSource.isMedia(key))
            throw new LocalizedIOException(R.string.pb_source_photo_gone);
        sources.deleteConfirmed(key,imageId);
        afterMediaDelete(key,imageId);
    }
    /** Call only after RESULT_OK from the sender returned by prepareMediaDelete. */
    public void finishSystemDelete(String key,String imageId) throws IOException {
        sources.finishSystemDelete(key,imageId);
        afterMediaDelete(key,imageId);
    }

    private void deleteIndexed(String key,Entry item) throws IOException {
        try(Source source=sources.connect(key)){
            deleteIndexed(key,item.id,item.directory,()->source.deleteSelected(item),null);
        }
    }

    private interface DeleteRequest { void run() throws IOException; }

    private void deleteIndexed(String key,String id,boolean directory,DeleteRequest delete,Runnable onConfirmed) throws IOException {
        List<Sources.SafRoot> otherSafRoots=sources.otherSafRoots(key,id,directory);
        boolean opaqueDirectory=directory && !sources.hasPathIds(key);
        beginIndexedDelete(key);
        boolean confirmed=false,updated=false;
        try{
            delete.run();
            confirmed=true;
            // The provider already committed the deletion even if index maintenance fails.
            if(!opaqueDirectory)PlaylistActions.maintain(()->{
                if(directory)playlists.deletedTree(key,id);
                else playlists.deleted(key,id);
                for(var alias:otherSafRoots){
                    if(directory)playlists.deletedTree(alias.key(),id);
                    else playlists.deleted(alias.key(),id);
                }
            });
            Map<String,Index.RemovedDirectory> removed;
            try{
                // SQLite serializes writes. A stopped scan may still be waiting on its source,
                // so do not put this transaction behind the enumeration executor.
                removed=index.removeAfterDelete(key,id,directory,otherSafRoots,opaqueDirectory);
            }catch(RuntimeException failure){
                throw new LocalizedIOException(R.string.pb_source_delete_index_pending,failure);
            }
            if(opaqueDirectory)PlaylistActions.maintain(()->removed.forEach((source,entries)->{
                playlists.deleted(source,entries.photos());
                playlists.deleted(source,entries.videos());
            }));
            forgetDeletedEntries(id,directory,removed);
            try{publishIndexedDeletion(removed.keySet(),true);}
            catch(RuntimeException failure){throw new LocalizedIOException(R.string.pb_source_delete_index_pending,failure);}
            updated=true;
        }finally{
            // Index repair can fail after the provider has already removed the original.
            if(confirmed && onConfirmed!=null){
                try{onConfirmed.run();}
                catch(RuntimeException failure){Log.w("PicBranch","Could not update the saved state for a deleted entry");}
            }
            if(!updated){
                try{
                    // A failed SQLite transaction rolls back every alias, but the provider deletion stands.
                    Set<String> review=new HashSet<>();
                    review.add(key);
                    if(confirmed)for(var alias:otherSafRoots)review.add(alias.key());
                    synchronized(this){indexReviews.addAll(review);}
                    index.requireRefresh(review);
                    publishIndexedDeletion(review,false);
                }catch(RuntimeException ignored){/* Allow a later scan to repair an unavailable index. */}
            }
            finishIndexedDelete(key,!updated);
        }
    }

    private void forgetFileIdentity(String source,String id){
        preferences.clearRotations(source,List.of(id));
        preferences.mark(source,id,false);
        epochs.removed(source,id);
        reading.forgetIfCurrent(source,id);
        history.remove(source,id);
    }

    private void forgetDeletedEntries(String id,boolean directory,Map<String,Index.RemovedDirectory> removed){
        for(var source:removed.entrySet())try{
            String affected=source.getKey();
            if(!directory){
                forgetFileIdentity(affected,id);
                continue;
            }
            Index.RemovedDirectory entries=source.getValue();
            preferences.clearRotations(affected,entries.photos());
            preferences.clearMarks(affected,entries.photos());
            epochs.removed(affected,entries.photos());
            Set<String> photos=new HashSet<>(entries.photos());
            reading.forgetIfRemoved(affected,photos,entries.folders());
            history.remove(affected,photos);
        }catch(RuntimeException unavailable){
            Log.w("PicBranch","Could not clear the saved state associated with deleted files");
        }
    }

    private synchronized void beginIndexedDelete(String key){
        indexedDeletes.merge(key,1,Integer::sum);
        Run run=runs.remove(key);
        if(run==null)return;
        if(active==run){
            active=null;
            if(!run.cancelled)indexReviews.add(key);
        }
        if(enriching==run){
            enriching=null;
            if(!run.cancelled)captureReviews.add(key);
        }
        stop(run);
        State prior=states.get(key);
        if(prior!=null && (prior.scanning || prior.capturePending)){
            int status=prior.complete?R.string.pb_scan_complete:R.string.pb_scan_incomplete;
            states.put(key,new State(prior.count,status,false,prior.complete,++revision,++generation));
            notifyListeners();
        }
    }

    private void publishIndexedDeletion(Set<String> affected,boolean updated){
        synchronized(this){
            for(String key:affected){
                boolean complete=updated && index.isComplete(key);
                int status=complete?R.string.pb_scan_complete:R.string.pb_scan_incomplete;
                states.put(key,new State(index.count(key),status,false,complete,++revision,++generation));
            }
            if(currentKey!=null && affected.contains(currentKey))retireReader();
            sources.invalidateSystemAlbums();
            updateFeedRevision(CUSTOM_FEED);
            updateFeedRevision(FAVORITES);
            notifyListeners();
        }
    }

    public synchronized void favoritesChanged(){favoritesMediaChanged();}

    private void favoritesMediaChanged(){
        updateFeedRevision(FAVORITES);
        if(preferences.includeFavorites())updateFeedRevision(CUSTOM_FEED);
    }

    private void updateFeedRevision(String key){
        State state=states.get(key);
        if(state!=null){
            states.put(key,new State(state.count,state.statusId,state.scanning,state.complete,state.capturePending,++revision,++generation));
            notifyListeners();
        }
    }

    private synchronized void finishIndexedDelete(String key,boolean review){
        if(review)indexReviews.add(key);
        if(indexedDeletes.computeIfPresent(key,(ignored,depth)->depth>1?depth-1:null)!=null)return;
        if(!indexReviews.contains(key) && !captureReviews.contains(key))return;
        main.post(()->{
            synchronized(this){
                // A repair from a previous screen must not interrupt the newly opened source.
                if(!Objects.equals(currentKey,key) || indexedDeletes.containsKey(key))return;
                if(indexReviews.contains(key))refresh(key);
                else startCaptureReview(key);
            }
        });
    }

    private void afterMediaDelete(String key,String id) throws IOException {
        reconcileMediaDeletion(key,List.of(id));
    }

    void reconcileMediaDeletion(String key,List<String> ids) throws IOException {
        if(ids.isEmpty())return;
        Set<String> removed=new HashSet<>(ids);
        PlaylistActions.maintain(()->playlists.deleted(key,removed));
        preferences.clearRotations(key,ids);
        preferences.clearMarks(key,ids);
        epochs.removed(key,ids);
        reading.forgetIfRemoved(key,removed,Set.of());
        history.remove(key,removed);
        Future<?> task;
        synchronized(this){
            Run run=runs.get(key);
            if(run!=null){stop(run);runs.remove(key);if(active==run)active=null;}
            retireReader();
            sources.invalidateSystemAlbums();
            updateFeedRevision(SYSTEM_FEED);
            favoritesMediaChanged();
            task=writer.submit(()->{
                int count=indexedCount(key);
                synchronized(this){
                    if(!runs.containsKey(key)){
                        states.put(key,new State(count,R.string.pb_scan_complete,false,true,++revision,++generation));
                        notifyListeners();
                    }
                }
            });
        }
        await(task);
    }
    public void clearIndex() throws IOException {
        Future<?> task;
        synchronized(this){
            captureReviews.clear();
            for(Run run:new ArrayList<>(runs.values())) if(!MediaAlbumSource.isMedia(run.key)){
                stop(run);runs.remove(run.key);if(active==run)active=null;
            }
            if(!MediaAlbumSource.isMedia(currentKey)){currentKey=null;retireReader();}
            sources.invalidateSystemAlbums();
            task=writer.submit(()->{
                index.clearAll();
                synchronized(this){
                    for(String key:new ArrayList<>(states.keySet()))if(!MediaAlbumSource.isMedia(key)&&!runs.containsKey(key)){
                        states.put(key,new State(0,R.string.pb_scan_cleared,false,false,++revision,++generation));
                    }
                    notifyListeners();
                }
            });
        }
        await(task);
    }
    private static void await(Future<?> operation) throws IOException {
        try{operation.get();}
        catch(InterruptedException stop){Thread.currentThread().interrupt();throw new InterruptedIOException("操作被中断");}
        catch(ExecutionException failure){throw new LocalizedIOException(R.string.pb_source_index_update);}
    }

    private void retireReader() { readers.retire(); }

    public InputStream open(String key, String id) throws IOException {
        if(homeFeed(key)){
            HomePhotoId photo=HomePhotoId.unpack(id);
            if(photo==null || (MediaAlbumSource.isMedia(photo.source())
                    ?(photo.id().contains("/video/")?sources.videoAccess():sources.libraryAccess())==Sources.LibraryAccess.NONE || !SYSTEM_FEED.equals(key)
                        && (!FAVORITES.equals(key) && !preferences.includeFavorites() || !preferences.marked(photo.source(),photo.id()))
                    :SYSTEM_FEED.equals(key) || !sources.canReadHomeImport(photo.source())))
                throw new LocalizedIOException(R.string.pb_source_photo_no_access);
            return readers.open(photo.source(),photo.id());
        }
        if(!canShowAlbum(key))throw new LocalizedIOException(R.string.pb_source_folder_permissions);
        return readers.open(key,id);
    }

    private static void closeQuietly(Source source) {
        try { source.close(); } catch (IOException | RuntimeException ignored) { }
    }
}
