package dev.picbranch.ui;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.Collections;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class ReaderCaptionViewTest {
    @Test public void longNamesFitOneLineWithoutMovingOrDroppingTheCounter() {
        var instrumentation=InstrumentationRegistry.getInstrumentation();
        Context context=instrumentation.getTargetContext();
        instrumentation.runOnMainSync(()->{
            ReaderCaptionView view=new ReaderCaptionView(context);
            new FrameLayout(context).addView(view,-1,-2);
            view.setTextSize(12);
            String folder=String.join(" ",Collections.nCopies(8,"A long 漫画 collection"));
            String file=String.join(" ",Collections.nCopies(8,"A long file name"))+".jpg";
            for(String template:new String[]{
                    "[${page}/${total}] ${folder} ${sep} ${file}",
                    "${folder} ${sep} ${file} [${page}/${total}]",
                    "${pathname} [${page}/${total}] ${width}×${height}"}){
                ReaderCaption.Content content=ReaderCaption.content(template,">",folder,file,folder+"/"+file,
                        8,200,1440,3200,128);
                view.show(content);
                int narrow=Math.round(230*context.getResources().getDisplayMetrics().density);
                measure(view,narrow);
                String visible=view.getText().toString();
                assertEquals(1,view.getLineCount());
                assertEquals(0,view.getLayout().getEllipsisCount(0));
                assertNull(view.getBackground());
                assertTrue(visible.contains("…"));
                assertTrue(visible.contains("[8/200]"));
                assertEquals(template.startsWith("["),visible.startsWith("[8/200]"));
                if(template.startsWith("${pathname}"))assertTrue(visible.endsWith("1440×3200"));
                assertEquals(content.text(),view.getContentDescription());

                int wide=(int)Math.ceil(android.text.Layout.getDesiredWidth(content.text(),view.getPaint()))
                        +view.getCompoundPaddingLeft()+view.getCompoundPaddingRight();
                measure(view,wide);
                assertEquals(content.text(),view.getText().toString());
                assertEquals(0,view.getLayout().getEllipsisCount(0));
            }
        });
    }

    private static void measure(View view,int width) {
        view.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
    }
}
