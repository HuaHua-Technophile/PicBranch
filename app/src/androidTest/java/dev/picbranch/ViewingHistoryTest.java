package dev.picbranch;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import dev.picbranch.core.Entry;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import org.json.JSONArray;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public final class ViewingHistoryTest {
    @Test public void clearingDateUsesLocalMidnightsAndKeepsOtherRecordsOnReload(){
        Context app=ApplicationProvider.getApplicationContext();
        String file="history-test-"+UUID.randomUUID();
        Context isolated=new ContextWrapper(app){
            @Override public SharedPreferences getSharedPreferences(String name,int mode){
                return app.getSharedPreferences(file,mode);
            }
        };
        try{
            ZoneId zone=ZoneId.of("America/New_York");
            LocalDate day=LocalDate.of(2024,3,10);
            long first=day.atStartOfDay(zone).toInstant().toEpochMilli();
            long next=day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli();
            JSONArray visits=new JSONArray().put(row("next",next)).put(row("last",next-1))
                    .put(row("first",first)).put(row("previous",first-1));
            app.getSharedPreferences(file,0).edit().putString("recent",visits.toString()).commit();

            ViewingHistory history=new ViewingHistory(isolated);
            ViewingHistory.ClearPlan preview=history.previewClear(day,day,zone);
            assertEquals(2,preview.removing());
            assertEquals(2,preview.keeping());
            assertEquals(4,new ViewingHistory(isolated).recent().size());
            assertEquals(0,history.previewClear(day.plusDays(2),day.plusDays(2),zone).removing());
            assertEquals(2,history.clear(preview).orElse(-1));
            ViewingHistory restored=new ViewingHistory(isolated);
            assertEquals(2,restored.recent().size());
            assertEquals("next",restored.recent().get(0).picture().id);
            assertEquals("previous",restored.recent().get(1).picture().id);
            assertEquals(2,restored.clear());
            assertFalse(new ViewingHistory(isolated).hasRecords());
        }finally{app.deleteSharedPreferences(file);}
    }

    @Test public void clearPreviewIncludesInaccessibleRecordsAndRejectsAStaleSnapshot(){
        Context app=ApplicationProvider.getApplicationContext();
        String file="history-preview-test-"+UUID.randomUUID();
        Context isolated=new ContextWrapper(app){
            @Override public SharedPreferences getSharedPreferences(String name,int mode){
                return app.getSharedPreferences(file,mode);
            }
        };
        try{
            ViewingHistory history=new ViewingHistory(isolated);
            String unavailable="local.without-grant-"+UUID.randomUUID();
            assertFalse(App.get(app).sources().homeReadableKeys().contains(unavailable));
            Entry picture=new Entry("image","photo.jpg","image/jpeg",false,1,0);
            history.record(unavailable,"Unavailable",picture,1);
            ViewingHistory.ClearPlan original=history.previewClear();
            assertEquals(1,original.removing());
            assertEquals(0,original.keeping());
            history.remove(unavailable,picture.id);
            history.record(unavailable,"Unavailable",picture.withIdentity("newer-image"),2);
            assertEquals(original.removing(),history.previewClear().removing());
            assertFalse(history.clear(original).isPresent());
            assertEquals("newer-image",history.recent().get(0).picture().id);
            assertEquals(1,new ViewingHistory(isolated).recent().size());
            assertEquals(1,history.clear(history.previewClear()).orElse(-1));
            assertTrue(new ViewingHistory(isolated).recent().isEmpty());
        }finally{app.deleteSharedPreferences(file);}
    }

    @Test public void renameKeepsTimeScopeAndOtherSourcesAfterReload(){
        Context app=ApplicationProvider.getApplicationContext();
        String file="history-rename-"+UUID.randomUUID();
        Context isolated=new ContextWrapper(app){
            @Override public Context getApplicationContext(){return this;}
            @Override public SharedPreferences getSharedPreferences(String name,int mode){
                return app.getSharedPreferences(file,mode);
            }
        };
        try{
            ViewingHistory history=new ViewingHistory(isolated);
            ReadingProgress progress=new ReadingProgress(isolated);
            Entry before=new Entry("old","A.jpg","image/jpeg",false,42,500,null,null,-1,-1,700);
            for(String key:new String[]{"one","two"}){
                history.record(key,"Album",before,3);
                progress.record(key,"old",3,8,"ancestor",false);
            }
            long originalTime=history.recent().get(1).time();
            history.relocate("one","old","new","B.jpg");
            progress.renamed("one","old","new");
            history.relocate("one","new","new","C.jpg");
            var visits=new ViewingHistory(isolated).recent();
            assertEquals(2,visits.size());
            assertEquals("A.jpg",visits.get(0).picture().name);
            assertEquals("old",visits.get(0).picture().id);
            assertEquals("C.jpg",visits.get(1).picture().name);
            assertEquals("new",visits.get(1).picture().id);
            assertEquals(700,visits.get(1).picture().changed);
            assertEquals(originalTime,visits.get(1).time());
            ReadingProgress reopened=new ReadingProgress(isolated);
            assertEquals("old",reopened.get("two").id);
            var mark=reopened.get("one");
            assertEquals("new",mark.id);
            assertEquals("ancestor",mark.folder);
            assertFalse(mark.direct);
            assertEquals(3,mark.position);
            assertEquals(8,mark.total);
            history.relocateMedia("one","media.target","new","C.jpg","New album");
            var moved=new ViewingHistory(isolated).recent();
            assertEquals(2,moved.size());
            assertEquals("two",moved.get(0).source());
            assertEquals("media.target",moved.get(1).source());
            assertEquals("New album",moved.get(1).album());
            assertEquals("new",moved.get(1).picture().id);
            assertEquals("C.jpg",moved.get(1).picture().name);
            assertEquals(originalTime,moved.get(1).time());
            history.relocateMedia("missing","media.target","new","stale.jpg","Wrong album");
            assertEquals("C.jpg",history.recent().get(1).picture().name);
        }finally{app.deleteSharedPreferences(file);}
    }

    @Test public void folderRenameUsesPathBoundariesAndKeepsFeedIdentity(){
        Context app=ApplicationProvider.getApplicationContext();
        String file="history-folder-"+UUID.randomUUID();
        Context isolated=new ContextWrapper(app){
            @Override public Context getApplicationContext(){return this;}
            @Override public SharedPreferences getSharedPreferences(String name,int mode){
                return app.getSharedPreferences(file,mode);
            }
        };
        try{
            ViewingHistory history=new ViewingHistory(isolated);
            ReadingProgress progress=new ReadingProgress(isolated);
            String id="A/B/1.jpg";
            Entry picture=new Entry(id,"1.jpg","image/jpeg",false,100,500);
            history.record("one","Album",picture,7);
            history.record("one","Album",picture.withIdentity("AB/1.jpg"),7);
            history.record("two","Album",picture,8);
            progress.record("one",id,1,3,"A/B",true);
            progress.record(Catalog.CUSTOM_FEED,new dev.picbranch.core.HomePhotoId("one",id).packed(),1,7);
            progress.record(Catalog.FAVORITES,new dev.picbranch.core.HomePhotoId("two",id).packed(),2,5);
            progress.renamedFolder("one","A","Z");
            history.renamedFolder("one","A","Z");
            var saved=new ViewingHistory(isolated).recent();
            assertEquals(id,saved.get(0).picture().id);
            assertEquals("AB/1.jpg",saved.get(1).picture().id);
            assertEquals("Z/B/1.jpg",saved.get(2).picture().id);
            var marks=new ReadingProgress(isolated);
            assertEquals("Z/B/1.jpg",marks.get("one").id);
            assertEquals("Z/B",marks.get("one").folder);
            assertTrue(marks.get("one").direct);
            assertEquals("Z/B/1.jpg",dev.picbranch.core.HomePhotoId.unpack(marks.get(Catalog.CUSTOM_FEED).id).id());
            assertEquals(id,dev.picbranch.core.HomePhotoId.unpack(marks.get(Catalog.FAVORITES).id).id());
            marks.renamed("one","Z/B/1.jpg","Z/B/2.jpg");
            assertEquals("Z/B/2.jpg",dev.picbranch.core.HomePhotoId.unpack(marks.get(Catalog.CUSTOM_FEED).id).id());
        }finally{app.deleteSharedPreferences(file);}
    }

    @Test public void captureInvalidationUsesShareAndExactImportPrefix(){
        String area="smb/host/445/photos";
        var grants=java.util.List.of(
                new dev.picbranch.source.Sources.HomeImport("smb.root",area,"","root"),
                new dev.picbranch.source.Sources.HomeImport("smb.child",area,"A/","child"),
                new dev.picbranch.source.Sources.HomeImport("smb.neighbor",area,"AB/","neighbor"),
                new dev.picbranch.source.Sources.HomeImport("smb.case",area,"a/","case"),
                new dev.picbranch.source.Sources.HomeImport("smb.other",area+"2","A/","other"));
        var expected=java.util.Map.of("smb.root","A/image.jpg","smb.child","image.jpg");
        assertEquals(expected,Catalog.captureAliases("smb.root","A/image.jpg",grants));
        assertEquals(expected,Catalog.captureAliases("smb.child","image.jpg",grants));
    }

    private static JSONArray row(String id,long time){
        return new JSONArray().put("test-album").put(id).put(id+".jpg").put("image/jpeg")
                .put(1L).put(0L).put("测试相册").put(0L).put(time);
    }
}
