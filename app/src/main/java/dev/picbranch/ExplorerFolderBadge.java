package dev.picbranch;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;
import dev.picbranch.ExplorerDisplay.FolderMarker;

/** The small label drawn over a folder's photo cover. */
final class ExplorerFolderBadge extends TextView {
    private final int iconSize;
    private FolderMarker marker;

    ExplorerFolderBadge(FrameLayout cover,boolean list){
        super(cover.getContext());
        Context context=getContext();
        float density=context.getResources().getDisplayMetrics().density;
        iconSize=Math.round(density*(list?11:13));
        setTextSize(list?9:10);
        setTextColor(0xe6ffffff);
        setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        setIncludeFontPadding(false);
        setSingleLine(true);
        setEllipsize(android.text.TextUtils.TruncateAt.END);
        setGravity(Gravity.CENTER);
        int side=Math.round(density*(list?3:4)),vertical=Math.round(density*2);
        setPaddingRelative(side,vertical,side,vertical);
        GradientDrawable background=new GradientDrawable();
        background.setCornerRadius(density*4);
        background.setColor(0xcd19262e);
        setBackground(background);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        int inset=UiSpacing.pxFor(context,list?2:3);
        var position=new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.START|Gravity.TOP);
        position.setMarginStart(inset);
        position.topMargin=inset;
        cover.addView(this,position);
    }

    void marker(FolderMarker value){
        if(marker==value)return;
        marker=value;
        var icon=value==FolderMarker.ICON?getContext().getDrawable(R.drawable.ic_explorer_folder).mutate():null;
        if(icon!=null){
            icon.setBounds(0,0,iconSize,iconSize);
            icon.setTint(getCurrentTextColor());
        }
        setCompoundDrawablesRelative(icon,null,null,null);
        setText(value==FolderMarker.TEXT?AppLanguage.text(R.string.pb_file_kind_folder):"");
    }
}
