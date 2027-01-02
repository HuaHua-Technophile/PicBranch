package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Compact labels and diagrams for album state and folder relationships. */
final class BrowseVisual {
    private BrowseVisual(){}

    static void icon(TextView label,int resource){
        if(label.getTag(R.id.pb_visual_inline_icon) instanceof Integer previous && previous==resource)return;
        label.setTag(R.id.pb_visual_inline_icon,resource);
        if(resource==0)label.setCompoundDrawablesRelative(null,null,null,null);
        else SettingsIcons.action(label,resource);
    }

    static TextView scanStatus(BranchActivity host,int id){
        TextView label=label(host,12);
        UiSpacing spacing=UiSpacing.get(host);
        int x=spacing.px(host,10),y=spacing.px(host,4),gap=spacing.px(host,8);
        label.setId(id);
        label.setPadding(x,y,x,y);
        label.setBackground(GlassPane.panel(label,12));
        label.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        label.setVisibility(View.GONE);
        var placement=new android.widget.FrameLayout.LayoutParams(-2,-2,android.view.Gravity.BOTTOM|android.view.Gravity.LEFT);
        placement.setMargins(gap,0,gap,gap);
        label.setLayoutParams(placement);
        return label;
    }

    static int emptySearch(Catalog.State state,String query,boolean resolved){
        if(!resolved)return R.string.pb_explorer_searching;
        if(state!=null && state.capturePending){
            var filter=dev.picbranch.core.PhotoSearch.parse(query);
            if(filter!=null && filter.sized())return R.string.pb_explorer_searching;
        }
        return R.string.pb_explorer_no_results;
    }

    static int scanLabel(Catalog.State state){
        if(state==null)return 0;
        if(state.statusId==R.string.pb_scan_cancelled || state.statusId==R.string.pb_scan_index_error
                || state.statusId==R.string.pb_scan_deleted_partial)return state.statusId;
        if(!state.complete && state.capturePending)return R.string.pb_visual_scan_incomplete_capture;
        if(state.scanning || state.capturePending || state.statusId==R.string.pb_scan_capture_partial)
            return state.statusId;
        return state.complete?0:R.string.pb_visual_scan_incomplete;
    }

    static int scanIcon(Catalog.State state){
        return state!=null && (state.scanning || state.capturePending && state.complete)
                ?R.drawable.ic_explorer_refresh:R.drawable.ic_visual_alert;
    }

    static TextView label(Context context,int textSize){
        TextView label=new TextView(context);
        label.setTextSize(textSize);
        label.setTextColor(Appearance.color(context,R.color.pb_text));
        label.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
        return label;
    }

    static final class Diagram {
        private final Context context;
        private final LinearLayout rows;
        Diagram(Context context){
            this.context=context;
            rows=new LinearLayout(context);
            rows.setOrientation(LinearLayout.VERTICAL);
            int inset=UiSpacing.pxFor(context,20),vertical=UiSpacing.pxFor(context,8);
            rows.setPaddingRelative(inset,vertical,inset,vertical);
        }

        Diagram row(int icon,int depth,CharSequence value){
            TextView label=label(context,14);
            label.setText(value);
            BrowseVisual.icon(label,icon);
            int vertical=UiSpacing.pxFor(context,5);
            label.setPaddingRelative(UiSpacing.pxFor(context,12*depth),vertical,0,vertical);
            rows.addView(label,new LinearLayout.LayoutParams(-1,-2));
            return this;
        }

        View scroll(){
            ScrollView scroll=new ScrollView(context);
            scroll.addView(rows,new android.widget.FrameLayout.LayoutParams(-1,-2));
            return scroll;
        }
    }

    static Diagram scopeExample(Context context,boolean traversing,boolean root){
        return new Diagram(context)
                .row(0,0,text(R.string.pb_visual_scope_example))
                .row(R.drawable.ic_home_folder,0,text(R.string.pb_visual_scope_atlas))
                .row(R.drawable.ic_home_folder,1,text(R.string.pb_visual_scope_lakes))
                .row(R.drawable.ic_visual_branch,2,text(R.string.pb_visual_scope_wetlands))
                .row(R.drawable.ic_visual_branch,3,text(R.string.pb_visual_scope_channels))
                .row(R.drawable.ic_home_folder,1,text(R.string.pb_visual_scope_other))
                .row(traversing?R.drawable.ic_explorer_traversal:R.drawable.ic_home_folder,0,
                        text(root && traversing?R.string.pb_visual_scope_root_example:traversing
                                ?R.string.pb_visual_scope_recursive_example:R.string.pb_visual_scope_local_example))
                .row(R.drawable.ic_search,0,text(traversing?R.string.pb_visual_scope_search_recursive:R.string.pb_visual_scope_search_local));
    }
}
