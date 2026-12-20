package dev.picbranch;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.text.Layout;
import android.view.View;
import android.widget.TextView;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.ExplorerDisplay.Field;
import dev.picbranch.ExplorerMetadata.Label;
import dev.picbranch.TextEffect.Level;
import dev.picbranch.TextEffect.Mode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.FutureTask;
import java.util.function.Consumer;
import org.junit.Test;
import static org.junit.Assert.*;

public final class ExplorerCaptionDeviceTest {
    private static final int TITLE_SP = 13;
    private static final int DETAIL_SP = 10;
    private static final String SIZE = "2 MB";
    private static final String PATH = "Earth Atlas / Lakes";
    private static final String FILE = "Lake.webp";
    private static final Label DATE = new Label(
            "Modification des attributs : 05/12/26 14:30",
            "Mod. 05/12/26 14:30",
            "05/12/26");

    @Test public void gridMovesACompleteTimestampToTheNextLineAndPacksItAgainWhenWidened() throws Exception {
        onMain(context -> {
            ExplorerCaption caption = new ExplorerCaption(context, false, TITLE_SP, DETAIL_SP);
            caption.setDetailLimit(2);
            bind(caption, List.of(Field.SIZE, Field.CHANGED, Field.NAME), FILE,
                    Map.of(Field.SIZE, Label.plain(SIZE), Field.CHANGED, DATE));
            String combined = SIZE + " · " + DATE.full();
            int narrow = widthFor(context, DATE.full());
            int wide = widthFor(context, combined);
            assertTrue("A compact date would fit beside the size, but the full date fits on its own",
                    widthFor(context, SIZE + " · " + DATE.compact()) <= narrow && narrow < wide);

            assertEquals(List.of(combined, FILE), visibleLinesAt(caption, wide));
            assertEquals(List.of(SIZE, DATE.full(), FILE), visibleLinesAt(caption, narrow));
            assertEquals(List.of(combined, FILE), visibleLinesAt(caption, wide));
        });
    }

    @Test public void largeTextUsesShorterCompleteDateValuesInNarrowerColumns() throws Exception {
        onMain(context -> {
            Configuration largerText = new Configuration(context.getResources().getConfiguration());
            largerText.fontScale = 1.65f;
            Context scaled = context.createConfigurationContext(largerText);
            ExplorerCaption caption = new ExplorerCaption(scaled, false, TITLE_SP, DETAIL_SP);
            caption.setDetailLimit(2);
            bind(caption, List.of(Field.CHANGED, Field.NAME), ".webp", Map.of(Field.CHANGED, DATE));

            // Give three and four cards the same total space, independent of device density or font.
            int rowWidth = 3 * widthFor(scaled, DATE.compact());
            int threeColumns = rowWidth / 3;
            int fourColumns = rowWidth / 4;
            assertTrue(threeColumns < widthFor(scaled, DATE.full()));
            assertTrue(widthFor(scaled, DATE.dateOnly()) <= fourColumns && fourColumns < threeColumns);

            assertEquals(List.of(DATE.compact(), ".webp"), visibleLinesAt(caption, threeColumns));
            assertEquals(List.of(DATE.dateOnly(), ".webp"), visibleLinesAt(caption, fourColumns));
            assertEquals(List.of(DATE.compact(), ".webp"), visibleLinesAt(caption, threeColumns));

            bind(caption, List.of(Field.CHANGED, Field.NAME), "A", Map.of(Field.CHANGED, DATE));
            int tooNarrow = widthFor(scaled, DATE.dateOnly())
                    - Math.round(8 * scaled.getResources().getDisplayMetrics().density);
            assertEquals(List.of("A"), visibleLinesAt(caption, tooNarrow));
            assertEquals(List.of(DATE.compact(), "A"), visibleLinesAt(caption, threeColumns));
        });
    }

