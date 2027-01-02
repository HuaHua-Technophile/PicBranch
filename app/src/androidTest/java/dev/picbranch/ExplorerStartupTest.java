package dev.picbranch;

import static dev.picbranch.DeviceUi.find;

import android.content.ContentProvider;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.graphics.drawable.BitmapDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.provider.DocumentsContract;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inspector.WindowInspector;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.index.Index;
import dev.picbranch.core.Entry;
import dev.picbranch.core.LocalizedIOException;
import dev.picbranch.source.Sources;
import dev.picbranch.ui.UiImageFixture;
import java.io.File;
import java.io.FileNotFoundException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import org.junit.Rule;
import org.junit.Test;
import static org.junit.Assert.*;

/** Tests the real explorer with an isolated SAF provider whose expensive reads can be paused. */
@SdkSuppress(minSdkVersion=29)
public final class ExplorerStartupTest {
    private static final String TREE="root-folders", METADATA="root-metadata", SECOND="root-second", MIXED="root-mixed";
    private static final String PREVIEWS="root-previews", PICTURE_FOLDER="有后代照片的目录", EMPTY_FOLDER="空目录";
    private static final String DELETE_MENU="root-delete-menu", DELETE_FILE="可取消删除的文本.txt", DELETE_VIDEO="可取消删除的视频.mp4";
    private static final String[] FIXTURE_ROOTS={TREE,METADATA,SECOND,MIXED,PREVIEWS,DELETE_MENU};
    private static final String FIRST_FOLDER="A-首层", SLOW_FOLDER="Z-首层";
    private static final String INSIDE_FOLDER="分支内容.txt", SECOND_FILE="另一画册.txt";
    static final String MEDIA_NAME="系统相册样片.png", MEDIA_ID="content://media/external_primary/images/media/800000077";
    private static final String MIME_DIR=DocumentsContract.Document.MIME_TYPE_DIR;
    private static final String MIME_TEXT="text/plain";
    @Rule public DisplayPrefsRule displayPrefs=new DisplayPrefsRule();

    @Test public void shelfOpensDescendantPhotosAndRestoresTheChosenScope()throws Exception{
        DeviceUi.foreground();
        try(Fixture fixture=new Fixture()){
            fixture.provider.releaseSubtree.countDown();
            fixture.provider.releaseRemaining.countDown();
            Intent intent=new Intent(fixture.appContext,ExplorerActivity.class)
                    .putExtra("key",fixture.key(PREVIEWS)).putExtra(AlbumEntry.FROM_SHELF,true)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try(ActivityScenario<ExplorerActivity> screen=ActivityScenario.launch(intent)){
                Predicate<ExplorerActivity> photos=a->a.findViewById(R.id.pb_explorer_scope).isSelected()
                        && row(a,"封面样片.png")!=null && row(a,PICTURE_FOLDER)==null;
                Predicate<ExplorerActivity> folders=a->a.findViewById(R.id.pb_explorer_folder_mode).isSelected()
                        && row(a,PICTURE_FOLDER)!=null && row(a,EMPTY_FOLDER)!=null && row(a,"封面样片.png")==null;
                await(screen,"从自定义画册进入后直接显示两级子目录中的照片",photos);
                screen.recreate();
                await(screen,"重建后仍显示子目录照片",photos);
                screen.onActivity(a->assertTrue(a.findViewById(R.id.pb_explorer_folder_mode).performClick()));
                await(screen,"手动切回文件夹显示根目录",folders);
                screen.recreate();
                await(screen,"重建保留手动选择的文件夹模式",folders);
                screen.onActivity(a->assertTrue(a.findViewById(R.id.pb_explorer_scope).performClick()));
                await(screen,"再次遍历全部照片",photos);
                screen.onActivity(ExplorerActivity::onBackPressed);
                await(screen,"从手动打开的遍历页返回文件夹",folders);
            }
        }
    }

    @Test public void folderOnlyRootAppearsBeforeItsFirstSubtreeReturns()throws Exception {
        DeviceUi.foreground();
        try(Fixture fixture=new Fixture(); ActivityScenario<ExplorerActivity> screen=fixture.launch(TREE)){
            assertTrue("扫描已进入首个子目录，子树尚未返回",fixture.provider.enteredSubtree.await(5,TimeUnit.SECONDS));
            try{
                await(screen,"首层项目在子树阻塞时仍可见",a->row(a,FIRST_FOLDER)!=null || row(a,SLOW_FOLDER)!=null);
                assertEquals("首层可见不需要先获得图像索引",0,fixture.catalog.indexedCount(fixture.key(TREE)));
                assertTrue(fixture.catalog.state(fixture.key(TREE)).scanning);
            }finally{fixture.provider.releaseSubtree.countDown();}

            await(screen,"根目录两项按实际顺序显示",a->folderOrder(a));
            screen.onActivity(a->assertTrue(row(a,SLOW_FOLDER).performClick()));
            await(screen,"进入原子目录",a->row(a,INSIDE_FOLDER)!=null && row(a,FIRST_FOLDER)==null);
            screen.onActivity(ExplorerActivity::onBackPressed);
            await(screen,"返回根目录保留原有项目和顺序",ExplorerStartupTest::folderOrder);
        }
    }

