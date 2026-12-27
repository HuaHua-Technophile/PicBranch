package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import dev.picbranch.core.Entry;
import dev.picbranch.core.HomePhotoId;
import dev.picbranch.source.MediaAlbumSource;
import dev.picbranch.ui.GalleryActivity;
import dev.picbranch.ui.VideoActivity;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Opens immutable playback snapshots separately from saved playlist edits. */
public final class SelectionPlayback {
    private static final String SNAPSHOT = "dev.picbranch.selection.playback";
    private static final String START = "dev.picbranch.selection.start";
    private static final int RECENT_SNAPSHOTS = 8;
    private static final Map<String, List<Track>> snapshots = new LinkedHashMap<>();

    private SelectionPlayback() {}

    public record Track(String source, Entry entry) {
        HomePhotoId identity() { return new HomePhotoId(source, entry.id); }
        public String packedId() { return identity().packed(); }
        public boolean samePhoto(Track fresh){
            Entry now=fresh.entry();
            return source.equals(fresh.source()) && entry.id.equals(now.id) && now.isImage()
                    && entry.name.equals(now.name) && entry.size==now.size && entry.modified==now.modified
                    && java.util.Objects.equals(entry.mime,now.mime);
        }
    }

    public static synchronized void deleted(String source,String id){
        replace(new HomePhotoId(source,id),null);
    }

    static synchronized void renamed(String source,Entry original,String newId,String name){
        replace(new HomePhotoId(source,original.id),new Track(source,original.renamed(newId,name)));
    }

    private static void replace(HomePhotoId target,Track replacement){
        snapshots.replaceAll((token,tracks)->replaceTracks(tracks,target,replacement));
    }

    static List<Track> replaceTracks(List<Track> tracks,HomePhotoId target,Track replacement){
        List<Track> updated=new ArrayList<>(tracks.size());
        for(Track item:tracks){
            if(!target.equals(item.identity()))updated.add(item);
            else if(replacement!=null)updated.add(replacement);
        }
        return List.copyOf(updated);
    }

    public static boolean canQueue(List<Entry> entries) {
        return !entries.isEmpty() && entries.stream().allMatch(entry ->
                entry != null && entry.id != null && !entry.id.isEmpty() && (entry.isImage() || entry.isVideo()));
    }

    static List<Track> tracks(String source, List<Entry> entries) {
        if (source == null || source.isEmpty() || !canQueue(entries)) return List.of();
        Map<HomePhotoId, Track> unique = new LinkedHashMap<>();
        for (Entry entry : entries) {
            HomePhotoId identity = Catalog.homeFeed(source)
                    ? HomePhotoId.unpack(entry.id) : new HomePhotoId(source, entry.id);
            if (identity == null || Catalog.homeFeed(identity.source())) return List.of();
            unique.putIfAbsent(identity, new Track(identity.source(), entry.withIdentity(identity.id())));
        }
        return List.copyOf(unique.values());
    }

    private static synchronized String remember(List<Track> tracks) {
        String token = UUID.randomUUID().toString();
        snapshots.put(token, List.copyOf(tracks));
        trimSnapshots();
        return token;
    }

    private static void trimSnapshots(){
        while (snapshots.size() > RECENT_SNAPSHOTS) snapshots.remove(snapshots.keySet().iterator().next());
    }

    static Intent playbackIntent(Context host, List<Track> tracks, int start) {
        Track track = tracks.get(start);
        Intent intent = track.entry().isVideo() ? VideoActivity.openIntent(host, track.source(), track.entry())
                : new Intent(host, GalleryActivity.class).putExtra("key", Catalog.CUSTOM_FEED)
                    .putExtra("fromExplorer", true).putExtra("openId", track.packedId())
                    .putExtra("label", text(R.string.pb_playlist_title));
        intent.putExtra(SNAPSHOT, remember(tracks)).putExtra(START, start);
        return intent;
    }

    public static boolean requested(Intent intent) { return intent.hasExtra(SNAPSHOT); }

    public static synchronized List<Track> opened(Intent intent) {
        List<Track> tracks = snapshots.get(intent.getStringExtra(SNAPSHOT));
        return tracks == null ? List.of() : tracks;
    }