    @Test public void compactOverlayKeepsACompleteTitleLineEvenWhenMetadataPrecedesIt() throws Exception {
        onMain(context -> {
            Configuration font = new Configuration(context.getResources().getConfiguration());
            font.fontScale = 2f;
            Context scaled = context.createConfigurationContext(font);
            ExplorerCaption caption = new ExplorerCaption(scaled, false, TITLE_SP, DETAIL_SP);
            caption.setThumbnailInsets(true);
            caption.setDetailLimit(2);
            // The extension is a visible title even when the file-name field is disabled.
            bind(caption, List.of(Field.SIZE, Field.MODIFIED, Field.CREATED, Field.LOCATION, Field.NAME), ".webp",
                    Map.of(Field.SIZE, Label.plain(SIZE), Field.MODIFIED, Label.plain("14:30"),
                            Field.CREATED, Label.plain("08:20"), Field.LOCATION, Label.plain("Atlas")));

            int cardSize = Math.round(70 * scaled.getResources().getDisplayMetrics().density);
            measureAndLayout(caption, cardSize, View.MeasureSpec.makeMeasureSpec(cardSize, View.MeasureSpec.AT_MOST));
            TextView title = findTitle(caption);
            assertTrue("The extension has a complete first line in the short overlay",
                    title.getMeasuredHeight() >= title.getLayout().getLineBottom(0));
            assertTrue("The title stays inside the measured overlay", title.getBottom() <= caption.getHeight());

            measureAndLayout(caption, cardSize, View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            assertTrue("Removing the height constraint restores the earlier location row",
                    visibleLines(caption).contains("Atlas"));
            assertTrue("The same title still fits after remeasurement",
                    title.getMeasuredHeight() >= title.getLayout().getLineBottom(0));
        });
    }

    @Test public void overlayWithoutTitleDoesNotShowPartOfTheSecondMetadataLine() throws Exception {
        onMain(context -> {
            ExplorerCaption caption = new ExplorerCaption(context, false, TITLE_SP, DETAIL_SP);
            caption.setThumbnailInsets(true);
            caption.setDetailLimit(2);
            String first = "14:30";
            String second = "08:20";
            bind(caption, List.of(Field.MODIFIED, Field.CREATED, Field.NAME), "",
                    Map.of(Field.MODIFIED, Label.plain(first), Field.CREATED, Label.plain(second)));

            TextView details = (TextView)caption.getChildAt(0);
            int width = widthFor(context, first) + caption.getPaddingLeft() + caption.getPaddingRight()
                    + details.getCompoundPaddingLeft() + details.getCompoundPaddingRight();
            assertEquals(List.of(first, second), visibleLinesAt(caption, width));
            int firstLine = details.getLayout().getLineBottom(0);
            int bothLines = details.getLayout().getLineBottom(1);
            int inset = caption.getPaddingTop() + caption.getPaddingBottom()
                    + details.getCompoundPaddingTop() + details.getCompoundPaddingBottom();
            int shortHeight = inset + firstLine + (bothLines - firstLine) / 2;

            measureAndLayout(caption, width, View.MeasureSpec.makeMeasureSpec(shortHeight, View.MeasureSpec.AT_MOST));
            assertEquals(List.of(first), visibleLines(caption));
            assertEquals("Spare height does not expose part of the second line", inset + firstLine, caption.getHeight());
            assertEquals(List.of(first, second), visibleLinesAt(caption, width));
        });
    }

    @Test public void reorderingMovesTheLocationAndDoesNotLeaveRowsBehind() throws Exception {
        onMain(context -> {
            ExplorerCaption caption = new ExplorerCaption(context, false, TITLE_SP, DETAIL_SP);
            int wide = widthFor(context, DATE.full() + " · " + SIZE + " · " + PATH);
            Map<Field, Label> values = Map.of(Field.SIZE, Label.plain(SIZE),
                    Field.CHANGED, DATE, Field.LOCATION, Label.plain(PATH));
            bind(caption, List.of(Field.SIZE, Field.LOCATION, Field.NAME, Field.CHANGED), FILE, values);
            assertEquals(List.of(SIZE, PATH, FILE, DATE.full()), visibleLinesAt(caption, wide));

            bind(caption, List.of(Field.CHANGED, Field.NAME, Field.SIZE, Field.LOCATION), FILE, values);
            assertEquals(List.of(DATE.full(), FILE, SIZE, PATH), visibleLinesAt(caption, wide));

            bind(caption, List.of(Field.CHANGED, Field.NAME, Field.SIZE, Field.LOCATION), FILE,
                    Map.of(Field.SIZE, Label.plain("0 B")));
            assertEquals(List.of(FILE, "0 B"), visibleLinesAt(caption, wide));
        });
    }

    @Test public void listKeepsTheOriginalFullLabelAndFieldOrder() throws Exception {
        onMain(context -> {
            ExplorerCaption caption = new ExplorerCaption(context, true, TITLE_SP, DETAIL_SP);
            bind(caption, List.of(Field.CHANGED, Field.SIZE, Field.LOCATION, Field.NAME), FILE,
                    Map.of(Field.CHANGED, DATE, Field.SIZE, Label.plain(SIZE),
                            Field.LOCATION, Label.plain(PATH)));
            String original = DATE.full() + " · " + SIZE;
            assertEquals(List.of(original, PATH, FILE), visibleLinesAt(caption, widthFor(context, original)));
            // The original list text still contains its full label even when it wraps.
            visibleLinesAt(caption, widthFor(context, DATE.compact()));
            TextView details = (TextView)caption.getChildAt(0);
            assertEquals(original, details.getText().toString());
        });
    }

    @Test public void photoTitleAndMetadataUseATightTextShadow() throws Exception {
        onMain(context -> {
            ExplorerCaption caption = new ExplorerCaption(context, false, TITLE_SP, DETAIL_SP);
            bind(caption, List.of(Field.SIZE, Field.NAME), FILE, Map.of(Field.SIZE, Label.plain(SIZE)));
            caption.setTone(true, true, TextEffect.DEFAULT);
            visibleLinesAt(caption, widthFor(context, FILE));

            float density = context.getResources().getDisplayMetrics().density;
            for(TextView label : List.of((TextView)caption.getChildAt(0), findTitle(caption))){
                float radius = label.getShadowRadius() / density;
                assertTrue("Photo text retains a narrow shadow", radius > 0f && radius <= 1.5f);
            }
        });
    }

    @Test public void photoTitleAndMetadataSwitchEffectsWithoutRebinding() throws Exception {
        onMain(context -> {
            float density=context.getResources().getDisplayMetrics().density;
            ExplorerCaption caption=new ExplorerCaption(context,false,20,18);
            bind(caption,List.of(Field.SIZE,Field.NAME),FILE,Map.of(Field.SIZE,Label.plain(SIZE)));
            assertEquals(List.of(SIZE,FILE),visibleLinesAt(caption,Math.round(260*density)));
            TextView title=findTitle(caption),metadata=(TextView)caption.getChildAt(0);
            TextEffect fineShadow=TextEffect.DEFAULT.withMode(Mode.SHADOW).withLevel(Level.FINE);
            TextEffect fineOutline=fineShadow.withMode(Mode.OUTLINE).withLevel(Level.FINE);
            TextEffect strongOutline=fineOutline.withLevel(Level.STRONG);

            for(TextView label:List.of(title,metadata)){
                caption.setTone(true,true,TextEffect.DEFAULT);
                assertEquals(1.25f,label.getShadowRadius()/density,.01f);
                caption.setTone(true,true,fineShadow);
                assertEquals(.75f,label.getShadowRadius()/density,.01f);

                caption.setTone(true,true,fineOutline);
                assertEquals(0f,label.getShadowRadius(),0f);
                int fineInk=inkPixels(label);
                caption.setTone(true,true,strongOutline);
                assertTrue("A stronger outline adds visible pixels",inkPixels(label)>fineInk);
                caption.setTone(false,true,strongOutline);
                assertTrue("A placeholder thumbnail has no outline",inkPixels(label)<fineInk);

                caption.setTone(true,true,strongOutline.withMode(Mode.SHADOW));
                assertEquals("The shadow level was remembered independently",.75f,label.getShadowRadius()/density,.01f);
            }
        });
    }

    @Test public void outlineOnAnOverflowingTitleFadesAtTheSameEdgeAsTheFill() throws Exception {
        onMain(context -> {
            float density=context.getResources().getDisplayMetrics().density;
            ExplorerCaption caption=new ExplorerCaption(context,false,TITLE_SP,DETAIL_SP);
            caption.setThumbnailInsets(true);
            String stem="MMMMMMMMM";
            String file=stem+"\u200B.webp";
            bind(caption,List.of(Field.NAME),file,Map.of());
            caption.setTone(true,true,TextEffect.DEFAULT.withMode(Mode.OUTLINE).withLevel(Level.STRONG));
            TextView title=findTitle(caption);
            int width=Math.round((Layout.getDesiredWidth(stem,title.getPaint())
                    +Layout.getDesiredWidth(file,title.getPaint()))/2f);
            visibleLinesAt(caption,width+caption.getPaddingLeft()+caption.getPaddingRight()
                    +title.getCompoundPaddingLeft()+title.getCompoundPaddingRight());
            assertTrue(title.getLayout().getLineEnd(0)<file.length());
            Bitmap drawn=render(title);
            try{
                int fadeWidth=Math.round(18*density);
                int edgeWidth=Math.max(1,Math.round(density));
                int edge=drawn.getWidth()-title.getCompoundPaddingRight();
                int fadeInk=0;
                int peakEdgeAlpha=0;
                for(int y=0;y<drawn.getHeight();y++){
                    for(int x=edge-fadeWidth;x<drawn.getWidth();x++){
                        int pixel=drawn.getPixel(x,y);
                        int alpha=Color.alpha(pixel);
                        if(alpha>=32 && Color.red(pixel)<128 && Color.green(pixel)<128 && Color.blue(pixel)<128)fadeInk++;
                        if(x>=edge-edgeWidth)peakEdgeAlpha=Math.max(peakEdgeAlpha,alpha);
                    }
                }
                assertTrue("The fade region contains actual outline pixels",fadeInk>0);
                assertTrue("No stroke or fill remains opaque at the title edge",peakEdgeAlpha<48);
            }finally{drawn.recycle();}
        });
    }

    @Test public void shadeTracksOneAndFourActualLinesAndClearsOnReuse() throws Exception {
        onMain(context -> {
            ExplorerCaption caption=new ExplorerCaption(context,false,TITLE_SP,DETAIL_SP);
            caption.setThumbnailInsets(true);
            caption.setDetailLimit(2);
            int width=widthFor(context,"2026-12-20 12:34:56  1234567890");
            int height=View.MeasureSpec.makeMeasureSpec(4096,View.MeasureSpec.AT_MOST);
            bind(caption,List.of(Field.NAME),FILE,Map.of());
            measureAndLayout(caption,width,height);
            assertEquals(List.of(FILE),visibleLines(caption));
            int one=caption.getHeight();
            assertEquals(0,bottomAlpha(caption));
            caption.setShaded(true);
            assertGradient(caption);
            bind(caption,List.of(Field.SIZE,Field.MODIFIED,Field.LOCATION,Field.NAME),FILE,
                    Map.of(Field.SIZE,Label.plain("1234567890123456789 MB"),
                            Field.MODIFIED,Label.plain("2026-12-20 12:34:56"),Field.LOCATION,Label.plain(PATH)));
            measureAndLayout(caption,width,height);
            assertEquals(4,visibleLines(caption).size());
            assertTrue(caption.getHeight()>one*2);
            assertGradient(caption);
            caption.setShaded(false);
            assertEquals(0,bottomAlpha(caption));
            caption.setShaded(true);
            caption.clear();
            measureAndLayout(caption,width,height);
            assertEquals(0,bottomAlpha(caption));
        });
    }

    private static int bottomAlpha(View caption){
        Bitmap drawn=render(caption);
        try{return Color.alpha(drawn.getPixel(0,drawn.getHeight()-1));}
        finally{drawn.recycle();}
    }

    private static void assertGradient(View caption){
        Bitmap drawn=render(caption);
        try{
            int bottom=drawn.getHeight()-1;
            assertEquals(0,Color.alpha(drawn.getPixel(0,0)));
            int mid=Color.alpha(drawn.getPixel(0,bottom/2));
            assertTrue(mid>0 && mid<120);
            assertTrue(Color.alpha(drawn.getPixel(0,bottom))>=165);
        }finally{drawn.recycle();}
    }

    private static Bitmap render(View label){
        Bitmap image=Bitmap.createBitmap(label.getWidth(),label.getHeight(),Bitmap.Config.ARGB_8888);
        label.draw(new Canvas(image));
        return image;
    }

    private static int inkPixels(TextView label){
        Bitmap image=render(label);
        try{
            int count=0;
            for(int y=0;y<image.getHeight();y++){
                for(int x=0;x<image.getWidth();x++){
                    if(Color.alpha(image.getPixel(x,y))>=128)count++;
                }
            }
            return count;
        }finally{image.recycle();}
    }

    private static void onMain(Consumer<Context> test) throws Exception {
        var instrumentation = InstrumentationRegistry.getInstrumentation();
        FutureTask<Void> check = new FutureTask<>(() -> {
            test.accept(instrumentation.getTargetContext());
            return null;
        });
        instrumentation.runOnMainSync(check);
        check.get();
    }

    private static void bind(ExplorerCaption caption, List<Field> fieldOrder, String title, Map<Field, Label> values) {
        caption.bind(fieldOrder, title, field -> values.getOrDefault(field, Label.plain("")));
    }

    private static int widthFor(Context context, String text) {
        TextView probe = new TextView(context);
        probe.setTextSize(DETAIL_SP);
        return (int)Math.ceil(Layout.getDesiredWidth(text, probe.getPaint())
                + 4 * context.getResources().getDisplayMetrics().density);
    }

    private static List<String> visibleLinesAt(ExplorerCaption caption, int width) {
        measureAndLayout(caption, width, View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        return visibleLines(caption);
    }

    private static void measureAndLayout(ExplorerCaption caption, int width, int heightSpec) {
        caption.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), heightSpec);
        caption.layout(0, 0, width, caption.getMeasuredHeight());
    }

