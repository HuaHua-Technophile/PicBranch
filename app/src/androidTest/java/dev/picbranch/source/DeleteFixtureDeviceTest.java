package dev.picbranch.source;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.Instrumentation;
import android.app.UiAutomation;
import android.content.ContentProvider;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ProviderInfo;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import android.view.View;
import android.view.ViewGroup;
import android.view.inspector.WindowInspector;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.App;
import dev.picbranch.Catalog;
import dev.picbranch.DeviceUi;
import dev.picbranch.FixtureGrantTest;
import dev.picbranch.core.Entry;
import dev.picbranch.core.Source;
import dev.picbranch.index.Index;
import dev.picbranch.ui.GalleryActivity;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class DeleteFixtureDeviceTest {
    private static final byte[] PNG=Base64.getDecoder().decode("iVBORw0KGgoAAAANSUhEUgAAAAgAAAAGCAIAAABxZ0isAAAAHElEQVR4nGNU6jvDgA0wYRUlWmLdhRA4m5FkOwCU9wTVy8IrFgAAAABJRU5ErkJggg==");
    private static void require(String name){
        Assume.assumeTrue(name.equals(InstrumentationRegistry.getArguments().getString("deleteFixture")));
    }
    private static byte[] read(InputStream input)throws IOException{
        try(InputStream in=input;ByteArrayOutputStream bytes=new ByteArrayOutputStream()){
            byte[] buffer=new byte[1024];int n;
            while((n=in.read(buffer))!=-1){
                bytes.write(buffer,0,n);
                if(bytes.size()>4096)throw new IOException("不是本轮夹具");
            }
            return bytes.toByteArray();
        }
    }
    private static boolean present(ContentResolver resolver,Uri uri){
        try(Cursor c=resolver.query(uri,new String[]{"_id"},null,null,null)){
            if(c==null)throw new AssertionError("No media cursor");
            return c.moveToFirst();
        }
    }
    private static Uri insert(ContentResolver r,String folder,String name)throws Exception{
        ContentValues v=new ContentValues();
        v.put("_display_name",name);v.put("relative_path",folder);v.put("mime_type","image/png");v.put("is_pending",1);
        Uri uri=r.insert(MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),v);
        assertNotNull(uri);
        try {
            try(OutputStream out=r.openOutputStream(uri)){assertNotNull(out);out.write(PNG);}
            v.clear();v.put("is_pending",0);assertEquals(1,r.update(uri,v,null,null));
            return uri;
        }catch(Exception|AssertionError e){r.delete(uri,null,null);throw e;}
    }

    @Test @SdkSuppress(minSdkVersion=30)
    public void systemConfirmationDeletesOnlyFreshOwnedImage()throws Exception{
        require("media");
        Context context=ApplicationProvider.getApplicationContext();
        ContentResolver r=context.getContentResolver();
        String token=UUID.randomUUID().toString(),directory="Pictures/PicBranch-Accept-"+token+"/";
        String name="probe-"+token+".png";
        Uri one=insert(r,directory,name),two=null;
        try{
            two=insert(r,directory,"keep-"+token+".png");
            // Restrict discovery to the freshly generated folder even on a device with a full read grant.
            List<SystemAlbum> albums=MediaAlbumSource.albums(r,directory);
            assertEquals(1,albums.size());
            SystemAlbum album=albums.get(0);
            assertEquals(2,album.count);assertEquals("external_primary",album.volume);assertEquals(two.toString(),album.cover.id);
            MediaAlbumSource media=App.get(context).sources().media(album.key);
            assertEquals(one.toString(),media.page(1,1).get(0).id);
            assertEquals(1,media.position(one.toString()));
            assertArrayEquals(PNG,read(media.open(one.toString())));
            assertNotEquals(album.key,MediaAlbumSource.key("another_volume","bucket",directory));
            Catalog catalog=App.get(context).catalog();
            assertNotNull(catalog.prepareMediaDelete(album.key,one.toString()));
            assertTrue(present(r,one));
            DeviceUi.foreground();
            Intent open=new Intent(context,GalleryActivity.class).putExtra("key",album.key)
                    .putExtra("label","一次性删除验收").putExtra("openId",one.toString())
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            UiAutomation ui=InstrumentationRegistry.getInstrumentation().getUiAutomation();
            AccessibilityServiceInfo info=ui.getServiceInfo();
            int originalFlags=info.flags;
            info.flags|=AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS;
            ui.setServiceInfo(info);
            try(ActivityScenario<GalleryActivity> screen=ActivityScenario.launch(open)){
                showDeleteFor(screen,name);
                respondToSystemRequest(r,one,false);
                assertTrue(present(r,one));
                showDeleteFor(screen,name);
                respondToSystemRequest(r,one,true);
            }finally{
                info.flags=originalFlags;
                ui.setServiceInfo(info);
            }
            assertFalse(present(r,one));assertTrue(present(r,two));
            assertEquals(1,media.count());assertEquals(0,media.position(two.toString()));
            assertArrayEquals(PNG,read(media.open(two.toString())));
        }finally{
            // Both URIs came directly from this test's two inserts.
            if(present(r,one))r.delete(one,null,null);
            if(two!=null&&present(r,two))r.delete(two,null,null);
        }
    }

    @Test @SdkSuppress(minSdkVersion=29,maxSdkVersion=29)
    public void android10OwnedMediaUsesAppConfirmation()throws Exception{
        require("media");
        Context context=ApplicationProvider.getApplicationContext();
        ContentResolver r=context.getContentResolver();
        String token=UUID.randomUUID().toString(),directory="Pictures/PicBranch-Accept-"+token+"/";
        String name="probe-"+token+".png";
        Uri item=insert(r,directory,name);
        try{
            List<SystemAlbum> albums=MediaAlbumSource.albums(r,directory);
            assertEquals(1,albums.size());
            String key=albums.get(0).key,id=item.toString();
            assertNull(App.get(context).catalog().prepareMediaDelete(key,id));
            assertArrayEquals(PNG,read(r.openInputStream(item)));
            DeviceUi.foreground();
            Intent open=new Intent(context,GalleryActivity.class).putExtra("key",key)
                    .putExtra("label","一次性删除验收").putExtra("openId",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try(ActivityScenario<GalleryActivity> screen=ActivityScenario.launch(open)){
                showDeleteFor(screen,name);
                clickConfirmedDialog(screen,name,false);
                assertTrue(present(r,item));
                showDeleteFor(screen,name);
                clickConfirmedDialog(screen,name,true);
                long until=SystemClock.elapsedRealtime()+9000;
                while(present(r,item) && SystemClock.elapsedRealtime()<until)SystemClock.sleep(40);
                assertFalse(present(r,item));
            }
        }finally{if(present(r,item))r.delete(item,null,null);}
    }

    private static void respondToSystemRequest(ContentResolver r,Uri owned,boolean approve){
        Instrumentation ins=InstrumentationRegistry.getInstrumentation();
        UiAutomation ui=ins.getUiAutomation();long deadline=SystemClock.elapsedRealtime()+14000;
        String[] actions=approve?new String[]{"删除","删除照片","Delete","Delete photo","移除","刪除","允许","Allow"}
                :new String[]{"取消","Cancel","拒绝","拒絕","不允许","Don't allow","Deny"};
        boolean pressed=false;
        boolean[] appAsked={false};
        while(SystemClock.elapsedRealtime()<deadline){
            ins.runOnMainSync(()->appAsked[0]=windowContaining("删除原文件？")!=null);
            assertFalse("系统删除不应先出现应用确认",appAsked[0]);
            if(approve && pressed && !present(r,owned))return;
            if(!pressed)assertTrue("系统确认前图片应保留",present(r,owned));
            AccessibilityNodeInfo root=mediaPermissionWindow(ui);
            if(!pressed&&root!=null){
                for(String title:actions){
                    for(AccessibilityNodeInfo n:root.findAccessibilityNodeInfosByText(title)){
                        if(n.getText()==null||!title.equalsIgnoreCase(n.getText().toString()))continue;
                        while(n!=null&&!n.isClickable())n=n.getParent();
                        if(n!=null&&n.isEnabled()&&n.performAction(AccessibilityNodeInfo.ACTION_CLICK)){pressed=true;break;}
                    }
                    if(pressed){
                        if(!approve){ins.waitForIdleSync();return;}
                        break;
                    }
                }
            }
            SystemClock.sleep(100);
        }
        fail("系统没有完成本次专用图片的"+(approve?"确认删除":"取消删除"));
    }

    @android.annotation.TargetApi(30)
    private static AccessibilityNodeInfo mediaPermissionWindow(UiAutomation ui){
        int display=Integer.parseInt(InstrumentationRegistry.getArguments().getString("fixtureDisplay","0"));
        List<AccessibilityWindowInfo> windows=ui.getWindowsOnAllDisplays().get(display);
        if(windows!=null){
            for(AccessibilityWindowInfo window:windows){
                AccessibilityNodeInfo root=window.getRoot();
                if(isMediaPermissionRoot(root))return root;
            }
        }
        if(display==0){
            AccessibilityNodeInfo active=ui.getRootInActiveWindow();
            if(isMediaPermissionRoot(active))return active;
        }
        return null;
    }

    private static boolean isMediaPermissionRoot(AccessibilityNodeInfo root){
        if(root==null || root.getPackageName()==null)return false;
        String pkg=root.getPackageName().toString();
        return pkg.equals("com.google.android.providers.media.module") || pkg.equals("com.android.providers.media.module")
                || pkg.equals("com.android.providers.media") || pkg.equals("com.android.providers.media.photopicker");
    }

    @Test public void grantedSafTreeDeletesOnlyNewMarkerFile() throws Exception{
        require("saf");
        Context ctx=ApplicationProvider.getApplicationContext();
        ContentResolver resolver=ctx.getContentResolver();
        Uri tree=DocumentsContract.buildTreeDocumentUri("com.android.externalstorage.documents",FixtureGrantTest.ID);
        assertTrue("专用测试树需要持久写权限",resolver.getPersistedUriPermissions().stream().anyMatch(
                p->tree.equals(p.getUri())&&p.isWritePermission()));
        Uri root=DocumentsContract.buildDocumentUriUsingTree(tree,FixtureGrantTest.ID);
        String name="PicBranchDeleteProbe-"+UUID.randomUUID()+".png";
        Uri item=DocumentsContract.createDocument(resolver,root,"image/png",name);
        assertNotNull(item);
        boolean removed=false;
        try(Source local=new LocalSource(resolver,tree)){
            String id=DocumentsContract.getDocumentId(item);
            assertEquals(FixtureGrantTest.ID+"/"+name,id);
            try(OutputStream out=resolver.openOutputStream(item)){assertNotNull(out);out.write(PNG);}
            assertArrayEquals(PNG,read(local.open(id)));
            local.deleteFile(id);removed=true;
            assertThrows(IOException.class,()->local.open(id));
        }finally{if(!removed)DocumentsContract.deleteDocument(resolver,item);}
    }

    @Test public void grantedSafTreeCopiesNewMarkerAndRejectsAnExistingTarget() throws Exception {
        Assume.assumeTrue("saf".equals(InstrumentationRegistry.getArguments().getString("copyFixture")));
        Context context=ApplicationProvider.getApplicationContext();
        ContentResolver resolver=context.getContentResolver();
        Uri tree=DocumentsContract.buildTreeDocumentUri("com.android.externalstorage.documents",FixtureGrantTest.ID);
        assertTrue("The isolated test folder needs a persisted write grant",resolver.getPersistedUriPermissions().stream()
                .anyMatch(permission->tree.equals(permission.getUri())&&permission.isWritePermission()));
        Uri root=DocumentsContract.buildDocumentUriUsingTree(tree,FixtureGrantTest.ID);
        String folderName="PicBranchCopyProbe-"+UUID.randomUUID();
        Uri fixture=DocumentsContract.createDocument(resolver,root,DocumentsContract.Document.MIME_TYPE_DIR,folderName);
        assertNotNull(fixture);
        try(Source source=new LocalSource(resolver,tree)){
            String fixtureId=DocumentsContract.getDocumentId(fixture);
            assertEquals(FixtureGrantTest.ID+"/"+folderName,fixtureId);
            String name="marker.png";
            Uri original=DocumentsContract.createDocument(resolver,fixture,"image/png",name);
            Uri destination=DocumentsContract.createDocument(resolver,fixture,
                    DocumentsContract.Document.MIME_TYPE_DIR,"destination");
            assertNotNull(original);
            assertNotNull(destination);
            try(OutputStream output=resolver.openOutputStream(original)){
                assertNotNull(output);
                output.write(PNG);
            }
            String originalId=DocumentsContract.getDocumentId(original);
            String destinationId=DocumentsContract.getDocumentId(destination);
            assertEquals(fixtureId+"/"+name,originalId);
            assertEquals(fixtureId+"/destination",destinationId);
            ArrayList<Entry> entries=new ArrayList<>();
            source.list(fixtureId,entries::add,()->{});
            Entry marker=entries.stream().filter(item->originalId.equals(item.id))
                    .findFirst().orElseThrow();
            Entry stale=new Entry(marker.id,marker.name,marker.mime,false,PNG.length+1,marker.modified);
            assertThrows(IOException.class,()->source.renameSelected(stale,"unexpected.png"));
            assertThrows(IOException.class,()->source.deleteSelected(stale));
            assertArrayEquals(PNG,read(source.open(originalId)));
            String copied=source.copyFile(marker,destinationId);
            assertEquals(destinationId+"/"+name,copied);
            assertArrayEquals(PNG,read(source.open(originalId)));
            assertArrayEquals(PNG,read(source.open(copied)));
            assertThrows(IOException.class,()->source.copyFile(marker,destinationId));
            assertArrayEquals(PNG,read(source.open(originalId)));
            assertArrayEquals(PNG,read(source.open(copied)));
        }finally{DocumentsContract.deleteDocument(resolver,fixture);}
    }

    @Test @SdkSuppress(minSdkVersion=29)
    public void providerCapabilityRejectsFolderOrReadOnlyDocumentBeforeDelete() throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String auth=context.getPackageName()+".deletecap";
        ProviderInfo info=new ProviderInfo();info.authority=auth;
        boolean[] folder={false},allowed={false},deleted={false};
        ContentProvider provider=new ContentProvider(){
            public boolean onCreate(){return true;}
            public Cursor query(Uri u,String[] cols,String s,String[] a,String o){
                MatrixCursor c=new MatrixCursor(cols);
                c.addRow(new Object[]{folder[0]?DocumentsContract.Document.MIME_TYPE_DIR:"image/png",
                        allowed[0]?DocumentsContract.Document.FLAG_SUPPORTS_DELETE:0});return c;
            }
            @Override public Bundle call(String a,String method,String arg,Bundle extras){
                assertEquals("android:deleteDocument",method);deleted[0]=true;return new Bundle();
            }
            public String getType(Uri u){return null;}
            public Uri insert(Uri u,ContentValues v){throw new AssertionError();}
            public int delete(Uri u,String s,String[] as){throw new AssertionError();}
            public int update(Uri u,ContentValues v,String s,String[] as){throw new AssertionError();}
        };
        provider.attachInfo(context,info);
        ContentResolver r=ContentResolver.wrap(provider);Uri doc=DocumentsContract.buildDocumentUri(auth,"marker");
        assertThrows(IOException.class,()->LocalSource.deleteDocumentChecked(r,doc));assertFalse(deleted[0]);
        allowed[0]=true;folder[0]=true;
        assertThrows(IOException.class,()->LocalSource.deleteDocumentChecked(r,doc));assertFalse(deleted[0]);
        folder[0]=false;LocalSource.deleteDocumentChecked(r,doc);assertTrue(deleted[0]);
    }
    @Test public void realLoopbackSmbDeletesVerifiedDisposableAndRemovesIndex()throws Exception{
        require("smb");
        Context ctx=ApplicationProvider.getApplicationContext();App app=App.get(ctx);
        File spec=new File(ctx.getCacheDir(),"delete-fixture-token");
        DisposableSmbProbe fixture=new DisposableSmbProbe(Files.readAllBytes(spec.toPath()));
        String key=app.sources().addSmb("127.0.0.1",18447,fixture.share,"","","fixture",fixture.password);
        try(Source source=fixture.connect(); Index testIndex=new Index(ctx)){
            fixture.verifyExactFile(source);
            try {
                testIndex.scan(key,source,()->{},()->{},2);
                assertEquals(0,app.catalog().position(key,fixture.id));
                Entry selected=app.catalog().page(key,0,1).get(0);
                assertEquals(fixture.id,selected.id);
                Entry stale=new Entry(selected.id,selected.name,selected.mime,false,selected.size+1,selected.modified);
                assertThrows(IOException.class,()->app.catalog().deleteIndexedFile(key,stale));
                fixture.verifyExactFile(source);
                app.catalog().deleteIndexedFile(key,selected);
                fixture.verifyDeleted(source);
                assertEquals(0,app.catalog().indexedCount(key));
                assertEquals(-1,app.catalog().position(key,fixture.id));
            }finally{testIndex.clear(key);}
        }finally{Arrays.fill(fixture.password,'\0');app.sources().forget(key);}
    }

    @Test @SdkSuppress(minSdkVersion=29)
    public void galleryCancelsThenConfirmsOnlyVerifiedSmbFile()throws Exception{
        require("smb-ui");
        Context ctx=ApplicationProvider.getApplicationContext();App app=App.get(ctx);
        DisposableSmbProbe fixture=new DisposableSmbProbe(Files.readAllBytes(
                new File(ctx.getCacheDir(),"delete-fixture-token").toPath()));
        String key=app.sources().addSmb("127.0.0.1",18447,fixture.share,"","","fixture",fixture.password);
        try(Source source=fixture.connect();Index testIndex=new Index(ctx)){
            try {
                fixture.verifyExactFile(source);
                DeviceUi.foreground();
                Intent album=new Intent(ctx,GalleryActivity.class).putExtra("key",key)
                        .putExtra("label","一次性删除验收")
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try(ActivityScenario<GalleryActivity> screen=ActivityScenario.launch(album)){
                    View[] root={null};screen.onActivity(a->root[0]=a.getWindow().getDecorView());
                    waitOnUi(screen,"点击图库中唯一且名称相符的图片",()->{
                        View target=find(root[0],v->("打开 "+fixture.id).equals(v.getContentDescription()));
                        return target!=null&&target.performClick();
                    });
                    showDeleteFor(screen,fixture.id);
                    clickConfirmedDialog(screen,fixture.id,false);
                    fixture.verifyExactFile(source);
                    assertEquals(0,app.catalog().position(key,fixture.id));
                    showDeleteFor(screen,fixture.id);
                    fixture.verifyExactFile(source);
                    clickConfirmedDialog(screen,fixture.id,true);
                    long until=SystemClock.elapsedRealtime()+9000;
                    while(app.catalog().indexedCount(key)!=0 && SystemClock.elapsedRealtime()<until)SystemClock.sleep(40);
                    assertEquals(0,app.catalog().indexedCount(key));
                    assertEquals(-1,app.catalog().position(key,fixture.id));
                    fixture.verifyDeleted(source);
                }
            }finally{testIndex.clear(key);}
        }finally{Arrays.fill(fixture.password,'\0');app.sources().forget(key);}
    }
    private static View find(View v,Predicate<View> matches){
        if(v==null||!v.isShown())return null;
        if(matches.test(v))return v;
        if(v instanceof ViewGroup){
            ViewGroup group=(ViewGroup)v;
            for(int i=0;i<group.getChildCount();i++){
                View found=find(group.getChildAt(i),matches);if(found!=null)return found;
            }
        }
        return null;
    }
    private static boolean textIs(View v,String exact){
        return v instanceof TextView && exact.contentEquals(((TextView)v).getText());
    }
    private static View windowContaining(String title){
        for(View root:WindowInspector.getGlobalWindowViews()){
            if(root.isShown() && find(root,v->textIs(v,title))!=null)return root;
        }
        return null;
    }
    private static void waitOnUi(ActivityScenario<GalleryActivity> screen,String step,BooleanSupplier probe){
        boolean[] done={false};long until=SystemClock.elapsedRealtime()+11000;
        while(SystemClock.elapsedRealtime()<until){
            screen.onActivity(a->done[0]=probe.getAsBoolean());if(done[0])return;
            SystemClock.sleep(50);
        }
        fail("未完成界面步骤："+step);
    }
    private static void showDeleteFor(ActivityScenario<GalleryActivity> screen,String id){
        final View[] decor={null};screen.onActivity(a->decor[0]=a.getWindow().getDecorView());
        waitOnUi(screen,"精确目标图片与工具菜单",()->{
            if(find(decor[0],v->v instanceof ImageView && id.contentEquals(
                    v.getContentDescription()==null?"":v.getContentDescription()) && ((ImageView)v).getDrawable()!=null)==null)return false;
            View menu=find(decor[0],v->"显示与旋转".equals(v.getContentDescription()));
            if(menu!=null)return menu.performClick();
            View reveal=find(decor[0],v->"显示看图工具".equals(v.getContentDescription()));
            if(reveal!=null)reveal.performClick();
            return false;
        });
        waitOnUi(screen,"在看图工具中选择删除",()->{
            View root=windowContaining("看图工具");if(root==null)return false;
            ListView list=(ListView)find(root,v->v instanceof ListView);
            if(list==null)return false;
            for(int i=0;i<list.getCount();i++)if("删除这张图片".equals(list.getItemAtPosition(i))){
                View row=list.getChildAt(i-list.getFirstVisiblePosition());
                if(row==null){list.setSelection(i);return false;}
                return list.performItemClick(row,i,list.getItemIdAtPosition(i));
            }
            return false;
        });
    }
    private static void clickConfirmedDialog(ActivityScenario<GalleryActivity> screen,String id,boolean approve){
        waitOnUi(screen,approve?"确认":"取消",()->{
            View root=windowContaining("删除原文件？");if(root==null)return false;
            String exact="将从原位置删除「"+id+"」。删除后可能无法恢复。";
            if(find(root,v->textIs(v,exact))==null)throw new AssertionError("拒绝操作：确认框没有指向本次生成的唯一标记图片");
            View choice=root.findViewById(approve?android.R.id.button1:android.R.id.button2);
            return choice!=null&&textIs(choice,approve?"删除":"取消")&&choice.performClick();
        });
    }
}
