package dev.picbranch;

import android.Manifest;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.ActivityOptions;
import android.app.AlertDialog;
import android.app.Instrumentation;
import android.app.UiAutomation;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.hardware.display.DisplayManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.view.Display;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.ListView;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry;
import androidx.test.runner.lifecycle.Stage;
import dev.picbranch.core.Cancel;
import dev.picbranch.core.BrowseOrder;
import dev.picbranch.core.Entry;
import dev.picbranch.core.LocalizedIOException;
import dev.picbranch.core.Sink;
import dev.picbranch.core.Source;
import dev.picbranch.index.Index;
import dev.picbranch.source.Sources;
import dev.picbranch.ui.GalleryActivity;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.Predicate;
import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import static org.junit.Assert.*;

@SdkSuppress(minSdkVersion = 30)
public final class BrowseSelectionDeviceTest {
    @Rule public final DisplayPrefsRule display = new DisplayPrefsRule();
    private final Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
    private int displayId;
    private String displayName;
    private SharedPreferences launcher;
    private boolean restoreLauncherPrompt;
    private boolean hadLauncherPrompt;

    @Before public void bindVirtualDisplay() {
        Bundle arguments = InstrumentationRegistry.getArguments();
        String requested = arguments.getString("virtualDisplayId");
        displayName = arguments.getString("virtualDisplayName");
        Assume.assumeTrue("Run with the verified virtualDisplayId and virtualDisplayName",
                requested != null && displayName != null && !displayName.trim().isEmpty());
        displayId = Integer.parseInt(requested);
        assertTrue("Primary display is not permitted", displayId > Display.DEFAULT_DISPLAY);
        Context context = instrumentation.getTargetContext();
        requireDisplay();
        launcher = context.getSharedPreferences("launcher", Context.MODE_PRIVATE);
        if (!launcher.getBoolean("libraryPrompted", false)) {
            hadLauncherPrompt = launcher.contains("libraryPrompted");
            restoreLauncherPrompt = true;
            assertTrue(launcher.edit().putBoolean("libraryPrompted", true).commit());
        }
    }

    @After public void restoreLauncherPrompt() {
        if (!restoreLauncherPrompt) return;
        SharedPreferences.Editor restore = launcher.edit();
        if (hadLauncherPrompt) restore.putBoolean("libraryPrompted", false);
        else restore.remove("libraryPrompted");
        assertTrue(restore.commit());
    }

    private void requireDisplay() {
        DisplayManager manager = instrumentation.getTargetContext().getSystemService(DisplayManager.class);
        Display display = manager.getDisplay(displayId);
        assertTrue("The verified virtual display is no longer available", display != null && display.isValid());
        assertEquals("The virtual display name changed", displayName, display.getName());
    }

