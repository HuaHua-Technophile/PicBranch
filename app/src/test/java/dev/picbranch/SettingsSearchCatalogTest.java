package dev.picbranch;

import dev.picbranch.SettingsSearchCatalog.Entry;
import dev.picbranch.SettingsSearchCatalog.Mode;
import dev.picbranch.SettingsSearchCatalog.Panel;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class SettingsSearchCatalogTest {
    @Test public void typographyFindsFourSpecificControlsAndSupportsModeContext(){
        assertEquals(List.of("HOME/名称字号","HOME/详情字号","EXPLORER/名称字号","EXPLORER/详情字号"),
                results("字号").stream().map(Entry::key).toList());
        SearchQuery query=new SearchQuery("首页 列表 字号");
        List<Entry> home=SettingsSearchCatalog.results(query);
        assertEquals(List.of("名称字号","详情字号"),home.stream().map(Entry::title).toList());
        for(Entry entry:home){
            assertEquals(Panel.HOME,entry.panel());
            assertEquals(Mode.LIST,SettingsSearchCatalog.modeFor(entry,query));
            assertSame(entry,SettingsSearchCatalog.byKey(entry.key()));
        }
        assertEquals(home,results("首页列表字号"));
        Entry explorer=only("资源管理器 缩略图 详情字号");
        assertEquals(Panel.EXPLORER,explorer.panel());
        assertEquals(Mode.GRID,SettingsSearchCatalog.modeFor(explorer,new SearchQuery("缩略图详情字号")));
    }

    @Test public void categoryAndModeOnlyQueriesLeaveTheOriginalEntrances(){
        assertTrue(results("").isEmpty());
        for(Panel panel:Panel.values())assertTrue(panel.title(),results(panel.title()).isEmpty());
        assertTrue(results("首页 列表").isEmpty());
        assertTrue(results("资源管理器 缩略图").isEmpty());
        assertNull(SettingsSearchCatalog.byKey("HOME/missing"));
    }

    @Test public void exclusiveLayoutControlsDoNotAppearInTheOtherMode(){
        assertEquals(Mode.LIST,only("首页 列表显示密度").mode());
        assertEquals(Mode.GRID,only("资源管理器 网格列数").mode());
        assertTrue(results("首页 列表 网格列数").isEmpty());
        assertEquals(Mode.LIST,only("首页 来源").mode());
    }

    @Test public void readerAndRenderingResultsUseTheirCanonicalControl(){
        assertEquals(Panel.READER,only("双击操作").panel());
        assertEquals("缩放采样",only("ＬＡＮＣＺＯＳ").anchor());
        assertEquals("透明区域",only("棋盘格").anchor());
        assertEquals(Panel.ADJUSTMENTS,only("对比度").panel());
    }

    @Test public void dependentAndVirtualizedControlsHaveVisibleFallbacks(){
        Entry fill=only("首页 留白填充");
        assertEquals("封面显示方式",fill.fallback());
        assertTrue(fill.condition().contains("等比完整显示"));
        Entry position=only("初始位置");
        assertEquals("固定缩放位置",position.fallback());
        Entry progress=only("首页 阅读进度");
        assertEquals("画册展示字段",progress.fallback());
        assertTrue(progress.condition().contains("张数"));
    }

    private static Entry only(String text){
        List<Entry> matches=results(text);
        assertEquals(text,1,matches.size());
        return matches.get(0);
    }

    private static List<Entry> results(String text){return SettingsSearchCatalog.results(new SearchQuery(text));}
}
