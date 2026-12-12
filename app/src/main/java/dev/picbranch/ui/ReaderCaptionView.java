package dev.picbranch.ui;

import android.content.Context;
import android.graphics.Color;
import android.text.Layout;
import android.text.TextUtils;
import dev.picbranch.EffectText;
import dev.picbranch.UiSpacing;
import java.util.Arrays;

/** Fits the template on one line by giving its names the space left by the other fields. */
final class ReaderCaptionView extends EffectText {
    private ReaderCaption.Content caption;

    ReaderCaptionView(Context context) {
        super(context);
        setSingleLine();
        setEllipsize(TextUtils.TruncateAt.END);
        setEffectSurface(Surface.PHOTO);
        setTextSize(12);
        setTextColor(Color.WHITE);
        int horizontal=UiSpacing.pxFor(context,8),vertical=UiSpacing.pxFor(context,4);
        setPadding(horizontal,vertical,horizontal,vertical);
    }

    void show(ReaderCaption.Content value) {
        if(!value.equals(caption)){
            caption=value;
            setContentDescription(value.text());
            requestLayout();
        }
        setVisibility(value.text().isEmpty()?GONE:VISIBLE);
    }

    @Override protected void onMeasure(int widthSpec,int heightSpec) {
        if(caption!=null){
            int width=MeasureSpec.getMode(widthSpec)==MeasureSpec.UNSPECIFIED?Integer.MAX_VALUE
                    :MeasureSpec.getSize(widthSpec)-getCompoundPaddingLeft()-getCompoundPaddingRight();
            String line=fit(Math.max(width,0));
            if(!line.contentEquals(getText()))setText(line);
        }
        super.onMeasure(widthSpec,heightSpec);
    }

    private String fit(int width) {
        String full=singleLine(caption.text());
        if(Layout.getDesiredWidth(full,getPaint())<=width)return full;

        float[] nameWidths=new float[caption.parts().size()];
        int names=0;
        float remaining=width;
        for(ReaderCaption.Part part:caption.parts()){
            float size=Layout.getDesiredWidth(singleLine(part.text()),getPaint());
            if(part.name())nameWidths[names++]=size;
            else remaining-=size;
        }
        if(names==0)return full;

        // Short names use only their measured space. Longer names share the rest.
        Arrays.sort(nameWidths,0,names);
        remaining=Math.max(0,remaining);
        int firstLong=0;
        while(firstLong<names-1 && nameWidths[firstLong]<remaining/(names-firstLong)){
            remaining-=nameWidths[firstLong++];
        }
        float limit=remaining/(names-firstLong);
        StringBuilder line=new StringBuilder();
        for(ReaderCaption.Part part:caption.parts()){
            String value=singleLine(part.text());
            line.append(part.name()?TextUtils.ellipsize(value,getPaint(),limit,TextUtils.TruncateAt.END):value);
        }
        return line.toString();
    }

    private static String singleLine(String value) {
        return value.replace('\r',' ').replace('\n',' ').replace('\u2028',' ').replace('\u2029',' ');
    }
}