    @Test public void scrollDateTracksVisibleRowsWithoutHeadersAndFades() throws Exception {
        try(VirtualActivity<MainActivity> screen=launchHome()){
            RecyclerView[] views={null};
            ScrollDate[] dates={null};
            long capture=1700000000000L,modified=capture+4*86400000L;
            var field=ScrollDate.class.getDeclaredField("chip");
            field.setAccessible(true);
            screen.onActivity(activity->{
                RecyclerView list=views[0]=new MediaRecyclerView(activity,null);
                list.setLayoutManager(new MediaGridLayoutManager(activity,1));
                list.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>(){
                    @Override public int getItemCount(){return 80;}
                    @Override public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent,int type){
                        TextView label=new TextView(activity);
                        label.setLayoutParams(new RecyclerView.LayoutParams(-1,200));
                        return new RecyclerView.ViewHolder(label){};
                    }
                    @Override public void onBindViewHolder(RecyclerView.ViewHolder row,int position){}
                });
                ((ViewGroup)activity.findViewById(android.R.id.content)).addView(list,-1,-1);
                dates[0]=new ScrollDate(position->new Entry("a","a.jpg","image/jpeg",false,1,modified)
                        .withTaken(capture+position*86400000L));
                dates[0].attach(list);
            });
            await(screen,a->views[0].canScrollVertically(1));
            screen.onActivity(activity->{
                RecyclerView list=views[0];
                dates[0].order(BrowseOrder.NAME);
                list.scrollBy(0,40);
                assertNull(chip(field,dates[0]));
                dates[0].order(BrowseOrder.TAKEN);
                list.scrollBy(0,30);
                var format=DisplayDates.date(java.text.DateFormat.MEDIUM);
                TextView label=chip(field,dates[0]);
                // ViewOverlay has no normal parent chain for View.isShown().
                assertNotNull(label.getParent());
                assertTrue(label.getWidth()>0 && label.getHeight()>0 && label.getAlpha()>0);
                assertEquals(format.format(new java.util.Date(capture)),label.getText().toString());
                list.scrollBy(0,200);
                assertEquals(format.format(new java.util.Date(capture+86400000L)),label.getText().toString());
                dates[0].order(BrowseOrder.MODIFIED);
                assertNull(label.getParent());
                list.scrollBy(0,30);
                assertEquals(format.format(new java.util.Date(modified)),label.getText().toString());
                assertFalse(label.isClickable());
                assertTrue(label.getLeft()>list.getWidth()/2);
                list.scrollBy(0,-300);
                float dp=list.getResources().getDisplayMetrics().density;
                ValueAnimator fading=beginHandleFade(list);
                dragHandle(list,24*dp,list.getHeight()-24*dp,MotionEvent.ACTION_UP);
                if(fading!=null)assertFalse(fading.isStarted());
            });
            await(screen,a->!views[0].canScrollVertically(1));
            screen.onActivity(a->{
                RecyclerView list=views[0];
                float dp=list.getResources().getDisplayMetrics().density;
                dragHandle(list,list.getHeight()-24*dp,24*dp,MotionEvent.ACTION_CANCEL);
            });
            await(screen,a->!views[0].canScrollVertically(-1));
            await(screen,a->chip(field,dates[0]).getParent()==null);
            screen.onActivity(a->{
                dates[0].detach();
                RecyclerView list=views[0];
                list.scrollBy(0,30);
                ValueAnimator fading=beginHandleFade(list);
                ((ViewGroup)list.getParent()).removeView(list);
                if(fading!=null)assertFalse(fading.isStarted());
            });
        }
    }

    private static ValueAnimator beginHandleFade(RecyclerView list){
        if(!ValueAnimator.areAnimatorsEnabled())return null;
        try{
            var callback=MediaRecyclerView.class.getDeclaredField("fade");
            var motion=MediaRecyclerView.class.getDeclaredField("handleFade");
            callback.setAccessible(true);
            motion.setAccessible(true);
            ((Runnable)callback.get(list)).run();
            ValueAnimator fading=(ValueAnimator)motion.get(list);
            assertTrue(fading.isStarted());
            fading.setCurrentFraction(.5f);
            return fading;
        }catch(ReflectiveOperationException e){throw new AssertionError(e);}
    }

    private static void dragHandle(RecyclerView list,float from,float to,int end){
        float x=list.getWidth()-19*list.getResources().getDisplayMetrics().density;
        long start=SystemClock.uptimeMillis();
        for(int action:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_MOVE,end}){
            MotionEvent event=MotionEvent.obtain(start,SystemClock.uptimeMillis(),action,x,
                    action==MotionEvent.ACTION_DOWN?from:to,0);
            try{assertTrue(list.dispatchTouchEvent(event));}finally{event.recycle();}
            assertEquals(action==end,((MediaRecyclerView)list).idleForRestore());
        }
    }

    private static TextView chip(java.lang.reflect.Field field,ScrollDate dates){
        try{return (TextView)field.get(dates);}
        catch(IllegalAccessException e){throw new AssertionError(e);}
    }

    @Test public void permanentFavoritesOpenAndBackPreservesFolderMode() throws Exception {
        try(VirtualActivity<MainActivity> screen=launchHome()){
            screen.onActivity(activity->activity.selectTab(HomeNavigation.CUSTOM));
            await(screen,activity->row(activity,Catalog.FAVORITES)!=null);
            screen.onActivity(activity->{
                View folder=row(activity,Catalog.FAVORITES);
                assertFalse(folder.performLongClick());
                assertFalse(shown(activity,R.id.pb_selection_count));
                assertTrue(folder.performClick());
            });
            await(screen,activity->shown(activity,R.id.pb_home_favorites_feed));
            screen.onActivity(MainActivity::onBackPressed);
            await(screen,activity->!shown(activity,R.id.pb_home_favorites_feed)
                    && row(activity,Catalog.FAVORITES)!=null && row(activity,Catalog.FAVORITES).isShown());
            screen.onActivity(activity->assertFalse(new Prefs(activity).homeTraversal(false)));
        }
    }

    @Test public void mixedFavoritesPreserveExistingMarksAndCancelStaleSelection() throws Exception {
        String source="selection-"+UUID.randomUUID();
        Prefs prefs=new Prefs(instrumentation.getTargetContext());
        var first=new dev.picbranch.core.HomePhotoId(source,"first");
        var second=new dev.picbranch.core.HomePhotoId(source+"2","first");
        var photos=List.of(first,second);
        var entries=List.of(new Entry(first.packed(),"a.png","image/png",false,1,1),
                new Entry(second.packed(),"b.png","image/png",false,1,1));
        try(VirtualActivity<MainActivity> screen=launchHome()){
            screen.onActivity(activity->{
                prefs.mark(source,"first",true);
                var actions=new ArrayList<SelectionBar.Action>();
                var valid=new AtomicBoolean(false);
                Runnable build=()->{
                    actions.clear();
                    FavoriteSelection.add(actions,activity,prefs,Catalog.CUSTOM_FEED,entries,valid::get,()->{});
                };
                build.run();
                assertEquals(R.string.pb_reader_mark,actions.get(0).label());
                actions.get(0).invoke().run();
                assertFalse(prefs.marked(second.source(),second.id()));
                valid.set(true);
                actions.get(0).invoke().run();
                assertTrue(new Prefs(activity).favorites().containsAll(photos));
                build.run();
                assertEquals(R.string.pb_reader_unmark,actions.get(0).label());
                actions.get(0).invoke().run();
                for(var item:photos)assertFalse(prefs.marked(item.source(),item.id()));
            });
        }finally{prefs.markAll(photos,false);}
    }

    @Test public void selectionFitsWithoutScrolling() throws Exception {
        try (VirtualActivity<MainActivity> screen = launchHome()) {
            screen.onActivity(activity -> {
                SelectionBar bar = new SelectionBar(activity, () -> {});
                ViewGroup root = activity.findViewById(android.R.id.content);
                root.addView(bar);
                int[] icons = {R.drawable.ic_visual_delete, R.drawable.ic_selection_move,
                        R.drawable.ic_visual_rename, R.drawable.ic_reader_play, R.drawable.ic_selection_info,
                        R.drawable.ic_selection_queue, R.drawable.ic_home_photos, R.drawable.ic_display_caption};
                int[] clicked = {-1};
                List<SelectionBar.Action> actions = new ArrayList<>();
                for (int icon : icons) actions.add(new SelectionBar.Action(icon,
                        R.string.pb_explorer_file_details, () -> clicked[0] = icon));
                float density = activity.getResources().getDisplayMetrics().density;
                int target = Math.round(48 * density);
                for (int n : new int[]{8, 6, 1, 0, 5}) {
                    bar.showActions(actions.subList(0, n));
                    for (int dp : new int[]{320, 180, 384, 600}) {
                        for (boolean fixed : new boolean[]{true,false}) {
                            bar.showCount(123456);
                            int width = Math.round(dp * density);
                            bar.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                                    View.MeasureSpec.makeMeasureSpec(fixed ? target : 6 * target,
                                            fixed ? View.MeasureSpec.EXACTLY : View.MeasureSpec.AT_MOST));
                            bar.layout(0, 0, width, bar.getMeasuredHeight());
                            ViewGroup row = (ViewGroup) bar.getChildAt(2);
                            assertEquals(n, row.getChildCount());
                            assertFalse(row.canScrollHorizontally(1));
                            assertFalse(row.canScrollHorizontally(-1));
                            TextView count = (TextView)bar.getChildAt(1);
                            assertTrue(count.getWidth() > 0);
                            assertEquals(AppLanguage.text(R.string.pb_selection_count,123456),count.getContentDescription());
                            assertEquals(0, count.getLayout().getEllipsisCount(0));
                            assertTrue(count.getLeft() >= bar.getChildAt(0).getRight());
                            if (n>0) assertTrue(count.getRight() <= row.getLeft());
                            for (int i = 0; i < n; i++) {
                                View icon = row.getChildAt(i);
                                assertTrue(icon.getWidth() > 0);
                                if (!fixed) assertTrue(icon.getWidth() >= Math.round(32*density));
                                assertTrue(row.getLeft() + icon.getLeft() >= 0);
                                assertTrue(row.getLeft() + icon.getRight() <= width);
                                assertTrue(row.getTop() + icon.getBottom() <= bar.getHeight());
                                assertEquals(target,icon.getHeight());
                                clicked[0] = -1;
                                assertTrue(icon.performClick());
                                assertEquals(icons[i],clicked[0]);
                                for(int before=0;before<i;before++){
                                    View other=row.getChildAt(before);
                                    assertFalse(Rect.intersects(new Rect(icon.getLeft(),icon.getTop(),icon.getRight(),icon.getBottom()),
                                            new Rect(other.getLeft(),other.getTop(),other.getRight(),other.getBottom())));
                                }
                            }
                        }
                    }
                }
                root.removeView(bar);
            });
        }
    }

    @Test public void homeSelectionKeepsTheOutgoingToolbarAndHandlesRapidReversal() throws Exception {
        Assume.assumeTrue("The system has enabled animations", ValueAnimator.areAnimatorsEnabled());
        try (VirtualActivity<MainActivity> screen = launchHome()) {
            await(screen, activity -> shown(activity, R.id.pb_selection_start)
                    && activity.findViewById(R.id.pb_selection_start).isLaidOut());
            screen.onActivity(activity -> {
                View start = activity.findViewById(R.id.pb_selection_start);
                View toolbar = (View) start.getParent();
                Bitmap browsing = renderToolbar(toolbar);
                Bitmap firstSelectionFrame = null;
                try {
                    assertTrue(start.performClick());
                    assertCount(activity, 0);
                    firstSelectionFrame = renderToolbar(toolbar);
                    assertTrue("The original text and icons remain visible at the start of the transition",
                            browsing.sameAs(firstSelectionFrame));
                    activity.onBackPressed();
                    assertTrue(start.isShown());
                    assertFalse(shown(activity, R.id.pb_selection_count));
                    assertTrue(start.performClick());
                    assertCount(activity, 0);
                } finally {
                    browsing.recycle();
                    if (firstSelectionFrame != null) firstSelectionFrame.recycle();
                }
            });
            await(screen, activity -> shown(activity, R.id.pb_selection_exit));
            screen.onActivity(activity -> {
                assertTrue(activity.findViewById(R.id.pb_selection_exit).performClick());
                assertTrue(shown(activity, R.id.pb_selection_start));
                assertFalse(shown(activity, R.id.pb_selection_count));
            });
        }
    }

    private static Bitmap renderToolbar(View toolbar) {
        Bitmap rendered = Bitmap.createBitmap(toolbar.getWidth(), toolbar.getHeight(), Bitmap.Config.ARGB_8888);
        toolbar.draw(new Canvas(rendered));
        return rendered;
    }

    @Test public void homeSelectionClearsOnTabChangeAndTapsOpenAlbumsAgain() throws Exception {
        String suffix = UUID.randomUUID().toString();
        String first = "local.selection-fixture-a-" + suffix;
        String second = "local.selection-fixture-b-" + suffix;
        Context context = instrumentation.getTargetContext();
        SharedPreferences records = context.getSharedPreferences("picture-sources", Context.MODE_PRIVATE);
        String authority = context.getPackageName() + ".startupfixture";
        assertTrue(records.edit()
                .putString(first, DocumentsContract.buildTreeDocumentUri(authority, first).toString())
                .putString(second, DocumentsContract.buildTreeDocumentUri(authority, second).toString())
                .commit());
        AlbumPresentation named = new AlbumPresentation(context);
        named.setTitle(first, null, "Atlas A");
        named.setTitle(second, null, "Atlas B");
        try (VirtualActivity<MainActivity> screen = launchHome()) {
            screen.onActivity(activity -> activity.selectTab(HomeNavigation.CUSTOM));
            await(screen, activity -> row(activity, first) != null && row(activity, second) != null
                    && row(activity, Catalog.FAVORITES) != null);
            screen.onActivity(activity -> {
                assertSelectionBesideSearch(activity);
                View favorites = row(activity, Catalog.FAVORITES);
                assertTrue(favorites.isClickable());
                assertFalse(favorites.isLongClickable());
                assertTrue(row(activity, first).performLongClick());
                assertFalse(favorites.isClickable());
                assertFalse(favorites.isFocusable());
                assertFalse(favorites.createAccessibilityNodeInfo().isCheckable());
                assertCount(activity, 1);
                assertNotNull(selectionAction(activity,R.string.pb_action_edit_title));
            });
            await(screen, activity -> checked(row(activity, first), true));
            screen.onActivity(activity -> {
                assertTrue(row(activity, second).performClick());
                assertCount(activity, 2);
                assertNotNull(selectionAction(activity,R.string.pb_selection_remove_imports));
                assertNull(selectionAction(activity,R.string.pb_action_edit_title));
                assertTrue(row(activity, first).performClick());
                assertTrue(row(activity, second).performClick());
                assertCount(activity, 0);
                activity.onBackPressed();
                assertFalse(shown(activity, R.id.pb_selection_count));
                assertTrue(row(activity, Catalog.FAVORITES).isClickable());
                assertTrue(row(activity, Catalog.FAVORITES).isFocusable());
                assertTrue(activity.findViewById(R.id.pb_selection_start).performClick());
                assertCount(activity, 0);
                assertTrue(row(activity, first).performClick());
                activity.selectTab(HomeNavigation.SYSTEM);
            });
            await(screen, activity -> row(activity, first) == null && !shown(activity, R.id.pb_selection_count));
            screen.onActivity(activity -> activity.selectTab(HomeNavigation.CUSTOM));
            await(screen, activity -> row(activity, first) != null && !shown(activity, R.id.pb_selection_count));
            screen.onActivity(activity -> {
                assertTrue(row(activity, first).performLongClick());
                assertCount(activity, 1);
                assertTrue(activity.findViewById(R.id.pb_selection_exit).performClick());
            });
            await(screen, activity -> shown(activity, R.id.pb_selection_start) && row(activity, first)!=null);
            Instrumentation.ActivityMonitor opener = instrumentation.addMonitor(ExplorerActivity.class.getName(), null, true);
            try {
                await(screen, activity -> {
                    View album = row(activity, first);
                    return album!=null && album.performClick();
                });
                assertEquals("A regular tap opens the album after exiting selection", 1, opener.getHits());
            } finally {
                instrumentation.removeMonitor(opener);
            }
        } finally {
            named.setTitle(first, null, null);
            named.setTitle(second, null, null);
            assertTrue(records.edit().remove(first).remove(second).commit());
        }
    }

    @Test public void explorerSelectionKeepsSearchAndTapsOpenTheDirectoryAfterExit() throws Exception {
        Context context = instrumentation.getTargetContext();
        String key = "explorer-selection-" + UUID.randomUUID();
        try (Index index = new Index(context)) {
            index.scan(key, new Source() {
                public String root() { return "root"; }
                public void list(String directory, Sink sink, Cancel cancel) throws IOException {
                    if (directory.equals(root())) {
                        sink.accept(new Entry("lakes", "Atlas Lakes", "", true, 0, 0));
                        sink.accept(new Entry("dunes", "Atlas Dunes.png", "image/png", false, 0, 0));
                        sink.accept(new Entry("notes", "Notes.txt", "text/plain", false, 0, 0));
                    } else {
                        sink.accept(new Entry("coast", "Coast.png", "image/png", false, 0, 0));
                    }
                }
                public InputStream open(String id) { throw new UnsupportedOperationException(); }
                public void close() { }
            }, () -> {}, () -> {});
            try (VirtualActivity<MainActivity> home = launchHome();
                    VirtualActivity<ExplorerActivity> screen = home.openExplorer(key)) {
                await(screen, activity -> entry(activity, "Atlas Lakes") != null
                        && entry(activity, "Atlas Dunes.png") != null && shown(activity, R.id.pb_selection_start));
                Prefs prefs=new Prefs(context);
                screen.onActivity(activity -> {
                    assertTrue(entry(activity,"Atlas Dunes.png").performLongClick());
                    assertTrue(selectionAction(activity,R.string.pb_reader_mark).performClick());
                    assertTrue(prefs.marked(key,"dunes"));
                    assertFalse(prefs.marked(key,"coast"));
                    assertFalse(shown(activity,R.id.pb_selection_count));
                    assertTrue(entry(activity,"Atlas Dunes.png").performLongClick());
                    assertTrue(selectionAction(activity,R.string.pb_reader_unmark).performClick());
                    assertFalse(prefs.marked(key,"dunes"));
                });
                screen.onActivity(activity -> {
                    assertSelectionBesideSearch(activity);
                    assertTrue(entry(activity, "Atlas Lakes").performLongClick());
                    assertCount(activity, 1);
                });
                await(screen, activity -> checked(entry(activity, "Atlas Lakes"), true));
                screen.onActivity(activity -> {
                    assertTrue(entry(activity, "Atlas Dunes.png").performClick());
                    assertCount(activity, 2);
                    assertNotNull(selectionAction(activity,R.string.pb_reader_mark));
                    assertTrue(activity.findViewById(R.id.pb_selection_exit).performClick());
                    assertTrue(activity.findViewById(R.id.pb_toolbar_search).performClick());
                    EditText input = activity.findViewById(R.id.pb_search_input);
                    input.setText("Atlas");
                });
                await(screen, activity -> entry(activity, "Atlas Lakes") != null && entry(activity, "Notes.txt") == null);
                screen.onActivity(activity -> {
                    assertTrue(activity.findViewById(R.id.pb_selection_start).performClick());
                    assertCount(activity, 0);
                    assertTrue(entry(activity, "Atlas Lakes").performClick());
                    assertCount(activity, 1);
                    assertTrue(entry(activity, "Atlas Lakes").performClick());
                    assertCount(activity, 0);
                    activity.onBackPressed();
                });
                await(screen, activity -> {
                    EditText input = activity.findViewById(R.id.pb_search_input);
                    return input.isShown() && "Atlas".contentEquals(input.getText())
                            && !shown(activity, R.id.pb_selection_count) && entry(activity, "Notes.txt") == null;
                });
                screen.onActivity(ExplorerActivity::onBackPressed);
                await(screen, activity -> entry(activity, "Notes.txt") != null);
                screen.onActivity(activity -> assertTrue(entry(activity, "Atlas Lakes").performClick()));
                await(screen, activity -> entry(activity, "Coast.png") != null);
            } finally {
                index.clear(key);
            }
        }
    }

    private static int[] center(View view){
        int[] point=new int[2];
        view.getLocationInWindow(point);
        point[0]+=view.getWidth()/2;
        point[1]+=view.getHeight()/2;
        return point;
    }

    private long startDrag(Activity activity,View from,View to){
        requireDisplay();
        assertEquals("dev.picbranch.audit",activity.getPackageName());
        assertEquals(displayId,activity.getDisplay().getDisplayId());
        assertTrue(activity.hasWindowFocus());
        int[] a=center(from),b=center(to);
        assertTrue(Math.abs(a[0]-b[0])>64*activity.getResources().getDisplayMetrics().density);
        long start=SystemClock.uptimeMillis();
        touch(activity,start,MotionEvent.ACTION_DOWN,a);
        // A single fast move must reach the grid before LibraryFrame can change tabs.
        touch(activity,start,MotionEvent.ACTION_MOVE,b);
        return start;
    }

    private void drag(Activity activity,View from,View to,boolean back,boolean cancel){
        long start=startDrag(activity,from,to);
        int[] end=center(back?from:to);
        if(cancel){
            assertTrue(find(from,v->v instanceof SelectionMark).isSelected());
            assertTrue(find(to,v->v instanceof SelectionMark).isSelected());
            assertTrue(checked(from,false));
            assertCount(activity,activity instanceof MainActivity?1:0);
        }
        if(back)touch(activity,start,MotionEvent.ACTION_MOVE,end);
        touch(activity,start,cancel?MotionEvent.ACTION_CANCEL:MotionEvent.ACTION_UP,end);
        if(cancel)assertFalse(find(from,v->v instanceof SelectionMark).isSelected());
    }

    private static void touch(Activity activity,long start,int action,int[] point){
        MotionEvent event=MotionEvent.obtain(start,SystemClock.uptimeMillis(),action,point[0],point[1],0);
        try{activity.dispatchTouchEvent(event);}finally{event.recycle();}
    }

    private void dragOutside(Activity activity,View from,View to,int[] outside,boolean reenter){
        assertTrue(checked(from,false) && checked(to,true));
        long start=startDrag(activity,from,to);
        View mark=find(from,v->v instanceof SelectionMark);
        assertTrue("Drag did not start",mark.isSelected());
        if(reenter){
            touch(activity,start,MotionEvent.ACTION_MOVE,outside);
            assertFalse("Preview survived outside the grid",mark.isSelected());
            touch(activity,start,MotionEvent.ACTION_MOVE,center(to));
        }
        touch(activity,start,MotionEvent.ACTION_UP,reenter?center(to):outside);
        assertCount(activity,1);
        assertFalse(mark.isSelected());
        assertTrue(checked(from,false) && checked(to,true));
    }

    private static RecyclerView photoGrid(Activity activity){
        View item=entry(activity,"Set");
        return item!=null && item.getParent() instanceof RecyclerView grid?grid:null;
    }

    private static boolean countIs(Activity activity,int count){
        TextView label=activity.findViewById(R.id.pb_selection_count);
        return label!=null && label.isShown() && AppLanguage.text(R.string.pb_selection_count,count).contentEquals(label.getText());
    }

    private void pinch(Activity activity,RecyclerView grid,boolean cancel){
        requireDisplay();
        assertEquals(displayId,activity.getDisplay().getDisplayId());
        assertTrue(activity.hasWindowFocus());
        int[] xy=new int[2];grid.getLocationInWindow(xy);
        float x=xy[0]+grid.getWidth()*.5f;
        float y=xy[1]+grid.getPaddingTop()+(grid.getHeight()-grid.getPaddingTop()-grid.getPaddingBottom())*.36f;
        boolean shelf=grid.getAdapter() instanceof ShelfAlbums;
        float width=grid.getWidth();
        if(shelf){
            View card=row(activity,Catalog.FAVORITES);
            card.getLocationInWindow(xy);
            width=card.getWidth();
            x=xy[0]+width/2;y=xy[1]+card.getHeight()*.5f;
        }
        var pointers=new MotionEvent.PointerProperties[2];
        var coords=new MotionEvent.PointerCoords[2];
        for(int i=0;i<2;i++){
            pointers[i]=new MotionEvent.PointerProperties();
            pointers[i].id=i;pointers[i].toolType=MotionEvent.TOOL_TYPE_FINGER;
            coords[i]=new MotionEvent.PointerCoords();coords[i].y=y;
            coords[i].pressure=1;coords[i].size=.5f;
        }
        long start=SystemClock.uptimeMillis();
        int index=1<<MotionEvent.ACTION_POINTER_INDEX_SHIFT;
        int[] actions={MotionEvent.ACTION_DOWN,index|MotionEvent.ACTION_POINTER_DOWN,MotionEvent.ACTION_MOVE,
                index|MotionEvent.ACTION_POINTER_UP,cancel?MotionEvent.ACTION_CANCEL:MotionEvent.ACTION_UP};
        for(int i=0;i<actions.length;i++){
            float radius=width*(i<2?.16f:.24f);
            coords[0].x=x-radius;coords[1].x=x+radius;
            var event=MotionEvent.obtain(start,start+5L*i,actions[i],i==0 || i==4?1:2,pointers,coords,0,0,1,1,
                    0,0,android.view.InputDevice.SOURCE_TOUCHSCREEN,0);
            try{activity.dispatchTouchEvent(event);}finally{event.recycle();}
            if(i<4)assertEquals(3,shelf?new Prefs(activity).homeColumns():new ExplorerDisplay(activity).thumbnailColumns());
        }
    }

    @Test public void albumPinchKeepsPhotoColumnsAndDoesNotOpenTheTouchedCard()throws Exception{
        Context context=instrumentation.getTargetContext();
        Prefs prefs=new Prefs(context);
        prefs.setHomeColumns(3);
        int photoColumns=new ExplorerDisplay(context).thumbnailColumns();
        try(VirtualActivity<MainActivity> screen=launchHome()){
            screen.onActivity(a->a.selectTab(HomeNavigation.CUSTOM));
            await(screen,a->{
                View album=row(a,Catalog.FAVORITES);
                return a.hasWindowFocus() && album!=null && album.isShown() && album.getWidth()>0
                        && album.getParent() instanceof RecyclerView grid && !grid.hasPendingAdapterUpdates()
                        && grid.getScrollState()==RecyclerView.SCROLL_STATE_IDLE;
            });
            screen.onActivity(a->{
                var grid=(RecyclerView)row(a,Catalog.FAVORITES).getParent();
                pinch(a,grid,true);
                assertEquals(3,prefs.homeColumns());
                pinch(a,grid,false);
            });
            await(screen,a->{
                View album=row(a,Catalog.FAVORITES);
                return a.hasWindowFocus() && album!=null && album.isShown()
                        && album.getParent() instanceof RecyclerView grid && !grid.isLayoutRequested()
                        && ((androidx.recyclerview.widget.GridLayoutManager)grid.getLayoutManager()).getSpanCount()==2;
            });
            assertEquals(2,new Prefs(context).homeColumns());
            assertEquals(photoColumns,new ExplorerDisplay(context).thumbnailColumns());
        }
    }

    @Test public void dateGroupSelectsBeyondTheFirstPageAndPinchCommitsOnlyOnRelease()throws Exception{
        Context context=instrumentation.getTargetContext();
        Prefs prefs=new Prefs(context);
        prefs.setCustomTimeline(true);prefs.setExplorerGrid("grid");
        ExplorerDisplay display=new ExplorerDisplay(context);
        int previous=display.thumbnailColumns();
        display.setThumbnailColumns(3);
        String key="timeline-"+UUID.randomUUID();
        new AlbumPresentation(context).sort(key,BrowseOrder.MODIFIED,false);
        try(Index index=new Index(context)){
            index.scan(key,new Source(){
                public String root(){return "root";}
                public void list(String directory,Sink sink,Cancel cancel)throws IOException{
                    for(int i=0;i<131;i++)
                        sink.accept(new Entry("Set"+i,"Set"+i+".png","image/png",false,1,
                                1700000000000L+(i==130?3*86400000L:0)));
                }
                public InputStream open(String id)throws IOException{throw new IOException("no pixels");}
                public void close(){}
            },()->{},()->{});
            try(VirtualActivity<MainActivity> home=launchHome();
                VirtualActivity<ExplorerActivity> screen=home.openExplorer(key)){
                await(screen,a->photoGrid(a)!=null && a.hasWindowFocus());
                screen.onActivity(a->assertTrue(a.findViewById(R.id.pb_explorer_scope).performClick()));
                await(screen,a->{
                    RecyclerView list=photoGrid(a);
                    return list!=null && !list.hasPendingAdapterUpdates() &&
                            ((ExplorerRows)list.getAdapter()).timeline().groupSize(0)==130;
                });
                screen.onActivity(a->assertTrue(entry(a,"Set").performLongClick()));
                await(screen,a->countIs(a,1) && !photoGrid(a).hasPendingAdapterUpdates());
                screen.onActivity(a->assertTrue(photoGrid(a).findViewHolderForAdapterPosition(0).itemView.performClick()));
                await(screen,a->countIs(a,130));
                List<Entry> firstPage=index.explorerPage(key,null,true,false,BrowseOrder.MODIFIED,false,
                        0,dev.picbranch.ui.PageWindow.BLOCK);
                screen.onActivity(a->{
                    View title=photoGrid(a).findViewHolderForAdapterPosition(0).itemView;
                    assertTrue(title.isSelected());
                    assertTrue(title.getContentDescription().toString().endsWith(a.getString(R.string.pb_group_unselect)));
                    ExplorerRows adapter=(ExplorerRows)photoGrid(a).getAdapter();
                    adapter.replace(131,0,firstPage,adapter.timeline());
                });
                await(screen,a->!photoGrid(a).hasPendingAdapterUpdates() && countIs(a,130));
                screen.onActivity(a->{
                    View title=photoGrid(a).findViewHolderForAdapterPosition(0).itemView;
                    assertTrue(title.getContentDescription().toString().endsWith(a.getString(R.string.pb_group_toggle)));
                    assertTrue(title.performClick());
                });
                await(screen,a->countIs(a,0) && !photoGrid(a).hasPendingAdapterUpdates()
                        && find(a.getWindow().getDecorView(),v->v instanceof ExplorerChrome c && !c.blocksAlbumTouches())!=null);
                screen.onActivity(a->{
                    pinch(a,photoGrid(a),true);
                    assertEquals(3,display.thumbnailColumns());
                    pinch(a,photoGrid(a),false);
                    assertEquals(2,display.thumbnailColumns());
                });
                await(screen,a->photoGrid(a)!=null && !photoGrid(a).isLayoutRequested()
                        && ((androidx.recyclerview.widget.GridLayoutManager)photoGrid(a).getLayoutManager()).getSpanCount()==2
                        && countIs(a,0));
            }finally{index.clear(key);}
        }finally{
            display.setThumbnailColumns(previous);
            context.getSharedPreferences("album-presentation",Context.MODE_PRIVATE).edit()
                    .remove("order."+key).remove("desc."+key).apply();
        }
    }

    private void withSelectionGrid(Consumer<ExplorerActivity> test) throws Exception {
        Context context=instrumentation.getTargetContext();
        String key="drag-"+UUID.randomUUID();
        try(Index index=new Index(context)){
            index.scan(key,new Source(){
                public String root(){return "root";}
                public void list(String directory,Sink sink,Cancel cancel)throws IOException{
                    for(int i=0;i<60;i++)
                        sink.accept(new Entry("Sim"+i,"Sim"+i+".png","image/png",false,1,1));
                }
                public InputStream open(String id){throw new UnsupportedOperationException();}
                public void close(){}
            },()->{},()->{});
            try(VirtualActivity<MainActivity> home=launchHome();
                VirtualActivity<ExplorerActivity> screen=home.openExplorer(key)){
                await(screen,a->entry(a,"Sim")!=null && shown(a,R.id.pb_selection_start));
                screen.onActivity(a->assertTrue(a.findViewById(R.id.pb_selection_start).performClick()));
                await(screen,a->a.hasWindowFocus() && checked(entry(a,"Sim"),false)
                        && !((RecyclerView)entry(a,"Sim").getParent()).hasPendingAdapterUpdates()
                        && a.findViewById(R.id.pb_selection_count).isLaidOut()
                        && find(a.getWindow().getDecorView(),v->v instanceof ExplorerChrome c && !c.blocksAlbumTouches())!=null);
                screen.onActivity(test);
            }finally{index.clear(key);}
        }
    }

    @Test public void releaseUnderFloatingToolbarDoesNotSelectObscuredRows() throws Exception {
        withSelectionGrid(a->{
            RecyclerView grid=(RecyclerView)entry(a,"Sim").getParent();
            int cols=((androidx.recyclerview.widget.GridLayoutManager)grid.getLayoutManager()).getSpanCount();
            assertTrue(cols>=2);
            int[] stop=center(a.findViewById(R.id.pb_selection_count)),origin=new int[2];
            grid.getLocationInWindow(origin);
            int localY=stop[1]-origin[1];
            assertTrue("Toolbar must overlap the grid",localY>0 && localY<grid.getPaddingTop());
            View first=grid.findViewHolderForAdapterPosition(0).itemView;
            grid.scrollBy(0,first.getTop()-localY+12);
            View behind=grid.findChildViewUnder(stop[0]-origin[0],localY);
            assertNotNull("Expected a real tile behind the toolbar",behind);
            assertTrue(grid.getChildAdapterPosition(behind)<cols);
            View from=grid.findViewHolderForAdapterPosition(cols).itemView;
            View to=grid.findViewHolderForAdapterPosition(cols+1).itemView;
            assertTrue(to.performClick());
            dragOutside(a,from,to,stop,false);
            dragOutside(a,from,to,stop,true);
            // Android can coalesce the out-of-bounds sample and the return into one MOVE.
            long start=startDrag(a,from,to);
            int[] end=center(to);
            MotionEvent batch=MotionEvent.obtain(start,SystemClock.uptimeMillis(),MotionEvent.ACTION_MOVE,stop[0],stop[1],0);
            try{
                batch.addBatch(SystemClock.uptimeMillis(),end[0],end[1],1f,1f,0);
                assertEquals(1,batch.getHistorySize());
                a.dispatchTouchEvent(batch);
            }finally{batch.recycle();}
            assertFalse(find(from,v->v instanceof SelectionMark).isSelected());
            touch(a,start,MotionEvent.ACTION_UP,end);
            assertCount(a,1);
            assertTrue(checked(from,false) && checked(to,true));
            assertTrue(checked(behind,false));
            drag(a,from,to,false,false);
            assertCount(a,2);
            assertTrue(checked(from,true) && checked(to,true));
        });
    }

    @Test public void smallBoundaryExcursionDisarmsSelectionButAllowsVerticalScroll() throws Exception {
        withSelectionGrid(a->{
            requireDisplay();
            assertEquals("dev.picbranch.audit",a.getPackageName());
            assertEquals(displayId,a.getDisplay().getDisplayId());
            assertTrue(a.hasWindowFocus());
            RecyclerView grid=(RecyclerView)entry(a,"Sim").getParent();
            View first=grid.findViewHolderForAdapterPosition(0).itemView;
            View second=grid.findViewHolderForAdapterPosition(1).itemView;
            int[] origin=new int[2];
            grid.getLocationInWindow(origin);
            int edge=origin[1]+grid.getPaddingTop();
            int[] down={center(first)[0],edge+1},outside={down[0],edge-1};
            int[] adjacent={center(second)[0],edge+1};
            int slop=android.view.ViewConfiguration.get(a).getScaledTouchSlop();
            assertTrue(slop>2);
            assertSame(first,grid.findChildViewUnder(down[0]-origin[0],down[1]-origin[1]));
            for(int[] end:new int[][]{down,adjacent}){
                long start=SystemClock.uptimeMillis();
                touch(a,start,MotionEvent.ACTION_DOWN,down);
                touch(a,start,MotionEvent.ACTION_MOVE,outside);
                touch(a,start,MotionEvent.ACTION_MOVE,end);
                touch(a,start,MotionEvent.ACTION_UP,end);
                assertCount(a,0);
                assertTrue(checked(first,false) && checked(second,false));
            }
            int top=first.getTop();
            long start=SystemClock.uptimeMillis();
            touch(a,start,MotionEvent.ACTION_DOWN,down);
            touch(a,start,MotionEvent.ACTION_MOVE,outside);
            touch(a,start,MotionEvent.ACTION_MOVE,new int[]{down[0],edge-2*slop});
            touch(a,start,MotionEvent.ACTION_MOVE,new int[]{down[0],edge-4*slop});
            touch(a,start,MotionEvent.ACTION_CANCEL,outside);
            assertTrue("Vertical scrolling was intercepted",first.getTop()<top);
            assertCount(a,0);
        });
    }

    @Test public void explorerGridDragPreviewsThenCommitsOrCancels() throws Exception {
        withSelectionGrid(a->{
            RecyclerView grid=(RecyclerView)entry(a,"Sim").getParent();
            View first=grid.findViewHolderForAdapterPosition(0).itemView;
            View second=grid.findViewHolderForAdapterPosition(1).itemView;
            drag(a,first,second,false,true);
            assertCount(a,0);
            assertTrue(checked(first,false) && checked(second,false));
            drag(a,first,second,true,false);
            assertCount(a,1);
            assertTrue(checked(first,true) && checked(second,false));
            drag(a,second,first,false,false);
            assertCount(a,2);
            assertTrue(checked(first,true) && checked(second,true));
            drag(a,first,second,false,false);
            assertCount(a,0);
            assertTrue(checked(first,false) && checked(second,false));
        });
    }

    private View previewControl(Predicate<View> match){
        for(View root:android.view.inspector.WindowInspector.getGlobalWindowViews()){
            if(root.hasWindowFocus() && root.isShown() && root.getDisplay()!=null
                    && root.getDisplay().getDisplayId()==displayId){
                View found=find(root,match);
                if(found!=null)return found;
            }
        }
        return null;
    }

    private void photoScene(VirtualActivity<MainActivity> screen,String name){
        String language=InstrumentationRegistry.getArguments().getString("selectionLocale");
        if(language==null)return;
        SystemClock.sleep(600);
        screen.onActivity(a->{
            assertEquals(language,AppLanguage.locale().getLanguage());
            assertEquals(displayId,a.getDisplay().getDisplayId());
            assertNotNull(previewControl(v->v.isShown()&&v.hasWindowFocus()));
            Bundle status=new Bundle();
            status.putString("editorPreview",name+"-"+language);
            instrumentation.sendStatus(2,status);
        });
        SystemClock.sleep(1550);
    }
    private void verifyPreviewAndShare(VirtualActivity<MainActivity> screen,String first,String last)throws Exception{
        photoScene(screen,"selected-actions");
        screen.onActivity(a->{
            assertCount(a,2);
            assertTrue(a.hasWindowFocus());
            assertTrue(selectionAction(a,R.string.selection_preview).performClick());
        });
        await(screen,a->!a.hasWindowFocus() && previewControl(v->v instanceof android.widget.ImageView image
                && image.getDrawable()!=null && String.valueOf(v.getContentDescription()).startsWith(first))!=null);
        photoScene(screen,"selected-preview");
        screen.onActivity(a->{
            View picture=previewControl(v->v instanceof android.widget.ImageView
                    && String.valueOf(v.getContentDescription()).startsWith(first));
            android.widget.ImageView zoom=(android.widget.ImageView)picture;
            float before=zoom.getImageMatrix().mapRadius(1f);
            assertTrue(picture.performAccessibilityAction(AccessibilityNodeInfo.ACTION_CLICK,null));
            assertTrue("Preview must really zoom",zoom.getImageMatrix().mapRadius(1f)>before*1.5f);
            assertTrue(previewControl(v->v instanceof android.widget.Button b &&
                    a.getString(R.string.pb_settings_next_image).contentEquals(b.getText())).performClick());
        });
        await(screen,a->previewControl(v->v instanceof android.widget.ImageView image
                && image.getDrawable()!=null && String.valueOf(v.getContentDescription()).startsWith(last))!=null);
        screen.onActivity(a->assertTrue(previewControl(v->v instanceof android.widget.Button b &&
                a.getString(R.string.pb_action_back).contentEquals(b.getText())).performClick()));
        await(screen,a->a.hasWindowFocus() && checked(entry(a,first),true) && checked(entry(a,last),true));
        var capture=((IsolatedRunner)instrumentation).captureReaderShare();
        screen.onActivity(a->{
            assertCount(a,2);
            assertTrue(selectionAction(a,R.string.pb_reader_send).performClick());
        });
        Intent send=capture.get(8,java.util.concurrent.TimeUnit.SECONDS).getParcelableExtra(Intent.EXTRA_INTENT);
        assertEquals(Intent.ACTION_SEND_MULTIPLE,send.getAction());
        assertEquals("image/*",send.getType());
        assertEquals(Intent.FLAG_GRANT_READ_URI_PERMISSION,send.getFlags());
        ArrayList<Uri> streams=send.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
        assertEquals(2,streams.size());
        assertEquals(2,send.getClipData().getItemCount());
        for(int i=0;i<2;i++){
            Uri uri=streams.get(i);
            assertEquals(uri,send.getClipData().getItemAt(i).getUri());
            assertEquals("dev.picbranch.audit.reader.share",uri.getAuthority());
            try(InputStream input=instrumentation.getTargetContext().getContentResolver().openInputStream(uri)){
                var bmp=android.graphics.BitmapFactory.decodeStream(input);
                if(InstrumentationRegistry.getArguments().containsKey("selectionLocale")){
                    Bitmap reference=android.graphics.BitmapFactory.decodeResource(instrumentation.getTargetContext().getResources(),
                            i==0?R.drawable.pb_preview_namib:R.drawable.pb_preview_atlantic);
                    assertEquals(reference.getWidth(),bmp.getWidth());
                    assertEquals(reference.getPixel(0,0),bmp.getPixel(0,0));
                    reference.recycle();
                }else assertEquals(i==0?0xfff06835:0xff156784,bmp.getPixel(0,0));
                bmp.recycle();
            }
        }
        await(screen,a->a.hasWindowFocus() && checked(entry(a,first),true) && checked(entry(a,last),true));
    }

    @Test @SdkSuppress(minSdkVersion = 34)
    public void homePhotoFeedKeepsSearchAndOpensThePhotoAfterSelection() throws Exception {
        Context context = instrumentation.getTargetContext();
        ContentResolver resolver = context.getContentResolver();
        String demo=InstrumentationRegistry.getArguments().getString("selectionLocale");
        String language=AppLanguage.selection(context), mode=Appearance.mode(context);
        String fixture = "PicBranch-Selection-" + UUID.randomUUID().toString().substring(0, 8);
        String lake = fixture + "-lake.png", coast = fixture + "-coast.png";
        List<Uri> photos = new ArrayList<>();
        UiAutomation permissionAutomation = null;
        try {
            if(demo!=null){
                assertTrue(List.of("zh","en","es","pt","fr","ja","ru").contains(demo));
                Appearance.mode(context,"light");
                AppLanguage.set(context,demo.equals("zh")?"zh-Hans":demo);
                long deadline=SystemClock.uptimeMillis()+5000;
                while(!demo.equals(AppLanguage.locale().getLanguage()) && SystemClock.uptimeMillis()<deadline)
                    SystemClock.sleep(40);
                assertEquals(demo,AppLanguage.locale().getLanguage());
                assertEquals(Sources.LibraryAccess.NONE,App.get(context).sources().libraryAccess());
            }
            for (String name : List.of(lake, coast)) {
                ContentValues attributes = new ContentValues();
                attributes.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
                attributes.put(MediaStore.MediaColumns.MIME_TYPE, "image/png");
                attributes.put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/" + fixture + "/");
                attributes.put(MediaStore.MediaColumns.IS_PENDING, 1);
                Uri photo = resolver.insert(MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                        attributes);
                assertNotNull(photo);
                photos.add(photo);
                Bitmap sample = demo==null ? Bitmap.createBitmap(24, 18, Bitmap.Config.ARGB_8888)
                        :android.graphics.BitmapFactory.decodeResource(context.getResources(),
                                name.equals(lake)?R.drawable.pb_preview_atlantic:R.drawable.pb_preview_namib);
                if(demo==null)sample.eraseColor(name.equals(lake) ? 0xff156784 : 0xfff06835);
                try (OutputStream output = resolver.openOutputStream(photo)) {
                    assertTrue(sample.compress(Bitmap.CompressFormat.PNG, 100, output));
                } finally {
                    sample.recycle();
                }
                attributes.clear();
                attributes.put(MediaStore.MediaColumns.IS_PENDING, 0);
                assertEquals(1, resolver.update(photo, attributes, null, null));
            }
            if (App.get(context).sources().libraryAccess() == Sources.LibraryAccess.NONE) {
                permissionAutomation = instrumentation.getUiAutomation(UiAutomation.FLAG_DONT_USE_ACCESSIBILITY);
                permissionAutomation.adoptShellPermissionIdentity(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED);
            }
            App app=App.get(context);
            List<Entry> selected=app.catalog().homePage(Catalog.SYSTEM_FEED,BrowseOrder.NAME,false,0,2,fixture,null);
            assertEquals(2,selected.size());
            Entry original=selected.get(0);
            Entry changed=new Entry(original.id,"stale-"+original.name,original.mime,false,original.size,original.modified);
            assertThrows(LocalizedIOException.class,()->app.sources().prepareSelectedHomeMediaDelete(List.of(changed,selected.get(1))));
            assertNotNull(app.sources().prepareSelectedHomeMediaDelete(selected));
            for(Uri photo:photos)try(InputStream input=resolver.openInputStream(photo)){
                assertNotNull("Preparing consent preserves the original",input);
                assertTrue(input.read()>=0);
            }
            new Prefs(context).setHomeTraversal(true, true);
            if(demo!=null)new Prefs(context).setSystemTimeline(true);
            try (VirtualActivity<MainActivity> screen = launchHome()) {
                await(screen, activity -> shown(activity, R.id.pb_home_system_feed)
                        && shown(activity, R.id.pb_toolbar_search));
                screen.onActivity(activity -> {
                    assertTrue(activity.findViewById(R.id.pb_toolbar_search).performClick());
                    EditText input = activity.findViewById(R.id.pb_search_input);
                    input.setShowSoftInputOnFocus(false);
                    input.setText(fixture);
                });
                await(screen, activity -> entry(activity, lake) != null && entry(activity, coast) != null
                        && shown(activity, R.id.pb_selection_start));
                screen.onActivity(activity -> {
                    View row = entry(activity, lake);
                    assertTrue(row.performLongClick());
                    assertCount(activity, 1);
                    assertTrue(checked(row, true));
                    assertNull(selectionAction(activity,R.string.pb_selection_open_photo));
                    assertNotNull(selectionAction(activity,R.string.pb_playlist_add));
                    assertTrue(entry(activity, coast).performClick());
                    assertCount(activity, 2);
                    assertNotNull(selectionAction(activity,R.string.pb_action_delete));
                    assertNotNull(selectionAction(activity,R.string.pb_playlist_add));
                    assertNotNull(selectionAction(activity,R.string.pb_reader_mark));
                    assertNull(selectionAction(activity,R.string.pb_selection_open_photo));
                    assertTrue(row.performClick());
                    assertCount(activity, 1);
                    assertNull(selectionAction(activity,R.string.pb_selection_open_photo));
                    assertNotNull(selectionAction(activity,R.string.pb_playlist_add));
                    assertTrue(checked(row, false));
                });
                await(screen,a->a.hasWindowFocus() && checked(entry(a,lake),false) && checked(entry(a,coast),true)
                        && !((RecyclerView)a.findViewById(R.id.pb_home_system_feed)).hasPendingAdapterUpdates());
                screen.onActivity(a->{
                    View first=entry(a,lake),second=entry(a,coast);
                    drag(a,first,second,false,true);
                    assertCount(a,1);
                    assertTrue(checked(first,false) && checked(second,true));
                    RecyclerView grid=a.findViewById(R.id.pb_home_system_feed);
                    assertTrue(grid.getPaddingBottom()>0);
                    int[] dock=new int[2];
                    grid.getLocationInWindow(dock);
                    dock[0]+=grid.getWidth()/2;
                    dock[1]+=grid.getHeight()-grid.getPaddingBottom()/2;
                    dragOutside(a,first,second,dock,false);
                    dragOutside(a,first,second,dock,true);
                    drag(a,first,second,false,false);
                    assertTrue(shown(a,R.id.pb_home_system_feed));
                    assertCount(a,2);
                    assertTrue(checked(first,true) && checked(second,true));
                    assertNotNull(selectionAction(a,R.string.pb_playlist_add));
                });
                verifyPreviewAndShare(screen,coast,lake);
                screen.onActivity(a->{
                    View first=entry(a,lake),second=entry(a,coast);
                    assertTrue(first.performClick());
                    assertCount(a,1);
                    assertTrue(checked(first,false) && checked(second,true));
                });
                if(demo!=null){
                    photoScene(screen,"home-photo-selection");
                    SystemClock.sleep(600);
                    screen.onActivity(activity->{
                        assertTrue(activity.hasWindowFocus());
                        assertEquals(displayId,activity.getDisplay().getDisplayId());
                        assertCount(activity,1);
                        assertEquals(2,photos.size());
                        assertNotNull(selectionAction(activity,R.string.pb_playlist_add));
                        android.util.Log.i("PicBranchDemo","selection-ready "+demo+" display="+displayId);
                    });
                    SystemClock.sleep(1600);
                }
                screen.onActivity(activity -> {
                    activity.onBackPressed();
                });
                await(screen, activity -> {
                    EditText input = activity.findViewById(R.id.pb_search_input);
                    return input.isShown() && fixture.contentEquals(input.getText())
                            && !shown(activity, R.id.pb_selection_count) && entry(activity, lake) != null;
                });
                if(demo!=null){
                    screen.onActivity(a->assertTrue(a.findViewById(R.id.pb_search_date).performClick()));
                    await(screen,a->previewControl(v->v.getId()==android.R.id.button1)!=null);
                    photoScene(screen,"date-filter");
                    screen.onActivity(a->assertTrue(previewControl(v->v.getId()==android.R.id.button2).performClick()));
                    await(screen,Activity::hasWindowFocus);
                }
                Instrumentation.ActivityMonitor reader = instrumentation.addMonitor(GalleryActivity.class.getName(),
                        null, true);
                try {
                    screen.onActivity(activity -> assertTrue(entry(activity, lake).performClick()));
                    assertEquals("A regular tap opens the photo again", 1, reader.getHits());
                } finally {
                    instrumentation.removeMonitor(reader);
                }
            }
        } finally {
            if (permissionAutomation != null) permissionAutomation.dropShellPermissionIdentity();
            for (Uri photo : photos) resolver.delete(photo, null, null);
            if(demo!=null){
                Appearance.mode(context,mode);
                AppLanguage.set(context,language);
            }
        }
    }

    private static Entry folder(String id, String name) {
        return new Entry(id, name, "", true, 0, 0);
    }

    private static View labelled(View root, String title) {
        return find(root, v -> v instanceof TextView text && title.contentEquals(text.getText()));
    }

    private <A extends Activity> void awaitPicker(VirtualActivity<A> screen, AlertDialog dialog, Predicate<View> ready) {
        await(screen, activity -> {
            View panel = dialog.getWindow().getDecorView();
            if (!dialog.isShowing() || !panel.isAttachedToWindow()) return false;
            assertEquals("dev.picbranch.audit", panel.getContext().getPackageName());
            assertEquals(displayId, panel.getDisplay().getDisplayId());
            return panel.hasWindowFocus() && ready.test(panel);
        });
    }

    private static boolean openFolder(View root, String name) {
        ListView list = (ListView) find(root, v -> v instanceof ListView);
        if (list == null || list.isLayoutRequested()) return false;
        for (int i = 0; i < list.getChildCount(); i++) {
            View row = list.getChildAt(i);
            if (labelled(row, name) == null) continue;
            int position = list.getFirstVisiblePosition() + i;
            return list.performItemClick(row, position, list.getItemIdAtPosition(position));
        }
        return false;
    }

    @Test public void transferPickerNavigatesFiltersAndCommitsOnce() throws Exception {
        try (VirtualActivity<MainActivity> screen = launchHome()) {
            AlertDialog[] picker = new AlertDialog[1];
            List<String> targets = new ArrayList<>();
            AtomicInteger closed = new AtomicInteger();
            await(screen, Activity::hasWindowFocus);
            screen.onActivity(host -> picker[0] = ExplorerMoveDialog.show(host,
                    List.of(new ExplorerMoveDialog.Folder(null, "Atlas")), true, 2, parent -> {
                        if (parent == null) return List.of(folder("a", "Dunes"), folder("b", "Lakes"));
                        if ("b".equals(parent)) return List.of(folder("b/c", "Coast"));
                        return List.of();
                    }, parent -> parent != null, (id, label) -> targets.add(id), closed::incrementAndGet));
            AlertDialog dialog = picker[0];
            try {
                awaitPicker(screen, dialog, root -> {
                    if (labelled(root, "Lakes") == null || labelled(root, "Dunes") == null) return false;
                    assertFalse(dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled());
                    assertNotNull(labelled(root,AppLanguage.text(R.string.pb_transfer_already_here)));
                    assertNotNull(labelled(root,"Atlas").getBackground());
                    EditText search = root.findViewById(R.id.pb_search_input);
                    assertNotNull(search);
                    search.setShowSoftInputOnFocus(false);
                    search.setText("LAk");
                    return true;
                });
                awaitPicker(screen, dialog, root -> labelled(root, "Dunes") == null && openFolder(root, "Lakes"));
                awaitPicker(screen, dialog, root -> {
                    View list=find(root,v->v instanceof ListView);
                    if(list==null || labelled(list,"Coast")==null || list.isLayoutRequested())return false;
                    list.setAlpha(.7f); // Interrupt the preceding folder fade.
                    assertTrue(openFolder(root,"Coast"));
                    assertEquals(1f,list.getAlpha(),0f);
                    return true;
                });
                awaitPicker(screen, dialog, root -> {
                    if (!dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled()) return false;
                    dialog.dispatchKeyEvent(new android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN,
                            android.view.KeyEvent.KEYCODE_BACK));
                    dialog.dispatchKeyEvent(new android.view.KeyEvent(android.view.KeyEvent.ACTION_UP,
                            android.view.KeyEvent.KEYCODE_BACK));
                    return true;
                });
                awaitPicker(screen, dialog, root -> {
                    View children = find(root, v -> v instanceof ListView);
                    if (children == null || labelled(children, "Coast") == null) return false;
                    View crumb = labelled(root, "Atlas");
                    assertNotNull(crumb);
                    assertTrue(crumb.getBackground() instanceof android.graphics.drawable.RippleDrawable);
                    return crumb.performClick();
                });
                awaitPicker(screen, dialog, root -> openFolder(root, "Lakes"));
                awaitPicker(screen, dialog, root -> {
                    var commit = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
                    if (!commit.isEnabled()) return false;
                    EditText search = root.findViewById(R.id.pb_search_input);
                    search.setText("Coast");
                    assertFalse(commit.isEnabled());
                    assertNotNull(labelled(root,AppLanguage.text(R.string.pb_transfer_clear_filter)));
                    search.setText("missing");
                    assertFalse(commit.isEnabled());
                    search.setText("");
                    assertNull(labelled(root,AppLanguage.text(R.string.pb_transfer_clear_filter)));
                    assertTrue(commit.isEnabled());
                    assertEquals(AppLanguage.text(R.string.pb_selection_copy_here), commit.getText().toString());
                    assertTrue(commit.performClick());
                    commit.performClick(); // A queued second activation must not enqueue another transfer.
                    return true;
                });
                await(screen, host -> host.hasWindowFocus() && !targets.isEmpty());
                instrumentation.waitForIdleSync();
                assertEquals(List.of("b"), targets);
                assertEquals(1, closed.get());
            } finally {
                screen.onActivity(host -> dialog.dismiss());
            }
        }
    }

    @Test public void transferPickerRetriesAndCancels() throws Exception {
        try (VirtualActivity<MainActivity> screen = launchHome()) {
            AlertDialog[] picker = new AlertDialog[1];
            AtomicInteger attempts = new AtomicInteger(), submitted = new AtomicInteger(), closed = new AtomicInteger();
            await(screen, Activity::hasWindowFocus);
            screen.onActivity(host -> picker[0] = ExplorerMoveDialog.show(host,
                    List.of(new ExplorerMoveDialog.Folder(null, "Atlas"),
                            new ExplorerMoveDialog.Folder("b", "Lakes")), false, 3, parent -> {
                        if (!"b".equals(parent) || attempts.incrementAndGet() == 1) throw new IOException();
                        return List.of();
                    }, parent -> true, (id, label) -> submitted.incrementAndGet(), closed::incrementAndGet));
            AlertDialog dialog = picker[0];
            try {
                awaitPicker(screen, dialog, root -> {
                    View retry = labelled(root, AppLanguage.text(R.string.pb_explorer_retry));
                    if (retry == null) return false;
                    assertFalse(dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled());
                    return retry.performClick();
                });
                awaitPicker(screen, dialog, root -> {
                    var commit = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
                    if (!commit.isEnabled()) return false;
                    assertEquals(AppLanguage.text(R.string.pb_selection_move_here), commit.getText().toString());
                    return dialog.getButton(AlertDialog.BUTTON_NEGATIVE).performClick();
                });
                await(screen, host -> host.hasWindowFocus() && closed.get() == 1);
                assertEquals(2, attempts.get());
                assertEquals(0, submitted.get());
            } finally {
                screen.onActivity(host -> dialog.dismiss());
            }
        }
    }

    @Test public void transferPickerDistinguishesSameNamedAlbums() throws Exception {
        try (VirtualActivity<MainActivity> screen = launchHome()) {
            AlertDialog[] picker = new AlertDialog[1];
            List<String> targets = new ArrayList<>();
            await(screen, Activity::hasWindowFocus);
            screen.onActivity(host -> picker[0] = ExplorerMoveDialog.media(host, true, 2,
                    dev.picbranch.source.TransferAlbumFixture::albums, (id, label) -> targets.add(id), () -> {}));
            AlertDialog dialog = picker[0];
            try {
                awaitPicker(screen, dialog, root -> {
                    if (labelled(root, "DCIM/Camera/") == null || labelled(root, "Pictures/Camera/") == null)
                        return false;
                    assertFalse(dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled());
                    EditText search = root.findViewById(R.id.pb_search_input);
                    search.setShowSoftInputOnFocus(false);
                    return openFolder(root, "DCIM/Camera/");
                });
                awaitPicker(screen, dialog, root -> {
                    var commit = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
                    if (!commit.isEnabled()) return false;
                    ListView list=(ListView)find(root,v->v instanceof ListView);
                    if(list.isLayoutRequested())return false;
                    View selected=find(list,v->v.isActivated() && v.getTag() instanceof ExplorerMoveDialog.Folder);
                    assertTrue(checked(selected,true));
                    assertTrue(selected.getContentDescription().toString().contains("DCIM/Camera/"));
                    assertTrue(selected.getContentDescription().toString().contains("Camera"));
                    assertEquals(View.IMPORTANT_FOR_ACCESSIBILITY_NO,
                            find(selected,v->v instanceof android.widget.RadioButton).getImportantForAccessibility());
                    EditText search = root.findViewById(R.id.pb_search_input);
                    search.setText("pictures");
                    assertFalse("Filtering out the selected album must disarm submission", commit.isEnabled());
                    return true;
                });
                awaitPicker(screen, dialog, root -> labelled(root, "DCIM/Camera/") == null
                        && openFolder(root, "Pictures/Camera/"));
                awaitPicker(screen, dialog, root -> {
                    assertTrue(targets.isEmpty());
                    var commit = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
                    return commit.isEnabled() && commit.performClick();
                });
                await(screen, host -> host.hasWindowFocus() && !targets.isEmpty());
                assertEquals(List.of("Pictures/Camera/"), targets);
            } finally {
                screen.onActivity(host -> dialog.dismiss());
            }
        }
    }

    /** Optional documentation scene. The host captures only the already verified scrcpy display. */
    @Test public void transferPickerDemo() throws Exception {
        String locale = InstrumentationRegistry.getArguments().getString("transferLocale");
        Assume.assumeNotNull(locale);
        assertTrue(List.of("zh", "en", "es", "pt", "fr", "ja", "ru").contains(locale));
        Context app = instrumentation.getTargetContext();
        String language = AppLanguage.selection(app), mode = Appearance.mode(app);
        String key = "transfer-demo-" + UUID.randomUUID();
        try (Index index = new Index(app)) {
            Appearance.mode(app, "light");
            new Prefs(app).setExplorerGrid("list");
            AppLanguage.set(app, locale.equals("zh") ? "zh-Hans" : locale);
            long deadline = SystemClock.uptimeMillis() + 5000;
            while (!locale.equals(AppLanguage.locale().getLanguage()) && SystemClock.uptimeMillis() < deadline)
                SystemClock.sleep(40);
            assertEquals(locale, AppLanguage.locale().getLanguage());
            List<Entry> folders = new ArrayList<>();
            for (String country : List.of("IS", "NO", "IT", "JP", "CH", "NZ", "CA", "ES"))
                folders.add(folder(country, new java.util.Locale("", country).getDisplayCountry(AppLanguage.locale())));
            folders.sort(java.util.Comparator.comparing(item -> item.name, java.text.Collator.getInstance(AppLanguage.locale())));
            index.scan(key, new Source() {
                public String root() { return "root"; }
                public void list(String directory, Sink sink, Cancel cancel) throws IOException {
                    if (!root().equals(directory)) return;
                    for (int i = 1; i <= 14; i++) {
                        String name = String.format(java.util.Locale.ROOT, "DSC_%04d.xmp", i);
                        sink.accept(new Entry(name, name, "application/rdf+xml", false, 1048, 1767225600000L - i * 60000L));
                    }
                }
                public InputStream open(String id) { throw new UnsupportedOperationException(); }
                public void close() {}
            }, () -> {}, () -> {});
            try (VirtualActivity<MainActivity> home = launchHome();
                 VirtualActivity<ExplorerActivity> screen = home.openExplorer(key, "DCIM")) {
                await(screen, host -> host.hasWindowFocus() && entry(host, "DSC_0001.xmp") != null
                        && entry(host, "DSC_0002.xmp") != null);
                AlertDialog[] picker = new AlertDialog[1];
                screen.onActivity(host -> {
                    assertTrue(entry(host, "DSC_0001.xmp").performLongClick());
                    assertTrue(entry(host, "DSC_0002.xmp").performClick());
                    assertCount(host, 2);
                    picker[0] = ExplorerMoveDialog.show(host, List.of(new ExplorerMoveDialog.Folder(null, "DCIM"),
                            new ExplorerMoveDialog.Folder("2026", "2026")), true, 2, parent -> folders,
                            parent -> parent != null, (id, label) -> fail("Demo cannot submit"), () -> {});
                });
                AlertDialog dialog = picker[0];
                try {
                    awaitPicker(screen, dialog, root -> labelled(root, folders.get(0).name) != null
                            && dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled());
                    SystemClock.sleep(650);
                    awaitPicker(screen, dialog, root -> root.getWidth() > 0 && root.getHeight() > 0);
                    android.util.Log.i("PicBranchDemo", "transfer-ready " + locale + " display=" + displayId);
                    SystemClock.sleep(1450);
                } finally {
                    screen.onActivity(host -> dialog.dismiss());
                }
            } finally {
                index.clear(key);
            }
        } finally {
            Appearance.mode(app, mode);
            AppLanguage.set(app, language);
        }
    }

    private static View row(Activity activity, String key) {
        return find(activity.getWindow().getDecorView(), view -> key.equals(view.getTag()));
    }

    private static View selectionAction(Activity activity,int label){
        View toolbar=find(activity.getWindow().getDecorView(),view->view instanceof SelectionBar);
        if(toolbar==null)return null;
        String description=AppLanguage.text(label);
        return find(toolbar,view->view.isClickable()
                && description.contentEquals(String.valueOf(view.getContentDescription())));
    }

    private static View entry(Activity activity, String name) {
        return find(activity.getWindow().getDecorView(), view -> view.isClickable()
                && view.getContentDescription() != null && view.getContentDescription().toString().startsWith(name));
    }

    private static boolean checked(View row, boolean selected) {
        if (row == null) return false;
        AccessibilityNodeInfo info = row.createAccessibilityNodeInfo();
        return info.isCheckable() && info.isChecked() == selected;
    }

    private static void assertCount(Activity activity, int expected) {
        TextView count = activity.findViewById(R.id.pb_selection_count);
        assertTrue(count != null && count.isShown());
        String label=AppLanguage.text(R.string.pb_selection_count,expected);
        assertEquals(label,count.getContentDescription());
        assertTrue(label.contentEquals(count.getText()) || Integer.toString(expected).contentEquals(count.getText()));
    }

    private static void assertSelectionBesideSearch(Activity activity) {
        Rect selection = new Rect(), search = new Rect();
        View selectionButton = activity.findViewById(R.id.pb_selection_start);
        View searchButton = activity.findViewById(R.id.pb_toolbar_search);
        assertNotNull(selectionButton);
        assertNotNull(searchButton);
        assertTrue(selectionButton.getGlobalVisibleRect(selection));
        assertTrue(searchButton.getGlobalVisibleRect(search));
        assertEquals("The two actions share the top row", search.centerY(), selection.centerY(), 2);
        assertSame("Both actions belong to the toolbar", searchButton.getParent(), selectionButton.getParent());
        ViewGroup toolbar = (ViewGroup) searchButton.getParent();
        assertEquals("No button sits between Selection and Search",
                toolbar.indexOfChild(selectionButton) + 1, toolbar.indexOfChild(searchButton));
        assertTrue("Selection is immediately before Search", selection.right <= search.left);
    }

    private static boolean shown(Activity activity, int id) { return shown(activity.getWindow().getDecorView(), id); }

    private static boolean shown(View root, int id) {
        View found = root == null ? null : root.findViewById(id);
        return found != null && found.isShown();
    }

    private static View find(View view, Predicate<View> matches) {
        if (!view.isShown()) return null;
        if (matches.test(view)) return view;
        if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = find(group.getChildAt(i), matches);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static <A extends Activity> void await(VirtualActivity<A> screen, Predicate<A> ready) {
        AtomicBoolean result = new AtomicBoolean();
        long deadline = SystemClock.uptimeMillis() + 8_000;
        do {
            screen.onActivity(activity -> result.set(ready.test(activity)));
            if (result.get()) return;
            SystemClock.sleep(50);
        } while (SystemClock.uptimeMillis() < deadline);
        fail("Expected browsing state was not visible");
    }

    private VirtualActivity<MainActivity> launchHome() throws IOException {
        requireDisplay();
        Context context = instrumentation.getTargetContext();
        String component = new ComponentName(context, MainActivity.class).flattenToShortString();
        String command = "am start --display " + displayId + " -f 0x18000000 -n " + component;
        int flags = Build.VERSION.SDK_INT >= 31 ? UiAutomation.FLAG_DONT_USE_ACCESSIBILITY
                : UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES;
        // A shell launch binds directly to the verified display without a test-runner helper activity.
        try (var reply = new ParcelFileDescriptor.AutoCloseInputStream(
                instrumentation.getUiAutomation(flags).executeShellCommand(command))) {
            String output = DeviceUi.launchOutput(reply);
            assertTrue(output, output.contains("Starting: Intent") && !output.contains("Error")
                    && !output.contains("SecurityException"));
        }
        return resumed(MainActivity.class);
    }

    private <A extends Activity> VirtualActivity<A> resumed(Class<A> type) {
        AtomicReference<A> match = new AtomicReference<>();
        long deadline = SystemClock.uptimeMillis() + 8_000;
        do {
            instrumentation.runOnMainSync(() -> {
                for (Activity activity : ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)) {
                    if (type.isInstance(activity) && activity.getDisplay() != null
                            && activity.getDisplay().getDisplayId() == displayId) match.set(type.cast(activity));
                }
            });
            if (match.get() != null) return new VirtualActivity<>(match.get());
            SystemClock.sleep(50);
        } while (SystemClock.uptimeMillis() < deadline);
        throw new AssertionError("The target did not resume on the verified display " + displayId);
    }

    private final class VirtualActivity<A extends Activity> implements AutoCloseable {
        private final A activity;

        VirtualActivity(A activity) { this.activity = activity; }

        VirtualActivity<ExplorerActivity> openExplorer(String key) { return openExplorer(key, "Earth Atlas"); }

        VirtualActivity<ExplorerActivity> openExplorer(String key, String label) {
            onActivity(host -> {
                Intent intent = new Intent(host, ExplorerActivity.class).putExtra("key", key)
                        .putExtra("label", label);
                host.startActivity(intent, ActivityOptions.makeBasic().setLaunchDisplayId(displayId).toBundle());
            });
            return resumed(ExplorerActivity.class);
        }

        void onActivity(Consumer<A> action) {
            AtomicReference<Throwable> failure = new AtomicReference<>();
            instrumentation.runOnMainSync(() -> {
                try {
                    requireDisplay();
                    Display actual = activity.getDisplay();
                    assertNotNull("The target activity has no display", actual);
                    assertEquals("The target activity moved displays", displayId, actual.getDisplayId());
                    action.accept(activity);
                } catch (RuntimeException | Error problem) {
                    failure.set(problem);
                }
            });
            if (failure.get() instanceof RuntimeException problem) throw problem;
            if (failure.get() instanceof Error problem) throw problem;
        }

        @Override public void close() {
            instrumentation.runOnMainSync(() -> {
                if (activity instanceof MainActivity) activity.finishAndRemoveTask();
                else activity.finish();
            });
        }
    }
}