    @Test public void firstPhotoIsPublishedEvenWhenAnEarlierFileWasAlreadyVisible()throws Exception{
        try(Fixture fixture=new Fixture()){
            String key=fixture.key(MIXED);
            fixture.catalog.refresh(key);
            try{
                assertTrue("目录扫描已停在后续子树",fixture.provider.enteredSubtree.await(5,TimeUnit.SECONDS));
                waitUntil(()->{
                    Catalog.State state=fixture.catalog.state(key);
                    return state!=null && state.scanning && state.count==1;
                });
                assertEquals("首图可读时无需等扫描结束",1,fixture.catalog.indexedCount(key));
            }finally{fixture.provider.releaseSubtree.countDown();}
        }
    }

    @Test public void emptyFolderKeepsItsShadowOnTheCenteredNote()throws Exception{
        DeviceUi.foreground();
        try(Fixture fixture=new Fixture()){
            fixture.provider.releaseSubtree.countDown();
            fixture.provider.releaseRemaining.countDown();
            try(ActivityScenario<ExplorerActivity> screen=fixture.launch(PREVIEWS)){
                await(screen,"空目录可以打开",a->row(a,EMPTY_FOLDER)!=null);
                screen.onActivity(a->assertTrue(row(a,EMPTY_FOLDER).performClick()));
                String message=AppLanguage.text(R.string.pb_explorer_empty_folder);
                Predicate<View> isNote=view->view.isShown() && view instanceof TextView text
                        && message.contentEquals(text.getText());
                await(screen,"空目录提示已完成布局",a->{
                    View note=find(a.getWindow().getDecorView(),isNote);
                    return note!=null && note.getHeight()>0;
                });
                screen.onActivity(a->{
                    View note=find(a.getWindow().getDecorView(),isNote);
                    assertNotNull(note.getBackground());
                    assertEquals(note.getResources().getDisplayMetrics().density,note.getElevation(),0f);
                    assertTrue(note.getHeight()<((View)note.getParent()).getHeight());
                    View selection=a.findViewById(R.id.pb_selection_start);
                    assertTrue(selection.isShown());
                    assertFalse(selection.isEnabled());
                    assertEquals(.45f,selection.getAlpha(),.01f);
                });
            }
        }
    }

    @Test public void coldFolderRowsGainTheirDescendantCoverBeforeScanningCompletes()throws Exception{
        DeviceUi.foreground();
        try(Fixture fixture=new Fixture()){
            String key=fixture.key(PREVIEWS);
            UiImageFixture.install(fixture.appContext,key,
                    new AtomicReference<>(UiImageFixture.png(0xff307761,64,64)));
            try(ActivityScenario<ExplorerActivity> screen=fixture.launch(PREVIEWS)){
                assertTrue(fixture.provider.enteredSubtree.await(5,TimeUnit.SECONDS));
                await(screen,"首层目录先出现，缩略图暂用占位图标",a->row(a,PICTURE_FOLDER)!=null
                        && row(a,EMPTY_FOLDER)!=null && !photoPreview(row(a,PICTURE_FOLDER)));
                fixture.provider.releaseSubtree.countDown();
                assertTrue(fixture.provider.enteredRemaining.await(5,TimeUnit.SECONDS));
                await(screen,"扫描未完成时，网格目录行更新为后代照片",a->photoPreview(row(a,PICTURE_FOLDER)));
                assertTrue(fixture.catalog.state(key).scanning);
                screen.onActivity(a->{
                    assertFalse(photoPreview(row(a,EMPTY_FOLDER)));
                    assertTrue(a.findViewById(R.id.pb_explorer_list_mode).performClick());
                });
                await(screen,"切到详情后保留目录预览和空目录占位",a->a.findViewById(R.id.pb_explorer_list_mode).isSelected()
                        && photoPreview(row(a,PICTURE_FOLDER)) && row(a,EMPTY_FOLDER)!=null && !photoPreview(row(a,EMPTY_FOLDER)));
                screen.onActivity(a->assertTrue(row(a,PICTURE_FOLDER).performClick()));
                await(screen,"主图仍然是目录入口",a->row(a,"更深处")!=null && row(a,PICTURE_FOLDER)==null);
                screen.onActivity(ExplorerActivity::onBackPressed);
                await(screen,"返回仍显示原目录的已索引照片",a->photoPreview(row(a,PICTURE_FOLDER)));
            }finally{
                fixture.provider.releaseSubtree.countDown();
                fixture.provider.releaseRemaining.countDown();
            }
        }
    }

    @Test public void readOnlyTreeKeepsPlaybackAndDetailsWithoutFileMutations()throws Exception{
        DeviceUi.foreground();
        try(Fixture fixture=new Fixture(); ActivityScenario<ExplorerActivity> screen=fixture.launch(DELETE_MENU)){
            await(screen,"只读测试项已加载",a->row(a,DELETE_VIDEO)!=null && row(a,DELETE_FILE)!=null);
            screen.onActivity(a->assertTrue(row(a,DELETE_VIDEO).performLongClick()));
            await(screen,"只读视频可查看详情和播放",a->toolbarAction(a,R.string.pb_explorer_file_details)!=null
                    && toolbarAction(a,R.string.pb_explorer_play_video)!=null);
            screen.onActivity(a->{
                assertNull(toolbarAction(a,R.string.pb_action_delete));
                assertNull(toolbarAction(a,R.string.pb_explorer_rename_file));
                assertTrue(row(a,DELETE_FILE).performClick());
                assertEquals(AppLanguage.text(R.string.pb_selection_count,2),
                        ((TextView)a.findViewById(R.id.pb_selection_count)).getText().toString());
                assertNull(toolbarAction(a,R.string.pb_action_delete));
                assertNull(toolbarAction(a,R.string.pb_selection_rename_batch));
                assertNull(toolbarAction(a,R.string.pb_selection_move));
                assertNull(toolbarAction(a,R.string.pb_selection_copy));
            });
        }
    }

