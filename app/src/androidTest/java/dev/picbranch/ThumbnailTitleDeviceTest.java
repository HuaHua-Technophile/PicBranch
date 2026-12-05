package dev.picbranch;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import static org.junit.Assert.*;

public final class ThumbnailTitleDeviceTest {
    @Test public void masksOnlyTheLastVisibleLineAndLeavesShortNamesIntact(){
        var instrumentation=InstrumentationRegistry.getInstrumentation();
        Context context=instrumentation.getTargetContext();
        instrumentation.runOnMainSync(()->{
            ThumbnailTitle title=new ThumbnailTitle(context);
            TextView reference=new TextView(context);
            assertEquals(1,title.getMaxLines());
            for(int lines=1;lines<=3;lines++){
                title.setTitleLines(lines);
                reference.setMaxLines(lines);
                String longName="MMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMM";
                Bitmap faded=draw(title,longName),plain=draw(reference,longName);
                try{
                    assertEquals(plain.getHeight(),faded.getHeight());
                    assertTrue(title.getLayout().getLineEnd(lines-1)<longName.length());
                    int lastTop=title.getTotalPaddingTop()+title.getLayout().getLineTop(lines-1);
                    int lighter=0,solid=0;
                    for(int y=0;y<faded.getHeight();y++)for(int x=0;x<faded.getWidth();x++){
                        int original=Color.alpha(plain.getPixel(x,y));
                        int result=Color.alpha(faded.getPixel(x,y));
                        if(y<lastTop)assertEquals(original,result);
                        else if(original>220 && result>0 && result<original)lighter++;
                        else if(original>220 && result==original)solid++;
                    }
                    assertTrue("The end of the last line contains intermediate alpha",lighter>0);
                    assertTrue("The start of the last line stays opaque",solid>0);
                }finally{faded.recycle();plain.recycle();}
            }
            Bitmap shortTitle=draw(title,"短文件"),plainTitle=draw(reference,"短文件");
            try{assertTrue(shortTitle.sameAs(plainTitle));}
            finally{shortTitle.recycle();plainTitle.recycle();}
        });
    }

    private static Bitmap draw(TextView view,String text){
        int width=Math.round(90*view.getResources().getDisplayMetrics().density);
        view.setLayoutParams(new ViewGroup.LayoutParams(width,ViewGroup.LayoutParams.WRAP_CONTENT));
        view.setText(text);
        view.setTypeface(Typeface.MONOSPACE,Typeface.BOLD);
        view.setTextSize(14);
        view.setTextColor(Color.WHITE);
        view.setPadding(0,0,0,0);
        view.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_SIMPLE);
        view.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
        view.layout(0,0,width,view.getMeasuredHeight());
        Bitmap bitmap=Bitmap.createBitmap(width,view.getHeight(),Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(bitmap));
        return bitmap;
    }
}