    private static TextView findTitle(ExplorerCaption caption) {
        for (int index = 0; index < caption.getChildCount(); index++) {
            if (caption.getChildAt(index) instanceof ThumbnailTitle title) return title;
        }
        throw new AssertionError("Thumbnail caption has no title view");
    }

    private static List<String> visibleLines(ExplorerCaption caption) {
        List<String> result = new ArrayList<>();
        for (int childIndex = 0; childIndex < caption.getChildCount(); childIndex++) {
            if (!(caption.getChildAt(childIndex) instanceof TextView child) || child.getVisibility() != View.VISIBLE) continue;
            Layout layout = child.getLayout();
            assertNotNull("Every visible caption row is laid out", layout);
            int top = child.getTotalPaddingTop();
            int bottom = child.getHeight() - child.getCompoundPaddingBottom();
            int lineCount = Math.min(child.getMaxLines(), layout.getLineCount());
            for (int line = 0; line < lineCount && top + layout.getLineBottom(line) <= bottom; line++) {
                int end = layout.getLineVisibleEnd(line);
                if (layout.getEllipsisCount(line) > 0) {
                    end = Math.min(end, layout.getLineStart(line) + layout.getEllipsisStart(line));
                }
                String text = layout.getText().subSequence(layout.getLineStart(line), end).toString();
                result.add(text.replace('\u00A0', ' ').replace('\u202F', ' ').replace("\u2060", "").trim());
            }
        }
        return result;
    }
}