    // Simulate a grant revoked after the menu was offered. The provider remains read-only.
    private static void offerWriteActions(ActivityScenario<ExplorerActivity> screen)throws Exception{
        Field writable=ExplorerActivity.class.getDeclaredField("writable");
        writable.setAccessible(true);
        screen.onActivity(a->{
            try{writable.setBoolean(a,true);}
            catch(IllegalAccessException e){throw new AssertionError(e);}
        });
    }

    @Test public void confirmedDeleteKeepsOtherFoldersUsableAndClearsPendingStateOnFailure()throws Exception{
        DeviceUi.foreground();
        try(Fixture fixture=new Fixture(); ActivityScenario<ExplorerActivity> screen=fixture.launch(TREE)){
            offerWriteActions(screen);
            fixture.provider.releaseSubtree.countDown();
            await(screen,"隔离的两个目录可见",a->folderOrder(a));
            openDeleteConfirmation(screen,SLOW_FOLDER,R.string.pb_explorer_delete_folder_title);
            screen.onActivity(a->assertTrue(dialogAction(R.string.pb_explorer_delete_folder_title,android.R.id.button2).performClick()));
            await(screen,"取消危险确认不进入删除状态",a->row(a,SLOW_FOLDER)!=null && row(a,SLOW_FOLDER).isEnabled()
                    && !a.findViewById(R.id.pb_explorer_delete_progress).isShown());
            // Cancel keeps the current selection. Leave it before the second long press.
            screen.onActivity(a->{
                assertTrue(row(a,SLOW_FOLDER).createAccessibilityNodeInfo().isChecked());
                assertTrue(a.findViewById(R.id.pb_selection_exit).performClick());
            });

            Field executorField=ExplorerMutation.class.getDeclaredField("WORKER");
            executorField.setAccessible(true);
            Executor worker=(Executor)executorField.get(null);
            CountDownLatch entered=new CountDownLatch(1), release=new CountDownLatch(1);
            worker.execute(()->FixtureProvider.hold(entered,release));
            try{
                assertTrue("工作线程闸门已关闭",entered.await(5,TimeUnit.SECONDS));
                openDeleteConfirmation(screen,SLOW_FOLDER,R.string.pb_explorer_delete_folder_title);
                screen.onActivity(a->assertTrue(dialogAction(R.string.pb_explorer_delete_folder_title,android.R.id.button1).performClick()));
                await(screen,"工作线程尚未执行删除，目标已有非模态反馈",a->deletionShown(a,R.string.pb_explorer_deleting_item,SLOW_FOLDER)
                        && deletionPending(a,SLOW_FOLDER) && !a.findViewById(R.id.pb_selection_count).isShown());
                screen.onActivity(a->assertTrue(row(a,FIRST_FOLDER).performClick()));
                await(screen,"删除等待期间可进入另一个文件夹",a->currentFolder(a,FIRST_FOLDER)
                        && deletionShown(a,R.string.pb_explorer_deleting_item,SLOW_FOLDER));
                screen.recreate();
                await(screen,"重建保留正在删除状态和当前目录",a->currentFolder(a,FIRST_FOLDER)
                        && deletionShown(a,R.string.pb_explorer_deleting_item,SLOW_FOLDER));
                screen.onActivity(ExplorerActivity::onBackPressed);
                await(screen,"返回父目录后目标仍不可再次操作",a->deletionPending(a,SLOW_FOLDER));
                release.countDown();
                await(screen,"测试树无持久写权限，失败后目标恢复且未宣称删除",a->{
                    View target=row(a,SLOW_FOLDER);
                    var feedback=(TextView)a.findViewById(R.id.pb_explorer_delete_feedback);
                    return target!=null && target.isEnabled() && target.getAlpha()==1f
                            && !a.findViewById(R.id.pb_explorer_delete_progress).isShown()
                            && feedback.isShown() && !deletionShown(a,R.string.pb_explorer_deleted_item,SLOW_FOLDER);
                });
                assertEquals(2,fixture.catalog.explorerCount(fixture.key(TREE),null,false,false,""));
            }finally{
                release.countDown();
                CountDownLatch drained=new CountDownLatch(1);
                worker.execute(drained::countDown);
                assertTrue("自有测试操作已结束",drained.await(5,TimeUnit.SECONDS));
            }
        }
    }

