package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.view.ContextThemeWrapper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import androidx.annotation.RequiresApi;
import androidx.core.graphics.ColorUtils;
import java.util.Arrays;
import java.util.function.Consumer;

/** Activities draw their themed surface behind both system bars. */
public final class Appearance {
    private static final int DIALOG_RADIUS_DP=24;
    private Appearance() {}

    static final String[] MODES={"system","light","dark","black"};
    private static final int[] MODE_NAMES={R.string.pb_settings_follow_system,R.string.pb_settings_theme_light,R.string.pb_settings_theme_dark,R.string.pb_settings_black};
    static final String[] ACCENTS={"system","green","blue","violet","amber","rose","teal","vermilion"};
    private static final int[] ACCENT_NAMES={R.string.pb_settings_system_accent,R.string.pb_settings_accent_green,R.string.pb_settings_accent_blue,R.string.pb_settings_accent_violet,R.string.pb_settings_accent_amber,R.string.pb_settings_accent_rose,R.string.pb_settings_accent_teal,R.string.pb_settings_accent_vermilion};
    static String[] modeNames(){return names(MODE_NAMES);}
    static String[] accentNames(){return names(ACCENT_NAMES);}

    private static String[] names(int[] ids){
        return Arrays.stream(ids).mapToObj(id->text(id)).toArray(String[]::new);
    }

    record Preference(String mode,String accent,boolean light,boolean gray,int systemColor) {}

    private static SharedPreferences prefs(Context c){
        return c.getApplicationContext().getSharedPreferences("appearance",Context.MODE_PRIVATE);
    }
    static String mode(Context c){return option(c,"mode",MODES);}
    static String accent(Context c){return option(c,"accent",ACCENTS);}
    static void mode(Context c,String value){prefs(c).edit().putString("mode",value).apply();}
    static void accent(Context c,String value){prefs(c).edit().putString("accent",value).apply();}
    static void reset(Context c){prefs(c).edit().clear().apply();}

    private static String option(Context c,String key,String[] valid){
        String stored=prefs(c).getString(key,valid[0]);
        return Arrays.asList(valid).contains(stored)?stored:valid[0];
    }
    static Preference preference(Context context){
        Context app=context.getApplicationContext();
        String mode=mode(app),accent=accent(app);
        int ui=app.getResources().getConfiguration().uiMode;
        boolean light=mode.equals("light") || mode.equals("system") &&
                (ui & Configuration.UI_MODE_NIGHT_MASK)!=Configuration.UI_MODE_NIGHT_YES;
        int system=0;
        if(accent.equals("system") && Build.VERSION.SDK_INT>=31)
            system=app.getColor(light?android.R.color.system_accent1_600:android.R.color.system_accent1_200);
        return new Preference(mode,accent,light,mode.equals("dark"),system);
    }

    private static Preference applied(Context c){
        for(Context current=c;current instanceof ContextWrapper wrapper;current=wrapper.getBaseContext()){
            if(current instanceof BranchActivity screen)return screen.appearance();
            if(current==wrapper.getBaseContext())break;
        }
        return preference(c);
    }
    private static int accentColor(Context context,String choice){
        return switch(choice){
            case "blue" -> context.getColor(R.color.pb_accent_blue);
            case "violet" -> context.getColor(R.color.pb_accent_violet);
            case "amber" -> context.getColor(R.color.pb_accent_amber);
            case "rose" -> context.getColor(R.color.pb_accent_rose);
            case "teal" -> context.getColor(R.color.pb_accent_teal);
            case "vermilion" -> context.getColor(R.color.pb_accent_vermilion);
            case "green" -> context.getColor(R.color.pb_accent);
            default -> context.getColor(R.color.pb_accent_system);
        };
    }
    static int widgetStyle(String choice){
        return switch(choice){
            case "blue" -> R.style.BranchTint_Blue;
            case "violet" -> R.style.BranchTint_Violet;
            case "amber" -> R.style.BranchTint_Amber;
            case "rose" -> R.style.BranchTint_Rose;
            case "teal" -> R.style.BranchTint_Teal;
            case "vermilion" -> R.style.BranchTint_Vermilion;
            case "green" -> R.style.BranchTint_Green;
            default -> R.style.BranchTint_System;
        };
    }
    static int swatch(Context c,String choice){return accentColor(c,choice);}
    static int captionColor(Context context,int resource){
        if(light(context))return Color.BLACK;
        return ColorUtils.blendARGB(color(context,resource),Color.WHITE,resource==R.color.pb_text?.24f:.30f);
    }

