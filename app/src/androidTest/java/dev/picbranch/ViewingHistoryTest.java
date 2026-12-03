package dev.picbranch;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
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

            assertEquals(2,new ViewingHistory(isolated).clear(day,day,zone));
            ViewingHistory restored=new ViewingHistory(isolated);
            assertEquals(2,restored.recent().size());
            assertEquals("next",restored.recent().get(0).picture().id);
            assertEquals("previous",restored.recent().get(1).picture().id);
            assertEquals(2,restored.clear());
            assertFalse(new ViewingHistory(isolated).hasRecords());
        }finally{app.deleteSharedPreferences(file);}
    }

    private static JSONArray row(String id,long time){
        return new JSONArray().put("test-album").put(id).put(id+".jpg").put("image/jpeg")
                .put(1L).put(0L).put("测试相册").put(0L).put(time);
    }
}
