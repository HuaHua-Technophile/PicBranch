package dev.picbranch;

import android.content.Context;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import java.util.function.BooleanSupplier;
import org.junit.Test;
import static org.junit.Assert.*;

public final class FontRowsDeviceTest {
    @Test public void fontWalkSkipsStableRowsAndStylesNewAttachments()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            RecyclerView[] list={null};
            String[] initial={null};
            try{
                screen.onActivity(activity->{
                    initial[0]=UiFonts.choice(activity);
                    UiFonts.select(activity,"serif");
                    list[0]=new RecyclerView(activity);
                    list[0].setLayoutManager(new LinearLayoutManager(activity));
                    list[0].setAdapter(new Rows());
                    activity.setContentView(list[0]);
                    UiFonts.refresh(activity.getWindow());
                });
                await(screen,()->row(list[0],0)!=null);
                screen.onActivity(activity->{
                    ProbeRow row=row(list[0],0);
                    assertFont(row,"serif");
                    int walks=row.walks;
                    for(int i=0;i<30;i++)UiFonts.refresh(activity.getWindow());
                    assertEquals("字体未改变时重复布局回调不再进入已挂载行",walks,row.walks);
                    TextView added=new TextView(activity);
                    added.setText("原行上新增的字段");
                    row.addView(added);
                    UiFonts.styleInserted(added);
                    assertEquals(Typeface.create("serif",Typeface.NORMAL),added.getTypeface());
                    list[0].scrollToPosition(80);
                });
                await(screen,()->row(list[0],80)!=null);
                screen.onActivity(activity->{
                    assertFont(row(list[0],80),"serif");
                    UiFonts.select(activity,"monospace");
                    UiFonts.refresh(activity.getWindow());
                    assertFont(row(list[0],80),"monospace");
                    UiFonts.reset(activity);
                    UiFonts.refresh(activity.getWindow());
                    assertEquals(Typeface.DEFAULT_BOLD,row(list[0],80).label.getTypeface());
                    list[0].scrollToPosition(0);
                });
                await(screen,()->row(list[0],0)!=null);
                screen.onActivity(activity->assertEquals(Typeface.DEFAULT_BOLD,row(list[0],0).label.getTypeface()));
            }finally{
                screen.onActivity(activity->{if(initial[0]!=null)UiFonts.select(activity,initial[0]);});
            }
        }
    }

    private static void await(ActivityScenario<SettingsActivity> screen,BooleanSupplier ready){
        long until=SystemClock.uptimeMillis()+5000;
        boolean[] found={false};
        while(SystemClock.uptimeMillis()<until){
            screen.onActivity(activity->found[0]=ready.getAsBoolean());
            if(found[0])return;
            SystemClock.sleep(30);
        }
        fail("RecyclerView fixture did not attach the requested row");
    }

    private static ProbeRow row(RecyclerView list,int position){
        RecyclerView.ViewHolder holder=list.findViewHolderForAdapterPosition(position);
        return holder==null?null:(ProbeRow)holder.itemView;
    }

    private static void assertFont(ProbeRow row,String family){
        assertEquals(Typeface.create(family,Typeface.BOLD),row.label.getTypeface());
    }

    private static final class ProbeRow extends LinearLayout {
        final TextView label;
        int walks;

        ProbeRow(Context context){
            super(context);
            label=new TextView(context);
            label.setTypeface(Typeface.DEFAULT_BOLD);
            addView(label,-1,-1);
            setLayoutParams(new RecyclerView.LayoutParams(-1,(int)(56*getResources().getDisplayMetrics().density)));
        }

        @Override public int getChildCount(){walks++;return super.getChildCount();}
    }

    private static final class Rows extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        @Override public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent,int type){
            return new RecyclerView.ViewHolder(new ProbeRow(parent.getContext())){};
        }
        @Override public void onBindViewHolder(RecyclerView.ViewHolder holder,int position){
            ((ProbeRow)holder.itemView).label.setText(Integer.toString(position));
        }
        @Override public int getItemCount(){return 120;}
    }
}