    public static boolean light(Context c){return applied(c).light();}
    public static int color(Context c,int resource){
        Preference p=applied(c);
        if(p.gray()){
            if(resource==R.color.pb_background || resource==R.color.pb_viewer)return c.getColor(R.color.pb_dark_base);
            if(resource==R.color.pb_surface)return c.getColor(R.color.pb_dark_surface);
            if(resource==R.color.pb_placeholder)return 0xff292c31;
        }
        if(resource==R.color.pb_accent)return accentColor(c,p.accent());
        if(resource==R.color.pb_on_accent){
            int tint=accentColor(c,p.accent());
            return ColorUtils.calculateContrast(Color.WHITE,tint)>=4.5?Color.WHITE:0xff101317;
        }
        if(resource==R.color.pb_soft || resource==R.color.pb_divider || resource==R.color.pb_home_tint || resource==R.color.pb_ripple){
            int accent=accentColor(c,p.accent());
            int paper=p.gray()?c.getColor(R.color.pb_dark_surface):c.getColor(R.color.pb_surface);
            if(resource==R.color.pb_ripple)return ColorUtils.setAlphaComponent(accent,60);
            if(resource==R.color.pb_divider)return ColorUtils.blendARGB(paper,accent,p.light()?.25f:.36f);
            if(resource==R.color.pb_home_tint)return ColorUtils.blendARGB(paper,accent,p.light()?.13f:.14f);
            return ColorUtils.blendARGB(paper,accent,p.light()?.14f:.19f);
        }
        return c.getColor(resource);
    }

    static RippleDrawable optionRipple(Context context,int cornerRadius,Drawable content){
        GradientDrawable mask=new GradientDrawable();
        mask.setColor(Color.WHITE);
        mask.setCornerRadius(cornerRadius);
        return new RippleDrawable(ColorStateList.valueOf(color(context,R.color.pb_ripple)),content,mask);
    }

