package dev.picbranch;

import static dev.picbranch.DeviceUi.findOrNull;

import static org.junit.Assert.*;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.MotionEvent;
import android.view.Window;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.inspector.WindowInspector;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.CheckedTextView;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Switch;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.viewpager2.widget.ViewPager2;
import dev.picbranch.core.Cancel;
import dev.picbranch.core.Entry;
import dev.picbranch.core.Sink;
import dev.picbranch.core.Source;
import dev.picbranch.index.Index;
import dev.picbranch.render.RenderOptions;
import dev.picbranch.render.RenderSettings;
import dev.picbranch.ui.GalleryActivity;
import dev.picbranch.ui.ReaderOptions;
import dev.picbranch.ui.ReaderSettings;
import dev.picbranch.ui.UiImageFixture;
import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;
import java.util.concurrent.FutureTask;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import org.junit.Test;
import org.junit.Before;
import org.junit.After;
import org.junit.runner.RunWith;

/** External runner selects the system night mode. This class never changes that setting. */
@RunWith(AndroidJUnit4.class)
public final class ThemeDeviceTest {
    @org.junit.Rule public final dev.picbranch.DisplayPrefsRule displayPrefs = new dev.picbranch.DisplayPrefsRule();
    private static final int LIGHT_BACKGROUND = 0xfff6f7f1, LIGHT_TEXT = 0xff192f28;
    private static final int DARK_BACKGROUND = Color.BLACK, DARK_TEXT = 0xfff2f4f0;
    private final Instrumentation ins = InstrumentationRegistry.getInstrumentation();
    private final Bundle args = InstrumentationRegistry.getArguments();
    private SharedPreferences appearance;
    private String previousMode;

    @Before public void followSystemForThemeChecks(){
        appearance=ins.getTargetContext().getSharedPreferences("appearance",Context.MODE_PRIVATE);
        previousMode=appearance.getString("mode",null);
        assertTrue(appearance.edit().remove("mode").commit());
    }
    @After public void restoreThemeChoice(){
        SharedPreferences.Editor editor=appearance.edit();
        if(previousMode==null)editor.remove("mode");else editor.putString("mode",previousMode);
        assertTrue(editor.commit());
    }

