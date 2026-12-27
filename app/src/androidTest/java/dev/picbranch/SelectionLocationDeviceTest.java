package dev.picbranch;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.core.BrowseOrder;
import dev.picbranch.core.Cancel;
import dev.picbranch.core.Entry;
import dev.picbranch.core.HomePhotoId;
import dev.picbranch.core.Sink;
import dev.picbranch.core.Source;
import dev.picbranch.index.Index;
import dev.picbranch.ui.UiImageFixture;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import org.junit.Rule;
import org.junit.Test;
import static org.junit.Assert.*;

public final class SelectionLocationDeviceTest {
    @Rule public final DisplayPrefsRule display=new DisplayPrefsRule();
    private final Instrumentation ins=InstrumentationRegistry.getInstrumentation();
    private final String key="explorer-fixture."+UUID.randomUUID();

    private static View find(View v,Predicate<View> matches){
        if(v==null || !v.isShown())return null;
        if(matches.test(v))return v;
        if(v instanceof ViewGroup g)for(int i=0;i<g.getChildCount();i++){
            View match=find(g.getChildAt(i),matches);
            if(match!=null)return match;
        }
        return null;
    }
    private static View named(Activity a,String title){
        String separator=AppLanguage.text(R.string.pb_explorer_accessibility_separator);
        return find(a.getWindow().getDecorView(),v->title.equals(v.getContentDescription())
                || String.valueOf(v.getContentDescription()).startsWith(title+separator));
    }
    private static RecyclerView list(Activity a){
        return (RecyclerView)find(a.getWindow().getDecorView(),v->v instanceof RecyclerView);
    }
    private void await(String step,BooleanSupplier ready){
        long deadline=SystemClock.uptimeMillis()+8000;
        boolean[] ok={false};
        while(SystemClock.uptimeMillis()<deadline){
            ins.runOnMainSync(()->ok[0]=ready.getAsBoolean());
            if(ok[0])return;
            SystemClock.sleep(48);
        }
        fail(step);
    }
    private static boolean focused(Activity host,int display){
        return host.hasWindowFocus() && host.getWindowManager().getDefaultDisplay().getDisplayId()==display
                && host.getPackageName().equals("dev.picbranch.audit");
    }

    @Test public void locateDeepSearchHitAndReturnToTheSameSelection()throws Exception{
        exerciseLocation("zeta");
    }

    @Test public void dateRangeAndNameSurviveLocationAndBack()throws Exception{
        exerciseLocation("@2024-01-01..2024-12-31 zeta");
    }

