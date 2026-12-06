package dev.picbranch;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.StaticLayout;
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
            configure(title);
            configure(reference);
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

    @Test public void suffixWrapDoesNotFadeTheBasenameBeforeTheTextBoxEdge(){
        var instrumentation=InstrumentationRegistry.getInstrumentation();
        Context context=instrumentation.getTargetContext();
        instrumentation.runOnMainSync(()->{
            ThumbnailTitle title=new ThumbnailTitle(context);
            TextView reference=new TextView(context);
            configure(title);
            configure(reference);

            String basename="MMMMMMMM";
            // Give the platform a break opportunity before the suffix.
            String filename=basename+"\u200B.webp";
            float basenameWidth=Layout.getDesiredWidth(basename,reference.getPaint());
            float filenameWidth=Layout.getDesiredWidth(filename,reference.getPaint());
            float fadeWidth=18*reference.getResources().getDisplayMetrics().density;
            int width=Math.round((basenameWidth+fadeWidth+filenameWidth)/2);
            int fadeStart=(int)Math.floor(width-fadeWidth);
            assertTrue("The basename fits before the fade but the full title overflows",
                    basenameWidth<fadeStart && width<filenameWidth);

            StaticLayout naturallyWrapped=StaticLayout.Builder.obtain(filename,0,filename.length(),
                    reference.getPaint(),width).setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE).build();
            assertTrue("The plain layout wraps and leaves space after the basename",
                    naturallyWrapped.getLineCount()>1 && naturallyWrapped.getLineEnd(0)>=basename.length()
                            && naturallyWrapped.getLineRight(0)<=fadeStart);

            Bitmap plain=draw(reference,basename,width);
            Bitmap faded=draw(title,filename,width);
            try{
                assertEquals(plain.getHeight(),faded.getHeight());
                int lastLetterStart=(int)Math.ceil(Layout.getDesiredWidth(basename,0,basename.length()-1,reference.getPaint()));
                int tailInk=0,earlyFade=0,visibleSuffix=0;
                for(int y=0;y<plain.getHeight();y++)for(int x=0;x<width;x++){
                    int baseAlpha=Color.alpha(plain.getPixel(x,y));
                    int titleAlpha=Color.alpha(faded.getPixel(x,y));
                    if(x<fadeStart && baseAlpha>=220){
                        if(x>=lastLetterStart)tailInk++;
                        if(titleAlpha+2<baseAlpha)earlyFade++;
                    }else if(x>=fadeStart && baseAlpha==0 && titleAlpha>64){
                        visibleSuffix++;
                    }
                }
                assertTrue("The comparison includes opaque pixels from the final basename glyph",tailInk>0);
                assertEquals("No basename glyph fades before the final 18 dp",0,earlyFade);
                assertTrue("Suffix glyphs reach the fade region beside the actual text box edge",visibleSuffix>0);
            }finally{plain.recycle();faded.recycle();}
        });
    }

    private static void configure(TextView view){
        view.setTypeface(Typeface.MONOSPACE,Typeface.BOLD);
        view.setTextSize(14);
        view.setTextColor(Color.WHITE);
        view.setPadding(0,0,0,0);
        view.setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE);
        view.setTextDirection(View.TEXT_DIRECTION_LTR);
    }

    private static Bitmap draw(TextView view,String text){
        return draw(view,text,Math.round(90*view.getResources().getDisplayMetrics().density));
    }

    private static Bitmap draw(TextView view,String text,int width){
        view.setLayoutParams(new ViewGroup.LayoutParams(width,ViewGroup.LayoutParams.WRAP_CONTENT));
        view.setText(text);
        view.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
        view.layout(0,0,width,view.getMeasuredHeight());
        Bitmap bitmap=Bitmap.createBitmap(width,view.getHeight(),Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(bitmap));
        return bitmap;
    }
}
