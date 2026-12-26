package dev.picbranch.source;

import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class SafRootOverlapTest {
    @Test public void onlyProvenMovesOutsideTheChildRootInvalidateItsIdentity(){
        var root=new Sources.SafRoot("local.child","primary:Pictures/Trip",false);
        String old="primary:Pictures/Trip/a.jpg";
        assertTrue(root.movedOutside(old,"primary:Pictures/Trip2/a.jpg"));
        assertFalse(root.movedOutside(old,"primary:Pictures/Trip/sub/a.jpg"));
        assertFalse(root.movedOutside(old,"PRIMARY:Pictures/TRIP/a.jpg"));
        assertFalse(root.movedOutside(old,"primary:Pictures/Trip/../other.jpg"));
        assertFalse(root.movedOutside(old,"opaque"));
        assertFalse(root.movedOutside("primary:Pictures/Unrelated/a.jpg","primary:Pictures/out.jpg"));
    }
    @Test public void exactVolumeAndDirectoryBoundariesProveEntireDeletedRoots(){
        assertTrue(Sources.externalStorageContains("primary:Pictures/Trip","primary:Pictures/Trip",false));
        assertTrue(Sources.externalStorageContains("primary:Pictures/Trip","primary:Pictures/Trip/Deep",false));
        assertTrue(Sources.externalStorageContains("primary:","primary:Pictures/Trip",false));
        assertFalse(Sources.externalStorageContains("primary:Pictures/Trip","primary:Pictures/Trip2/Deep",true));
        assertFalse(Sources.externalStorageContains("primary:Pictures/Trip","1000-1234:Pictures/Trip/Deep",true));
        assertFalse(Sources.externalStorageContains("primary:Pictures/Trip","PRIMARY:Pictures/trip/Deep",false));
        assertTrue(Sources.externalStorageContains("primary:Pictures/Trip","PRIMARY:Pictures/trip/Deep",true));
        assertFalse(Sources.externalStorageContains("primary:Pictures/Trip","primary:Pictures/Trip/../Other",false));
        assertFalse(Sources.externalStorageContains("opaque-root","opaque-document",false));
        assertTrue(Sources.externalStorageContains("opaque-root","opaque-document",true));
    }
}
