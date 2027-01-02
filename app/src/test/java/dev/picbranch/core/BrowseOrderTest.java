package dev.picbranch.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class BrowseOrderTest {
    @Test public void numericRunsCompareByValueThenPaddingWithoutOverflow(){
        List<String> expected=List.of("IMG_0.jpg","IMG_00.jpg","IMG_3.jpg","IMG_03.jpg",
                "IMG_28.jpg","IMG_28_2.jpg","IMG_28_10.jpg","IMG_100.jpg",
                "IMG_99999999.jpg","IMG_100000000.jpg",
                "IMG_999999999999999999999999999999999.jpg","IMG_1000000000000000000000000000000000.jpg");
        var actual=new ArrayList<>(expected);
        java.util.Collections.reverse(actual);
        actual.sort(Comparator.comparing(BrowseOrder::nameKey));
        assertEquals(expected,actual);
        assertEquals(BrowseOrder.nameKey("IMG_2.JPG"),BrowseOrder.nameKey("img_2.jpg"));
    }
}
