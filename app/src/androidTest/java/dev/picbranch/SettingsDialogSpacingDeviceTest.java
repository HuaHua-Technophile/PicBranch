package dev.picbranch;

import static dev.picbranch.DeviceUi.find;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Rect;
import android.os.SystemClock;
import android.text.Layout;
import android.view.View;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.widget.Switch;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.ScrollView;
import android.widget.Space;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.core.BrowseOrder;
import java.util.List;
import java.util.function.Predicate;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

public final class SettingsDialogSpacingDeviceTest {
    private SharedPreferences presentation;
    private String oldSpacing;

    @Before public void useStandardSpacing(){
        Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        presentation=context.getSharedPreferences("interface-presentation",Context.MODE_PRIVATE);
        oldSpacing=presentation.getString("spacing",null);
        UiSpacing.set(context,UiSpacing.STANDARD);
    }

    @After public void restoreSpacing(){
        SharedPreferences.Editor editor=presentation.edit();
        if(oldSpacing==null)editor.remove("spacing");
        else editor.putString("spacing",oldSpacing);
        assertTrue(editor.commit());
    }

    @Test public void threeActionsStayOnOneRowAndLeaveTheDialogBodyScrollable()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            DialogFixture[] fixture={null};
            int[] standardPadding={0};
            await(screen,host->{
                View window=host.getWindow().getDecorView();
                return window.isLaidOut() && window.getWidth()>0 && window.getHeight()>0;
            });
            for(UiSpacing spacing:new UiSpacing[]{UiSpacing.STANDARD,UiSpacing.ROOMY}){
                screen.onActivity(host->{
                    UiSpacing.set(host,spacing);
                    fixture[0]=dialog(host,320,View.LAYOUT_DIRECTION_LTR,0,"Reset","Cancel","Apply");
                });
                try{
                    await(screen,host->ready(fixture[0]));
                    screen.onActivity(host->{
                        DialogFixture shown=fixture[0];
                        assertActionsOnOneRow(shown,true);
                        assertUncompressedLabels(shown);
                        assertTitlePadding(shown.dialog,spacing);
                        assertFooterSpacing(shown);
                        assertEquals(compactRowHeight(shown),((View)shown.confirm.getParent()).getHeight());
                        View footer=(View)shown.confirm.getParent();
                        int outerLeft=bounds(shown.reset).left-bounds(footer).left;
                        if(spacing==UiSpacing.STANDARD)standardPadding[0]=outerLeft;
                        else assertTrue("宽松档增大外边距",outerLeft>standardPadding[0]);
                        assertTrue(shown.reset.performClick());
                        assertEquals(1,shown.calls[0]);
                        assertTrue(shown.dialog.isShowing());
                        assertTrue(shown.cancel.performClick());
                    });
                    await(screen,host->fixture[0].calls[2]==1 && !fixture[0].dialog.isShowing());
                }finally{screen.onActivity(host->fixture[0].dialog.dismiss());}
            }

