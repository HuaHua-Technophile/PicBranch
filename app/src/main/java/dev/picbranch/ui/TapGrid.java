package dev.picbranch.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.view.View;
import android.widget.*;
import dev.picbranch.*;
import dev.picbranch.ui.ReaderTapLayout.Action;
import java.util.function.Consumer;

/** The nine cells are physical screen positions, independent of text direction. */
final class TapGrid {
    private TapGrid(){}
    static AlertDialog show(Activity host,String title,String key,boolean single,Consumer<String> save){
        var builder=Appearance.dialog(host).setTitle(title+" · "+host.getString(R.string.tap_grid));
        var context=builder.getContext();
        int unit=Math.round(4*context.getResources().getDisplayMetrics().density);
        LinearLayout body=new LinearLayout(context);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(4*unit,unit,4*unit,unit);
        TextView hint=new TextView(context);
        hint.setText(R.string.tap_grid_hint);
        hint.setPadding(unit,unit,unit,3*unit);
        body.addView(hint);
        Action[] actions=Action.values(), draft=new Action[9];
        String[] names={host.getString(R.string.pb_settings_previous_image),host.getString(R.string.pb_settings_next_image),
                host.getString(R.string.pb_settings_tap_toolbar),host.getString(R.string.pb_settings_tap_zoom),
                host.getString(R.string.pb_settings_do_nothing),host.getString(R.string.pb_reader_exif_info),
                host.getString(R.string.tap_favorite)};
        Runnable[] refresh=new Runnable[9];
        boolean[] reset={false};
        for(int r=0;r<3;r++){
            LinearLayout row=new LinearLayout(context);
            row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            body.addView(row,-1,-2);
            for(int c=0;c<3;c++){
                int i=r*3+c;
                draft[i]=ReaderTapLayout.resolve(key,(c+.5f)/3,(r+.5f)/3);
                Button b=new Button(context);
                b.setAllCaps(false);b.setTextSize(13);b.setMinWidth(0);b.setMinimumHeight(unit*18);
                b.setPadding(unit,unit,unit,unit);
                String pos=host.getString(R.string.tap_position,r+1,c+1);
                refresh[i]=()->{
                    String name=names[draft[i].ordinal()];
                    b.setText(name);
                    b.setContentDescription(pos+" · "+name);
                    b.setTextColor(Appearance.color(host,draft[i]==Action.NONE?R.color.pb_secondary:R.color.pb_accent));
                };
                refresh[i].run();
                b.setOnClickListener(v->DialogChoice.show(host,Appearance.dialog(host).setTitle(pos)
                        .setSingleChoiceItems(names,draft[i].ordinal(),(dialog,k)->{
                            reset[0]=false;draft[i]=actions[k];refresh[i].run();dialog.dismiss();
                        }).setNegativeButton(R.string.pb_action_cancel,null).create()));
                row.addView(b,new LinearLayout.LayoutParams(0,-1,1));
            }
        }
        ScrollView scroll=new ScrollView(context);scroll.addView(body);
        var dialog=builder.setView(scroll).setPositiveButton(R.string.pb_action_apply,(d,i)->
                save.accept(reset[0]?(single?"sides":"zoom"):ReaderTapLayout.encode(draft)))
                .setNegativeButton(R.string.pb_action_cancel,null).setNeutralButton(R.string.pb_action_reset,null).create();
        DialogChoice.show(host,dialog);
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
            reset[0]=true;
            for(int i=0;i<9;i++){
                draft[i]=single?ReaderTapLayout.SIDES.hit((i%3+.5f)/3,.5f):Action.ZOOM;
                refresh[i].run();
            }
        });
        return dialog;
    }
}
