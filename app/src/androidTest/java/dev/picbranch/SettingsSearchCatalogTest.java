package dev.picbranch;

import dev.picbranch.SettingsSearchCatalog.Entry;
import dev.picbranch.SettingsSearchCatalog.Mode;
import dev.picbranch.SettingsSearchCatalog.Panel;
import android.content.Context;
import android.os.SystemClock;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.runner.RunWith;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class SettingsSearchCatalogTest {
    private Context context;
    private String previousLanguage;
    private SettingsSearchCatalog catalog;

    @Before public void useChineseResources(){
        context=ApplicationProvider.getApplicationContext();
        previousLanguage=AppLanguage.selection(context);
        selectLanguage("zh-Hans","zh");
    }

    @After public void restoreLanguage(){
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->AppLanguage.set(context,previousLanguage));
    }

    private void selectLanguage(String tag,String language){
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->AppLanguage.set(context,tag));
        for(int i=0;i<40 && !language.equals(AppLanguage.locale().getLanguage());i++)SystemClock.sleep(25);
        assertEquals(language,AppLanguage.locale().getLanguage());
        catalog=new SettingsSearchCatalog();
    }

    @Test public void searchKeysSurviveLocaleChangesAndUseLocalizedAliases(){
        String key=only("缩放采样").key();
        selectLanguage("en","en");
        Entry sampling=only("bilinear");
        assertEquals(key,sampling.key());
        assertEquals("Zoom sampling",sampling.anchor());
        assertTrue(results("法语").isEmpty());
    }
    @Test public void typographyFindsFourSpecificControlsAndSupportsModeContext(){
        assertEquals(List.of("HOME/名称字号","HOME/详情字号","EXPLORER/名称字号","EXPLORER/详情字号"),
                results("字号").stream().map(SettingsSearchCatalogTest::displayPath).toList());
        SearchQuery query=new SearchQuery("首页 列表 字号");
        List<Entry> home=catalog.results(query);
        assertEquals(List.of("名称字号","详情字号"),home.stream().map(Entry::title).toList());
        for(Entry entry:home){
            assertEquals(Panel.HOME,entry.panel());
            assertEquals(Mode.LIST,SettingsSearchCatalog.modeFor(entry,query));
            assertSame(entry,catalog.byKey(entry.key()));
        }
        assertEquals(home,results("首页列表字号"));
        Entry explorer=only("资源管理器 缩略图 详情字号");
        assertEquals(Panel.EXPLORER,explorer.panel());
        assertEquals(Mode.GRID,SettingsSearchCatalog.modeFor(explorer,new SearchQuery("缩略图详情字号")));
    }

    @Test public void categoryAndModeOnlyQueriesResolveToPanelEntrances(){
        assertTrue(results("").isEmpty());
        for(Panel panel:Panel.values()){
            Entry result=only(panel.title());
            assertEquals(panel,result.panel());
            assertTrue(result.panelLink());
        }
        assertEquals(Panel.RENDER,only("渲染设置").panel());
        assertEquals(Panel.ADJUSTMENTS,only("调色").panel());
        Entry home=only("首页 列表");
        assertEquals(Mode.LIST,SettingsSearchCatalog.modeFor(home,new SearchQuery("首页 列表")));
        assertSame(home,only("首页列表"));
        Entry explorer=only("资源管理器 详细信息");
        assertEquals(Mode.LIST,SettingsSearchCatalog.modeFor(explorer,new SearchQuery("资源管理器 详细信息")));
        assertNull(catalog.byKey("HOME/missing"));
    }

    @Test public void exclusiveLayoutControlsDoNotAppearInTheOtherMode(){
        assertEquals(Mode.LIST,only("首页 列表显示密度").mode());
        assertEquals(Mode.GRID,only("资源管理器 网格列数").mode());
        assertTrue(results("首页 列表 网格列数").isEmpty());
        assertEquals(Mode.LIST,only("首页 来源").mode());
    }

    @Test public void readerAndRenderingResultsUseTheirCanonicalControl(){
        assertEquals(Panel.READER,only("双击操作").panel());
        Entry singleTap=only("点按两侧翻页");
        assertEquals(Panel.READER,singleTap.panel());
        assertEquals("单击分区",singleTap.anchor());
        assertTrue(results("上下翻页").contains(singleTap));
        assertEquals("缩放采样",only("ＬＡＮＣＺＯＳ").anchor());
        assertEquals("透明区域",only("棋盘格").anchor());
        assertEquals(Panel.ADJUSTMENTS,only("对比度").panel());
        assertEquals(Panel.ADJUSTMENTS,only("渲染设置 亮度").panel());
    }

    @Test public void presetsAndGroupTitlesLandOnAnExistingOwner(){
        for(String preset:List.of("三列","３ 列","3列")){
            assertEquals(List.of("HOME/网格列数","EXPLORER/网格列数"),results(preset).stream().map(SettingsSearchCatalogTest::displayPath).toList());
        }
        assertEquals("基础滤镜",only("不用滤镜").anchor());
        assertEquals("透明区域",only("同自定义颜色").anchor());
        assertEquals("解码与采样",only("解码与采样").anchor());
        assertEquals("翻页与显示",only("翻页与显示").anchor());
        assertEquals("解码与采样",only("基础滤镜").group());
    }

    @Test public void sameTitleResultsKeepTheirScopeAndCanonicalIds(){
        assertEquals(List.of("HOME/自定义颜色","RENDER/自定义颜色"),
                results("自定义颜色").stream().filter(e->e.title().equals("自定义颜色")).map(SettingsSearchCatalogTest::displayPath).toList());
        assertEquals(List.of(Panel.values()),results("恢复默认值").stream().map(Entry::panel).toList());
        for(Entry reset:results("恢复默认值"))assertEquals(SettingsDefaults.label(),reset.anchor());
        assertEquals(Panel.RENDER,only("渲染设置 恢复默认值").panel());
        assertEquals(catalog.all().size(),
                catalog.all().stream().map(SettingsSearchCatalogTest::displayPath).distinct().count());
    }

    @Test public void titleMatchRanksAheadOfPrefixesAliasesAndPaths(){
        SearchQuery query=new SearchQuery("颜色");
        int exact=SettingsSearchCatalog.score(query,"颜色","","");
        int prefix=SettingsSearchCatalog.score(query,"颜色值","","");
        int contains=SettingsSearchCatalog.score(query,"自定义颜色","","");
        int alias=SettingsSearchCatalog.score(query,"RGB","颜色","");
        int path=SettingsSearchCatalog.score(query,"透明区域","","颜色");
        assertTrue(exact>prefix && prefix>contains && contains>alias && alias>path && path>=0);
        assertEquals(-1,SettingsSearchCatalog.score(query,"透明区域","",""));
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

    @Test public void textEffectAndLegacyAliasesSearchTheGlobalPanel(){
        int effect=R.string.pb_settings_global_text_effect_mode;
        int strength=R.string.pb_settings_thumbnail_text_strength;
        List<String> queries=List.of(AppLanguage.text(effect),AppLanguage.text(strength),"叠字效果","描边");
        for(String query:queries){
            int expected=query.equals(AppLanguage.text(strength))?strength:effect;
            List<Entry> matches=results(query);
            Entry match=matches.stream().filter(entry->entry.titleId()==expected).findFirst()
                    .orElseThrow(()->new AssertionError(query));
            assertEquals(Panel.TEXT_EFFECT,match.panel());
            assertEquals(Mode.CURRENT,match.mode());
            assertEquals(AppLanguage.text(expected),match.anchor());
            assertNull(match.fallback());
            assertTrue(matches.stream().noneMatch(entry->entry.panel()==Panel.EXPLORER));
        }
    }

    private static String displayPath(Entry entry){return entry.panel().name()+"/"+entry.title();}

    private Entry only(String text){
        List<Entry> matches=results(text);
        assertEquals(text,1,matches.size());
        return matches.get(0);
    }

    private List<Entry> results(String text){return catalog.results(new SearchQuery(text));}
}