    @Test public void committedDirectoryDeleteHidesTheOldRowAndKeepsItsSibling()throws Exception{
        DeviceUi.foreground();
        try(Fixture fixture=new Fixture(); ActivityScenario<ExplorerActivity> screen=fixture.launch(TREE)){
            fixture.provider.releaseSubtree.countDown();
            String key=fixture.key(TREE);
            await(screen,"读取可控制的隔离索引",a->{
                var status=fixture.catalog.state(key);
                return status!=null && status.complete && folderOrder(a);
            });
            fixture.index.removeDirectory(key,"slow");
            var receive=ExplorerActivity.class.getDeclaredMethod("mutationFinished",ExplorerMutation.Result.class);
            receive.setAccessible(true);
            screen.onActivity(a->{
                View old=row(a,SLOW_FOLDER);
                assertNotNull(old);
                Entry entry=new Entry("slow",SLOW_FOLDER,MIME_DIR,true,0,1);
                try{receive.invoke(a,new ExplorerMutation.Result(entry,null,null,null,entry,null));}
                catch(ReflectiveOperationException failure){throw new AssertionError(failure);}
                assertEquals("确认提交后立即隐藏旧行",0f,old.getAlpha(),0f);
                assertNotNull(row(a,FIRST_FOLDER));
                assertTrue(deletionShown(a,R.string.pb_explorer_deleted_item,SLOW_FOLDER));
            });
            await(screen,"新索引直接替换删除前的列表",a->row(a,SLOW_FOLDER)==null && row(a,FIRST_FOLDER)!=null
                    && deletionShown(a,R.string.pb_explorer_deleted_item,SLOW_FOLDER));
        }
    }

    @Test public void customFileAndVideoSelectionShowsActionsAndRequiresDeletionConfirmation()throws Exception{
        DeviceUi.foreground();
        try(Fixture fixture=new Fixture(); ActivityScenario<ExplorerActivity> screen=fixture.launch(DELETE_MENU)){
            offerWriteActions(screen);
            await(screen,"文本与视频测试项已加载",a->row(a,DELETE_FILE)!=null && row(a,DELETE_VIDEO)!=null);
            String[] names={DELETE_FILE,DELETE_VIDEO};
            int[] titles={R.string.pb_explorer_delete_file_title,R.string.pb_explorer_delete_video_title};
            for(int i=0;i<names.length;i++){
                String name=names[i];int title=titles[i];
                openDeleteConfirmation(screen,name,title);
                screen.onActivity(a->assertTrue(dialogAction(title,android.R.id.button2).performClick()));
                await(screen,"取消确认保留该项",a->row(a,name)!=null && row(a,name).isEnabled()
                        && !a.findViewById(R.id.pb_explorer_delete_progress).isShown());
                screen.onActivity(a->assertTrue(a.findViewById(R.id.pb_selection_exit).performClick()));
            }
        }
    }

    private static void openDeleteConfirmation(ActivityScenario<ExplorerActivity> screen,String name,int title){
        screen.onActivity(a->{
            View entry=row(a,name);
            assertNotNull(entry);
            assertTrue(entry.performLongClick());
        });
        await(screen,"当前选择的顶栏显示操作",a->toolbarAction(a,R.string.pb_explorer_file_details)!=null
                && (title!=R.string.pb_explorer_delete_video_title || toolbarAction(a,R.string.pb_explorer_play_video)!=null)
                && toolbarAction(a,R.string.pb_action_delete)!=null);
        screen.onActivity(a->assertTrue(toolbarAction(a,R.string.pb_action_delete).performClick()));
        await(screen,"已打开该项目的危险确认",a->dialogAction(title,android.R.id.button1)!=null);
    }

    private static View toolbarAction(ExplorerActivity activity,int resource){
        String label=AppLanguage.text(resource);
        return find(activity.getWindow().getDecorView(),
                view->view.isShown() && view.isClickable() && label.contentEquals(String.valueOf(view.getContentDescription())));
    }

    @Test public void batchDeleteRequiresConfirmationAndKeepsSelectionOnCancel()throws Exception{
        DeviceUi.foreground();
        try(Fixture fixture=new Fixture(); ActivityScenario<ExplorerActivity> screen=fixture.launch(DELETE_MENU)){
            offerWriteActions(screen);
            await(screen,"文本与视频测试项已加载",a->row(a,DELETE_FILE)!=null && row(a,DELETE_VIDEO)!=null);
            screen.onActivity(a->{
                assertTrue(row(a,DELETE_FILE).performLongClick());
                assertTrue(row(a,DELETE_VIDEO).performClick());
                assertNull(toolbarAction(a,R.string.pb_explorer_file_details));
                assertNull(toolbarAction(a,R.string.pb_explorer_play_video));
                assertTrue(toolbarAction(a,R.string.pb_action_delete).performClick());
            });
            String title=AppLanguage.text(R.string.pb_selection_delete_title,2);
            await(screen,"已打开两项删除确认",a->dialogAction(title,android.R.id.button2)!=null);
            screen.onActivity(a->assertTrue(dialogAction(title,android.R.id.button2).performClick()));
            await(screen,"取消后保留两项条目",a->row(a,DELETE_FILE)!=null && row(a,DELETE_VIDEO)!=null
                    && toolbarAction(a,R.string.pb_action_delete)!=null);
            screen.onActivity(a->{
                TextView count=a.findViewById(R.id.pb_selection_count);
                assertEquals(AppLanguage.text(R.string.pb_selection_count,2),count.getText().toString());
            });
        }
    }

    private static View dialogAction(int title,int action){
        return dialogAction(AppLanguage.text(title),action);
    }

    private static View dialogAction(String label,int action){
        for(View root:WindowInspector.getGlobalWindowViews()){
            if(find(root,v->v instanceof TextView text && v.isShown() && label.contentEquals(text.getText()))==null)continue;
            View button=root.findViewById(action);
            if(button!=null && button.isShown())return button;
        }
        return null;
    }

