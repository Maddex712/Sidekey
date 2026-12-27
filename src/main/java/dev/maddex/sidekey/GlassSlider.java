package dev.maddex.sidekey;

import android.content.Context;
import android.graphics.*;
import android.widget.SeekBar;

/** Keep Android's drag, keyboard and accessibility behavior on the same axis. */
// Built in code with a required label and accent color. Never inflated from XML.
@android.annotation.SuppressLint("ViewConstructor")
final class GlassSlider extends SeekBar {
    private final float d;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int color;
    GlassSlider(Context c,String label,int color){
        super(c);
        this.color=color;
        d=getResources().getDisplayMetrics().density;
        setContentDescription(label);
        int edge=Math.round(9*d);
        setPadding(edge,0,edge,0);
        setLayoutDirection(LAYOUT_DIRECTION_LTR);
        setBackground(null);
        setThumb(null);
        setProgressDrawable(null);
        setFocusable(false);
    }
    @Override protected void onDraw(Canvas c){
        float l=getPaddingLeft(),r=getWidth()-getPaddingRight(),y=getHeight()/2f;
        float x=l+(r-l)*(getProgress()-getMin())/Math.max(1,getMax()-getMin());
        float radius=3*d;
        paint.setColor(0x49ffffff);
        c.drawRoundRect(l-radius,y-radius,r+radius,y+radius,radius,radius,paint);
        paint.setColor(color);
        c.drawRoundRect(l-radius,y-radius,x+radius,y+radius,radius,radius,paint);
        paint.setColor(0x30000000);
        c.drawCircle(x,y+d,9*d,paint);
        paint.setColor(Color.WHITE);
        c.drawCircle(x,y,8*d,paint);
    }
}
