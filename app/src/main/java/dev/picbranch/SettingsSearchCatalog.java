package dev.picbranch;

import java.util.ArrayList;
import java.util.List;

/** Search destinations for controls that are built only when their settings panel opens. */
final class SettingsSearchCatalog {
    enum Panel {
        HOME("首页显示","画册 相册"),
        EXPLORER("资源管理器显示","文件管理 文件夹 文件"),
        READER("阅读与导航","看图 阅读"),
        RENDER("画质与背景","渲染设置 画质"),
        ADJUSTMENTS("图像调整","调色");

        private final String title;
        private final String aliases;

        Panel(String title,String aliases){this.title=title;this.aliases=aliases;}
        String title(){return title;}
    }

    enum Mode { CURRENT, GRID, LIST }

    record Entry(Panel panel,String title,String anchor,String fallback,Mode mode,String keywords,String condition) {
        String key(){return panel.name()+"/"+title;}
    }

    private static final String GRID_TERMS="缩略图 网格";
    private static final String LIST_TERMS="详细信息 列表";
    private static final List<Entry> ENTRIES=entries();

    private SettingsSearchCatalog(){}

    static List<Entry> results(SearchQuery query){
        if(query.isEmpty())return List.of();
        List<Entry> matches=new ArrayList<>();
        Mode requested=requestedMode(query);
        for(Entry entry:ENTRIES){
            Panel panel=entry.panel();
            String modeTerms=displayPanel(panel)?terms(entry.mode()):"";
            if(query.matches(panel.title(),panel.aliases,modeTerms))continue;
            if(requested!=Mode.CURRENT && entry.mode()!=Mode.CURRENT && entry.mode()!=requested)continue;
            if(query.matches(entry.title(),entry.keywords(),panel.title(),panel.aliases,modeTerms))matches.add(entry);
        }
        return matches;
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

    private static String terms(Mode mode){
        return switch(mode){
            case GRID -> GRID_TERMS;
            case LIST -> LIST_TERMS;
            case CURRENT -> GRID_TERMS+" "+LIST_TERMS;
        };
    }

    private static List<Entry> entries(){
        List<Entry> rows=new ArrayList<>();
        String homeFields="画册展示字段",explorerFields="展示字段";
        for(Panel panel:List.of(Panel.HOME,Panel.EXPLORER)){
            add(rows,panel,DisplayChoiceRow.GRID_COLUMNS,Mode.GRID,"缩略图列数 每行列数");
            add(rows,panel,DisplayChoiceRow.GRID_RATIO,Mode.GRID,"缩略图比例 封面比例 1:1 3:4 2:3");
            add(rows,panel,DisplayChoiceRow.GRID_SPACING,Mode.GRID,"缩略图间距 图片边距");
            add(rows,panel,"列表显示密度",Mode.LIST,"详情列表密度 显示密度 紧凑 标准 宽松");
            String fontAliases="字体大小 文字大小 缩略图字号 网格字号 详细信息字号 列表字号 "+
                    (panel==Panel.HOME?"首页字号 画册字号 相册字号 首页列表字号 首页缩略图字号":
                            "资源管理器字号 文件字号 资源管理器列表字号 资源管理器缩略图字号");
            String nameAliases=panel==Panel.HOME?"名字字号 画册名称字号":"文件名字号 文件名大小";
            add(rows,panel,DisplayTextSize.NAME.label,Mode.CURRENT,"标题字号 "+nameAliases+" "+fontAliases);
            add(rows,panel,DisplayTextSize.DETAIL.label,Mode.CURRENT,"详情文字 "+fontAliases);
            String fields=panel==Panel.HOME?homeFields:explorerFields;
            add(rows,panel,fields,Mode.CURRENT,"显示字段 拖拽排序");
            rows.add(new Entry(panel,DisplayFieldOptions.TITLE_LINES_LABEL,DisplayFieldOptions.TITLE_LINES_LABEL,
                    fields,Mode.GRID,"名称行数 标题行数 文件名行数",null));
        }
        add(rows,Panel.HOME,"封面显示方式",Mode.GRID,"等比填满 等比完整 裁剪 画册封面");
        rows.add(new Entry(Panel.HOME,"留白填充","留白填充","封面显示方式",Mode.GRID,
                "自动取色 模糊 透出背景 透明留白","封面设为「等比完整显示」后可选"));
        for(Prefs.HomeField field:Prefs.HomeField.values()){
            String anchor=field==Prefs.HomeField.SOURCE?"来源（仅自定义）":field.label;
            String aliases=switch(field){
                case COUNT -> "显示张数 照片数 数量";
                case NAME -> "画册名称 相册标题";
                case LOCATION -> "显示位置 文件夹路径";
                default -> "";
            };
            rows.add(new Entry(Panel.HOME,field.label,anchor,homeFields,field.listOnly?Mode.LIST:Mode.CURRENT,aliases,
                    field==Prefs.HomeField.SOURCE?"仅在自定义相册列表显示":null));
        }
        rows.add(new Entry(Panel.HOME,"显示阅读进度","显示阅读进度",homeFields,Mode.CURRENT,
                "阅读进度 已读进度 读到第几张","需先勾选「张数」"));

        add(rows,Panel.EXPLORER,"文字叠在缩略图上",Mode.GRID,"缩略图文字 图中文字 文字叠加");
        add(rows,Panel.EXPLORER,"画册显示视频",Mode.CURRENT,"遍历图片时包含视频 视频混显");
        for(ExplorerDisplay.Field field:ExplorerDisplay.Field.values()){
            rows.add(new Entry(Panel.EXPLORER,field.label(),field.label(),explorerFields,Mode.CURRENT,
                    field==ExplorerDisplay.Field.EXTENSION?"后缀 后缀名":"",null));
        }

        add(rows,Panel.READER,"底部胶片带",Mode.CURRENT,"胶片缩略图 底部缩略图 胶卷");
        add(rows,Panel.READER,"翻页进度条",Mode.CURRENT,"阅读进度条 看图进度条");
        add(rows,Panel.READER,"阅读排版",Mode.CURRENT,"分页 横向连续滚动 纵向连续滚动");
        add(rows,Panel.READER,"首尾翻页",Mode.CURRENT,"询问是否循环 首尾循环 相邻文件夹或系统相册");
        add(rows,Panel.READER,"分页转场",Mode.CURRENT,"翻转 淡出 滑动 动画");
        add(rows,Panel.READER,"随机顺序翻页",Mode.CURRENT,"打乱 随机播放 顺序翻页");
        add(rows,Panel.READER,"随机后退",Mode.CURRENT,"回看随机历史 也随机抽取");
        add(rows,Panel.READER,"允许阅读时自动息屏",Mode.CURRENT,"熄屏 保持亮屏");
        add(rows,Panel.READER,"单击分区",Mode.CURRENT,"单击操作 触控 手势");
        add(rows,Panel.READER,"双击操作",Mode.CURRENT,"双击缩放 双击放大 触控 手势");
        add(rows,Panel.READER,"每张停留秒数",Mode.CURRENT,"幻灯片间隔 自动播放间隔 播放速度");
        add(rows,Panel.READER,"播放完毕后循环",Mode.CURRENT,"幻灯片循环 循环播放");
        add(rows,Panel.READER,"显示每张播放进度",Mode.CURRENT,"幻灯片进度 播放进度条");
        add(rows,Panel.READER,"幻灯片遵循随机顺序",Mode.CURRENT,"幻灯片随机 随机播放");
        add(rows,Panel.READER,"沉浸时显示图片信息",Mode.CURRENT,"沉浸文字 图片详情");
        add(rows,Panel.READER,"信息模板",Mode.CURRENT,"沉浸文字 图片信息格式");
        add(rows,Panel.READER,"文件夹分隔符",Mode.CURRENT,"路径分隔符");
        add(rows,Panel.READER,"自定义模板",Mode.CURRENT,"沉浸文字 模板变量");

        add(rows,Panel.RENDER,"看图背景",Mode.CURRENT,"看图留白 背景色 自定义 自动取色 模糊");
        rows.add(new Entry(Panel.RENDER,"自定义颜色","自定义颜色","看图背景",Mode.CURRENT,
                "自定义背景颜色 十六进制颜色","看图背景选为「自定义」后可用"));
        add(rows,Panel.RENDER,"透明区域",Mode.CURRENT,"棋盘格 白色 黑色 透明色");
        add(rows,Panel.RENDER,"按 EXIF 方向显示",Mode.CURRENT,"自动旋转 相机方向");
        add(rows,Panel.RENDER,"显示 Ultra HDR",Mode.CURRENT,"高动态范围 HDR");
        add(rows,Panel.RENDER,"保留宽色域",Mode.CURRENT,"广色域 P3");
        add(rows,Panel.RENDER,"基础滤镜",Mode.CURRENT,"减淡 锐化");
        add(rows,Panel.RENDER,"缩放采样",Mode.CURRENT,"双线性 双三次 Lanczos 解码与采样");
        add(rows,Panel.RENDER,"固定缩放比例",Mode.CURRENT,"初始缩放");
        rows.add(new Entry(Panel.RENDER,"初始比例","初始比例","固定缩放比例",Mode.CURRENT,
                "初始缩放比例","需开启「固定缩放比例」"));
        add(rows,Panel.RENDER,"固定缩放位置",Mode.CURRENT,"初始缩放 位置锁定");
        rows.add(new Entry(Panel.RENDER,"初始位置","初始位置","固定缩放位置",Mode.CURRENT,
                "初始缩放位置 左上 居中 右下","需开启「固定缩放位置」"));

        add(rows,Panel.ADJUSTMENTS,"负片",Mode.CURRENT,"反相 反色");
        add(rows,Panel.ADJUSTMENTS,"黑白",Mode.CURRENT,"灰度 去色");
        add(rows,Panel.ADJUSTMENTS,"色调",Mode.CURRENT,"色相");
        add(rows,Panel.ADJUSTMENTS,"亮度",Mode.CURRENT,"");
        add(rows,Panel.ADJUSTMENTS,"伽玛补偿",Mode.CURRENT,"Gamma 伽马");
        add(rows,Panel.ADJUSTMENTS,"对比度",Mode.CURRENT,"");
        add(rows,Panel.ADJUSTMENTS,"饱和度",Mode.CURRENT,"");
        add(rows,Panel.ADJUSTMENTS,"水平翻转",Mode.CURRENT,"镜像");
        add(rows,Panel.ADJUSTMENTS,"垂直翻转",Mode.CURRENT,"镜像");
        add(rows,Panel.ADJUSTMENTS,"棕褐色",Mode.CURRENT,"复古 暖棕");
        for(String color:List.of("红","绿","蓝"))
            add(rows,Panel.ADJUSTMENTS,color+"色通道",Mode.CURRENT,"RGB 颜色通道");
        return List.copyOf(rows);
    }

    private static void add(List<Entry> rows,Panel panel,String title,Mode mode,String keywords){
        rows.add(new Entry(panel,title,title,null,mode,keywords,null));
    }
}
