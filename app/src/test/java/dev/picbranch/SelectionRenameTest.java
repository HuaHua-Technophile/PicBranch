package dev.picbranch;

import dev.picbranch.core.Entry;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class SelectionRenameTest {
    @Test public void keepsFilenameExtensionsAndSelectionOrder(){
        assertEquals(List.of("Trip-01.WebP","Trip-02.mp4","Trip-03"),
                SelectionRename.names(" Trip ",List.of(file("B.WebP"),file("A.mp4"),file(".profile"))));
    }

    @Test public void rejectsPathSeparatorsAndNamesTooLongInUtf8(){
        assertTrue(SelectionRename.names("../new",List.of(file("old.png"))).isEmpty());
        assertTrue(SelectionRename.names("多".repeat(100),List.of(file("old.png"))).isEmpty());
    }

    private static Entry file(String name){return new Entry(name,name,"",false,17,24);}
}