    private void exerciseLocation(String query)throws Exception{
        int screen=DeviceUi.verifiedDisplay();
        assertTrue(screen>0);
        var context=ins.getTargetContext();
        byte[] png=UiImageFixture.png(0xff246d43,80,60);
        UiImageFixture.install(context,key,new AtomicReference<>(png));
        new Prefs(context).setExplorerGrid("grid");
        AlbumPresentation presentation=new AlbumPresentation(context);
        presentation.sort(key,BrowseOrder.NAME,false);
        try(Index index=new Index(context)){
            index.scan(key,new Source(){
                public String root(){return "root";}
                public void list(String folder,Sink sink,Cancel cancel)throws IOException{
                    if(folder.equals(root())){
                        sink.accept(new Entry("opaque-9","Atlas","",true,-1,-1));
                        sink.accept(new Entry("root-file","zeta.png","image/png",false,png.length,1710000000000L));
                    }else{
                        for(int i=0;i<104;i++)sink.accept(new Entry("item"+i,"alpha"+i+".png","image/png",false,png.length,1));
                        sink.accept(new Entry("opaque-1","zeta.png","image/png",false,png.length,1710000000000L));
                    }
                }
                public java.io.InputStream open(String id){throw new UnsupportedOperationException();}
                public void close(){}
            },()->{},()->{});
            try{
                DeviceUi.foreground();
                try(ActivityScenario<ExplorerActivity> scenario=ActivityScenario.launch(new Intent(context,ExplorerActivity.class)
                        .putExtra("key",key).putExtra("label","Earth").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))){
                    AtomicReference<ExplorerActivity> original=new AtomicReference<>();
                    scenario.onActivity(original::set);
                    var a=original.get();
                    await("directory",()->focused(a,screen) && named(a,"Atlas")!=null);
                    ins.runOnMainSync(()->assertTrue(a.findViewById(R.id.pb_explorer_scope).performClick()));
                    await("full traversal",()->list(a)!=null && list(a).getAdapter().getItemCount()>=106 &&
                            a.findViewById(R.id.pb_toolbar_search).isShown());
                    ins.runOnMainSync(()->{
                        assertTrue(a.findViewById(R.id.pb_toolbar_search).performClick());
                        EditText input=a.findViewById(R.id.pb_search_input);
                        input.setShowSoftInputOnFocus(false);
                        input.setText(query);
                        input.onEditorAction(EditorInfo.IME_ACTION_SEARCH);
                    });
                    String action=AppLanguage.text(R.string.pb_locate_folder);
                    await("both names",()->list(a)!=null && list(a).getAdapter().getItemCount()==2 && named(a,"zeta.png")!=null);
                    int hit=index.explorerPosition(key,null,true,false,BrowseOrder.NAME,false,"opaque-1",false,query,null);
                    assertTrue(hit>=0 && hit<2);
                    await("nested row",()->{
                        var holder=list(a).findViewHolderForAdapterPosition(hit);
                        return holder!=null && holder.itemView.performLongClick();
                    });
                    await("folder action",()->focused(a,screen) && named(a,action)!=null);
                    var monitor=ins.addMonitor(ExplorerActivity.class.getName(),null,false);
                    try{
                        ins.runOnMainSync(()->assertTrue(named(a,action).performClick()));
                        ExplorerActivity destination=(ExplorerActivity)ins.waitForMonitorWithTimeout(monitor,7000);
                        assertNotNull(destination);
                        assertNotSame(a,destination);
                        assertEquals("opaque-1",destination.getIntent().getStringExtra(SelectionLocation.TARGET));
                        await("containing folder and off-page anchor",()->focused(destination,screen)
                                && list(destination)!=null && list(destination).getAdapter().getItemCount()==105
                                && named(destination,"zeta.png")!=null
                                && named(destination,AppLanguage.text(R.string.pb_explorer_path_here,"Atlas"))!=null);
                        ins.runOnMainSync(destination::onBackPressed);
                        await("back to search",()->focused(a,screen) && named(a,action)!=null && list(a).getAdapter().getItemCount()==2);
                        ins.runOnMainSync(()->{
                            assertEquals(query,a.<EditText>findViewById(R.id.pb_search_input).getText().toString());
                            assertTrue(list(a).findViewHolderForAdapterPosition(hit).itemView.createAccessibilityNodeInfo().isChecked());
                        });
                    }finally{ins.removeMonitor(monitor);}
                }
            }finally{index.clear(key);}
        }
    }

    @Test public void homeActionUnpacksIdentityAndSkipsStaleSelection()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<MainActivity> home=ActivityScenario.launch(MainActivity.class)){
            AtomicReference<MainActivity> activity=new AtomicReference<>();
            home.onActivity(activity::set);
            int display=DeviceUi.verifiedDisplay();
            await("home focus",()->focused(activity.get(),display));
            for(String scope:List.of(Catalog.SYSTEM_FEED,Catalog.CUSTOM_FEED,Catalog.FAVORITES)){
                var item=new Entry(new HomePhotoId(key,"opaque-id").packed(),"file.png","image/png",false,5,6);
                var monitor=ins.addMonitor(ExplorerActivity.class.getName(),null,true);
                try{
                    home.onActivity(a->{
                        assertTrue(focused(a,DeviceUi.verifiedDisplay()));
                        var actions=new ArrayList<SelectionBar.Action>();
                        SelectionLocation.add(actions,a,scope,List.of(item,item),()->true);
                        assertTrue(actions.isEmpty());
                        SelectionLocation.add(actions,a,scope,List.of(item),()->false);
                        actions.get(0).invoke().run();
                        assertEquals(0,monitor.getHits());
                        SelectionLocation.add(actions,a,scope,List.of(item),()->true);
                        actions.get(1).invoke().run();
                        assertEquals(1,monitor.getHits());
                    });
                }finally{ins.removeMonitor(monitor);}
            }
        }
    }

    @Test public void freshScopeOnlyRestoresTheSameImage(){
        String id=new HomePhotoId("source-A","42").packed();
        Entry initial=new Entry(id,"sample.png","image/png",false,42,123);
        Entry fresh=new Entry(id,"sample.png","image/png",false,42,123);
        Entry sibling=new Entry(new HomePhotoId("source-B","42").packed(),"sample.png","image/png",false,42,123);
        Entry changed=new Entry(id,"sample.png","image/png",false,42,124);
        assertSame(fresh,SelectionLocation.revalidate(initial,List.of(sibling,fresh),()->{throw new AssertionError();}));
        assertSame(fresh,SelectionLocation.revalidate(initial,List.of(sibling),()->fresh));
        assertNull(SelectionLocation.revalidate(initial,List.of(sibling),()->null));
        assertNull(SelectionLocation.revalidate(initial,List.of(changed),()->fresh));
        assertNull(SelectionLocation.revalidate(initial,List.of(),()->sibling));
    }

    @Test @androidx.test.filters.SdkSuppress(minSdkVersion=34)
    public void locationReturnsToValidatedOwnedMediaUnderPartialAccess()throws Exception{
        int display=DeviceUi.verifiedDisplay();
        var context=ins.getTargetContext();
        assertEquals("dev.picbranch.audit",context.getPackageName());
        var app=App.get(context);
        var resolver=context.getContentResolver();
        var values=new android.content.ContentValues();
        String folder="Locate-"+UUID.randomUUID();
        String filename=folder+".png";
        var collection=android.provider.MediaStore.Images.Media.getContentUri(android.provider.MediaStore.VOLUME_EXTERNAL_PRIMARY);
        values.put("_display_name",filename);
        values.put("mime_type","image/png");
        values.put("relative_path","Pictures/"+folder+"/");
        values.put("is_pending",1);
        var uri=resolver.insert(collection,values);
        assertNotNull(uri);
        android.app.UiAutomation permission=null;
        try{
            try(var stream=resolver.openOutputStream(uri)){
                assertNotNull(stream);
                stream.write(UiImageFixture.png(0xff2d5470,70,50));
            }
            values.clear();values.put("is_pending",0);
            assertEquals(1,resolver.update(uri,values,null,null));
            if(app.sources().libraryAccess()==dev.picbranch.source.Sources.LibraryAccess.NONE){
                permission=ins.getUiAutomation(android.app.UiAutomation.FLAG_DONT_USE_ACCESSIBILITY);
                permission.adoptShellPermissionIdentity(android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED);
            }
            assertEquals(dev.picbranch.source.Sources.LibraryAccess.PARTIAL,app.sources().libraryAccess());
            new Prefs(context).setHomeTraversal(true,true);
            DeviceUi.foreground();
            try(ActivityScenario<MainActivity> screen=ActivityScenario.launch(MainActivity.class)){
                AtomicReference<MainActivity> original=new AtomicReference<>();
                screen.onActivity(original::set);
                MainActivity home=original.get();
                await("home feed",()->focused(home,display) && home.findViewById(R.id.pb_home_system_feed).isShown());
                ins.runOnMainSync(()->{
                    assertTrue(home.findViewById(R.id.pb_toolbar_search).performClick());
                    EditText field=home.findViewById(R.id.pb_search_input);
                    field.setShowSoftInputOnFocus(false);
                    field.setText(folder);
                    field.onEditorAction(EditorInfo.IME_ACTION_SEARCH);
                });
                String action=AppLanguage.text(R.string.pb_locate_folder);
                await("owned media",()->named(home,filename)!=null && named(home,filename).performLongClick());
                await("location offered",()->focused(home,display) && named(home,action)!=null);
                var monitor=ins.addMonitor(ExplorerActivity.class.getName(),null,false);
                try{
                    ins.runOnMainSync(()->assertTrue(named(home,action).performClick()));
                    ExplorerActivity album=(ExplorerActivity)ins.waitForMonitorWithTimeout(monitor,7000);
                    assertNotNull(album);
                    await("system folder",()->focused(album,display) && named(album,filename)!=null);
                    assertEquals(uri.toString(),album.getIntent().getStringExtra(SelectionLocation.TARGET));
                    ins.runOnMainSync(album::onBackPressed);
                    await("revalidated selection",()->focused(home,display) && named(home,action)!=null
                            && named(home,filename)!=null && named(home,filename).createAccessibilityNodeInfo().isChecked());
                    ins.runOnMainSync(()->assertEquals(folder,home.<EditText>findViewById(R.id.pb_search_input).getText().toString()));
                }finally{ins.removeMonitor(monitor);}
            }
        }finally{
            if(permission!=null)permission.dropShellPermissionIdentity();
            resolver.delete(uri,null,null);
        }
    }
}