    private static boolean deletionShown(ExplorerActivity activity,int resource,String name){
        var feedback=(TextView)activity.findViewById(R.id.pb_explorer_delete_feedback);
        return feedback!=null && feedback.isShown() && AppLanguage.text(resource,name).contentEquals(feedback.getText());
    }

    private static boolean deletionPending(ExplorerActivity activity,String name){
        View target=row(activity,name);
        return target!=null && !target.isEnabled() && target.getAlpha()>0f && target.getAlpha()<1f
                && activity.findViewById(R.id.pb_explorer_delete_progress).isShown();
    }

    private static boolean currentFolder(ExplorerActivity activity,String name){
        String label=AppLanguage.text(R.string.pb_explorer_path_here,name);
        return find(activity.getWindow().getDecorView(),v->v.isShown() && label.contentEquals(String.valueOf(v.getContentDescription())))!=null;
    }

    @Test public void singleRenameChecksTheFileTableBeforeRequestingWriteAccess()throws Exception{
        try(Fixture fixture=new Fixture()){
            String key=fixture.key(DELETE_MENU);
            fixture.catalog.refresh(key);
            waitUntil(()->fixture.index.containsFile(key,"deletable.mp4") && fixture.index.containsFile(key,"deletable.txt"));
            for(Entry file:java.util.List.of(new Entry("deletable.mp4",DELETE_VIDEO,"video/mp4",false,512,2),
                    new Entry("deletable.txt",DELETE_FILE,MIME_TEXT,false,10,1))){
                assertTrue(fixture.index.containsFile(key,file.id));
                assertFalse(fixture.index.contains(key,file.id,false));
                var blocked=assertThrows(LocalizedIOException.class,()->fixture.catalog.renameIndexed(key,file,"new-"+file.name));
                assertTrue("expected read-only provider, got "+blocked.resource(),
                        blocked.resource()==R.string.pb_source_folder_readonly || blocked.resource()==R.string.pb_source_rename_permissions);
                assertTrue(fixture.index.containsFile(key,file.id));
            }
            Entry missing=new Entry("missing.txt","missing.txt",MIME_TEXT,false,10,1);
            assertEquals(R.string.pb_source_item_gone,assertThrows(LocalizedIOException.class,
                    ()->fixture.catalog.renameIndexed(key,missing,"new.txt")).resource());
        }
    }

    @Test public void pixelSearchWaitsForMetadataBeforeReportingNoMatches()throws Exception{
        DeviceUi.foreground();
        try(Fixture fixture=new Fixture();var screen=fixture.launch(METADATA)){
            assertTrue(fixture.provider.enteredMetadata.await(5,TimeUnit.SECONDS));
            try{
                screen.onActivity(a->{
                    EditText input=a.findViewById(R.id.pb_search_input);
                    input.setShowSoftInputOnFocus(false);
                    assertTrue(a.findViewById(R.id.pb_toolbar_search).performClick());
                    ((TopSearch)input.getParent()).open("",dev.picbranch.core.PhotoSearch.withPixels("",
                            new dev.picbranch.core.PhotoSearch.Pixels(1080,1080,0,0)),false);
                });
                Field resolved=ExplorerActivity.class.getDeclaredField("resolved");
                resolved.setAccessible(true);
                await(screen,"pixel query finished",a->{
                    try{return resolved.getBoolean(a);}
                    catch(IllegalAccessException error){throw new AssertionError(error);}
                });
                screen.onActivity(a->{
                    Catalog.State state=fixture.catalog.state(fixture.key(METADATA));
                    assertTrue(state.complete && state.capturePending);
                    assertTrue("premature empty result",hasMessage(a,R.string.pb_explorer_searching));
                });
            }finally{fixture.provider.releaseMetadata.countDown();}
            await(screen,"completed empty result",a->hasMessage(a,R.string.pb_explorer_no_results));
        }
    }

    private static boolean hasMessage(ExplorerActivity a,int label){
        return find(a.getWindow().getDecorView(),v->v.isShown() && v instanceof TextView text
                && AppLanguage.text(label).contentEquals(text.getText()))!=null;
    }

    @Test public void anotherAlbumOpensWhileExifProviderHasNotReturned()throws Exception {
        DeviceUi.foreground();
        try(Fixture fixture=new Fixture()){
            fixture.catalog.refresh(fixture.key(METADATA));
            assertTrue("前一来源的 EXIF 读取已经进入文件提供方",
                    fixture.provider.enteredMetadata.await(5,TimeUnit.SECONDS));
            try(ActivityScenario<ExplorerActivity> screen=fixture.launch(SECOND)){
                await(screen,"后续本地画册获得自己的首项",a->row(a,SECOND_FILE)!=null);
                assertEquals("等待中的 EXIF 未靠测试提前放行",1,fixture.provider.releaseMetadata.getCount());
            }finally{fixture.provider.releaseMetadata.countDown();}
        }
    }