    @Test public void homeFollowsSystemAndKeepsItsActions() throws Exception {
        DeviceUi.foreground();
        Intent explicit = new Intent(ins.getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try (ActivityScenario<MainActivity> screen = ActivityScenario.launch(explicit)) {
            await(screen,"首页第一帧",5000,a -> content(a).isLaidOut() && a.hasWindowFocus());
            screen.onActivity(a -> {
                boolean dark = expectedMode(a);
                assertBackground(content(a), dark);
                TextView title=(TextView)findOrNull(content(a),view->view instanceof TextView label
                        && AppLanguage.text(R.string.pb_app_name).contentEquals(label.getText()));
                assertNotNull(title);
                assertEquals(dark ? DARK_TEXT : LIGHT_TEXT, title.getCurrentTextColor());
                assertTrue("顶栏文字保留清晰边缘",title.getShadowRadius()>0);
                assertNull(findOrNull(content(a),v->v.isShown() && "添加连接".equals(v.getContentDescription())));
                View bottom=action(content(a),"系统相册");
                for(String label:new String[]{"系统相册","自定义相册","播放列表","看图历史","设置"}){
                    View button=action(content(a),label);
                    assertSame(bottom.getParent(),button.getParent());
                    assertEquals(bottom.getTop(),button.getTop());
                    ViewGroup item=(ViewGroup)button;
                    ImageView glyph=(ImageView)item.getChildAt(0);
                    assertEquals(Math.round(28*a.getResources().getDisplayMetrics().density),glyph.getWidth());
                    assertEquals(ImageView.ScaleType.FIT_CENTER,glyph.getScaleType());
                    TextView caption=(TextView)item.getChildAt(1);
                    float radiusDp=caption.getShadowRadius()/a.getResources().getDisplayMetrics().density;
                    assertTrue("玻璃底栏文字使用较轻的默认衬托",radiusDp>0f && radiusDp<=1.25f);
                }
                assertEquals(5,((ViewGroup)bottom.getParent()).getChildCount());
                GlassPane dock=(GlassPane)findOrNull(content(a),v->v instanceof HomeNavigation);
                assertTrue("浮动底栏带有局部投影",dock.getElevation()>0);
                assertTrue(dock.findViewById(R.id.pb_dock_selection).isShown());
                View top=content(a).findViewById(R.id.pb_home_view_toggle);
                assertNotNull(top);
                assertTrue(top.isShown() && top.isEnabled());
                SegmentedChoice modeGroup=(SegmentedChoice)top.getParent();
                int topAlpha=paneAlpha(enclosingPane(modeGroup));
                int bottomAlpha=paneAlpha(dock);
                assertTrue("底栏玻璃比顶栏更透",bottomAlpha<topAlpha);
                assertEquals("顶栏兼容底色",dark?153:138,topAlpha,1);
                Drawable tint=GlassPane.surface(a,16,GlassPane.Layer.CHROME,true);
                tint.setBounds(0,0,100,50);
                assertEquals("实时模糊模式的栏位底色",dark?77:59,Color.alpha(centerPixel(tint)),1);
                ImageButton display=(ImageButton)icon(content(a),"显示设置");
                assertSame(modeGroup.getParent(),display.getParent());
                assertEquals(modeGroup.getTop(),display.getTop());
                assertTrue(display.getDrawable().getIntrinsicWidth()<display.getWidth()/2);
                View separateList=findOrNull(content(a),view->view!=top && view instanceof ImageButton && view.isShown()
                        && AppLanguage.text(R.string.pb_home_album_list).equals(view.getContentDescription()));
                assertNotNull(separateList);
                assertSame(modeGroup,separateList.getParent());
                assertEquals(top.getTop(),separateList.getTop());
                assertSystemBars(a.getWindow(), dark);
            });
        }
    }

    @Test @SdkSuppress(minSdkVersion = 29)
    public void homeOptionsKeepTheBackdropVisible()throws Exception{
        DeviceUi.foreground();
        Intent intent=new Intent(ins.getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try(ActivityScenario<MainActivity> screen=ActivityScenario.launch(intent)){
            screen.onActivity(a->assertTrue(icon(content(a),"显示设置").performClick()));
            await(screen,"首页显示的透光卡片",5000,a->{
                for(View root:WindowInspector.getGlobalWindowViews()){
                    View ratio=findOrNull(root,v->v.isShown() && "1:1".equals(v.getContentDescription()));
                    if(ratio==null || !ratio.isLaidOut())continue;
                    assertTranslucentGlass(root,expectedMode(a));
                    // The selection is painted once by the row. Walking the individual
                    // button's backgrounds would measure the entire dialog behind it.
                    AnimatedRadioGroup choices=(AnimatedRadioGroup)ratio.getParent();
                    View checked=choices.findViewById(choices.getCheckedRadioButtonId());
                    assertNotNull(checked);
                    Bitmap pixel=Bitmap.createBitmap(1,1,Bitmap.Config.ARGB_8888);
                    try{
                        Canvas canvas=new Canvas(pixel);
                        canvas.translate(-checked.getX()-checked.getWidth()/2f,-checked.getY()-checked.getHeight()/2f);
                        choices.onDraw(canvas);
                        int alpha=Color.alpha(pixel.getPixel(0,0));
                        assertTrue("预览卡片选中底色保留后方画面 alpha="+alpha,alpha>0 && alpha<96);
                    }finally{pixel.recycle();}
                    return text(root,"完成").performClick();
                }
                return false;
            });
        }
    }

    @Test @SdkSuppress(minSdkVersion = 29)
    public void smbDialogRestoresFieldsAndUsesSystemPalette() throws Exception {
        DeviceUi.foreground();
        try (ActivityScenario<MainActivity> screen = ActivityScenario.launch(MainActivity.class)) {
            boolean[] night = new boolean[1];
            screen.onActivity(a -> {
                night[0] = expectedMode(a);
                assertTrue(action(content(a), "自定义相册").performClick());
            });
            await(screen,"自定义相册顶栏的添加入口",5000,a->{
                LibraryFrame frame=(LibraryFrame)findOrNull(content(a),v->v instanceof LibraryFrame);
                View add=findOrNull(frame.header,v->v.isShown() && "添加连接".equals(v.getContentDescription()));
                assertNull(findOrNull(frame.content,v->v.isShown() && "添加连接".equals(v.getContentDescription())));
                return add instanceof ImageButton && add.isEnabled() && add.isClickable() && add.performClick();
            });
            await(screen, "连接方式", 5000, a -> {
                for (View root : WindowInspector.getGlobalWindowViews()) {
                    View smb = findOrNull(root, v -> v.isShown()
                            && "连接 SMB 共享，访问电脑或 NAS 上的共享目录".equals(v.getContentDescription()));
                    if (smb != null && smb.isLaidOut()){
                        assertTranslucentGlass(root,night[0]);
                        int row=surface(smb,false);
                        assertTrue("连接选项保留后方画面",Color.alpha(row)>0 && Color.alpha(row)<96);
                        return smb.performClick();
                    }
                }
                return false;
            });
            await(screen, "SMB 表单", 5000, a -> dialog() != null);
            screen.onActivity(a -> {
                assertDialog(night[0]);
                field(dialog(), "服务器地址").setText("theme-fixture.invalid");
                field(dialog(), "密码").setText("temporary-form-only");
            });
            if ("dialog".equals(args.getString("watchTheme"))) {
                announce("dialog", night[0]);
                await(screen, "外部系统切换并重建表单", 35_000, a -> night(a) != night[0] && dialog() != null);
                night[0] = !night[0];
            } else {
                screen.recreate();
                await(screen, "重建 SMB 表单", 6000, a -> dialog() != null);
            }
            screen.onActivity(a -> {
                assertDialog(night[0]);
                assertEquals("theme-fixture.invalid", field(dialog(),"服务器地址").getText().toString());
                assertTrue("密码不得跨重建回填", field(dialog(),"密码").getText().length() == 0);
                assertTrue(text(dialog(),"取消").performClick());
                assertBackground(content(a), night[0]);
            });
        }
    }

    @Test @SdkSuppress(minSdkVersion = 29)
    public void readerAndRenderOptionsUseInlineChoices() throws Exception {
        DeviceUi.foreground();
        Intent intent=new Intent(ins.getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try(ActivityScenario<MainActivity> screen=ActivityScenario.launch(intent)){
            AlertDialog[] panel={null};
            ReaderOptions reader=new ReaderOptions(ins.getTargetContext());
            RenderOptions render=new RenderOptions(ins.getTargetContext());
            try{
                screen.onActivity(a->panel[0]=ReaderSettings.show(a,reader,()->{}));
                await(screen,"胶片带和翻页进度条同组",5000,a->chooseFirstToggle(panel[0],"底部胶片带","翻页进度条"));
                assertTrue(reader.film());
                assertFalse(reader.seek());
                await(screen,"阅读排版平铺选项",5000,a->chooseInline(panel[0],"阅读排版，纵向连续滚动",expectedMode(a)));
                assertEquals("vertical",reader.flow());
                await(screen,"首尾翻页平铺选项",5000,a->chooseInline(panel[0],"首尾翻页，首尾循环",expectedMode(a)));
                assertEquals("wrap",reader.boundary());
                screen.onActivity(a->assertNull(SettingsDestination.find(panel[0].getWindow().getDecorView(),"分页转场")));
                await(screen,"切回分页",5000,a->chooseInline(panel[0],"阅读排版，分页",expectedMode(a)));
                assertEquals("pages",reader.flow());
                await(screen,"分页转场同排",5000,a->chooseOnSameRow(panel[0],"分页转场",2,
                        "无效果","翻转","淡出","滑动"));
                assertEquals("fade",reader.transition());
                screen.onActivity(a->{
                    View root=panel[0].getWindow().getDecorView();
                    Switch shuffle=(Switch)text(root,AppLanguage.text(R.string.pb_settings_shuffle_pages));
                    shuffle.setChecked(true);
                    View history=root.findViewById(R.id.pb_visual_random_back);
                    text(history,AppLanguage.text(R.string.pb_reader_keep_history_hint));
                    assertNull(findOrNull(history,View::isClickable));
                });
                assertTrue(reader.random());
                screen.onActivity(a->assertTrue(action(panel[0].getWindow().getDecorView(),"单击分区").performClick()));
                await(screen,"分区弹窗显示实际触控区域并可选择",5000,a->chooseIllustratedTap(reader));
                await(screen,"阅读编辑控件完成布局",5000,a->{
                    EditText editor=settingsEditor(panel[0],"自定义模板");
                    return editor!=null && editor.isAttachedToWindow() && editor.isLaidOut();
                });
                screen.onActivity(a->{
                    verifyReaderEditors(panel[0],reader);
                    panel[0].dismiss();
                    panel[0]=RenderSettings.show(a,render,()->{});
                });
                await(screen,"透明区域平铺选项",5000,a->chooseInline(panel[0],"透明区域，白色",expectedMode(a)));
                assertEquals("white",render.transparency());
                await(screen,"透明区域同排",5000,a->chooseOnSameRow(panel[0],"透明区域",2,
                        "棋盘格","白色","黑色","同自定义颜色"));
                assertEquals("black",render.transparency());
                screen.onActivity(a->{
                    assertFalse(settingsEditor(panel[0],"RGB 颜色").isShown());
                    assertTrue(chooseOnSameRow(panel[0],"透明区域",3,"棋盘格","白色","黑色","同自定义颜色"));
                    assertEquals("theme",render.background());
                    assertEquals("custom",render.transparency());
                });
                await(screen,"透明区域可直接编辑颜色",5000,a->{
                    EditText editor=settingsEditor(panel[0],"RGB 颜色");
                    return editor.isShown() && editor.isLaidOut() && !editor.isLayoutRequested() && editor.getWidth()>0;
                });
                screen.onActivity(a->verifySharedViewerColor(panel[0],render));
                await(screen,"基础滤镜同排",5000,a->chooseOnSameRow(panel[0],"基础滤镜",1,
                        "不用滤镜","减淡","减淡 + 锐化"));
                assertEquals("light",render.filter());
                await(screen,"缩放采样同排",5000,a->chooseOnSameRow(panel[0],"缩放采样",2,
                        "双线性","双三次","Lanczos 3"));
                assertEquals("lanczos",render.sampling());
                if(RenderOptions.supportsUltraHdr()){
                    await(screen,"Ultra HDR 和宽色域同组",5000,a->chooseFirstToggle(panel[0],"显示 Ultra HDR","保留宽色域"));
                    assertTrue(render.hdr());
                }else screen.onActivity(a->{
                    View root=panel[0].getWindow().getDecorView();
                    assertNull(SettingsDestination.find(root,"显示 Ultra HDR"));
                    assertTrue(SettingsDestination.find(root,"保留宽色域") instanceof Switch);
                });
                assertFalse(render.wide());
                await(screen,"固定缩放选项各自控制后续设置",5000,a->chooseFirstToggle(panel[0],"固定缩放比例","固定缩放位置"));
                assertTrue(render.fixedScale());
                assertFalse(render.fixedPosition());
                screen.onActivity(a->{
                    View root=panel[0].getWindow().getDecorView();
                    assertNotNull(SettingsDestination.find(root,"初始比例"));
                    assertNull(SettingsDestination.find(root,"初始位置"));
                });
                await(screen,"负片和黑白同组",5000,a->chooseFirstToggle(panel[0],"负片","黑白"));
                assertTrue(render.basic.negative());
                assertFalse(render.basic.monochrome());
                await(screen,"水平和垂直翻转同组",5000,a->chooseFirstToggle(panel[0],"水平翻转","垂直翻转"));
                assertTrue(render.flipX());
                assertFalse(render.flipY());
            }finally{screen.onActivity(a->{if(panel[0]!=null)panel[0].dismiss();});}
        }
    }

    @Test public void themeStripStaysOnOneRowAndRevealsItsSelectionAtLargeFontSizes() throws Exception {
        FutureTask<Void> check=new FutureTask<>(()->{
            Context context=ins.getTargetContext();
            Configuration standard=new Configuration(context.getResources().getConfiguration());
            standard.fontScale=1f;
            Context normal=context.createConfigurationContext(standard);
            LinearLayout normalCard=new LinearLayout(normal);
            normalCard.setOrientation(LinearLayout.VERTICAL);
            RadioGroup normalGroup=InlineChoice.addHorizontal(normalCard,"主题",Appearance.modeNames(),0,
                    i->normal.getDrawable(R.drawable.ic_theme_system),null);
            View normalStrip=(View)normalGroup.getParent();
            View normalViewport=(View)normalStrip.getParent();
            layoutAtWidth(normalCard,Math.round(normal.getResources().getDisplayMetrics().density*348));
            assertTrue(normalStrip.getWidth()<=normalViewport.getWidth());

            Configuration scaled=new Configuration(context.getResources().getConfiguration());
            scaled.fontScale=1.8f;
            Context enlarged=context.createConfigurationContext(scaled);
            LinearLayout body=new LinearLayout(enlarged);
            body.setOrientation(LinearLayout.VERTICAL);
            int[] chosen={-1};
            RadioGroup group=InlineChoice.addHorizontal(body,"主题",Appearance.modeNames(),3,
                    i->enlarged.getDrawable(R.drawable.ic_theme_system),i->chosen[0]=i);
            LinearLayout strip=(LinearLayout)group.getParent();
            HorizontalScrollView scroll=(HorizontalScrollView)strip.getParent();
            float density=enlarged.getResources().getDisplayMetrics().density;
            layoutAtWidth(body,Math.round(density*160));
            AccessibilityNodeInfo.CollectionInfo collection=group.createAccessibilityNodeInfo().getCollectionInfo();
            assertEquals(1,collection.getRowCount());
            assertEquals(4,collection.getColumnCount());
            assertEquals(AccessibilityNodeInfo.CollectionInfo.SELECTION_MODE_SINGLE,collection.getSelectionMode());
            RadioButton first=(RadioButton)group.getChildAt(0);
            RadioButton last=(RadioButton)group.getChildAt(3);
            assertEquals("主题",((TextView)strip.getChildAt(0)).getText().toString());
            assertTrue(strip.getWidth()>scroll.getWidth());
            assertTrue(first.getWidth()>last.getWidth());
            assertTrue(last.isChecked());
            assertTrue(group.getLeft()+last.getRight()<=scroll.getScrollX()+scroll.getWidth());
            int target=Math.round(48*density);
            for(int i=0;i<group.getChildCount();i++){
                RadioButton chip=(RadioButton)group.getChildAt(i);
                assertEquals(first.getTop(),chip.getTop());
                assertTrue(chip.getWidth()>=target && chip.getHeight()>=target);
                assertNotNull(chip.getCompoundDrawablesRelative()[0]);
                assertEquals(i,chip.createAccessibilityNodeInfo().getCollectionItemInfo().getColumnIndex());
            }
            first.performClick();
            assertTrue(first.isChecked());
            assertFalse(last.isChecked());
            assertEquals(0,chosen[0]);
            return null;
        });
        ins.runOnMainSync(check);
        check.get();
    }

    @Test public void enlargedFontInlineChoicesWrapAndRemainMutuallyExclusive() throws Exception {
        FutureTask<Void> check=new FutureTask<>(()->{
            Context context=ins.getTargetContext();
            Configuration scaled=new Configuration(context.getResources().getConfiguration());
            scaled.fontScale=1.8f;
            Context enlarged=context.createConfigurationContext(scaled);
            LinearLayout body=new LinearLayout(enlarged);
            body.setOrientation(LinearLayout.VERTICAL);
            int[] chosen={-1};
            RadioGroup group=InlineChoice.add(body,"主题色",Appearance.accentNames(),0,i->chosen[0]=i);
            float density=enlarged.getResources().getDisplayMetrics().density;
            RadioButton first=(RadioButton)group.getChildAt(0);
            RadioButton last=(RadioButton)group.getChildAt(group.getChildCount()-1);
            assertTrue(first.isChecked());
            assertEquals(-1,chosen[0]);
            layoutAtWidth(body,Math.round(density*425));
            int wideRows=group.createAccessibilityNodeInfo().getCollectionInfo().getRowCount();
            layoutAtWidth(body,Math.round(density*160));
            AccessibilityNodeInfo.CollectionInfo collection=group.createAccessibilityNodeInfo().getCollectionInfo();
            AccessibilityNodeInfo.CollectionItemInfo item=last.createAccessibilityNodeInfo().getCollectionItemInfo();
            assertTrue(collection.getRowCount()>wideRows);
            assertEquals(AccessibilityNodeInfo.CollectionInfo.SELECTION_MODE_SINGLE,collection.getSelectionMode());
            assertEquals(collection.getRowCount()-1,item.getRowIndex());
            assertTrue(last.getTop()>first.getTop());
            int target=Math.round(48*density);
            assertTrue(last.getWidth()>=target && last.getHeight()>=target);
            last.performClick();
            assertTrue(last.isChecked());
            assertFalse(first.isChecked());
            assertEquals(group.getChildCount()-1,chosen[0]);
            return null;
        });
        ins.runOnMainSync(check);
        check.get();
    }

    private static void layoutAtWidth(View view,int width){
        view.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
        view.layout(0,0,width,view.getMeasuredHeight());
    }

    private static boolean chooseInline(AlertDialog dialog,String description,boolean dark){
        View root=dialog.getWindow().getDecorView();
        RadioButton choice=(RadioButton)findOrNull(root,v->v instanceof RadioButton && v.isShown()
                && description.contentEquals(String.valueOf(v.getContentDescription())));
        if(choice==null || !choice.isLaidOut())return false;
        assertTranslucentGlass(root,dark);
        int target=Math.round(48*choice.getResources().getDisplayMetrics().density);
        assertTrue(choice.getWidth()>=target && choice.getHeight()>=target);
        choice.performClick();
        return choice.isChecked();
    }

    private static boolean chooseOnSameRow(AlertDialog dialog,String title,int selected,String... labels){
        View root=dialog.getWindow().getDecorView();
        View header=SettingsDestination.find(root,title);
        View first=SettingsDestination.find(root,title+"，"+labels[0]);
        if(first==null || !first.isAttachedToWindow() || !first.isLaidOut() || first.isLayoutRequested())return false;
        assertTrue(first instanceof RadioButton);
        assertTrue(header instanceof TextView && header.isLaidOut());
        RadioGroup group=(RadioGroup)first.getParent();
        assertSame(header.getParent(),group.getParent());
        assertTrue(((View)group.getParent()).getParent() instanceof HorizontalScrollView);
        AccessibilityNodeInfo.CollectionInfo collection=group.createAccessibilityNodeInfo().getCollectionInfo();
        assertNotNull(collection);
        assertEquals(1,collection.getRowCount());
        assertEquals(labels.length,collection.getColumnCount());
        assertEquals(labels.length,group.getChildCount());
        int target=Math.round(48*group.getResources().getDisplayMetrics().density);
        float headerCenter=header.getTop()+header.getHeight()/2f;
        for(int i=0;i<labels.length;i++){
            RadioButton option=(RadioButton)group.getChildAt(i);
            assertEquals(labels[i],option.getText().toString());
            assertEquals(title+"，"+labels[i],option.getContentDescription());
            assertEquals(headerCenter,group.getTop()+option.getTop()+option.getHeight()/2f,1f);
            assertTrue(option.getWidth()>=target && option.getHeight()>=target);
        }
        RadioButton choice=(RadioButton)group.getChildAt(selected);
        choice.performClick();
        return choice.isChecked();
    }

    private static boolean chooseFirstToggle(AlertDialog dialog,String firstLabel,String secondLabel){
        View root=dialog.getWindow().getDecorView();
        View first=SettingsDestination.find(root,firstLabel), second=SettingsDestination.find(root,secondLabel);
        if(first==null || second==null || !first.isAttachedToWindow() || !first.isLaidOut() || first.isLayoutRequested())return false;
        assertTrue(first instanceof Switch && second instanceof Switch);
        assertTrue(first.getParent() instanceof SettingsToggleRow);
        assertSame(first.getParent(),second.getParent());
        int target=Math.round(48*first.getResources().getDisplayMetrics().density);
        assertTrue(first.getHeight()>=target && second.getHeight()>=target);
        assertTrue(first.getRight()<=second.getLeft() || second.getRight()<=first.getLeft()
                || first.getBottom()<=second.getTop() || second.getBottom()<=first.getTop());
        boolean original=((Switch)second).isChecked();
        first.performClick();
        assertEquals(original,((Switch)second).isChecked());
        return ((Switch)first).isChecked();
    }

    private static EditText settingsEditor(AlertDialog dialog,String title){
        return (EditText)findOrNull(dialog.getWindow().getDecorView(),view->view instanceof EditText &&
                title.contentEquals(String.valueOf(view.getContentDescription())));
    }

    private static Button editorSubmit(AlertDialog dialog,EditText editor,String title,String action){
        assertNotNull(editor);
        View controls=(View)editor.getParent();
        assertTrue(controls.getParent() instanceof SettingsEditorRow);
        assertNotNull(SettingsDestination.find((View)controls.getParent(),title));
        View apply=SettingsDestination.find(dialog.getWindow().getDecorView(),action);
        assertTrue(apply instanceof Button && apply.isAttachedToWindow() && apply.isLaidOut());
        assertSame(controls,apply.getParent());
        assertEquals(EditorInfo.IME_ACTION_DONE,editor.getImeOptions()&EditorInfo.IME_MASK_ACTION);
        return (Button)apply;
    }

    private static void verifyReaderEditors(AlertDialog dialog,ReaderOptions reader){
        EditText interval=settingsEditor(dialog,"每张停留秒数");
        editorSubmit(dialog,interval,"每张停留秒数","应用间隔");
        int original=reader.seconds();
        interval.setText("1000");
        interval.onEditorAction(EditorInfo.IME_ACTION_DONE);
        assertNotNull(interval.getError());
        assertEquals(original,reader.seconds());
        interval.setText("17");
        interval.onEditorAction(EditorInfo.IME_ACTION_DONE);
        assertNull(interval.getError());
        assertEquals(17,reader.seconds());

        EditText separator=settingsEditor(dialog,"文件夹分隔符");
        Button applySeparator=editorSubmit(dialog,separator,"文件夹分隔符","应用分隔符");
        separator.setText(" / ");
        assertTrue(applySeparator.performClick());
        assertEquals(" / ",reader.separator());

        EditText template=settingsEditor(dialog,"自定义模板");
        editorSubmit(dialog,template,"自定义模板","采用自定义模板");
        template.setText("样片 ${file}");
        template.onEditorAction(EditorInfo.IME_ACTION_DONE);
        assertEquals("样片 ${file}",reader.template());
        View sample=dialog.findViewById(R.id.pb_visual_caption_sample);
        assertNotNull(sample);
        assertNotNull(findOrNull(sample,view->view instanceof TextView &&
                "样片 06 Malaspina Glacier.webp".contentEquals(String.valueOf(view.getContentDescription()))));
    }

    private static void verifySharedViewerColor(AlertDialog dialog,RenderOptions render){
        EditText color=settingsEditor(dialog,"RGB 颜色");
        color.setText("#173B5F");
        color.onEditorAction(EditorInfo.IME_ACTION_DONE);
        assertEquals(0xff173b5f,render.color());
        assertEquals("theme",render.background());
        View root=dialog.getWindow().getDecorView();
        View checker=SettingsDestination.find(root,"透明区域，棋盘格");
        TextView customTransparency=(TextView)SettingsDestination.find(root,"透明区域，同自定义颜色");
        GradientDrawable swatch=(GradientDrawable)customTransparency.getCompoundDrawablesRelative()[0];
        assertEquals(0xff173b5f,swatch.getColor().getDefaultColor());
        assertNotNull(((TextView)checker).getCompoundDrawablesRelative()[0]);
        checker.performClick();
        assertEquals("checker",render.transparency());
        assertFalse(color.isShown());
        View customBackground=SettingsDestination.find(root,"看图背景，自定义");
        assertTrue(customBackground.performClick());
        customTransparency.performClick();
        checker.performClick();
        assertEquals("custom",render.background());
        assertEquals("checker",render.transparency());
        assertSame(color,settingsEditor(dialog,"RGB 颜色"));
        assertTrue(color.isShown());
    }

    @android.annotation.TargetApi(29)
    private static boolean chooseIllustratedTap(ReaderOptions reader){
        for(View root:WindowInspector.getGlobalWindowViews()){
            View option=findOrNull(root,v->v instanceof CheckedTextView choice && choice.isShown() && choice.isLaidOut()
                    && "左侧后翻，其余前翻".contentEquals(choice.getText()));
            if(!(option instanceof CheckedTextView row) || !(row.getParent() instanceof ListView list))continue;
            assertNotNull(row.getCompoundDrawablesRelative()[0]);
            int position=list.getPositionForView(row);
            assertTrue(list.performItemClick(row,position,list.getItemIdAtPosition(position)));
            return "forward".equals(reader.single());
        }
        return false;
    }

    @Test public void gridAndViewerFollowSystemAcrossRecreation() throws Exception {
        DeviceUi.foreground();
        Context context = ins.getTargetContext();
        // DisplayPrefsRule resets to immersive mode, which hides the timeline and its counter.
        new ReaderOptions(context).put("seek",true);
        String key = "theme-test." + UUID.randomUUID();
        try (Index fixture = new Index(context)) {
            UiImageFixture.install(context,key,new AtomicReference<>(UiImageFixture.png(0xff2d8158,96,64)));
            seed(fixture,key);
            Intent intent = new Intent(context, GalleryActivity.class).putExtra("key",key)
                    .putExtra("label","主题测试相册").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try (ActivityScenario<GalleryActivity> screen = ActivityScenario.launch(intent)) {
                await(screen, "第二个网格缩略项", 8000, a -> tile(a,1) != null
                        && "打开 叶片.png".equals(tile(a,1).getContentDescription()));
                boolean[] dark = new boolean[1];
                screen.onActivity(a -> {
                    dark[0] = expectedMode(a);
                    assertBackground(content(a),dark[0]);
                    assertBackground(grid(a),dark[0]);
                    TextView caption = text(tile(a,1),"叶片.png");
                    assertEquals(dark[0] ? DARK_TEXT : LIGHT_TEXT, caption.getCurrentTextColor());
                    assertEquals(dark[0] ? DARK_BACKGROUND : Color.WHITE, surface(caption));
                    text(content(a),"主题测试相册");
                    assertSystemBars(a.getWindow(),dark[0]);
                    assertTrue(tile(a,1).performClick());
                });
                await(screen,"看图及工具栏",6000,a -> {
                    if(selected(a))return true;
                    View handle=dev.picbranch.ui.GalleryDeviceTest.visibleReaderImage(a);
                    if(handle!=null && handle.isLaidOut() && handle.getWidth()>0 && a.hasWindowFocus())
                        handle.performAccessibilityAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK,null);
                    return selected(a);
                });
                await(screen,"96×64 原图",5000,a -> zoom(a) > .98f);
                screen.onActivity(a -> assertViewer(a,dark[0]));
                screen.onActivity(a -> tap(photo(a)));
                SystemClock.sleep(65);
                screen.onActivity(a -> tap(photo(a)));
                await(screen,"双击放大",4000,a -> zoom(a) > 2.2f);
                if ("viewer".equals(args.getString("watchTheme"))) {
                    announce("viewer",dark[0]);
                    await(screen, "外部系统切换并恢复看图", 35_000, a -> night(a) != dark[0] && selected(a));
                    dark[0] = !dark[0];
                } else if ("1".equals(args.getString("rotateTheme"))) {
                    int[] previous = new int[1];
                    screen.onActivity(a -> {
                        previous[0] = a.getResources().getConfiguration().orientation;
                        a.setRequestedOrientation(previous[0] == Configuration.ORIENTATION_PORTRAIT
                                ? ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE : ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
                    });
                    await(screen,"Activity 旋转",8000, a ->
                            a.getResources().getConfiguration().orientation != previous[0] && selected(a));
                } else {
                    screen.recreate();
                    await(screen,"重建看图页", 6000, ThemeDeviceTest::selected);
                }
                await(screen,"新配置保留图片与放大倍率",6000,a -> selected(a) && zoom(a) > 2.2f);
                screen.onActivity(a -> {
                    assertViewer(a,dark[0]);
                    a.onBackPressed();
                });
                await(screen, "返回第二个网格项", 5000, a -> grid(a).isShown()
                        && tile(a,1) != null && tile(a,1).isShown());
                screen.onActivity(a -> {
                    assertBackground(grid(a),dark[0]);
                    assertSystemBars(a.getWindow(),dark[0]);
                });
            } finally { fixture.clear(key); }
        }
    }

    private void announce(String where, boolean fromDark) {
        Bundle status = new Bundle();
        status.putString(Instrumentation.REPORT_KEY_STREAMRESULT,
                "\nTHEME_SWITCH_READY " + where + " " + (fromDark ? "black-to-light" : "light-to-black") + "\n");
        ins.sendStatus(2,status);
    }
    private static void seed(Index index, String key) throws IOException {
        Source source = new Source() {
            public String root() { return "root"; }
            public void list(String id, Sink sink, Cancel cancel) throws IOException {
                sink.accept(new Entry("first","枝条.png","image/png",false,100,10));
                sink.accept(new Entry("second","叶片.png","image/png",false,110,20));
            }
            public InputStream open(String id) { throw new AssertionError(); }
            public void close() {}
        };
        index.scan(key,source,() -> {},() -> {});
    }
    private boolean expectedMode(Activity activity) {
        boolean dark = night(activity);
        String expected = args.getString("theme", "");
        if (!expected.isEmpty()) {
            assertTrue("theme must be light or black", expected.equals("black") || expected.equals("light"));
            assertEquals("Activity 实际 uiMode", expected.equals("black"), dark);
        }
        return dark;
    }
    private static boolean night(Activity a) {
        return (a.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
    }
    private static void assertSystemBars(Window window, boolean dark) {
        boolean lightStatus, lightNav;
        if (Build.VERSION.SDK_INT >= 30) {
            int flags = window.getInsetsController().getSystemBarsAppearance();
            lightStatus = (flags & WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS) != 0;
            lightNav = (flags & WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS) != 0;
        } else {
            int flags = window.getDecorView().getSystemUiVisibility();
            lightStatus = (flags & View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR) != 0;
            lightNav = (flags & View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR) != 0;
        }
        assertEquals("状态栏图标",!dark,lightStatus);
        assertEquals("导航栏图标",!dark,lightNav);
        for (int color : new int[]{window.getStatusBarColor(),window.getNavigationBarColor()}) {
            if (Color.alpha(color) == 255) assertEquals("不透明系统栏底色",
                    dark ? DARK_BACKGROUND : LIGHT_BACKGROUND, color);
        }
    }
    private static void assertViewer(GalleryActivity a, boolean dark) {
        assertBackground(content(a),dark);
        assertBackground(pager(a),dark);
        TextView title = text(content(a),"叶片.png");
        assertEquals(dark ? DARK_TEXT : LIGHT_TEXT, title.getCurrentTextColor());
        assertBackground(title,dark);
        TextView count = text(content(a),a.getString(R.string.pb_reader_page_counter,2,2));
        assertBackground(count,dark);
        assertEquals(dark ? DARK_TEXT : LIGHT_TEXT,count.getCurrentTextColor());
        assertPaneLightweight(title,dark);
        text(content(a),a.getString(R.string.pb_reader_send));
        text(content(a),a.getString(R.string.pb_reader_delete));
        assertSystemBars(a.getWindow(),dark);
    }
    @android.annotation.TargetApi(29)
    private static void assertDialog(boolean dark) {
        View root = dialog();
        assertNotNull(root);
        TextView label = text(root,"服务器地址");
        assertEquals("表单标签色",dark ? DARK_TEXT : LIGHT_TEXT,label.getCurrentTextColor());
        assertTranslucentGlass(label,dark);
        for (String name : new String[]{"用户名","密码","共享名称","端口"}) {
            EditText input = field(root,name);
            float luminance = Color.luminance(input.getCurrentTextColor());
            assertTrue("表单输入字色 " + name, dark ? luminance > .6f : luminance < .2f);
        }
        text(root,"连接 SMB 共享"); text(root,"取消"); text(root,"打开目录");
    }
    private static void assertTranslucentGlass(View view,boolean dark){
        int background=surface(view,false);
        int alpha=Color.alpha(background);
        boolean blur=Build.VERSION.SDK_INT>=31 && view.getContext().getSystemService(WindowManager.class).isCrossWindowBlurEnabled();
        assertTrue("玻璃底色不透明度为 "+alpha,blur?alpha>=90 && alpha<=102:alpha>=156 && alpha<=168);
        assertTrue(dark?Color.luminance(background)<.12f:Color.luminance(background)>=.75f);
    }
    static void assertPanelLightweight(View panel){
        int alpha=Color.alpha(surface(panel,false));
        assertTrue("卡片底色不透明度为 "+alpha,alpha>=72 && alpha<=86);
    }
    private static int paneAlpha(GlassPane pane){
        assertTrue(pane.getWidth()>0 && pane.getHeight()>0);
        Bitmap one=Bitmap.createBitmap(1,1,Bitmap.Config.ARGB_8888);
        try{
            Canvas canvas=new Canvas(one);
            canvas.translate(-pane.getWidth()/2f,-pane.getHeight()/2f);
            pane.onDraw(canvas);
            return Color.alpha(one.getPixel(0,0));
        }finally{one.recycle();}
    }
    private static GlassPane enclosingPane(View title){
        View pane=title;
        while(!(pane instanceof GlassPane) && pane.getParent() instanceof View parent)pane=parent;
        assertTrue(pane instanceof GlassPane);
        return (GlassPane)pane;
    }
    private static void assertPaneLightweight(View title,boolean dark){
        assertEquals(Math.round(255*GlassPane.Layer.READER_CHROME.opacity(!dark,false)),paneAlpha(enclosingPane(title)),1);
    }
    private static int surface(View view) {
        return surface(view,true);
    }
    private static int surface(View view,boolean opaqueOnly) {
        for (View v=view; v!=null; v = v.getParent() instanceof View ? (View)v.getParent() : null) {
            Drawable bg = v.getBackground();
            if (bg == null) continue;
            if (bg.getBounds().isEmpty()) continue;
            int pixel=centerPixel(bg);
            if (opaqueOnly?Color.alpha(pixel)==255:Color.alpha(pixel)>0) return pixel;
        }
        return Color.TRANSPARENT;
    }
    private static int centerPixel(Drawable drawable){
        Bitmap one=Bitmap.createBitmap(1,1,Bitmap.Config.ARGB_8888);
        try{
            Rect bounds=drawable.getBounds();
            Canvas canvas=new Canvas(one);
            canvas.translate(-bounds.centerX(),-bounds.centerY());
            drawable.draw(canvas);
            return one.getPixel(0,0);
        }finally{one.recycle();}
    }
    private static void assertBackground(View v, boolean dark) {
        assertEquals("布局背景 " + v.getClass().getSimpleName(),dark ? DARK_BACKGROUND : LIGHT_BACKGROUND,surface(v));
    }
    private static boolean selected(GalleryActivity a) {
        ViewPager2 p=pager(a);
        return p!=null && p.isShown() && p.getCurrentItem()==1
                && findOrNull(content(a),v -> v instanceof TextView && v.isShown()
                    && "叶片.png".contentEquals(((TextView)v).getText()))!=null;
    }
    private static View content(Activity a) {
        return ((ViewGroup)a.findViewById(android.R.id.content)).getChildAt(0);
    }
    private static RecyclerView grid(GalleryActivity a) {
        return (RecyclerView)findOrNull(content(a),v -> v instanceof RecyclerView && "图片网格".equals(v.getContentDescription()));
    }
    private static View tile(GalleryActivity a,int position) {
        RecyclerView g=grid(a);
        RecyclerView.ViewHolder h=g==null ? null : g.findViewHolderForAdapterPosition(position);
        return h==null ? null : h.itemView;
    }
    private static ViewPager2 pager(GalleryActivity a) {
        return (ViewPager2)findOrNull(content(a),v -> v instanceof ViewPager2);
    }
    private static ImageView photo(GalleryActivity a) {
        ViewPager2 p=pager(a);
        if (p==null || !p.isShown()) return null;
        RecyclerView inner=(RecyclerView)p.getChildAt(0);
        RecyclerView.ViewHolder holder=inner.findViewHolderForAdapterPosition(p.getCurrentItem());
        return holder==null ? null : (ImageView)findOrNull(holder.itemView,v -> v instanceof ImageView);
    }
    private static float zoom(GalleryActivity a) {
        ImageView v=photo(a);
        if (v==null || !(v.getDrawable() instanceof BitmapDrawable)) return 0;
        BitmapDrawable d=(BitmapDrawable)v.getDrawable();
        if (d.getBitmap().getWidth()!=96 || d.getBitmap().getHeight()!=64) return 0;
        float scale=Math.min(v.getWidth()/(float)d.getIntrinsicWidth(), v.getHeight()/(float)d.getIntrinsicHeight());
        float[] matrix=new float[9]; v.getImageMatrix().getValues(matrix);
        return scale<=0 ? 0 : matrix[Matrix.MSCALE_X]/scale;
    }
    private static void tap(ImageView view) {
        long time=SystemClock.uptimeMillis();
        for (int action : new int[]{MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP}) {
            MotionEvent event=MotionEvent.obtain(time,time,action,view.getWidth()*.5f,view.getHeight()*.5f,0);
            try { view.dispatchTouchEvent(event); } finally { event.recycle(); }
        }
    }
    @android.annotation.TargetApi(29)
    private static View dialog() {
        for (View root : WindowInspector.getGlobalWindowViews()) {
            if (root.isShown() && root.isLaidOut() && findOrNull(root,v -> v instanceof EditText
                    && v.isLaidOut() && "服务器地址".equals(v.getContentDescription()))!=null)
                return root;
        }
        return null;
    }
    private static EditText field(View root,String label) {
        EditText input=(EditText)findOrNull(root,v -> v instanceof EditText && label.equals(v.getContentDescription()));
        assertNotNull("输入项 " + label,input);
        return input;
    }
    private static TextView text(View root,String value) {
        TextView t=(TextView)findOrNull(root,v -> v instanceof TextView && v.isShown()
                && value.contentEquals(((TextView)v).getText()));
        assertNotNull("界面文案 " + value,t);
        return t;
    }
    private static View icon(View root,String label) {
        View button=findOrNull(root,v -> v instanceof ImageButton && v.isShown() && label.equals(v.getContentDescription()));
        assertNotNull(label,button);
        assertTrue(button.isEnabled());
        return button;
    }
    private static View action(View root,String label) {
        View button=findOrNull(root,v -> v.isShown() && v.isClickable() && label.equals(v.getContentDescription()));
        assertNotNull(label,button);
        assertTrue(button.isEnabled());
        return button;
    }
    private static <A extends Activity> void await(ActivityScenario<A> screen,String what,long timeout,Predicate<A> done) {
        long until=SystemClock.uptimeMillis()+timeout;
        boolean[] ok={false};
        while (SystemClock.uptimeMillis()<until) {
            screen.onActivity(a -> ok[0]=done.test(a));
            if (ok[0]) return;
            SystemClock.sleep(35);
        }
        fail("等待超时 " + what);
    }
}
