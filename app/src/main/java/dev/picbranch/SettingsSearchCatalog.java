package dev.picbranch;

import dev.picbranch.render.RenderChoices;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/** Destinations in settings panels, using the same ranking rules as their top-level controls. */
final class SettingsSearchCatalog {
    enum Panel {
        HOME("首页显示","浏览","首页 画册 相册"),
        EXPLORER("资源管理器显示","浏览","资源管理器 文件管理 文件夹 文件"),
        READER("阅读与导航","看图","阅读 看图设置"),
        RENDER("画质与背景","看图","渲染设置 画质"),
        ADJUSTMENTS("图像调整","看图","调色");

        private final String title,section,aliases;

        Panel(String title,String section,String aliases){
            this.title=title;this.section=section;this.aliases=aliases;
        }

        String title(){return title;}
        String section(){return section;}
    }

    enum Mode { CURRENT, GRID, LIST }

    record Entry(Panel panel,String title,String anchor,String fallback,Mode mode,String keywords,String condition,String group) {
        Entry(Panel panel,String title,String anchor,String fallback,Mode mode,String keywords,String condition){
            this(panel,title,anchor,fallback,mode,keywords,condition,null);
        }

        String key(){return panel.name()+"/"+title;}
        boolean panelLink(){return anchor==null;}
        RenderChoices directChoice(){return panel==Panel.RENDER?RenderChoices.byTitle(title):null;}
    }

    private record Hit(Entry entry,int score) {}
    private static final String GRID_TERMS="缩略图 网格";
    private static final String LIST_TERMS="详细信息 列表";
    private static final String LIST_DENSITY="列表显示密度";
    private static final String COVER_FIT="封面显示方式";
    private static final String COVER_FILL="留白填充";
    private static final String HOME_FIELDS="画册展示字段";
    private static final String EXPLORER_FIELDS="展示字段";
    private static final String CUSTOM_COLOR="自定义颜色";
    static final String RENDER_COLOR_CONDITION="「看图背景」选「自定义」，或「透明区域」选「同自定义颜色」后可用";
    private static final String RESET=SettingsDefaults.LABEL;
    private static final List<Entry> ENTRIES=entries();

    private SettingsSearchCatalog(){}

    static List<Entry> all(){return ENTRIES;}

    static List<Entry> results(SearchQuery search){
        SearchQuery query=search.forSettings();
        if(query.isEmpty())return List.of();
        List<Hit> matches=new ArrayList<>();
        for(Entry entry:ENTRIES){
            int rank=score(query,entry);
            if(rank>=0)matches.add(new Hit(entry,rank));
        }
        matches.sort(Comparator.comparingInt(Hit::score).reversed());
        return matches.stream().map(Hit::entry).collect(Collectors.toList());
    }

    static int score(SearchQuery search,String title,String keywords,String path){
        SearchQuery query=search.forSettings();
        if(query.isEmpty() || !query.matches(title,keywords,path))return -1;
        int rank=query.titleRank(title);
        if(rank>0)return rank;
        return query.matches(title,keywords)?200:100;
    }

    static int score(SearchQuery search,Entry entry){
        SearchQuery query=search.forSettings();
        Panel panel=entry.panel();
        boolean display=displayPanel(panel);
        Mode wanted=requestedMode(query);
        if(display && wanted!=Mode.CURRENT && entry.mode()!=Mode.CURRENT && entry.mode()!=wanted)return -1;
        String modes=display?terms(entry.mode()):"";
        String context=panel.section+" "+panel.title+" "+panel.aliases+" "+modes;
        if(entry.panelLink()){
            String panelTerms=display?panel.aliases+" "+compactModes(panel):panel.aliases;
            return score(query,entry.title(),panelTerms,context);
        }

        // A query for a panel, mode or group can land on its entrance.
        if(query.matches(context) || display && query.matches(compactModes(panel)))return -1;
        String path=entry.group()==null?context:context+" "+entry.group();
        if(entry.group()!=null && query.matches(path))return -1;
        // The same adjustment controls also appear at the end of the rendering dialog.
        if(panel==Panel.ADJUSTMENTS && !entry.title().equals(RESET)){
            String renderContext=Panel.RENDER.title+" "+Panel.RENDER.aliases;
            if(query.matches(renderContext))return -1;
            path+=" "+renderContext;
        }
        return score(query,entry.title(),entry.keywords(),path);
    }

    static Entry byKey(String key){
        for(Entry entry:ENTRIES)if(entry.key().equals(key))return entry;
        return null;
    }

    static Mode modeFor(Entry entry,SearchQuery query){
        return displayPanel(entry.panel()) && entry.mode()==Mode.CURRENT?requestedMode(query):entry.mode();
    }

    private static Mode requestedMode(SearchQuery query){
        boolean grid=query.contains("缩略图") || query.contains("网格");
        boolean list=query.contains("详细信息") || query.contains("列表");
        return grid==list?Mode.CURRENT:grid?Mode.GRID:Mode.LIST;
    }

    private static boolean displayPanel(Panel panel){return panel==Panel.HOME || panel==Panel.EXPLORER;}