    @Test public void directorySearchRetriesInPlaceAfterIndexBecomesReadable()throws Exception{
        DeviceUi.foreground();
        try(Fixture fixture=new Fixture()){
            fixture.provider.releaseSubtree.countDown();
            try(ActivityScenario<ExplorerActivity> screen=fixture.launch(TREE)){
                await(screen,"来源扫描完成",a->{
                    Catalog.State state=fixture.catalog.state(fixture.key(TREE));
                    return state!=null && !state.scanning && state.complete && row(a,SLOW_FOLDER)!=null;
                });
                screen.onActivity(a->assertTrue(row(a,SLOW_FOLDER).performClick()));
                await(screen,"子目录已可看",a->row(a,INSIDE_FOLDER)!=null);
                // The fixture owns a disposable database. Temporarily hide its file table
                // so the ordinary async query produces a real read failure.
                var database=fixture.index.getWritableDatabase();
                database.execSQL("ALTER TABLE files RENAME TO files_retry_fixture");
                try{
                    screen.onActivity(a->{
                        View search=find(a.getWindow().getDecorView(),v->v.isShown()&&"搜索".equals(v.getContentDescription()));
                        assertNotNull(search);
                        assertTrue(search.performClick());
                        submit(a,"分支");
                    });
                    await(screen,"搜索态直接显示重试入口",a->{View retry=retry(a);return retry!=null&&retry.isEnabled();});
                }finally{
                    database.execSQL("ALTER TABLE files_retry_fixture RENAME TO files");
                }
                screen.onActivity(a->assertTrue(retry(a).performClick()));
                await(screen,"原子目录与搜索词就地恢复结果",a->{
                    EditText editor=a.findViewById(R.id.pb_search_input);
                    return editor.isShown()&&"分支".contentEquals(editor.getText())&&row(a,INSIDE_FOLDER)!=null&&retry(a)==null;
                });
                screen.onActivity(a->submit(a,"无匹配测试词"));
                await(screen,"普通无结果不提供错误重试",a->retry(a)==null&&find(a.getWindow().getDecorView(),v->v.isShown()&&
                        v instanceof TextView text&&"没有匹配的项目".contentEquals(text.getText()))!=null);
            }
        }
    }

    @Test public void systemAlbumDropsStaleRowsOnFailureAndRetriesItsOriginalSearch()throws Exception{
        DeviceUi.foreground();
        try(Fixture fixture=new Fixture(true); ActivityScenario<ExplorerActivity> screen=fixture.launchMedia()){
            await(screen,"模拟系统相册可见",a->row(a,MEDIA_NAME)!=null);
            screen.onActivity(a->{
                View search=find(a.getWindow().getDecorView(),v->v.isShown()&&"搜索".equals(v.getContentDescription()));
                assertNotNull(search);assertTrue(search.performClick());submit(a,"样片");
            });
            await(screen,"当前系统相册搜索可见",a->row(a,MEDIA_NAME)!=null);
            fixture.provider.mediaUnavailable=true;
            fixture.catalog.refresh(fixture.mediaKey());
            await(screen,"内容提供方失败后撤下可能已撤权的旧行",a->row(a,MEDIA_NAME)==null&&retry(a)!=null&&retry(a).isEnabled());

            fixture.provider.mediaGranted=false;
            var order=dev.picbranch.core.BrowseOrder.NAME;
            assertThrows(java.io.UncheckedIOException.class,()->fixture.catalog.explorerCount(fixture.mediaKey(),null,true,false,"样片"));
            assertThrows(java.io.UncheckedIOException.class,()->fixture.catalog.explorerPosition(fixture.mediaKey(),null,true,false,
                    order,false,MEDIA_ID,false,"样片"));
            CancellationSignal canceled=new CancellationSignal();canceled.cancel();
            assertThrows(android.os.OperationCanceledException.class,()->fixture.catalog.explorerPage(fixture.mediaKey(),null,true,
                    false,order,false,0,64,"样片",canceled));

            await(screen,"失败重试入口可用",a->{
                View action=retry(a);
                if(action==null || !action.isEnabled())return false;
                fixture.provider.mediaGranted=true;fixture.provider.mediaUnavailable=false;
                return action.performClick();
            });
            await(screen,"恢复后原搜索就地显示结果",a->retry(a)==null&&row(a,MEDIA_NAME)!=null&&
                    fixture.catalog.state(fixture.mediaKey()).complete &&
                    "样片".contentEquals(((EditText)a.findViewById(R.id.pb_search_input)).getText()));
            screen.onActivity(a->submit(a,"无匹配测试词"));
            await(screen,"正常无匹配不出现重试",a->retry(a)==null&&find(a.getWindow().getDecorView(),v->v.isShown()&&
                    v instanceof TextView text&&"没有匹配的项目".contentEquals(text.getText()))!=null);
        }
    }

    private static void submit(ExplorerActivity activity,String query){
        EditText editor=activity.findViewById(R.id.pb_search_input);
        editor.setText(query);
        editor.onEditorAction(EditorInfo.IME_ACTION_SEARCH);
    }

    private static View retry(ExplorerActivity activity){
        return find(activity.getWindow().getDecorView(),v->v.isShown()&&v instanceof Button button&&
                "目录读取失败 · 点按重试".contentEquals(button.getText()));
    }

    private static boolean folderOrder(ExplorerActivity activity){
        View first=row(activity,FIRST_FOLDER),second=row(activity,SLOW_FOLDER);
        RecyclerView list=(RecyclerView)find(activity.getWindow().getDecorView(),v->v instanceof RecyclerView && v.isShown());
        return list!=null && list.getAdapter().getItemCount()==2 && first!=null && second!=null
                && list.getChildAdapterPosition(first)==0 && list.getChildAdapterPosition(second)==1;
    }

