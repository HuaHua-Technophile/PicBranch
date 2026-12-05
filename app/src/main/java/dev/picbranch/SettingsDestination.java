package dev.picbranch;

import android.app.AlertDialog;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.TextView;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import dev.picbranch.render.BackgroundChoices;
import java.util.function.Predicate;

/** Locates a setting in an already open panel without changing its value or focus. */
final class SettingsDestination {
    private SettingsDestination() {}

    static void reveal(AlertDialog dialog,String anchor,String fallback){
        if(dialog==null || dialog.getWindow()==null || anchor==null || anchor.isEmpty())return;
        View decor=dialog.getWindow().getDecorView();
        afterLayout(decor,()->{
            if(!dialog.isShowing())return;
            if(!reveal(decor,anchor) && fallback!=null && !fallback.isEmpty())reveal(decor,fallback);
        });
    }

    private static boolean reveal(View root,String label){
        if(findFirst(root,view->view instanceof DisplayFieldOptions<?>) instanceof DisplayFieldOptions<?> fields){
            int position=fields.settingPosition(label);
            if(position!=RecyclerView.NO_POSITION){
                View target=fields.settingView(position,label);
                if(target!=null && target.isLaidOut())revealTarget(target);
                else{
                    ((LinearLayoutManager)fields.getLayoutManager()).scrollToPositionWithOffset(position,0);
                    afterLayout(fields,()->{
                        View attached=fields.settingView(position,label);
                        if(attached!=null)revealTarget(attached);
                    });
                }
                return true;
            }
        }
        View target=find(root,label);
        if(target==null)return false;
        revealTarget(target);
        return true;
    }

    private static void afterLayout(View view,Runnable action){
        view.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener(){
            @Override public boolean onPreDraw(){
                view.getViewTreeObserver().removeOnPreDrawListener(this);
                action.run();
                return true;
            }
        });
        view.postInvalidateOnAnimation();
    }

    private static View findFirst(View view,Predicate<View> matches){
        if(view.getVisibility()!=View.VISIBLE)return null;
        if(matches.test(view))return view;
        if(view instanceof ViewGroup group){
            for(int i=0;i<group.getChildCount();i++){
                View found=findFirst(group.getChildAt(i),matches);
                if(found!=null)return found;
            }
        }
        return null;
    }

    static View find(View view,String label){
        return findFirst(view,candidate->{
            CharSequence description=candidate.getContentDescription();
            return description!=null && label.contentEquals(description)
                    || candidate instanceof TextView text && matchesText(text.getText().toString(),label);
        });
    }

    private static boolean matchesText(String text,String label){
        if(text.equals(label))return true;
        // A font heading may include a saved size outside the current presets.
        return (label.equals(DisplayTextSize.NAME.label) || label.equals(DisplayTextSize.DETAIL.label))
                && text.startsWith(label+"（当前 ") && text.endsWith(" sp）");
    }

    private static void revealTarget(View target){
        if(!target.isShown() || target.getWidth()==0 || target.getHeight()==0)return;
        if(target.getParent() instanceof SettingsEditorRow editor){
            editor.requestRectangleOnScreen(new Rect(0,0,editor.getWidth(),editor.getHeight()),true);
            emphasize(editor);
            return;
        }
        Rect visible=new Rect(0,0,target.getWidth(),target.getHeight());
        if(target instanceof TextView && !target.isClickable() && target.getParent() instanceof LinearLayout parent){
            if(parent.getParent() instanceof HorizontalScrollView strip){
                // Reveal the row without scrolling back over its selected option.
                Rect row=new Rect(strip.getScrollX(),0,strip.getScrollX()+strip.getWidth(),strip.getHeight());
                strip.requestRectangleOnScreen(row,true);
                emphasize(strip);
                return;
            }
            if(parent.getOrientation()==LinearLayout.VERTICAL){
                View control=nextChild(parent,target);
                if(control!=null && control.getVisibility()==View.VISIBLE
                        && (control instanceof RadioGroup || control instanceof DialogChoice || control instanceof EditText))
                    visible.bottom=control.getBottom()-target.getTop();
            }else if(parent.getParent() instanceof LinearLayout column){
                View control=nextChild(column,parent);
                if(control instanceof SeekBar || column instanceof BackgroundChoices && parent==column.getChildAt(0)){
                    if(control!=null && control.getVisibility()==View.VISIBLE)
                        visible.bottom=control.getBottom()-parent.getTop()-target.getTop();
                }else if(column instanceof BackgroundChoices){
                    visible.bottom=parent.getHeight()-target.getTop();
                }
            }
        }
        target.requestRectangleOnScreen(visible,true);
        emphasize(target);
    }

    private static View nextChild(LinearLayout layout,View child){
        return layout.getChildAt(layout.indexOfChild(child)+1);
    }

    private static void emphasize(View target){
        float density=target.getResources().getDisplayMetrics().density;
        int accent=Appearance.color(target.getContext(),R.color.pb_accent);
        GradientDrawable marker=new GradientDrawable();
        marker.setColor(ColorUtils.setAlphaComponent(accent,36));
        marker.setStroke(Math.round(2*density),accent);
        marker.setCornerRadius(8*density);
        marker.setBounds(0,0,target.getWidth(),target.getHeight());
        target.getOverlay().add(marker);
        var lifetime=new View.OnAttachStateChangeListener(){
            private final Runnable clear=()->{
                target.getOverlay().remove(marker);
                target.removeOnAttachStateChangeListener(this);
            };

            @Override public void onViewAttachedToWindow(View view){}

            @Override public void onViewDetachedFromWindow(View view){
                target.removeCallbacks(clear);
                clear.run();
            }
        };
        target.addOnAttachStateChangeListener(lifetime);
        target.postDelayed(lifetime.clear,1600);
    }
}