    // Snapshot tokens are normally process-local. Save a bounded fallback in the owning
    // activity only, never the entire playlist database or mutable operation state.
    public static synchronized void save(Intent intent,Bundle out){
        if(!requested(intent))return;
        List<Track> tracks=opened(intent);
        if(tracks.isEmpty() || tracks.size()>128)return;
        ArrayList<String> fields=new ArrayList<>();
        long[] stamps=new long[tracks.size()*3];
        int index=0,chars=0;
        for(Track t:tracks){
            Entry e=t.entry();
            String id=t.packedId();
            String mime=e.mime==null?"":e.mime;
            if(e.name==null || (chars+=id.length()+e.name.length()+mime.length())>24000)return;
            fields.add(id);
            fields.add(e.name);
            fields.add(mime);
            stamps[index++]=e.size;
            stamps[index++]=e.modified;
            stamps[index++]=e.changed;
        }
        out.putString(SNAPSHOT,intent.getStringExtra(SNAPSHOT));
        out.putStringArrayList(SNAPSHOT+".fields",fields);
        out.putLongArray(SNAPSHOT+".stamps",stamps);
    }

    /** Recovered items must still pass readable() or open a fresh video descriptor. */
    public static synchronized List<Track> opened(Intent intent,Bundle state){
        String token=intent.getStringExtra(SNAPSHOT);
        if(token==null || snapshots.containsKey(token) || state==null || !token.equals(state.getString(SNAPSHOT)))
            return opened(intent);
        var fields=state.getStringArrayList(SNAPSHOT+".fields");
        long[] stamps=state.getLongArray(SNAPSHOT+".stamps");
        if(fields==null || fields.isEmpty() || fields.size()>384 || fields.size()%3!=0
                || stamps==null || stamps.length!=fields.size())return List.of();
        List<Track> restored=new ArrayList<>();
        int chars=0;
        var seen=new java.util.HashSet<HomePhotoId>();
        for(int i=0;i<fields.size();i+=3){
            HomePhotoId identity=HomePhotoId.unpack(fields.get(i));
            String name=fields.get(i+1),mime=fields.get(i+2);
            if(identity==null || Catalog.homeFeed(identity.source()) || name==null || mime==null
                    || !seen.add(identity) || (chars+=fields.get(i).length()+name.length()+mime.length())>24000)
                return List.of();
            Entry e=new Entry(identity.id(),name,mime,false,stamps[i],stamps[i+1],null,null,-1,-1,stamps[i+2]);
            if(MediaAlbumSource.isMedia(identity.source()))e=e.asSystemMedia();
            if(!e.isVideo() && !e.isImage())return List.of();
            restored.add(new Track(identity.source(),e));
        }
        snapshots.put(token,List.copyOf(restored));
        trimSnapshots();
        return opened(intent);
    }

    public static int start(Intent intent) { return intent.getIntExtra(START, 0); }

    public static Catalog.State photoState(int count, long revision) {
        return new Catalog.State(count, R.string.pb_scan_complete, false, true, revision, revision);
    }

    /** Recheck real sources so a revoked grant cannot expose a cached photo. Runs off the UI thread. */
    public static List<Track> readable(Context context, List<Track> tracks) {
        return readable(context,tracks,()->false);
    }

    static List<Track> readable(Context context,List<Track> tracks,java.util.function.BooleanSupplier cancelled){
        var sources = App.get(context).sources();
        Map<String, Boolean> imports = new HashMap<>();
        Map<String, MediaAlbumSource> photoAlbums = new HashMap<>(), videoAlbums = new HashMap<>();
        List<Track> available = new ArrayList<>();
        for (Track track : tracks) {
            if (cancelled.getAsBoolean() || Thread.currentThread().isInterrupted()) return List.of();
            String source = track.source();
            Entry entry = track.entry();
            try {
                if (MediaAlbumSource.isMedia(source)) {
                    if ((entry.isVideo() ? sources.videoAccess() : sources.libraryAccess())
                            == dev.picbranch.source.Sources.LibraryAccess.NONE) continue;
                    Map<String, MediaAlbumSource> albums = entry.isVideo() ? videoAlbums : photoAlbums;
                    MediaAlbumSource album = albums.get(source);
                    if (album == null) {
                        album = sources.explorerMedia(source, entry.isVideo());
                        albums.put(source, album);
                    }
                    Entry current = album.lookup(entry.id);
                    if (current != null && current.isVideo() == entry.isVideo()) available.add(new Track(source, current));
                } else if (imports.computeIfAbsent(source, sources::canReadHomeImport)) available.add(track);
            } catch (IOException | RuntimeException unavailable) {
                // Keep the queue entry so a later attempt can see a reconnected source.
            }
        }
        return List.copyOf(available);
    }
}