    private static View row(ExplorerActivity activity,String name){
        return find(activity.getWindow().getDecorView(),view->view.isShown()
                && String.valueOf(view.getContentDescription()).startsWith(name+AppLanguage.text(R.string.pb_explorer_accessibility_separator)));
    }

    private static boolean photoPreview(View row){
        return row!=null && find(row,view->view.isShown() && view instanceof ImageView image
                && image.getDrawable() instanceof BitmapDrawable)!=null;
    }


    private static void await(ActivityScenario<ExplorerActivity> screen,String message,Predicate<ExplorerActivity> ready){
        boolean[] done={false};
        waitUntil(()->{
            screen.onActivity(a->done[0]=ready.test(a));
            return done[0];
        });
        assertTrue(message,done[0]);
    }

    private static void waitUntil(BooleanSupplier done){
        long end=SystemClock.uptimeMillis()+5000;
        while(SystemClock.uptimeMillis()<end && !done.getAsBoolean())SystemClock.sleep(25);
    }

    static final class Fixture implements AutoCloseable {
        final Context appContext=InstrumentationRegistry.getInstrumentation().getTargetContext();
        final App app=App.get(appContext);
        final String namespace="explorer-startup-"+UUID.randomUUID();
        final FixtureProvider provider=new FixtureProvider();
        final Field catalogField=App.class.getDeclaredField("catalog");
        final Catalog original=app.catalog();
        final Catalog catalog;
        final Index index;

        Fixture()throws ReflectiveOperationException{this(false);}

        Fixture(boolean media)throws ReflectiveOperationException{
            String authority=media?"media":appContext.getPackageName()+".startupfixture";
            ProviderInfo info=new ProviderInfo();info.authority=authority;
            provider.attachInfo(appContext,info);
            ContentResolver resolver=ContentResolver.wrap(provider);
            Context scoped=new ContextWrapper(appContext){
                @Override public Context getApplicationContext(){return this;}
                @Override public ContentResolver getContentResolver(){return resolver;}
                @Override public int checkSelfPermission(String permission){
                    return media?(provider.mediaGranted?PackageManager.PERMISSION_GRANTED:PackageManager.PERMISSION_DENIED):
                            super.checkSelfPermission(permission);
                }
                @Override public SharedPreferences getSharedPreferences(String name,int mode){
                    return super.getSharedPreferences(namespace+"-"+name,mode);
                }
                @Override public File getDatabasePath(String name){
                    return super.getDatabasePath(namespace+"-"+name);
                }
            };
            SharedPreferences.Editor stored=scoped.getSharedPreferences("picture-sources",Context.MODE_PRIVATE).edit();
            for(String root:FIXTURE_ROOTS)
                stored.putString(key(root),DocumentsContract.buildTreeDocumentUri(authority,root).toString());
            assertTrue(stored.commit());
            index=new Index(scoped);
            catalog=new Catalog(new Sources(scoped),index,()->1,app.epochs(),new ReadingProgress(scoped),app.history(),new Prefs(scoped),PlaylistStore.get(app));
            catalogField.setAccessible(true);
            replaceCatalog(catalog);
        }

        String key(String root){return "local."+namespace+"-"+root;}
        String mediaKey(){
            String bucket="external_primary"+'\0'+"44"+'\0'+"Pictures/"+namespace+"/";
            return "media."+Base64.getUrlEncoder().withoutPadding().encodeToString(bucket.getBytes(StandardCharsets.UTF_8));
        }
        void setMediaLookupUnavailable(boolean unavailable){provider.mediaLookupUnavailable=unavailable;}
        void setMediaUnavailable(boolean unavailable){provider.mediaUnavailable=unavailable;}
        void setMediaLookupMissing(boolean missing){provider.mediaLookupMissing=missing;}

        ActivityScenario<ExplorerActivity> launchMedia(){return launchKey(mediaKey());}
        ActivityScenario<ExplorerActivity> launch(String root){return launchKey(key(root));}

        private ActivityScenario<ExplorerActivity> launchKey(String source){
            Intent intent=new Intent(appContext,ExplorerActivity.class).putExtra("key",source)
                    .putExtra("label","资源管理器冷开样片").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            return ActivityScenario.launch(intent);
        }

        private void replaceCatalog(Catalog value){
            InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{
                try{catalogField.set(app,value);}
                catch(IllegalAccessException failure){throw new AssertionError(failure);}
            });
        }

