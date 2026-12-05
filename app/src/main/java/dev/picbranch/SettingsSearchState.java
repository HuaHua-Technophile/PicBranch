package dev.picbranch;

import android.content.SharedPreferences;
import android.os.Build;
import dev.picbranch.SettingsSearchCatalog.Entry;
import dev.picbranch.SettingsSearchCatalog.Panel;
import dev.picbranch.render.RenderOptions;
import dev.picbranch.ui.ReaderOptions;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Reads the saved state and resolves dependencies for actual search destinations. */
final class SettingsSearchState {
    record Detail(String value,boolean blocked) {}
    record Toggle(BooleanSupplier read,Consumer<Boolean> write) {}

    private static final Detail EMPTY=new Detail("",false);
    private static final String[] POSITIONS={"左上","上方","右上","左侧","居中","右侧","左下","下方","右下"};
    private final Prefs prefs;
    private final ExplorerDisplay explorer;
    private final ReaderOptions reader;
    private final RenderOptions render;

    SettingsSearchState(BranchActivity host){
        prefs=new Prefs(host);
        explorer=new ExplorerDisplay(host);
        reader=new ReaderOptions(host);
        render=new RenderOptions(host);
    }

    void listen(SharedPreferences.OnSharedPreferenceChangeListener listener){
        reader.listen(listener);
        render.listen(listener);
    }

    void unlisten(SharedPreferences.OnSharedPreferenceChangeListener listener){
        reader.unlisten(listener);
        render.unlisten(listener);
    }

    boolean available(Entry entry){
        return entry.panel()!=Panel.RENDER || !"显示 Ultra HDR".equals(entry.title())
                || Build.VERSION.SDK_INT>=Build.VERSION_CODES.UPSIDE_DOWN_CAKE;
    }

    Detail describe(Entry entry,boolean grid){
        Toggle toggle=toggle(entry);
        if(toggle!=null)return state(toggle.read().getAsBoolean());
        return switch(entry.panel()){
            case HOME -> home(entry.title(),grid);
            case EXPLORER -> explorer(entry.title(),grid);
            case READER -> reader(entry.title());
            case RENDER -> render(entry.title());
            case ADJUSTMENTS -> adjustments(entry.title());
        };
    }

    String destination(Entry entry,boolean grid,Detail detail){
        if(!detail.blocked())return entry.anchor();
        if(entry.panel()==Panel.HOME){
            if("自定义颜色".equals(entry.title()))return prefs.homeCrop()?"封面显示方式":"留白填充";
            if("显示阅读进度".equals(entry.title()))return "张数";
        }
        return entry.fallback();
    }

    Toggle toggle(Entry entry){
        if(!available(entry))return null;
        return switch(entry.panel()){
            case READER -> switch(entry.title()){
                case "底部胶片带" -> readerToggle("film",reader::film);
                case "翻页进度条" -> readerToggle("seek",reader::seek);
                case "随机顺序翻页" -> readerToggle("random",reader::random);
                case "允许阅读时自动息屏" -> readerToggle("sleep",true);
                case "播放完毕后循环" -> readerToggle("slideLoop",false);
                case "显示每张播放进度" -> readerToggle("slideProgress",true);
                case "沉浸时显示图片信息" -> readerToggle("caption",reader::caption);
                default -> null;
            };
            case RENDER -> switch(entry.title()){
                case "按 EXIF 方向显示" -> renderToggle("exif",render::exif);
                case "显示 Ultra HDR" -> renderToggle("hdr",render::hdr);
                case "保留宽色域" -> renderToggle("wide",render::wide);
                default -> null;
            };
            default -> null;
        };
    }

    private Toggle readerToggle(String key,BooleanSupplier read){
        return new Toggle(read,value->reader.put(key,value));
    }

    private Toggle readerToggle(String key,boolean defaultValue){
        return readerToggle(key,()->reader.flag(key,defaultValue));
    }

    private Toggle renderToggle(String key,BooleanSupplier read){
        return new Toggle(read,value->render.set(key,value));
    }

