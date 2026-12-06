package dev.picbranch;

import android.content.Context;
import android.content.res.Configuration;
import android.text.Layout;
import android.view.View;
import android.widget.TextView;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.ExplorerDisplay.Field;
import dev.picbranch.ExplorerMetadata.Label;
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

            int width = widthFor(context, first) + caption.getPaddingLeft() + caption.getPaddingRight();
            assertEquals(List.of(first, second), visibleLinesAt(caption, width));
            TextView details = (TextView)caption.getChildAt(0);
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
            caption.setTone(true, true);
            visibleLinesAt(caption, widthFor(context, FILE));

            float density = context.getResources().getDisplayMetrics().density;
            for(TextView label : List.of((TextView)caption.getChildAt(0), findTitle(caption))){
                float radius = label.getShadowRadius() / density;
                assertTrue("Photo text retains a narrow shadow", radius > 0f && radius <= 1.5f);
            }
        });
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