        @Override public void close(){
            catalog.cancel(mediaKey());
            for(String source:FIXTURE_ROOTS)catalog.cancel(key(source));
            provider.releaseSubtree.countDown();
            provider.releaseRemaining.countDown();
            provider.releaseMetadata.countDown();
            waitUntil(()->{
                for(String source:FIXTURE_ROOTS){
                    Catalog.State state=catalog.state(key(source));
                    if(state!=null && state.scanning)return false;
                }
                return true;
            });
            replaceCatalog(original);
            index.close();
            appContext.deleteDatabase(namespace+"-picbranch-index.db");
            appContext.deleteSharedPreferences(namespace+"-picture-sources");
        }
    }

    private static final class FixtureProvider extends ContentProvider {
        final CountDownLatch enteredSubtree=new CountDownLatch(1), releaseSubtree=new CountDownLatch(1);
        final CountDownLatch enteredRemaining=new CountDownLatch(1), releaseRemaining=new CountDownLatch(1);
        final CountDownLatch enteredMetadata=new CountDownLatch(1), releaseMetadata=new CountDownLatch(1);
        volatile boolean mediaGranted=true,mediaUnavailable,mediaLookupUnavailable,mediaLookupMissing;

        @Override public boolean onCreate(){return true;}

        @Override public Cursor query(Uri uri,String[] projection,Bundle args,CancellationSignal cancel){
            if(!"media".equals(uri.getAuthority()))return super.query(uri,projection,args,cancel);
            if(cancel!=null)cancel.throwIfCanceled();
            String selection=args.getString(ContentResolver.QUERY_ARG_SQL_SELECTION,"");
            boolean lookup=selection.contains("_id=?");
            if(mediaUnavailable || lookup && mediaLookupUnavailable)return null;
            MatrixCursor rows=new MatrixCursor(projection);
            if(lookup && mediaLookupMissing || selection.contains("_id>?"))return rows;
            String[] criteria=args.getStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS);
            if(criteria!=null)for(String criterion:criteria)if(criterion.contains("无匹配测试词"))return rows;
            MatrixCursor.RowBuilder row=rows.newRow();
            for(String column:projection)row.add(switch(column){
                case "_id" -> 800000077L;
                case "_display_name" -> MEDIA_NAME;
                case "mime_type" -> "image/png";
                default -> 1L;
            });
            return rows;
        }

        @Override public Cursor query(Uri uri,String[] projection,String selection,String[] args,String order){
            MatrixCursor result=new MatrixCursor(projection);
            String document=DocumentsContract.getDocumentId(uri);
            switch(document){
                case TREE -> {
                    add(result,"slow",SLOW_FOLDER,MIME_DIR,0,1);
                    add(result,"quick",FIRST_FOLDER,MIME_DIR,0,2);
                }
                case MIXED -> {
                    add(result,"ordinary.txt","先读到的文档.txt",MIME_TEXT,10,1);
                    add(result,"first.png","首张照片.png","image/png",1024,2);
                    add(result,"slow",SLOW_FOLDER,MIME_DIR,0,3);
                }
                case PREVIEWS -> {
                    add(result,"preview-opaque",PICTURE_FOLDER,MIME_DIR,0,1);
                    add(result,"preview-empty",EMPTY_FOLDER,MIME_DIR,0,1);
                }
                case "preview-opaque" -> add(result,"depth-native-id","更深处",MIME_DIR,0,2);
                case "depth-native-id" -> {
                    hold(enteredSubtree,releaseSubtree);
                    add(result,"opaque-image-id","封面样片.png","image/png",64,3);
                    add(result,"scan-tail","等待列表结束",MIME_DIR,0,3);
                }
                case "scan-tail" -> hold(enteredRemaining,releaseRemaining);
                case "slow" -> {
                    hold(enteredSubtree,releaseSubtree);
                    add(result,"branch.txt",INSIDE_FOLDER,MIME_TEXT,10,3);
                }
                case METADATA -> add(result,"blocked.jpg","拍摄时间样片.jpg","image/jpeg",1024,2);
                case SECOND -> add(result,"other.txt",SECOND_FILE,MIME_TEXT,10,3);
                case DELETE_MENU -> {
                    add(result,"deletable.txt",DELETE_FILE,MIME_TEXT,10,1);
                    add(result,"deletable.mp4",DELETE_VIDEO,"video/mp4",512,2);
                }
                default -> { }
            }
            return result;
        }

        private static void add(MatrixCursor cursor,String id,String name,String mime,long bytes,long modified){
            MatrixCursor.RowBuilder row=cursor.newRow();
            for(String column:cursor.getColumnNames())row.add(switch(column){
                case DocumentsContract.Document.COLUMN_DOCUMENT_ID -> id;
                case DocumentsContract.Document.COLUMN_DISPLAY_NAME -> name;
                case DocumentsContract.Document.COLUMN_MIME_TYPE -> mime;
                case DocumentsContract.Document.COLUMN_SIZE -> bytes;
                case DocumentsContract.Document.COLUMN_LAST_MODIFIED -> modified;
                default -> null;
            });
        }

        @Override public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
            if("media".equals(uri.getAuthority()))throw new FileNotFoundException();
            if(!"blocked.jpg".equals(DocumentsContract.getDocumentId(uri)))throw new FileNotFoundException();
            hold(enteredMetadata,releaseMetadata);
            throw new FileNotFoundException("有意结束受控的 EXIF 流");
        }

        private static void hold(CountDownLatch entered,CountDownLatch release){
            entered.countDown();
            try{if(!release.await(20,TimeUnit.SECONDS))throw new AssertionError("测试闸门未释放");}
            catch(InterruptedException cancelled){Thread.currentThread().interrupt();}
        }

        @Override public String getType(Uri uri){return null;}
        @Override public Uri insert(Uri uri,ContentValues values){throw new UnsupportedOperationException();}
        @Override public int delete(Uri uri,String selection,String[] args){throw new UnsupportedOperationException();}
        @Override public int update(Uri uri,ContentValues values,String selection,String[] args){throw new UnsupportedOperationException();}
    }
}