    private static String compactModes(Panel panel){
        String prefix=panel==Panel.HOME?"首页":"资源管理器";
        return prefix+"网格 "+prefix+"缩略图 "+prefix+"列表 "+prefix+"详细信息";
    }

    private static String terms(Mode mode){
        return switch(mode){
            case GRID -> GRID_TERMS;
            case LIST -> LIST_TERMS;
            case CURRENT -> GRID_TERMS+" "+LIST_TERMS;
        };
    }

    private static List<Entry> entries(){
        List<Entry> rows=new ArrayList<>();
        addHome(new Directory(rows,Panel.HOME));
        addExplorer(new Directory(rows,Panel.EXPLORER));
        addReader(new Directory(rows,Panel.READER));
        addRendering(new Directory(rows,Panel.RENDER));
        addAdjustments(new Directory(rows,Panel.ADJUSTMENTS));
        return List.copyOf(rows);
    }

    private static void addDisplayOptions(Directory d){
        d.setting(DisplayChoiceRow.GRID_COLUMNS,Mode.GRID,"缩略图列数 每行列数 2 列 3 列 4 列 两列 三列 四列");
        String ratios=Arrays.stream(ThumbnailRatio.values()).map(r->r.label).collect(Collectors.joining(" "));
        d.setting(DisplayChoiceRow.GRID_RATIO,Mode.GRID,"缩略图比例 封面比例 "+ratios);
        String spacing=Arrays.stream(ThumbnailSpacing.values()).map(s->s.label).collect(Collectors.joining(" "));
        d.setting(DisplayChoiceRow.GRID_SPACING,Mode.GRID,"缩略图间距 图片边距 "+spacing);
        String densities=Arrays.stream(DisplayDensity.values()).map(v->v.label).collect(Collectors.joining(" "));
        d.setting(LIST_DENSITY,Mode.LIST,"详情列表密度 显示密度 "+densities);
        boolean home=d.panel==Panel.HOME;
        String fonts="字体大小 文字大小 缩略图字号 网格字号 详细信息字号 列表字号 "+
                (home?"首页字号 画册字号 相册字号 首页列表字号 首页缩略图字号":
                        "资源管理器字号 文件字号 资源管理器列表字号 资源管理器缩略图字号");
        String names=home?"名字字号 画册名称字号":"文件名字号 文件名大小";
        d.setting(DisplayTextSize.NAME.label,"标题字号 "+names+" "+fonts+" 12 sp 14 sp 15 sp 18 sp 22 sp");
        d.setting(DisplayTextSize.DETAIL.label,"详情文字 "+fonts+" 10 sp 11 sp 12 sp 15 sp 18 sp");
    }

    private static void addHome(Directory d){
        addDisplayOptions(d);
        d.setting(COVER_FIT,Mode.GRID,"等比填满 等比完整显示 裁剪 不裁剪 画册封面");
        d.item(COVER_FILL,COVER_FILL,COVER_FIT,Mode.GRID,"自动取色 模糊 透出背景 透明留白 跟随主题",
                "封面设为「等比完整显示」后可选");
        d.item(CUSTOM_COLOR,CUSTOM_COLOR,COVER_FIT,Mode.GRID,"RGB 颜色 十六进制颜色 颜色值",
                "需选择「等比完整显示」和「自定义」填充");
        d.section(HOME_FIELDS,"显示字段 拖拽排序");
        d.item(DisplayFieldOptions.TITLE_LINES_LABEL,DisplayFieldOptions.TITLE_LINES_LABEL,HOME_FIELDS,Mode.GRID,
                "名称行数 标题行数 1 行 2 行 3 行 单行 两行 三行",null);
        for(Prefs.HomeField field:Prefs.HomeField.values()){
            String anchor=field==Prefs.HomeField.SOURCE?"来源（仅自定义）":field.label;
            String aliases=switch(field){
                case COUNT -> "显示张数 照片数 数量";
                case NAME -> "画册名称 相册标题";
                case LOCATION -> "显示位置 文件夹路径";
                default -> "";
            };
            d.item(field.label,anchor,HOME_FIELDS,field.listOnly?Mode.LIST:Mode.CURRENT,aliases,null);
        }
        d.item("显示阅读进度","显示阅读进度",HOME_FIELDS,Mode.CURRENT,
                "阅读进度 已读进度 读到第几张","需先勾选「张数」");
        d.reset();
    }

    private static void addExplorer(Directory d){
        addDisplayOptions(d);
        d.setting("文字叠在缩略图上",Mode.GRID,"缩略图文字 图中文字 文字叠加");
        d.setting("画册显示视频","遍历图片时包含视频 视频混显");
        d.section(EXPLORER_FIELDS,"显示字段 拖拽排序");
        d.item(DisplayFieldOptions.TITLE_LINES_LABEL,DisplayFieldOptions.TITLE_LINES_LABEL,EXPLORER_FIELDS,Mode.GRID,
                "名称行数 标题行数 文件名行数 1 行 2 行 3 行 单行 两行 三行",null);
        for(ExplorerDisplay.Field field:ExplorerDisplay.Field.values()){
            d.item(field.label(),field.label(),EXPLORER_FIELDS,Mode.CURRENT,
                    field==ExplorerDisplay.Field.EXTENSION?"后缀 后缀名":"",null);
        }
        d.reset();
    }

