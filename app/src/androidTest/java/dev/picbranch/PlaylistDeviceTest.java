package dev.picbranch;

import static org.junit.Assert.*;

import android.Manifest;
import android.app.Instrumentation;
import android.app.UiAutomation;
import android.content.Intent;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.net.Uri;
import android.os.Process;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.inspector.WindowInspector;
import android.widget.EditText;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry;
import androidx.test.runner.lifecycle.Stage;
import dev.picbranch.SelectionPlayback.Track;
import dev.picbranch.core.Entry;
import dev.picbranch.source.Sources;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.FutureTask;
import java.util.function.Predicate;
import org.junit.After;
import org.junit.Assume;
import org.junit.Rule;
import org.junit.Test;

/** Operates only the focused window in the isolated process on the verified virtual display. */
@SdkSuppress(minSdkVersion = 34)
public final class PlaylistDeviceTest {
    @Rule public final DisplayPrefsRule prefs = new DisplayPrefsRule();
    private final IsolatedRunner runner = (IsolatedRunner) InstrumentationRegistry.getInstrumentation();
    private final Context app = runner.getTargetContext();
    private final List<Uri> originals = new ArrayList<>();
    private final List<Long> owned = new ArrayList<>();
    private UiAutomation adopted;
    private MainActivity home;

    private PlaylistStore store() { return PlaylistStore.get(app); }

    @After public void cleanFixtures() throws Exception {
        if (home != null) runner.runOnMainSync(() -> home.finishAndRemoveTask());
        try {
            for (long id : owned) assertTrue(store().delete(id));
        } finally {
            if (adopted != null) adopted.dropShellPermissionIdentity();
            for (Uri photo : originals) assertEquals(1, app.getContentResolver().delete(photo, null, null));
        }
    }