    public static GradientDrawable wash(Context c) {
        return new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{color(c,R.color.pb_home_tint),color(c,R.color.pb_background)});
    }

    public static AlertDialog.Builder dialog(Activity activity){
        Preference p=applied(activity);
        ContextThemeWrapper dialog=new ContextThemeWrapper(activity,p.gray()?R.style.BranchDialog_Gray:R.style.BranchDialog);
        return new AlertDialog.Builder(dialog,widgetStyle(p.accent()));
    }
    static void prepareDialogMotion(Dialog dialog){
        // Native pickers resolve their own theme, so set the style before attaching their window.
        Window window=dialog.getWindow();
        if(window!=null)window.setWindowAnimations(R.style.BranchDialogMotion);
    }
    public static void styleDialog(Activity activity,AlertDialog dialog){
        Window w=dialog.getWindow();
        if(w==null)return;
        if(Build.VERSION.SDK_INT>=31)bindWindowBlur(activity,w);
        else dialogSurface(activity,w,false);
        UiFonts.watch(w);
    }

    public static void styleSettingsDialog(Activity activity,AlertDialog dialog){
        SettingsDialogActions.apply(activity,dialog);
        styleDialog(activity,dialog);
    }

    static void styleDisplayDialog(Activity activity,AlertDialog dialog){
        styleSettingsDialog(activity,dialog);
        Window window=dialog.getWindow();
        if(window==null)return;
        Rect area=displayDialogArea(activity);
        float density=activity.getResources().getDisplayMetrics().density;
        int side=Math.round(8*density);
        int vertical=Math.min(Math.round(20*density),area.height()/12);
        int width=Math.min(Math.round(560*density),Math.max(1,area.width()-2*side));
        // Size the real window so its blur, sheet and native shadow share one outline.
        if(Build.VERSION.SDK_INT>=30)fitDialogToSafeArea(window);
        window.setGravity(Gravity.CENTER);
        window.setLayout(width,Math.max(1,area.height()-2*vertical));
        int radius=Math.round(DIALOG_RADIUS_DP*density);
        window.getDecorView().setOutlineProvider(new ViewOutlineProvider(){
            @Override public void getOutline(View view,Outline outline){
                outline.setRoundRect(0,0,view.getWidth(),view.getHeight(),radius);
            }
        });
        window.setClipToOutline(true);
    }

    private static Rect displayDialogArea(Activity activity){
        if(Build.VERSION.SDK_INT>=30)return safeWindowArea(activity);
        Rect area=new Rect();
        activity.getWindow().getDecorView().getWindowVisibleDisplayFrame(area);
        if(area.isEmpty()){
            var resources=activity.getResources();
            var config=resources.getConfiguration();
            float density=resources.getDisplayMetrics().density;
            area.set(0,0,Math.round(config.screenWidthDp*density),Math.round(config.screenHeightDp*density));
        }
        return area;
    }

    @RequiresApi(30)
    private static int dialogInsets(){return WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout();}

    @RequiresApi(30)
    private static void fitDialogToSafeArea(Window window){
        var attributes=window.getAttributes();
        attributes.setFitInsetsTypes(dialogInsets());
        attributes.setFitInsetsIgnoringVisibility(true);
        window.setAttributes(attributes);
    }

    @RequiresApi(30)
    private static Rect safeWindowArea(Activity activity){
        var metrics=activity.getWindowManager().getCurrentWindowMetrics();
        Rect bounds=metrics.getBounds();
        var safe=metrics.getWindowInsets().getInsetsIgnoringVisibility(dialogInsets());
        return new Rect(bounds.left+safe.left,bounds.top+safe.top,bounds.right-safe.right,bounds.bottom-safe.bottom);
    }

    private static void dialogSurface(Activity activity,Window window,boolean blur){
        window.setBackgroundDrawable(GlassPane.surface(activity,DIALOG_RADIUS_DP,GlassPane.Layer.DIALOG,blur));
        window.setDimAmount(blur?.06f:.14f);
    }

    @RequiresApi(31)
    private static void bindWindowBlur(Activity activity,Window window){
        WindowManager manager=window.getWindowManager();
        View decor=window.getDecorView();
        if(decor.getTag(R.id.pb_window_blur)!=null)return;
        Consumer<Boolean> update=enabled->{
            dialogSurface(activity,window,enabled);
            window.setBackgroundBlurRadius(enabled?Math.round(20*activity.getResources().getDisplayMetrics().density):0);
        };
        decor.setTag(R.id.pb_window_blur,update);
        update.accept(manager.isCrossWindowBlurEnabled());
        decor.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            @Override public void onViewAttachedToWindow(View v){
                manager.addCrossWindowBlurEnabledListener(activity.getMainExecutor(),update);
            }
            @Override public void onViewDetachedFromWindow(View v){
                manager.removeCrossWindowBlurEnabledListener(update);
            }
        });
        if(decor.isAttachedToWindow())manager.addCrossWindowBlurEnabledListener(activity.getMainExecutor(),update);
    }

    public static void systemBars(Activity activity, boolean viewer) {
        Window window = activity.getWindow();
        UiFonts.watch(window);
        boolean light = light(activity);
        int color = color(activity,viewer ? R.color.pb_viewer : R.color.pb_background);
        window.setNavigationBarColor(color);
        window.setStatusBarColor(color);
        if (Build.VERSION.SDK_INT >= 29) {
            window.setNavigationBarContrastEnforced(false);
            window.setStatusBarContrastEnforced(false);
        }
        View decor = window.getDecorView();
        int icons = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        int flags = decor.getSystemUiVisibility() | View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
        if (Build.VERSION.SDK_INT >= 30) {
            decor.setSystemUiVisibility(flags & ~icons);
            WindowInsetsController controller = window.getInsetsController();
            int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                    | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            controller.setSystemBarsAppearance(light ? mask : 0, mask);
        } else {
            decor.setSystemUiVisibility(light ? flags | icons : flags & ~icons);
        }
    }
}
