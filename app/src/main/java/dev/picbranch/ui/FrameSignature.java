package dev.picbranch.ui;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import dev.picbranch.R;
import java.util.function.Consumer;

/** Signature ink stays in this editor session and is never persisted as a user preference. */
final class FrameSignature extends View {
    private final Path ink=new Path();
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path backup=new Path();

    private FrameSignature(EditorActivity host) {
        super(host);
        setMinimumHeight(host.dp(160));
        setBackgroundColor(Color.WHITE);
        setContentDescription(host.getString(R.string.frame_signature));
        pen.setColor(Color.BLACK);
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeCap(Paint.Cap.ROUND);
        pen.setStrokeJoin(Paint.Join.ROUND);
        pen.setStrokeWidth(host.dp(3));
    }

    static void open(EditorActivity host,Consumer<Bitmap> done) {
        FrameSignature pad=new FrameSignature(host);
        AlertDialog dialog=new AlertDialog.Builder(host)
                .setTitle(R.string.frame_signature)
                .setView(pad).setNegativeButton(android.R.string.cancel,null)
                .setNeutralButton(R.string.ed_reset,null)
                .setPositiveButton(android.R.string.ok,(d,w)->done.accept(pad.snapshot())).show();
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{pad.ink.reset();pad.invalidate();});
    }

    @Override protected void onDraw(Canvas canvas) {
        canvas.drawPath(ink,pen);
    }

    @Override public boolean performClick(){super.performClick();return true;}

    @Override public boolean onTouchEvent(MotionEvent event) {
        float x=Math.max(0,Math.min(event.getX(),getWidth()));
        float y=Math.max(0,Math.min(event.getY(),getHeight()));
        switch(event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN -> {
                backup.set(ink);
                ink.moveTo(x,y);
                getParent().requestDisallowInterceptTouchEvent(true);
            }
            case MotionEvent.ACTION_MOVE -> ink.lineTo(x,y);
            case MotionEvent.ACTION_UP -> {ink.lineTo(x,y); performClick();}
            case MotionEvent.ACTION_CANCEL -> ink.set(backup);
        }
        invalidate();
        return true;
    }

    private Bitmap snapshot() {
        if(ink.isEmpty())return null;
        RectF bounds=new RectF();
        ink.computeBounds(bounds,true);
        bounds.inset(-pen.getStrokeWidth(),-pen.getStrokeWidth());
        float scale=Math.min(1f,1024/Math.max(bounds.width(),bounds.height()));
        Bitmap output=Bitmap.createBitmap((int)Math.ceil(bounds.width()*scale),
                (int)Math.ceil(bounds.height()*scale),Bitmap.Config.ALPHA_8);
        Canvas c=new Canvas(output);
        c.scale(scale,scale);
        c.translate(-bounds.left,-bounds.top);
        c.drawPath(ink,pen);
        return output;
    }
}