    private static void addReader(Directory d){
        d.section("翻页与显示","翻页设置");
        d.setting("底部胶片带","胶片缩略图 底部缩略图 胶卷");
        d.setting("翻页进度条","阅读进度条 看图进度条");
        d.setting("阅读排版","分页 横向连续滚动 纵向连续滚动");
        d.setting("首尾翻页","无操作 询问是否循环 首尾循环 相邻文件夹或系统相册");
        d.setting("分页转场","无效果 翻转 淡出 滑动 动画");
        d.setting("随机顺序翻页","打乱 随机播放 顺序翻页");
        d.setting("随机后退","回看随机历史 也随机抽取");
        d.setting("允许阅读时自动息屏","熄屏 保持亮屏");
        d.section("触控","手势");
        String gestures="左右翻页 左侧前翻 左侧后翻 上下翻页 中央工具 切换工具栏 缩放 下一张 上一张 无操作";
        d.setting("单击分区","单击操作 "+gestures);
        d.setting("双击操作","双击缩放 双击放大 "+gestures);
        d.section("幻灯片","自动播放");
        d.setting("每张停留秒数","幻灯片间隔 自动播放间隔 播放速度 应用间隔");
        d.setting("播放完毕后循环","幻灯片循环 循环播放");
        d.setting("显示每张播放进度","幻灯片进度 播放进度条");
        d.setting("幻灯片遵循随机顺序","幻灯片随机 随机播放");
        d.section("沉浸文字","信息叠字");
        d.setting("沉浸时显示图片信息","图片详情");
        d.setting("信息模板","图片信息格式");
        d.setting("文件夹分隔符","路径分隔符 应用分隔符");
        d.setting("自定义模板","模板变量 采用自定义模板");
        d.reset();
    }

    private static void addRendering(Directory d){
        d.setting("看图背景","看图留白 背景色 自定义 自动取色 模糊 跟随主题");
        d.item(CUSTOM_COLOR,CUSTOM_COLOR,"看图背景",Mode.CURRENT,"RGB 颜色 自定义背景颜色 透明区域颜色 十六进制颜色 颜色值",
                RENDER_COLOR_CONDITION);
        d.setting("透明区域","棋盘格 白色 黑色 同自定义颜色 透明色");
        d.section("解码与采样","图片解码 画质采样");
        d.setting("按 EXIF 方向显示","自动旋转 相机方向");
        d.setting("显示 Ultra HDR","高动态范围 HDR");
        d.setting("保留宽色域","广色域 P3");
        for(RenderChoices choice:RenderChoices.values())d.setting(choice.title(),choice.searchTerms());
        d.section("初始缩放","首次缩放");
        d.setting("固定缩放比例","锁定比例");
        d.item("初始比例","初始比例","固定缩放比例",Mode.CURRENT,"初始缩放比例","需开启「固定缩放比例」");
        d.setting("固定缩放位置","位置锁定");
        d.item("初始位置","初始位置","固定缩放位置",Mode.CURRENT,
                "初始缩放位置 左上 上方 右上 左侧 居中 右侧 左下 下方 右下","需开启「固定缩放位置」");
        d.reset();
    }

    private static void addAdjustments(Directory d){
        d.setting("负片","反相 反色");
        d.setting("黑白","灰度 去色");
        d.setting("色调","色相");
        d.setting("亮度","");
        d.setting("伽玛补偿","Gamma 伽马");
        d.setting("对比度","");
        d.setting("饱和度","");
        d.setting("水平翻转","镜像");
        d.setting("垂直翻转","镜像");
        d.setting("棕褐色","复古 暖棕");
        for(String color:List.of("红","绿","蓝"))d.setting(color+"色通道","RGB 颜色通道");
        d.reset();
    }

    private static final class Directory {
        private final List<Entry> rows;
        private final Panel panel;
        private String group;

        Directory(List<Entry> rows,Panel panel){
            this.rows=rows;
            this.panel=panel;
            rows.add(new Entry(panel,panel.title,null,null,Mode.CURRENT,panel.aliases,null));
        }

        void section(String title,String keywords){
            rows.add(new Entry(panel,title,title,null,Mode.CURRENT,keywords,null));
            group=title;
        }

        void setting(String title,String keywords){setting(title,Mode.CURRENT,keywords);}

        void setting(String title,Mode mode,String keywords){item(title,title,null,mode,keywords,null);}

        void item(String title,String anchor,String fallback,Mode mode,String keywords,String condition){
            rows.add(new Entry(panel,title,anchor,fallback,mode,keywords,condition,group));
        }

        void reset(){rows.add(new Entry(panel,RESET,RESET,null,Mode.CURRENT,"还原设置 重置 还原默认",null));}
    }
}