            screen.onActivity(host->{
                UiSpacing.set(host,UiSpacing.STANDARD);
                fixture[0]=dialog(host,215,View.LAYOUT_DIRECTION_LTR,20,
                        "Rétablir les valeurs par défaut","Annuler les modifications","Appliquer les modifications");
            });
            try{
                await(screen,host->ready(fixture[0]));
                screen.onActivity(host->{
                    DialogFixture shown=fixture[0];
                    assertActionsOnOneRow(shown,true);
                    assertLongLabelsUseVisualOverflow(shown);
                    assertTitlePadding(shown.dialog,UiSpacing.STANDARD);
                    assertFooterSpacing(shown);
                    assertTrue(shown.body.canScrollVertically(1));
                    shown.body.scrollTo(0,shown.body.getChildAt(0).getHeight());
                });
                await(screen,host->entirelyVisible(fixture[0].last));
                screen.onActivity(host->{
                    DialogFixture shown=fixture[0];
                    assertTrue(shown.body.getScrollY()>0);
                    assertActionsOnOneRow(shown,true);
                    assertEquals(0,shown.calls[1]);
                    assertTrue(shown.confirm.performClick());
                });
                await(screen,host->fixture[0].calls[1]==1 && !fixture[0].dialog.isShowing());
            }finally{screen.onActivity(host->fixture[0].dialog.dismiss());}
        }
    }

    @Test public void veryNarrowRtlFooterSharesWidthWithoutWrapping()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            DialogFixture[] fixture={null};
            await(screen,host->host.getWindow().getDecorView().isLaidOut());
            screen.onActivity(host->fixture[0]=dialog(host,132,View.LAYOUT_DIRECTION_RTL,20,
                    "استعادة الإعدادات الافتراضية","إلغاء التغييرات","تطبيق التغييرات"));
            try{
                await(screen,host->ready(fixture[0]));
                screen.onActivity(host->{
                    DialogFixture shown=fixture[0];
                    assertActionsOnOneRow(shown,false);
                    assertFooterSpacing(shown);
                    assertLongLabelsUseVisualOverflow(shown);
                    int narrowest=Integer.MAX_VALUE, widest=0;
                    for(Button button:buttons(shown)){
                        assertTrue(button.getWidth()<dp(button,48));
                        narrowest=Math.min(narrowest,button.getWidth());
                        widest=Math.max(widest,button.getWidth());
                    }
                    assertTrue("窗口不足三份触控宽时均分空间",widest-narrowest<=1);
                });
            }finally{screen.onActivity(host->fixture[0].dialog.dismiss());}
        }
    }

    @Test public void wideningTheSameDialogRestoresUncompressedLabels()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            DialogFixture[] fixture={null};
            int[] narrowWidth={0};
            await(screen,host->host.getWindow().getDecorView().isLaidOut());
            screen.onActivity(host->fixture[0]=dialog(host,132,View.LAYOUT_DIRECTION_LTR,18,
                    "Restore defaults","Cancel","Apply"));
            try{
                await(screen,host->ready(fixture[0]));
                screen.onActivity(host->{
                    DialogFixture shown=fixture[0];
                    assertActionsOnOneRow(shown,false);
                    assertLongLabelsUseVisualOverflow(shown);
                    View decor=shown.dialog.getWindow().getDecorView();
                    narrowWidth[0]=decor.getWidth();
                    resizeDialog(host,shown.dialog,320);
                });
                await(screen,host->ready(fixture[0])
                        && fixture[0].dialog.getWindow().getDecorView().getWidth()>narrowWidth[0]);
                screen.onActivity(host->{
                    assertActionsOnOneRow(fixture[0],true);
                    assertUncompressedLabels(fixture[0]);
                });
            }finally{screen.onActivity(host->fixture[0].dialog.dismiss());}
        }
    }

    @Test public void nativeChoiceUsesTheCompactSettingsTitleAndDivider()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            AlertDialog[] shown={null};
            screen.onActivity(host->{
                shown[0]=DialogChoice.create(host,"Options",new String[]{"First","Second"},0,0,ignored->{},null);
                DialogChoice.show(host,shown[0]);
            });
            try{
                await(screen,host->shown[0].getListView().isLaidOut()
                        && shown[0].getListView().hasWindowFocus());
                screen.onActivity(host->{
                    assertTitlePadding(shown[0],UiSpacing.STANDARD);
                    View divider=frameworkView(shown[0],"titleDividerNoCustom");
                    assertTrue(divider instanceof Space && divider.getVisibility()==View.VISIBLE);
                    assertEquals(dp(divider,2),divider.getHeight());
                    assertEquals(2,shown[0].getListView().getCount());
                });
            }finally{screen.onActivity(host->shown[0].dismiss());}
        }
    }

    @Test public void albumSortFieldsFollowSourceCapabilities(){
        for(boolean system:new boolean[]{false,true}){
            for(boolean smb:new boolean[]{false,true}){
                if(system && smb)continue;
                var fields=SortDialog.albumFields(system,smb);
                assertEquals(List.of(BrowseOrder.TAKEN,BrowseOrder.NAME,BrowseOrder.MODIFIED),fields.subList(0,3));
                assertEquals(system?List.of(BrowseOrder.ADDED):smb?
                        List.of(BrowseOrder.CREATED,BrowseOrder.ACCESSED,BrowseOrder.CHANGED):List.of(),
                        fields.subList(3,fields.size()-2));
                assertEquals(List.of(BrowseOrder.SIZE,BrowseOrder.DEFAULT),fields.subList(fields.size()-2,fields.size()));
            }
        }
    }

    @Test public void sortDialogAppliesItsDefaultOnlyAfterConfirmation()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            AlertDialog[] shown={null};
            int[] applied={-1,0};
            List<BrowseOrder> orders=List.of(BrowseOrder.values());
            await(screen,host->host.getWindow().getDecorView().isLaidOut());
            screen.onActivity(host->{
                shown[0]=SortDialog.showInline(host,"Sort",orders,BrowseOrder::label,BrowseOrder.NAME,false,null,false,
                        (field,descending)->{
                            applied[0]=orders.indexOf(field);
                            applied[1]=descending?1:0;
                        });
                resizeDialog(host,shown[0],215);
            });
            try{
                await(screen,host->ready(shown[0]));
                screen.onActivity(host->{
                    AlertDialog dialog=shown[0];
                    Button reset=dialog.getButton(AlertDialog.BUTTON_NEUTRAL);
                    Button cancel=dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
                    Button apply=dialog.getButton(AlertDialog.BUTTON_POSITIVE);
                    assertTrue(reset.getParent() instanceof SettingsDialogActions);
                    assertButtonGeometry(new Button[]{reset,cancel,apply},true,reset.getLayoutDirection());
                    View root=dialog.getWindow().getDecorView();
                    for(BrowseOrder order:orders)assertIllustratedSortOption(root,order.label());
                    RadioButton nameAscending=assertIllustratedSortOption(root,AppLanguage.text(R.string.pb_sort_name_ascending));
                    assertTrue(nameAscending.isChecked());
                    RadioButton nameDescending=assertIllustratedSortOption(root,AppLanguage.text(R.string.pb_sort_name_descending));
                    assertDirectionInsideRow(nameAscending);
                    assertDirectionInsideRow(nameDescending);
                    nameDescending.performClick();
                    assertTrue(nameDescending.isChecked());
                    RadioButton size=assertIllustratedSortOption(root,BrowseOrder.SIZE.label());
                    size.performClick();
                    assertTrue(size.isChecked());
                    assertIllustratedSortOption(root,AppLanguage.text(R.string.pb_sort_smallest_first));
                    assertTrue(assertIllustratedSortOption(root,AppLanguage.text(R.string.pb_sort_largest_first)).isChecked());
                    assertTrue(reset.performClick());
                    assertTrue(dialog.isShowing());
                    assertEquals(-1,applied[0]);
                    assertIllustratedSortOption(root,AppLanguage.text(R.string.pb_sort_oldest_first));
                    assertIllustratedSortOption(root,AppLanguage.text(R.string.pb_sort_newest_first));
                    assertTrue(apply.performClick());
                });
                await(screen,host->!shown[0].isShowing());
                assertArrayEquals(new int[]{orders.indexOf(BrowseOrder.TAKEN),1},applied);
            }finally{screen.onActivity(host->shown[0].dismiss());}
        }
    }

    @Test public void timelineSwitchTracksSortAndOnlyPersistsOnApply()throws Exception{
        verifyTimelineSwitch(true);
    }

    @Test public void customTimelineSwitchIsIndependentAndOnlyPersistsOnApply()throws Exception{
        verifyTimelineSwitch(false);
    }

    private void verifyTimelineSwitch(boolean systemTab)throws Exception{
        DeviceUi.foreground();
        Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences display=context.getSharedPreferences("display-preferences",Context.MODE_PRIVATE);
        String key=systemTab?"systemTimeline":"customTimeline";
        boolean existed=display.contains(key),previous=new Prefs(context).timeline(systemTab);
        boolean other=new Prefs(context).timeline(!systemTab);
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            display.edit().remove(key).apply();
            assertFalse(new Prefs(context).timeline(systemTab));
            AlertDialog[] shown={null};
            Switch[] toggle={null};
            List<BrowseOrder> orders=List.of(BrowseOrder.TAKEN,BrowseOrder.NAME,BrowseOrder.MODIFIED,BrowseOrder.SIZE);
            await(screen,host->host.getWindow().getDecorView().isLaidOut());
            for(int pass=0;pass<3;pass++){
                final int step=pass;
                screen.onActivity(host->shown[0]=SortDialog.showInline(host,"Sort",
                        orders,BrowseOrder::label,BrowseOrder.TAKEN,true,new Prefs(host),systemTab,(field,desc)->{}));
                try{
                    await(screen,host->ready(shown[0]));
                    screen.onActivity(host->{
                        View root=shown[0].getWindow().getDecorView();
                        Switch control=toggle[0]=(Switch)find(root,v->v instanceof Switch);
                        assertNotNull(control);
                        assertEquals(step==2,control.isChecked());
                        assertTrue(control.getText().toString().contains(BrowseOrder.TAKEN.label()));
                        assertIllustratedSortOption(root,BrowseOrder.MODIFIED.label()).performClick();
                        assertTrue(control.getText().toString().contains(BrowseOrder.MODIFIED.label()));
                        if(step==0){
                            assertTrue(control.performAccessibilityAction(AccessibilityNodeInfo.ACTION_CLICK,null));
                            assertTrue(control.isChecked());
                            shown[0].getButton(AlertDialog.BUTTON_NEGATIVE).performClick();
                        }else if(step==1){
                            long now=SystemClock.uptimeMillis();
                            for(int action:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_UP}){
                                MotionEvent event=MotionEvent.obtain(now,now,action,control.getWidth()/2f,control.getHeight()/2f,0);
                                try{assertTrue(control.dispatchTouchEvent(event));}finally{event.recycle();}
                            }
                        }else{
                            for(int action:new int[]{KeyEvent.ACTION_DOWN,KeyEvent.ACTION_UP})
                                control.dispatchKeyEvent(new KeyEvent(action,KeyEvent.KEYCODE_ENTER));
                            assertFalse(control.isChecked());
                            assertTrue(new Prefs(host).timeline(systemTab));
                        }
                    });
                    if(step>0){
                        await(screen,host->toggle[0].isChecked()==(step==1));
                        screen.onActivity(host->shown[0].getButton(AlertDialog.BUTTON_POSITIVE).performClick());
                    }
                    await(screen,host->!shown[0].isShowing());
                    assertEquals(step==1,new Prefs(context).timeline(systemTab));
                    assertEquals(other,new Prefs(context).timeline(!systemTab));
                }finally{screen.onActivity(host->shown[0].dismiss());}
            }
        }finally{
            if(existed)display.edit().putBoolean(key,previous).apply();
            else display.edit().remove(key).apply();
        }
    }

    private static RadioButton assertIllustratedSortOption(View root,String label){
        RadioButton option=(RadioButton)find(root,view->view instanceof RadioButton radio && label.contentEquals(radio.getText()));
        assertNotNull(label,option);
        assertNotNull(label,option.getCompoundDrawablesRelative()[0]);
        assertTrue(label,option.getHeight()>=dp(option,48));
        return option;
    }

    private static void assertDirectionInsideRow(RadioButton option){
        View row=(View)option.getParent();
        assertTrue(option.getText().toString(),option.getTop()>=0 && option.getBottom()<=row.getHeight());
    }

    @Test public void changingSpacingInSearchRestoresTheUnfilteredScrollAnchor()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            ScrollAnchor[] before={null};
            SettingsActivity[] original={null};
            String query=AppLanguage.text(R.string.pb_settings_interface_spacing);
            String choice=AppLanguage.text(R.string.pb_settings_control_desc,query,UiSpacing.ROOMY.label());
            await(screen,host->panel(host)!=null && panel(host).canScrollVertically(1));
            screen.onActivity(host->{
                original[0]=host;
                SettingsPanel settings=panel(host);
                settings.scrollTo(0,settings.getChildAt(0).getHeight()/4);
                assertTrue(settings.getScrollY()>0);
                before[0]=firstRow(settings);
                assertNotNull(before[0]);
                View search=find(host.getWindow().getDecorView(),view->view.isShown()
                        && AppLanguage.text(R.string.pb_action_search).contentEquals(String.valueOf(view.getContentDescription())));
                assertNotNull(search);
                assertTrue(search.performClick());
                EditText input=host.findViewById(R.id.pb_search_input);
                input.setText(query);
                input.onEditorAction(EditorInfo.IME_ACTION_SEARCH);
            });
            await(screen,host->spacingChoice(host,choice)!=null);
            screen.onActivity(host->spacingChoice(host,choice).performClick());
            await(screen,host->{
                EditText input=host.findViewById(R.id.pb_search_input);
                RadioButton checked=spacingChoice(host,choice);
                return original[0]!=host && input.isShown() && query.contentEquals(input.getText())
                        && checked!=null && checked.isChecked() && UiSpacing.get(host)==UiSpacing.ROOMY;
            });
            screen.onActivity(SettingsActivity::onBackPressed);
            await(screen,host->{
                ScrollAnchor after=firstRow(panel(host));
                return after!=null && before[0].index==after.index && Math.abs(before[0].offset-after.offset)<=1;
            });
        }
    }

    private record DialogFixture(AlertDialog dialog,ScrollView body,TextView last,Button reset,
                                 Button cancel,Button confirm,int[] calls,String[] labels,
                                 float[] textSizes,float[] letterSpacings,int direction){}

    private static DialogFixture dialog(SettingsActivity host,int width,int direction,int textSize,
                                        String reset,String cancel,String confirm){
        ScrollView body=new ScrollView(host);
        LinearLayout rows=new LinearLayout(host);
        rows.setOrientation(LinearLayout.VERTICAL);
        body.addView(rows);
        TextView label=null;
        for(int i=0;i<24;i++){
            label=new TextView(host);
            label.setText("Setting "+i);
            label.setMinimumHeight(dp(label,36));
            rows.addView(label,-1,-2);
        }
        int[] calls={0,0,0};
        AlertDialog dialog=Appearance.dialog(host).setTitle("Settings").setView(body)
                .setNeutralButton(reset,null).setNegativeButton(cancel,(ignored,which)->calls[2]++)
                .setPositiveButton(confirm,(ignored,which)->calls[1]++).create();
        dialog.show();
        Button resetButton=dialog.getButton(AlertDialog.BUTTON_NEUTRAL);
        Button cancelButton=dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
        Button confirmButton=dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        ((View)resetButton.getParent()).setLayoutDirection(direction);
        Button[] buttons={resetButton,cancelButton,confirmButton};
        float[] textSizes=new float[buttons.length],letterSpacings=new float[buttons.length];
        for(int i=0;i<buttons.length;i++){
            if(textSize>0)buttons[i].setTextSize(textSize);
            textSizes[i]=buttons[i].getTextSize();
            letterSpacings[i]=buttons[i].getLetterSpacing();
        }
        resetButton.setOnClickListener(view->calls[0]++);
        Appearance.styleSettingsDialog(host,dialog);
        resizeDialog(host,dialog,width);
        return new DialogFixture(dialog,body,label,resetButton,cancelButton,confirmButton,calls,
                new String[]{reset,cancel,confirm},textSizes,letterSpacings,direction);
    }

    private static void resizeDialog(SettingsActivity host,AlertDialog dialog,int width){
        View available=host.getWindow().getDecorView();
        dialog.getWindow().setLayout(Math.min(dp(available,width),available.getWidth()),
                Math.min(dp(available,420),available.getHeight()));
    }

    private static boolean ready(DialogFixture fixture){
        return fixture.body.isLaidOut() && ready(fixture.dialog);
    }

    private static boolean ready(AlertDialog dialog){
        Button confirm=dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        return dialog.isShowing() && confirm.hasWindowFocus() && confirm.getLayout()!=null && !confirm.isLayoutRequested();
    }

    private static void assertTitlePadding(AlertDialog dialog,UiSpacing spacing){
        View title=frameworkView(dialog,"title_template");
        assertNotNull(title);
        assertEquals(spacing.px(title.getContext(),4),title.getPaddingTop());
        assertEquals(spacing.px(title.getContext(),1),title.getPaddingBottom());
        assertTrue(entirelyVisible(title));
    }

    private static void assertFooterSpacing(DialogFixture fixture){
        Rect footer=bounds((View)fixture.confirm.getParent());
        Rect reset=bounds(fixture.reset),cancel=bounds(fixture.cancel),confirm=bounds(fixture.confirm);
        assertEquals(0,Math.min(reset.top,Math.min(cancel.top,confirm.top))-footer.top);
        assertEquals(0,footer.bottom-Math.max(reset.bottom,Math.max(cancel.bottom,confirm.bottom)));
    }

    private static View frameworkView(AlertDialog dialog,String name){
        int id=dialog.getContext().getResources().getIdentifier(name,"id","android");
        return id==0?null:dialog.findViewById(id);
    }

    private static Button[] buttons(DialogFixture fixture){
        return new Button[]{fixture.reset,fixture.cancel,fixture.confirm};
    }

    private static int compactRowHeight(DialogFixture fixture){
        int height=dp(fixture.confirm,48);
        for(Button button:buttons(fixture))
            height=Math.max(height,button.getLayout().getHeight()
                    +button.getCompoundPaddingTop()+button.getCompoundPaddingBottom());
        return height;
    }

    private static void assertActionsOnOneRow(DialogFixture fixture,boolean roomForFullWidth){
        assertSame(fixture.reset,fixture.dialog.getButton(AlertDialog.BUTTON_NEUTRAL));
        assertSame(fixture.cancel,fixture.dialog.getButton(AlertDialog.BUTTON_NEGATIVE));
        assertSame(fixture.confirm,fixture.dialog.getButton(AlertDialog.BUTTON_POSITIVE));
        Button[] buttons=buttons(fixture);
        assertButtonGeometry(buttons,roomForFullWidth,fixture.direction);
        for(int i=0;i<buttons.length;i++){
            Button button=buttons[i];
            assertEquals(fixture.textSizes[i],button.getTextSize(),.001f);
            assertEquals(fixture.labels[i],button.getText().toString());
            AccessibilityNodeInfo node=button.createAccessibilityNodeInfo();
            assertTrue("读屏保留完整动作名称",fixture.labels[i].contentEquals(String.valueOf(node.getText()))
                    || fixture.labels[i].contentEquals(String.valueOf(node.getContentDescription())));
        }
    }

    private static void assertButtonGeometry(Button[] buttons,boolean roomForFullWidth,int direction){
        Rect previous=null;
        for(Button button:buttons){
            Rect position=bounds(button);
            if(previous!=null){
                assertTrue("所有动作的垂直中心对齐",Math.abs(previous.centerY()-position.centerY())<=1);
                assertTrue("保留逻辑顺序且触控区不重叠",direction==View.LAYOUT_DIRECTION_RTL
                        ?position.right<=previous.left:previous.right<=position.left);
            }
            previous=position;
            assertTrue("动作在窗口内完整可见 "+button.getText(),entirelyVisible(button));
            assertTrue(button.getWidth()>0 && button.getHeight()>=dp(button,48));
            if(roomForFullWidth)assertTrue("窗口足够宽时保留 48 dp 触控宽",button.getWidth()>=dp(button,48));
            Layout text=button.getLayout();
            assertNotNull(text);
            assertEquals("按钮文字始终单行",1,text.getLineCount());
            assertTrue(text.getHeight()+button.getCompoundPaddingTop()+button.getCompoundPaddingBottom()<=button.getHeight());
            assertEquals("渐隐不替换文本",0,text.getEllipsisCount(0));
        }
    }

    private static void assertUncompressedLabels(DialogFixture fixture){
        Button[] buttons=buttons(fixture);
        for(int i=0;i<buttons.length;i++){
            Button button=buttons[i];
            assertEquals(fixture.letterSpacings[i],button.getLetterSpacing(),.001f);
            assertTrue("短标签保持完整",fits(button));
        }
    }

    private static void assertLongLabelsUseVisualOverflow(DialogFixture fixture){
        boolean overflow=false;
        for(Button button:buttons(fixture)){
            if(fits(button))continue;
            overflow=true;
            assertTrue("超宽文字用单行末尾渐隐",button.isHorizontalFadingEdgeEnabled()
                    && button.getHorizontalFadingEdgeLength()>0);
            Layout line=button.getLayout();
            int left=button.getScrollX(),right=left+textWidth(button);
            if(line.getParagraphDirection(0)<0){
                assertTrue("RTL 只裁切文字末尾",line.getLineLeft(0)<left && line.getLineRight(0)<=right+1);
            }else{
                assertTrue("LTR 只裁切文字末尾",line.getLineRight(0)>right && line.getLineLeft(0)>=left-1);
            }
        }
        assertTrue("测试样本包含确实需要渐隐的长标签",overflow);
    }

    private static boolean fits(Button button){
        return button.getLayout().getLineWidth(0)<=textWidth(button)+1;
    }

    private static int textWidth(Button button){
        return button.getWidth()-button.getCompoundPaddingLeft()-button.getCompoundPaddingRight();
    }

    private static boolean entirelyVisible(View view){
        Rect visible=new Rect();
        return view.getLocalVisibleRect(visible) && visible.width()==view.getWidth() && visible.height()==view.getHeight();
    }

    private static Rect bounds(View view){
        int[] origin=new int[2];
        view.getLocationInWindow(origin);
        return new Rect(origin[0],origin[1],origin[0]+view.getWidth(),origin[1]+view.getHeight());
    }

    private record ScrollAnchor(int index,int offset){}

    private static ScrollAnchor firstRow(SettingsPanel panel){
        if(panel==null || !(panel.getChildAt(0) instanceof ViewGroup body))return null;
        int top=bounds(panel).top+panel.getPaddingTop();
        for(int i=0;i<body.getChildCount();i++){
            View row=body.getChildAt(i);
            Rect rowBounds=bounds(row);
            if(row.isShown() && rowBounds.bottom>top)return new ScrollAnchor(i,top-rowBounds.top);
        }
        return null;
    }

    private static SettingsPanel panel(SettingsActivity host){
        return (SettingsPanel)find(host.getWindow().getDecorView(),view->view instanceof SettingsPanel);
    }

    private static RadioButton spacingChoice(SettingsActivity host,String description){
        return (RadioButton)find(host.getWindow().getDecorView(),view->view instanceof RadioButton && view.isShown()
                && description.contentEquals(String.valueOf(view.getContentDescription())));
    }


    private static void await(ActivityScenario<SettingsActivity> screen,Predicate<SettingsActivity> condition){
        boolean[] done={false};
        long end=SystemClock.uptimeMillis()+6500;
        while(!done[0] && SystemClock.uptimeMillis()<end){
            screen.onActivity(host->done[0]=condition.test(host));
            if(!done[0])SystemClock.sleep(35);
        }
        assertTrue("等待显示或滚动条件达成",done[0]);
    }

    private static int dp(View view,int value){
        return Math.round(value*view.getResources().getDisplayMetrics().density);
    }
}