    private void await(String step, Predicate<View> check) throws Exception {
        long deadline = deadlineMs > 0 ? deadlineMs : SystemClock.uptimeMillis() + 8000;
        do {
            FutureTask<Boolean> probe = new FutureTask<>(() -> {
                int display = runner.requireDisplay();
                for (var activity : ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)) {
                    if (!(activity instanceof MainActivity candidate) || candidate.isFinishing()) continue;
                    assertEquals("dev.picbranch.audit", candidate.getPackageName());
                    assertEquals(display, candidate.getDisplay().getDisplayId());
                    home = candidate;
                    View focused = null;
                    for (View panel : WindowInspector.getGlobalWindowViews()) {
                        if (!panel.isAttachedToWindow() || !panel.isShown() || !panel.hasWindowFocus()) continue;
                        assertEquals("dev.picbranch.audit", panel.getContext().getPackageName());
                        assertEquals(display, panel.getDisplay().getDisplayId());
                        assertNull("Ambiguous focused window", focused);
                        focused = panel;
                    }
                    return focused != null && check.test(focused);
                }
                return false;
            });
            runner.runOnMainSync(probe);
            if (probe.get()) return;
            SystemClock.sleep(40);
        } while (SystemClock.uptimeMillis() < deadline);
        fail(step);
    }

    private static View find(View node, Predicate<View> matcher) {
        if (node == null || !node.isShown()) return null;
        if (matcher.test(node)) return node;
        if (node instanceof ViewGroup group) for (int i = 0; i < group.getChildCount(); i++) {
            View match = find(group.getChildAt(i), matcher);
            if (match != null) return match;
        }
        return null;
    }

    private static View named(View root, String name) {
        return find(root, v -> v instanceof TextView t && name.contentEquals(t.getText()));
    }

    private static boolean click(View button) {
        return button != null && button.isShown() && button.isEnabled() && button.performClick();
    }

    private void openTab() throws Exception {
        DeviceUi.foreground();
        await("Independent playlists tab", root -> click(root.findViewById(R.id.pb_playlist_tab)));
    }

    private void openList(String title) throws Exception {
        await("Open playlist " + title, root -> {
            View item = named(root, title);
            while (item != null && !item.isClickable() && item.getParent() instanceof View parent) item = parent;
            return click(item);
        });
    }

    private static View row(View root, int position) {
        RecyclerView rows = root.findViewById(R.id.pb_playlist_rows);
        if (rows == null || !rows.isShown() || rows.isComputingLayout() || rows.isAnimating()) return null;
        var holder = rows.findViewHolderForAdapterPosition(position);
        return holder == null ? null : holder.itemView;
    }

    private void expectRows(String... names) throws Exception {
        await("Playlist order " + List.of(names), root -> {
            RecyclerView list = root.findViewById(R.id.pb_playlist_rows);
            if (list == null || list.getAdapter() == null || list.getAdapter().getItemCount() != names.length)
                return false;
            for (int i = 0; i < names.length; ++i) if (named(row(root, i), names[i]) == null) return false;
            return true;
        });
    }

    // Dispatch through the real decor, RecyclerView and handle so interception and cancellation run.
    private void dragFirstDown(boolean cancel) throws Exception {
        int[] start = new int[2], end = new int[2];
        View[] dragged = new View[1];
        await("Two visible drag handles", root -> {
            View top = row(root, 0), next = row(root, 1);
            if (top == null || next == null) return false;
            dragged[0] = top;
            View handle = top.findViewById(R.id.pb_playlist_handle);
            handle.getLocationInWindow(start);
            start[0] += handle.getWidth() / 2;
            start[1] += handle.getHeight() / 2;
            next.getLocationInWindow(end);
            // ItemTouchHelper switches only after the dragged bottom passes the next bottom.
            end[1] += next.getHeight() * 2 / 3;
            assertTrue(end[1] > start[1]);
            return true;
        });
        long down = SystemClock.uptimeMillis();
        touch(down, MotionEvent.ACTION_DOWN, start[0], start[1]);
        mark("drag-down");
        SystemClock.sleep(ViewConfiguration.getLongPressTimeout() + 75L);
        for (int i = 1; i <= 8; i++) {
            touch(down, MotionEvent.ACTION_MOVE, start[0], start[1] + (end[1] - start[1]) * i / 8);
            SystemClock.sleep(16);
        }
        try {
            mark("drag-moved");
            await("A real drag must preview the new order before release", root -> {
                RecyclerView list = root.findViewById(R.id.pb_playlist_rows);
                return list != null && list.getChildAdapterPosition(dragged[0]) == 1;
            });
            mark("drag-preview");
        } catch (Throwable failure) {
            touch(down, MotionEvent.ACTION_CANCEL, start[0], end[1]);
            throw failure;
        }
        touch(down, cancel ? MotionEvent.ACTION_CANCEL : MotionEvent.ACTION_UP, start[0], end[1]);
        mark(cancel ? "drag-cancel" : "drag-up");
    }

    private void touch(long down, int action, int x, int y) throws Exception {
        await("Gesture on the playlist display", root -> {
            assertSame(home.getWindow().getDecorView(), root);
            MotionEvent event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, x, y, 0);
            event.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);
            try { home.dispatchTouchEvent(event); }
            finally { event.recycle(); }
            return true;
        });
    }

    private List<Track> samples(int count) throws Exception {
        Sources sources = App.get(app).sources();
        assertEquals("Use a fresh isolated APK with no owner media access", Sources.LibraryAccess.NONE,
                sources.libraryAccess());
        var resolver = app.getContentResolver();
        String directory = "Pictures/PB-" + UUID.randomUUID() + "/DCIM/";
        for (int i = 0; i < count; i++) {
            ContentValues values = new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME, "DSC_000" + (i + 1) + ".png");
            values.put(MediaStore.MediaColumns.MIME_TYPE, "image/png");
            values.put(MediaStore.MediaColumns.RELATIVE_PATH, directory);
            values.put(MediaStore.MediaColumns.IS_PENDING, 1);
            Uri photo = resolver.insert(MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), values);
            assertNotNull(photo);
            originals.add(photo);
            Bitmap image = landscape(i);
            try (OutputStream out = resolver.openOutputStream(photo)) {
                assertTrue(image.compress(Bitmap.CompressFormat.PNG, 100, out));
            } finally { image.recycle(); }
            values.clear();
            values.put(MediaStore.MediaColumns.IS_PENDING, 0);
            assertEquals(1, resolver.update(photo, values, null, null));
        }
        adopted = runner.getUiAutomation(UiAutomation.FLAG_DONT_USE_ACCESSIBILITY);
        adopted.adoptShellPermissionIdentity(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED);
        sources.invalidateSystemAlbums();
        var albums = sources.systemAlbums();
        assertEquals("Only this run's sample album may be visible", 1, albums.size());
        var album = albums.get(0);
        assertEquals(directory, album.directory);
        assertEquals(count, album.count);
        var media = sources.explorerMedia(album.key, false);
        List<Track> tracks = new ArrayList<>();
        for (Uri photo : originals) {
            Entry entry = media.lookup(photo.toString());
            assertNotNull(entry);
            tracks.add(new Track(album.key, entry));
        }
        return tracks;
    }

    /** Dedicated synthetic media, with distinct shapes and palettes to identify each item. */
    private static Bitmap landscape(int i) {
        int[] sky = {0xff4284ac, 0xffdf7558, 0xff75b3ad, 0xff8279c8, 0xffca8656, 0xff5b7699, 0xff59978d};
        Bitmap image = Bitmap.createBitmap(320, 220, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(image);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setShader(new LinearGradient(0, 0, 0, 180, sky[i], 0xffffedc0, Shader.TileMode.CLAMP));
        canvas.drawPaint(paint);
        paint.setShader(null);
        paint.setColor(0xfffff4cd);
        canvas.drawCircle(85 + 36 * (i % 5), 60 + i * 3, 29, paint);
        for (int layer = 0; layer < 3; layer++) {
            Path ridge = new Path();
            ridge.moveTo(0, 220);
            for (int x = 0; x <= 320; x += 8)
                ridge.lineTo(x, 105 + 37 * layer + 24 * (float) Math.sin(x * .023 + i + layer * 2));
            ridge.lineTo(320, 220);
            ridge.close();
            paint.setColor(i % 3 == 1 ? 0xff5a293c : 0xff102e48);
            paint.setAlpha(88 + layer * 44);
            canvas.drawPath(ridge, paint);
        }
        return image;
    }

    private void expectStored(long id, Track... items) {
        long deadline = deadlineMs > 0 ? deadlineMs : SystemClock.uptimeMillis() + 5000;
        List<String> expected = java.util.Arrays.stream(items).map(Track::packedId).collect(java.util.stream.Collectors.toList());
        List<String> actual;
        do {
            actual = store().tracks(id).stream().map(Track::packedId).collect(java.util.stream.Collectors.toList());
            if (actual.equals(expected)) return;
            SystemClock.sleep(50);
        } while (SystemClock.uptimeMillis() < deadline);
        assertEquals(expected, actual);
    }

    private long deadlineMs;

    private void mark(String step) {
        android.util.Log.i("PicBranchDemo", "playlist-check " + step + " display=" + runner.requireDisplay());
    }

    private void beginShortCase() {
        deadlineMs = SystemClock.uptimeMillis() + 2500;
        mark("begin");
    }

    private long prepared(List<Track> tracks) throws Exception {
        String name = "Atlas " + UUID.randomUUID().toString().substring(0, 6);
        long id = store().create(name, tracks);
        owned.add(id);
        beginShortCase();
        openTab();
        openList(name);
        expectRows(tracks.get(0).entry().name, tracks.get(1).entry().name, tracks.get(2).entry().name);
        mark("rows-ready");
        return id;
    }

    private void moveFirstDownWithKeyboard() throws Exception {
        await("Ctrl+Down adjusts the focused track", root -> {
            View top = row(root, 0);
            if (top == null) return false;
            View grip = top.findViewById(R.id.pb_playlist_handle);
            long now = SystemClock.uptimeMillis();
            return grip.dispatchKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN,
                    0, KeyEvent.META_CTRL_ON));
        });
    }

    @Test public void renameAndDeleteOnlyChosenPlaylist() throws Exception {
        List<Track> tracks = samples(3);
        List<byte[]> before = new ArrayList<>();
        for (Uri uri : originals) try (var in = app.getContentResolver().openInputStream(uri)) {
            assertNotNull(in);
            before.add(in.readAllBytes());
        }
        String token = UUID.randomUUID().toString().substring(0, 6);
        String first = "Atlas " + token, renamed = "Lake " + token, other = "Coast " + token;
        long neighbor = store().create(other, tracks.subList(1, 3));
        owned.add(neighbor);
        long id = store().create(first, tracks);
        owned.add(id);
        beginShortCase();
        openTab();
        openList(first);
        expectRows(tracks.get(0).entry().name, tracks.get(1).entry().name, tracks.get(2).entry().name);
        await("Edit current playlist name", root -> click(find(root, v ->
                AppLanguage.text(R.string.pb_playlist_rename).equals(v.getContentDescription()))));
        await("Save new name", root -> {
            EditText input = root.findViewById(R.id.pb_playlist_name);
            if (input == null) return false;
            assertEquals(first, input.getText().toString());
            input.setShowSoftInputOnFocus(false);
            input.setText(renamed);
            return click(root.findViewById(android.R.id.button1));
        });
        await("Renamed detail", root -> root == home.getWindow().getDecorView() && named(root, renamed) != null);
        assertTrue(store().lists().contains(new PlaylistStore.Summary(id, renamed, 3)));
        mark("rename-saved");
        for (int button : new int[]{android.R.id.button2, android.R.id.button1}) {
            await("Delete this playlist only", root -> named(root, renamed) != null && click(find(root,
                    v -> AppLanguage.text(R.string.pb_playlist_delete).equals(v.getContentDescription()))));
            await("Confirmation identifies the renamed list", root ->
                    named(root, AppLanguage.text(R.string.pb_playlist_confirm_delete, renamed)) != null
                            && click(root.findViewById(button)));
            if (button == android.R.id.button2) {
                await("Cancel preserves this playlist", root -> named(root, renamed) != null && row(root, 0) != null);
                expectStored(id, tracks.get(0), tracks.get(1), tracks.get(2));
                mark("delete-cancelled");
            }
        }
        await("Return to the surviving list", root -> named(root, other) != null && named(root, renamed) == null);
        assertFalse(store().lists().stream().anyMatch(list -> list.id() == id));
        owned.remove(Long.valueOf(id));
        assertTrue(store().tracks(id).isEmpty());
        assertTrue(store().lists().contains(new PlaylistStore.Summary(neighbor, other, 2)));
        expectStored(neighbor, tracks.get(1), tracks.get(2));
        for (int i = 0; i < originals.size(); i++) try (var in = app.getContentResolver().openInputStream(originals.get(i))) {
            assertNotNull(in);
            assertArrayEquals(before.get(i), in.readAllBytes());
        }
        mark("delete-neighbor-originals-preserved");
    }

    @Test public void playSecondPhotoInReorderedList() throws Exception {
        List<Track> tracks = samples(3);
        Track a = tracks.get(0), b = tracks.get(1), c = tracks.get(2);
        long id = prepared(tracks);
        moveFirstDownWithKeyboard();
        expectRows(b.entry().name, a.entry().name, c.entry().name);
        expectStored(id, b, a, c);
        mark("play-order-saved");
        List<Intent> launches = new ArrayList<>();
        // The isolated runner checks the component and launch display before this blocking monitor.
        var monitor = new Instrumentation.ActivityMonitor() {
            @Override public Instrumentation.ActivityResult onStartActivity(Intent intent) {
                launches.add(new Intent(intent));
                return new Instrumentation.ActivityResult(android.app.Activity.RESULT_CANCELED, null);
            }
        };
        runner.addMonitor(monitor);
        try {
            await("Play the reordered second photo", root -> click(row(root, 1)));
            await("Intercept playback without opening a viewer", root ->
                    root == home.getWindow().getDecorView() && !launches.isEmpty());
            assertEquals(1, launches.size());
            Intent intent = launches.get(0);
            assertEquals(new android.content.ComponentName(app, dev.picbranch.ui.GalleryActivity.class),
                    intent.getComponent());
            assertTrue(SelectionPlayback.requested(intent));
            assertEquals(1, SelectionPlayback.start(intent));
            assertEquals(a.packedId(), intent.getStringExtra("openId"));
            assertEquals(List.of(b.packedId(), a.packedId(), c.packedId()),
                    SelectionPlayback.opened(intent).stream().map(Track::packedId)
                            .collect(java.util.stream.Collectors.toList()));
            mark("play-intent-verified");
        } finally { runner.removeMonitor(monitor); }
    }

    @Test public void returningDuringPlaylistRevealClearsItsTransform() throws Exception {
        prepared(samples(3));
        await("Return while the details list is entering", root -> {
            View rows = root.findViewById(R.id.pb_playlist_rows);
            if (rows == null || !rows.isShown()) return false;
            rows.animate().cancel();
            rows.setAlpha(.65f);
            rows.setTranslationY(20f);
            rows.animate().alpha(1).translationY(0).setDuration(175).start();
            home.onBackPressed();
            assertFalse(rows.isShown());
            assertEquals(1f, rows.getAlpha(), 0f);
            assertEquals(0f, rows.getTranslationY(), 0f);
            return true;
        });
    }

    @Test public void narrowPlaylistRowsPreserveTitleAndBothActionTargets() throws Exception {
        List<Track> tracks=samples(3);
        prepared(tracks);
        await("Playlist row adapts between narrow and wide windows",root->{
            View item=row(root,0);
            if(item==null)return false;
            View remove=item.findViewById(R.id.pb_playlist_remove);
            View reorder=item.findViewById(R.id.pb_playlist_handle);
            View title=named(item,tracks.get(0).entry().name);
            assertNotNull(title);
            float density=home.getResources().getDisplayMetrics().density;
            int target=Math.round(48*density);
            for(int dp:new int[]{220,600,220}){
                int width=Math.round(dp*density);
                item.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
                item.layout(0,0,width,item.getMeasuredHeight());
                assertEquals(target,remove.getWidth());
                assertEquals(target,reorder.getWidth());
                assertEquals(target,remove.getHeight());
                assertEquals(target,reorder.getHeight());
                if(dp==220){
                    assertEquals(remove.getLeft(),reorder.getLeft());
                    assertTrue(remove.getBottom()<=reorder.getTop());
                    assertTrue("Readable title width at 220 dp",title.getWidth()>=Math.round(90*density));
                }else{
                    assertEquals(remove.getTop(),reorder.getTop());
                    if(remove.getLayoutDirection()==View.LAYOUT_DIRECTION_RTL)
                        assertTrue(reorder.getRight()<=remove.getLeft());
                    else assertTrue(remove.getRight()<=reorder.getLeft());
                }
            }
            return true;
        });
    }

    @Test public void dragCancelRestoresOrder() throws Exception {
        List<Track> tracks = samples(3);
        long id = prepared(tracks);
        dragFirstDown(true);
        expectRows(tracks.get(0).entry().name, tracks.get(1).entry().name, tracks.get(2).entry().name);
        expectStored(id, tracks.get(0), tracks.get(1), tracks.get(2));
        mark("cancel-restored");
    }

    @Test public void dragReleasePersistsOrder() throws Exception {
        List<Track> tracks = samples(3);
        long id = prepared(tracks);
        dragFirstDown(false);
        expectRows(tracks.get(1).entry().name, tracks.get(0).entry().name, tracks.get(2).entry().name);
        expectStored(id, tracks.get(1), tracks.get(0), tracks.get(2));
        mark("release-saved");
    }

    @Test public void keyboardAndAccessibilityReorder() throws Exception {
        List<Track> tracks = samples(3);
        Track a = tracks.get(0), b = tracks.get(1), c = tracks.get(2);
        long id = prepared(List.of(b, a, c));
        moveFirstDownWithKeyboard();
        expectRows(a.entry().name, b.entry().name, c.entry().name);
        expectStored(id, a, b, c);
        mark("keyboard-saved");
        await("Accessibility move up", root -> {
            View next = row(root, 1);
            if (next == null) return false;
            View grip = next.findViewById(R.id.pb_playlist_handle);
            for (var action : grip.createAccessibilityNodeInfo().getActionList())
                if (AppLanguage.text(R.string.pb_settings_move_up).equals(String.valueOf(action.getLabel())))
                    return grip.performAccessibilityAction(action.getId(), null);
            return false;
        });
        expectRows(b.entry().name, a.entry().name, c.entry().name);
        expectStored(id, b, a, c);
        mark("accessibility-saved");
    }

    @Test public void savedPlaylistsKeepOrderAndRemoveOnlyOneReference() throws Exception {
        List<Track> tracks = samples(3);
        Track a = tracks.get(0), b = tracks.get(1), c = tracks.get(2);
        String first = "Atlas " + UUID.randomUUID().toString().substring(0, 6);
        String second = "Coast " + UUID.randomUUID().toString().substring(0, 6);
        beginShortCase();
        openTab();
        mark("tab-open");
        await("Create an empty playlist", root -> click(root.findViewById(R.id.pb_playlist_create)));
        mark("create-dialog");
        await("Name the playlist", root -> {
            EditText input = root.findViewById(R.id.pb_playlist_name);
            if (input == null) return false;
            input.setShowSoftInputOnFocus(false);
            input.setText(first);
            return click(root.findViewById(android.R.id.button1));
        });
        await("Saved empty playlist", root -> root == home.getWindow().getDecorView() && named(root, first) != null);
        long id = store().lists().stream().filter(s -> first.equals(s.name())).findFirst().orElseThrow().id();
        owned.add(id);
        long other = store().create(second, List.of(b, c));
        owned.add(other);
        assertEquals(3, store().add(id, List.of(b, a, c)));
        assertEquals(0, store().add(id, tracks));
        openList(first);
        expectRows(b.entry().name, a.entry().name, c.entry().name);
        mark("created-and-loaded");
        for (int button : new int[]{android.R.id.button2, android.R.id.button1}) {
            await("Remove selected track", root -> {
                View top = row(root, 0);
                return named(top, b.entry().name) != null && click(top.findViewById(R.id.pb_playlist_remove));
            });
            await("Confirm or cancel removing the reference", root -> click(root.findViewById(button)));
            mark(button == android.R.id.button2 ? "remove-cancelled" : "remove-confirmed");
            if (button == android.R.id.button2) expectRows(b.entry().name, a.entry().name, c.entry().name);
        }
        expectRows(a.entry().name, c.entry().name);
        expectStored(id, a, c);
        expectStored(other, b, c);
        mark("neighbor-preserved");
        await("Back to playlist library", root -> { home.onBackPressed(); return true; });
        await("Both lists visible", root -> named(root, first) != null && named(root, second) != null);
        openList(first);
        expectRows(a.entry().name, c.entry().name);
        mark("reopened");
        for (Uri original : originals) try (var in = app.getContentResolver().openInputStream(original)) {
            assertNotNull(in);
            assertEquals(0x89, in.read());
        }
    }

    private static View photo(View root, Track track) {
        return find(root, v -> v.isClickable() && v.getContentDescription() != null
                && v.getContentDescription().toString().startsWith(track.entry().name));
    }

    @Test public void homeSelectionAddsOnlyToChosenPlaylistAndDeduplicates() throws Exception {
        List<Track> tracks = samples(3);
        Track a = tracks.get(0), b = tracks.get(1), c = tracks.get(2);
        String token = UUID.randomUUID().toString().substring(0, 6);
        String title = "Atlas " + token;
        long target = store().create(title, List.of(c));
        owned.add(target);
        long neighbor = store().create("Coast " + token, List.of(a));
        owned.add(neighbor);
        new Prefs(app).setHomeTraversal(true, true);
        DeviceUi.foreground();
        for (int count : new int[]{1, 3}) {
            await("Select the two photos in reverse name order", root -> {
                View first = photo(root, b), next = photo(root, a);
                if (first == null || next == null || root != home.getWindow().getDecorView()) return false;
                assertTrue(first.performLongClick());
                assertTrue(next.performClick());
                return true;
            });
            await("Add the selection to a playlist", root -> {
                View bar = find(root, v -> v instanceof SelectionBar);
                return click(find(bar, v -> AppLanguage.text(R.string.pb_playlist_add)
                        .equals(String.valueOf(v.getContentDescription()))));
            });
            await("Choose the existing list by name and current count", root -> {
                android.widget.ListView menu = root.findViewById(android.R.id.list);
                if (menu == null) menu = (android.widget.ListView)find(root, v -> v instanceof android.widget.ListView);
                if (menu == null || menu.isLayoutRequested()) return false;
                for (int i = 0; i < menu.getChildCount(); i++) {
                    View item = menu.getChildAt(i);
                    if (named(item, title + "  ·  " + count) == null) continue;
                    int position = menu.getFirstVisiblePosition() + i;
                    return menu.performItemClick(item, position, menu.getItemIdAtPosition(position));
                }
                return false;
            });
            await("Exit selection after saving", root -> root == home.getWindow().getDecorView()
                    && find(root, v -> v instanceof SelectionBar) == null && photo(root, a) != null);
            expectStored(target, c, b, a);
            expectStored(neighbor, a);
        }
        await("Open playlists outside selection", root -> click(root.findViewById(R.id.pb_playlist_tab)));
        openList(title);
        expectRows(c.entry().name, b.entry().name, a.entry().name);
    }

    private static void separateRun(String method) {
        Assume.assumeTrue("Restart verification requires two independent instrumentation calls",
                (PlaylistDeviceTest.class.getName() + "#" + method)
                        .equals(InstrumentationRegistry.getArguments().getString("class")));
    }

    @Test public void seedForRestart() {
        separateRun("seedForRestart");
        var marker = app.getSharedPreferences("playlist-restart-probe", Context.MODE_PRIVATE);
        assertFalse("Complete the preceding restart check first", marker.contains("id"));
        String token = UUID.randomUUID().toString();
        List<Track> items = SelectionPlayback.tracks("local." + token, List.of(
                new Entry("one", "one.png", "image/png", false, 12, 23),
                new Entry("two", "two.png", "image/png", false, 45, 67)));
        long id = store().create(token, items);
        owned.add(id);
        assertTrue(store().move(id, items.get(0), 1));
        assertEquals(0, store().add(id, items));
        assertTrue(marker.edit().putInt("pid", Process.myPid()).putString("token", token).putLong("id", id).commit());
        owned.remove(Long.valueOf(id));
    }

    @Test public void verifyAfterRestart() throws Exception {
        separateRun("verifyAfterRestart");
        var marker = app.getSharedPreferences("playlist-restart-probe", Context.MODE_PRIVATE);
        assertTrue(marker.contains("id"));
        assertNotEquals(marker.getInt("pid", -1), Process.myPid());
        long id = marker.getLong("id", -1);
        String token = marker.getString("token", null);
        assertNotNull(token);
        assertTrue(store().lists().contains(new PlaylistStore.Summary(id, token, 2)));
        var items = store().tracks(id);
        assertEquals(2, items.size());
        for (Track item : items) assertEquals("local." + token, item.source());
        assertEquals("two", items.get(0).entry().id);
        assertEquals("one", items.get(1).entry().id);
        openTab();
        openList(token);
        await("Unavailable references remain manageable without revealing old filenames", root -> {
            if (row(root, 1) == null) return false;
            assertNull(named(root, "one.png"));
            assertNull(named(root, "two.png"));
            return row(root, 0).findViewById(R.id.pb_playlist_remove) != null;
        });
        assertTrue(store().delete(id));
        assertTrue(marker.edit().clear().commit());
    }

    @Test public void playlistDemo() throws Exception {
        String language = InstrumentationRegistry.getArguments().getString("playlistLocale");
        Assume.assumeNotNull(language);
        assertTrue(List.of("zh", "en", "es", "pt", "fr", "ja", "ru").contains(language));
        String previous = AppLanguage.selection(app), mode = Appearance.mode(app);
        try {
            assertTrue("Do not include unrelated playlists", store().lists().isEmpty());
            Appearance.mode(app, "light");
            AppLanguage.set(app, "zh".equals(language) ? "zh-Hans" : language);
            long deadline = deadlineMs > 0 ? deadlineMs : SystemClock.uptimeMillis() + 5000;
            while (!language.equals(AppLanguage.locale().getLanguage()) && SystemClock.uptimeMillis() < deadline)
                SystemClock.sleep(40);
            assertEquals(language, AppLanguage.locale().getLanguage());
            List<Track> tracks = samples(7);
            String[] countries = {"NZ", "IS", "NO", "JP", "IT"};
            String title = "";
            for (int i = 0; i < countries.length; i++) {
                title = new Locale("", countries[i]).getDisplayCountry(AppLanguage.locale()) + " · " + (2022 + i);
                owned.add(store().create(title, tracks.subList(countries.length - i - 1, tracks.size())));
            }
            openTab();
            String first = title;
            String scene=InstrumentationRegistry.getArguments().getString("playlistScene","both");
            if(!"playlist-detail".equals(scene))capture("playlists", language, root -> named(root, first) != null);
            if("playlists".equals(scene))return;
            openList(first);
            capture("playlist-detail", language, root -> named(row(root, 1), tracks.get(1).entry().name) != null);
        } finally {
            if (home != null) {
                runner.runOnMainSync(() -> home.finishAndRemoveTask());
                home = null;
            }
            Appearance.mode(app, mode);
            AppLanguage.set(app, previous);
        }
    }

    private void capture(String scene, String language, Predicate<View> ready) throws Exception {
        int hold = Integer.parseInt(InstrumentationRegistry.getArguments().getString("playlistHoldMs", "1450"));
        assertTrue(hold >= 500 && hold <= 15000);
        await(scene, ready);
        SystemClock.sleep(450);
        await(scene, root -> ready.test(root) && root == home.getWindow().getDecorView());
        android.util.Log.i("PicBranchDemo", scene + "-ready " + language + " display=" + runner.requireDisplay());
        SystemClock.sleep(hold);
    }
}
