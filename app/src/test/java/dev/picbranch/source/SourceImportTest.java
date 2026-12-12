package dev.picbranch.source;

import android.content.SharedPreferences;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;
import static android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION;
import static android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
import static org.junit.Assert.*;

public final class SourceImportTest {
    private static final int READ=FLAG_GRANT_READ_URI_PERMISSION, WRITE=FLAG_GRANT_WRITE_URI_PERMISSION;

    /** Like Android, make the edit visible to readers before reporting the disk result. */
    private static final class Store {
        final Map<String,String> memory=new HashMap<>();
        int commits;
        boolean fail,throwOnWrite;
        final SharedPreferences prefs=(SharedPreferences)Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{SharedPreferences.class},(proxy,method,args)->switch(method.getName()){
                    case "getString" -> memory.getOrDefault(args[0],(String)args[1]);
                    case "edit" -> editor();
                    default -> throw new AssertionError(method);
                });

        SharedPreferences.Editor editor(){
            Map<String,String> changes=new HashMap<>();
            return (SharedPreferences.Editor)Proxy.newProxyInstance(getClass().getClassLoader(),
                    new Class<?>[]{SharedPreferences.Editor.class},(proxy,method,args)->switch(method.getName()){
                        case "putString" -> {changes.put((String)args[0],(String)args[1]);yield proxy;}
                        case "remove" -> {changes.put((String)args[0],null);yield proxy;}
                        case "commit" -> {
                            changes.forEach((key,value)->{if(value==null)memory.remove(key);else memory.put(key,value);});
                            commits++;
                            if(throwOnWrite && commits==1)throw new IllegalStateException("storage unavailable");
                            yield !fail;
                        }
                        default -> throw new AssertionError(method);
                    });
        }
    }

    @Test public void failedTreeImportReleasesOnlyNewModesAndRestoresPriorRecords(){
        for(int prior:new int[]{0,READ,WRITE,READ|WRITE})for(int requested:new int[]{READ,READ|WRITE}){
            Store store=new Store();
            store.fail=true;
            store.memory.put("neighbor","unrelated");
            if(prior!=0)store.memory.put("tree","old");
            var before=new HashMap<>(store.memory);
            var released=new ArrayList<Integer>();
            assertThrows(IOException.class,()->Sources.saveTree(store.prefs,"tree","new",prior,requested,released::add));
            assertEquals(before,store.memory);
            assertEquals(2,store.commits);
            int added=requested & ~prior;
            assertEquals(added==0?List.of():List.of(added),released);
        }
    }

    @Test public void throwingCommitAlsoRollsBackAndPreservesTheOriginalError(){
        Store store=new Store();
        store.throwOnWrite=true;
        var released=new ArrayList<Integer>();
        var error=assertThrows(IllegalStateException.class,()->Sources.saveTree(store.prefs,"tree","new",READ,
                READ|WRITE,added->{released.add(added);throw new SecurityException();}));
        assertTrue(store.memory.isEmpty());
        assertEquals(List.of(WRITE),released);
        assertEquals(1,error.getSuppressed().length);
    }

    @Test public void successfulImportKeepsTheGrantAndDistinguishesReplacement() throws IOException {
        Store store=new Store();
        assertFalse(Sources.saveTree(store.prefs,"tree","saved",0,READ,ignored->fail()));
        assertTrue(Sources.saveTree(store.prefs,"tree","saved",READ,READ|WRITE,ignored->fail()));
        assertEquals(Map.of("tree","saved"),store.memory);
    }

    @Test public void failedSmbReplacementPreservesPreviousCiphertext(){
        Store store=new Store();
        store.memory.put("smb.key","original");
        store.fail=true;
        assertThrows(IOException.class,()->Sources.save(store.prefs,"smb.key","candidate"));
        assertEquals(Map.of("smb.key","original"),store.memory);
    }
}
