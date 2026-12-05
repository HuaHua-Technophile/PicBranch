package dev.picbranch;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.widget.LinearLayout;
import android.widget.TextView;
import dev.picbranch.ExplorerDisplay.Field;
import java.util.List;
import java.util.StringJoiner;
import java.util.function.Function;

/** Keeps the filename in its chosen position and joins adjacent details on the same line. */
final class ExplorerCaption extends LinearLayout {
    private final TextView beforeName,name,afterName,location;
    private final TextView[] details;
    private boolean locationBeforeName;

    ExplorerCaption(Context context,boolean list,int titleSp,int detailSp){
        super(context);
        setOrientation(VERTICAL);
        beforeName=label(detailSp);
        name=list?label(titleSp):new ThumbnailTitle(context);
        name.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        name.setTextSize(titleSp);
        name.setVisibility(GONE);
        if(list)name.setMaxLines(1);
        afterName=label(detailSp);
        location=label(detailSp);
        location.setSingleLine(true);
        location.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        details=new TextView[]{beforeName,afterName,location};
        addView(beforeName,-1,-2);
        addView(name,-1,-2);
        addView(afterName,-1,-2);
        addView(location,-1,-2);
        setTone(false,false);
    }

    private TextView label(int sp){
        TextView view=new TextView(getContext());
        view.setTextSize(sp);
        view.setEllipsize(TextUtils.TruncateAt.END);
        view.setVisibility(GONE);
        return view;
    }

    void setTitleSize(int sp){name.setTextSize(sp);}

    void setTitleLines(int lines){
        if(name instanceof ThumbnailTitle title)title.setTitleLines(lines);
    }

    void setDetailSize(int sp){
        for(TextView detail:details)detail.setTextSize(sp);
    }

    void setDetailLimit(int lines){
        beforeName.setMaxLines(lines);
        afterName.setMaxLines(lines);
    }

    void setTone(boolean photo,boolean overlay){
        Context context=getContext();
        int titleColor=Appearance.color(context,R.color.pb_text);
        int detailColor=Appearance.color(context,R.color.pb_secondary);
        int shadow=overlay?Appearance.color(context,R.color.pb_placeholder):Color.TRANSPARENT;
        float radius=overlay?getResources().getDisplayMetrics().density:0;
        tone(name,photo,titleColor,shadow,radius);
        for(TextView detail:details)tone(detail,photo,detailColor,shadow,radius);
    }

    private static void tone(TextView view,boolean photo,int color,int shadow,float radius){
        if(photo)Appearance.thumbnailLabel(view);
        else{
            view.setTextColor(color);
            view.setShadowLayer(radius,0,0,shadow);
        }
    }

    void bind(List<Field> order,String title,Function<Field,String> valueFor){
        StringJoiner leading=new StringJoiner(" · "),trailing=new StringJoiner(" · ");
        StringJoiner current=leading;
        String pendingPath="",ownLine="";
        boolean pathBefore=false;
        for(Field field:order){
            if(field==Field.NAME){
                if(!title.isEmpty()){
                    if(!pendingPath.isEmpty()){
                        ownLine=pendingPath;
                        pathBefore=true;
                        pendingPath="";
                    }
                    current=trailing;
                }
                continue;
            }
            String value=valueFor.apply(field);
            if(value.isEmpty())continue;
            if(field==Field.LOCATION){
                pendingPath=value;
            }else{
                if(!pendingPath.isEmpty()){
                    current.add(pendingPath);
                    pendingPath="";
                }
                current.add(value);
            }
        }
        if(!pendingPath.isEmpty())ownLine=pendingPath;
        if(!ownLine.isEmpty() && pathBefore!=locationBeforeName){
            removeView(location);
            addView(location,pathBefore?1:getChildCount());
            locationBeforeName=pathBefore;
        }
        assign(beforeName,leading.toString());
        assign(name,title);
        assign(afterName,trailing.toString());
        assign(location,ownLine);
    }

    void clear(){
        assign(beforeName,"");assign(name,"");assign(afterName,"");assign(location,"");
    }

    private static void assign(TextView view,String text){
        view.setText(text);
        view.setVisibility(text.isEmpty()?GONE:VISIBLE);
    }
}