    private Detail home(String title,boolean grid){
        if(title.equals(DisplayTextSize.NAME.label))return size(prefs.homeFonts().forMode(grid).title());
        if(title.equals(DisplayTextSize.DETAIL.label))return size(prefs.homeFonts().forMode(grid).detail());
        return switch(title){
            case DisplayChoiceRow.GRID_COLUMNS -> value(prefs.homeColumns()+" 列");
            case DisplayChoiceRow.GRID_RATIO -> value(prefs.homeShape().label);
            case DisplayChoiceRow.GRID_SPACING -> value(prefs.homeThumbnailSpacing().label);
            case "列表显示密度" -> value(prefs.homeDensity().label);
            case DisplayFieldOptions.TITLE_LINES_LABEL -> value(prefs.homeThumbnailTitleLines()+" 行");
            case "封面显示方式" -> value(prefs.homeCrop()?"等比填满":"等比完整显示");
            case "留白填充" -> prefs.homeCrop()?blocked("需先选择「等比完整显示」"):backdrop(prefs.homeBackdrop());
            case "自定义颜色" -> homeColor();
            case "显示阅读进度" -> prefs.homeShowCount()?state(prefs.homeShowLast()):blocked("需先勾选「张数」");
            case "画册展示字段" -> value("已选 "+HomeFieldOptions.visibleOrder(prefs,grid).stream().filter(prefs::homeShows).count()+" 项");
            default -> homeField(title);
        };
    }

    private Detail homeColor(){
        if(prefs.homeCrop())return blocked("需先选择「等比完整显示」");
        if(!"custom".equals(prefs.homeBackdrop()))return blocked("需将「留白填充」设为自定义");
        return color(prefs.homeBackdropColor());
    }

    private Detail homeField(String title){
        for(Prefs.HomeField field:Prefs.HomeField.values()){
            if(!title.equals(field.label))continue;
            String visible=prefs.homeShows(field)?"显示":"隐藏";
            return value(field==Prefs.HomeField.SOURCE?visible+" · 仅自定义相册":visible);
        }
        return EMPTY;
    }

    private Detail explorer(String title,boolean grid){
        if(title.equals(DisplayTextSize.NAME.label))return size(explorer.fonts().forMode(grid).title());
        if(title.equals(DisplayTextSize.DETAIL.label))return size(explorer.fonts().forMode(grid).detail());
        return switch(title){
            case DisplayChoiceRow.GRID_COLUMNS -> value(explorer.thumbnailColumns()+" 列");
            case DisplayChoiceRow.GRID_RATIO -> value(explorer.thumbnailRatio().label);
            case DisplayChoiceRow.GRID_SPACING -> value(explorer.thumbnailSpacing().label);
            case "列表显示密度" -> value(explorer.density().label);
            case DisplayFieldOptions.TITLE_LINES_LABEL -> value(explorer.thumbnailTitleLines()+" 行");
            case "文字叠在缩略图上" -> state(explorer.thumbnailOverlay());
            case "画册显示视频" -> state(explorer.includeVideos());
            case "展示字段" -> value("已选 "+explorer.fields().size()+" 项");
            default -> explorerField(title);
        };
    }

    private Detail explorerField(String title){
        for(ExplorerDisplay.Field field:ExplorerDisplay.Field.values()){
            if(!title.equals(field.label()))continue;
            String visible=explorer.fields().contains(field)?"显示":"隐藏";
            return value(field==ExplorerDisplay.Field.LOCATION?visible+" · 遍历时适用":visible);
        }
        return EMPTY;
    }

    private Detail reader(String title){
        return switch(title){
            case "阅读排版" -> value(switch(reader.flow()){
                case "vertical" -> "纵向连续滚动";
                case "horizontal" -> "横向连续滚动";
                default -> "分页";
            });
            case "首尾翻页" -> value(switch(reader.boundary()){
                case "ask" -> "询问是否循环";
                case "wrap" -> "首尾循环";
                case "folder" -> "相邻文件夹或系统相册";
                default -> "无操作";
            });
            case "分页转场" -> value(switch(reader.transition()){
                case "flip" -> "翻转";
                case "fade" -> "淡出";
                case "slide" -> "滑动";
                default -> "无效果";
            });
            case "随机后退" -> value("history".equals(reader.text("randomBack","draw"))?"回看随机历史":"也随机抽取");
            case "单击分区" -> gesture(reader.single());
            case "双击操作" -> gesture(reader.twice());
            case "每张停留秒数" -> value(reader.seconds()+" 秒");
            case "幻灯片遵循随机顺序" -> state(reader.flag("slideRandom",true));
            case "信息模板" -> template();
            case "文件夹分隔符" -> separator();
            case "自定义模板" -> value(reader.text("custom","").trim().isEmpty()?"未自定义":"已自定义");
            default -> EMPTY;
        };
    }

