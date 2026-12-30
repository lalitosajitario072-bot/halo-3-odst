package io.github.summers_aaron.halo3odst;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;
import java.util.HashMap;
import java.util.Map;

/** Transparent Xbox-style touch gamepad. All coordinates are relative to the current landscape view. */
final class TouchControlsView extends View {
    private final OdstGameActivity activity;
    private final Paint p = new Paint(3);
    private final Map<Integer, float[]> pointers = new HashMap<>();
    private float lx, ly, rx, ry;
    private int buttons, lt, rt;
    private float unit;

    TouchControlsView(Context context, OdstGameActivity owner) {
        super(context);
        activity = owner;
        setLayerType(View.LAYER_TYPE_HARDWARE, null);
        setFocusable(false);
    }

    private static float clamp(float v) { return Math.max(-1f, Math.min(1f, v)); }
    private void publish() { activity.nativeTouchState(lx, ly, rx, ry, buttons, lt, rt); }

    private void update(MotionEvent e) {
        pointers.clear();
        for (int i=0;i<e.getPointerCount();i++)
            pointers.put(e.getPointerId(i), new float[]{e.getX(i),e.getY(i)});
        float w=getWidth(), h=getHeight(), r=Math.min(w,h)*.145f;
        lx=ly=rx=ry=0; buttons=0; lt=rt=0;
        for (float[] pt:pointers.values()) {
            float x=pt[0], y=pt[1];
            if (x < w*.34f && y > h*.48f) {
                float dx=(x-w*.16f)/r, dy=(y-h*.76f)/r;
                float m=(float)Math.sqrt(dx*dx+dy*dy);
                if(m>1){dx/=m;dy/=m;} lx=clamp(dx); ly=clamp(-dy);
            } else if (x > w*.66f && y > h*.48f && x < w*.98f) {
                float dx=(x-w*.82f)/r, dy=(y-h*.76f)/r;
                float m=(float)Math.sqrt(dx*dx+dy*dy);
                if(m>1){dx/=m;dy/=m;} rx=clamp(dx); ry=clamp(-dy);
            } else if (y < h*.24f) {
                if(x<w*.30f) buttons|=0x0100; // LB
                else if(x<w*.43f) lt=255;
                else if(x>w*.70f && x<w*.83f) rt=255;
                else if(x>w*.83f) buttons|=0x0200; // RB
            } else if (x>w*.68f && y>h*.24f && y<h*.66f) {
                float cx=w*.83f, cy=h*.43f, dx=x-cx, dy=y-cy;
                if(dx*dx+dy*dy < r*r*1.2f) {
                    if(dy < -r*.25f) buttons|=0x8000;       // Y
                    else if(dx > r*.25f) buttons|=0x2000;  // B
                    else if(dx < -r*.25f) buttons|=0x4000;// X
                    else buttons|=0x1000;                 // A
                }
            } else if(x<w*.18f && y<h*.42f) {
                buttons|=y<h*.30f?0x0010:0x0020; // START / BACK
            } else if(x>w*.36f && x<w*.64f && y>h*.78f) {
                if(y>h*.87f) buttons|=0x0002;
                else if(y<h*.84f) buttons|=0x0001;
                else if(x<w*.50f) buttons|=0x0004;
                else buttons|=0x0008;
            }
        }
        publish(); invalidate();
    }

    private boolean isControlZone(float x, float y) {
        float w=getWidth(), h=getHeight();
        return (x < w*.34f && y > h*.48f) ||
               (x > w*.66f && y > h*.24f) ||
               (y < h*.24f && (x < w*.43f || x > w*.57f)) ||
               (x < w*.18f && y < h*.42f) ||
               (x > w*.36f && x < w*.64f && y > h*.78f);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        int a=e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN && !isControlZone(e.getX(), e.getY())) return false;
        if(a==MotionEvent.ACTION_DOWN || a==MotionEvent.ACTION_POINTER_DOWN ||
           a==MotionEvent.ACTION_MOVE || a==MotionEvent.ACTION_UP ||
           a==MotionEvent.ACTION_POINTER_UP || a==MotionEvent.ACTION_CANCEL) {
            update(e);
            if(a==MotionEvent.ACTION_UP || a==MotionEvent.ACTION_CANCEL) {
                pointers.clear(); lx=ly=rx=ry=0; buttons=0; lt=rt=0; publish(); invalidate();
            }
            return true;
        }
        return true;
    }

    private void circle(Canvas c,float x,float y,float r,String label,boolean fill) {
        p.setColor(fill?0x553f83c9:0x88505050); p.setStyle(Paint.Style.FILL); c.drawCircle(x,y,r,p);
        p.setColor(0xccffffff); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(2,r*.045f)); c.drawCircle(x,y,r,p);
        p.setStyle(Paint.Style.FILL); p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));
        p.setTextAlign(Paint.Align.CENTER); p.setTextSize(Math.max(12,r*.42f)); c.drawText(label,x,y+r*.14f,p);
    }
    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        float w=getWidth(),h=getHeight(),r=Math.min(w,h)*.105f;
        p.setAlpha(255);
        circle(c,w*.16f,h*.76f,r*1.35f,"",false);
        circle(c,w*.82f,h*.76f,r*1.35f,"",false);
        circle(c,w*.83f,h*.43f,r*.48f,"A",true);
        circle(c,w*.83f-r*.85f,h*.43f,r*.48f,"X",true);
        circle(c,w*.83f+r*.85f,h*.43f,r*.48f,"B",true);
        circle(c,w*.83f,h*.43f-r*.85f,r*.48f,"Y",true);
        p.setStyle(Paint.Style.FILL); p.setColor(0x99ffffff); p.setTextSize(Math.max(12,r*.34f)); p.setTextAlign(Paint.Align.CENTER);
        c.drawText("LB",w*.18f,h*.13f,p); c.drawText("LT",w*.36f,h*.13f,p);
        c.drawText("RT",w*.64f,h*.13f,p); c.drawText("RB",w*.82f,h*.13f,p);
        c.drawText("BACK",w*.10f,h*.32f,p); c.drawText("START",w*.10f,h*.40f,p);
        c.drawText("◀       ▶",w*.50f,h*.91f,p);
        p.setColor(0x55ffffff); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2);
        c.drawCircle(w*.16f+lx*r*.9f,h*.76f-ly*r*.9f,r*.43f,p);
        c.drawCircle(w*.82f+rx*r*.9f,h*.76f-ry*r*.9f,r*.43f,p);
    }
}