    private static Detail gesture(String code){
        return value(switch(code){
            case "forward" -> "左侧前翻，其余后翻";
            case "reverse" -> "左侧后翻，右侧前翻";
            case "vertical" -> "上下翻页，中央工具";
            case "tools" -> "切换工具栏";
            case "zoom" -> "缩放";
            case "next" -> "下一张";
            case "prev" -> "上一张";
            case "none" -> "无操作";
            default -> "左右翻页，中央工具";
        });
    }

    private Detail template(){
        int selected=Math.max(0,Math.min(7,reader.number("template",0)));
        return value(selected==7?"自定义":"模板 "+(selected+1));
    }

    private Detail separator(){
        String separator=reader.separator();
        if(separator.isEmpty())return value("无");
        if(separator.trim().isEmpty())return value("空格");
        return value(separator.length()>8?"已设置":"「"+separator+"」");
    }

    private Detail render(String title){
        return switch(title){
            case "看图背景" -> backdrop(render.background());
            case "自定义颜色" -> "custom".equals(render.background())?color(render.color()):blocked("需将「看图背景」设为自定义");
            case "透明区域" -> value(switch(render.transparency()){
                case "white" -> "白色";
                case "black" -> "黑色";
                case "custom" -> "同自定义颜色";
                default -> "棋盘格";
            });
            case "基础滤镜" -> value(switch(render.filter()){
                case "light" -> "减淡";
                case "sharp" -> "减淡 + 锐化";
                default -> "不用滤镜";
            });
            case "缩放采样" -> value(switch(render.sampling()){
                case "cubic" -> "双三次";
                case "lanczos" -> "Lanczos 3";
                default -> "双线性";
            });
            case "固定缩放比例" -> state(render.fixedScale());
            case "初始比例" -> render.fixedScale()?percent(render.zoomPercent()):blocked("需开启「固定缩放比例」");
            case "固定缩放位置" -> state(render.fixedPosition());
            case "初始位置" -> render.fixedPosition()?value(POSITIONS[render.anchor()]):blocked("需开启「固定缩放位置」");
            default -> EMPTY;
        };
    }

    private Detail adjustments(String title){
        return switch(title){
            case "负片" -> state(prefs.negative());
            case "黑白" -> state(prefs.monochrome());
            case "色调" -> value(prefs.hue()+"°");
            case "亮度" -> percent(prefs.brightness());
            case "伽玛补偿" -> percent(render.gamma());
            case "对比度" -> gain("contrast");
            case "饱和度" -> gain("saturation");
            case "水平翻转" -> state(render.flipX());
            case "垂直翻转" -> state(render.flipY());
            case "棕褐色" -> state(render.flag("sepia"));
            case "红色通道" -> gain("red");
            case "绿色通道" -> gain("green");
            case "蓝色通道" -> gain("blue");
            default -> EMPTY;
        };
    }

    private Detail gain(String key){return percent(render.number(key,100,0,200));}
    private static Detail percent(int number){return value(number+"%");}
    private static Detail size(int sp){return value(sp+" sp（基准）");}
    private static Detail color(int rgb){return value(String.format(Locale.ROOT,"#%06X",rgb&0xffffff));}

    private static Detail backdrop(String mode){
        return value(switch(mode){
            case "auto" -> "自动取色";
            case "custom" -> "自定义";
            case "blur" -> "模糊";
            case "transparent" -> "透出背景";
            default -> "跟随主题";
        });
    }

    private static Detail state(boolean enabled){return value(enabled?"已开启":"已关闭");}
    private static Detail value(String value){return new Detail(value,false);}
    private static Detail blocked(String reason){return new Detail(reason,true);}
}
