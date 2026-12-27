package dev.maddex.sidekey;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Hand-drawn strokes in a 24-unit square. */
final class Glyph extends Drawable {
    final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    final String name;
    Glyph(Context context,String name,int color,int size){
        this.name=name;
        int px=Math.round(context.getResources().getDisplayMetrics().density*size);
        setBounds(0,0,px,px);
        pen.setColor(color);
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeWidth(1.7f);
        pen.setStrokeCap(Paint.Cap.ROUND);
        pen.setStrokeJoin(Paint.Join.ROUND);
    }
    public int getIntrinsicWidth(){return getBounds().width();}
    public int getIntrinsicHeight(){return getBounds().height();}
    void line(Canvas c,float... a){
        Path p=new Path();p.moveTo(a[0],a[1]);
        for(int i=2;i<a.length;i+=2)p.lineTo(a[i],a[i+1]);
        c.drawPath(p,pen);
    }
    public void draw(Canvas c){
        c.save();
        c.translate(getBounds().left,getBounds().top);
        c.scale(getBounds().width()/24f,getBounds().height()/24f);
        switch(name){
            case "tools":
                for(int x:new int[]{6,14})for(int y:new int[]{6,14})c.drawRoundRect(x-2,y-2,x+4,y+4,1.6f,1.6f,pen);
                break;
            case "panel":
                c.drawRoundRect(3,3,21,21,4,4,pen);line(c,14,3,14,21);break;
            case "buttons":
                c.drawRoundRect(2,5,22,19,7,7,pen);c.drawCircle(9,12,2,pen);break;
            case "Colors":
                for(int i=0;i<3;i++){c.drawCircle(12,8,5,pen);c.rotate(120,12,12);}
                break;
            case "Brightness":
                c.drawCircle(12,12,4.5f,pen);
                for(int i=0;i<8;i++){line(c,12,2,12,4);c.rotate(45,12,12);}
                break;
            case "Media volume":
                line(c,3,9,7,9,12,5,12,19,7,15,3,15,3,9);
                c.drawArc(6,6,18,18,-35,70,false,pen);
                c.drawArc(2,2,22,22,-39,78,false,pen);
                break;
            case "Hardware":
                c.drawArc(2,4,22,24,163,214,false,pen);
                line(c,12,14,17,9);line(c,7,19,17,19);
                c.drawCircle(12,14,1,pen);
                break;
            case "ClusterTune":
                c.drawRoundRect(5,5,19,19,3,3,pen);
                c.drawRect(9,9,15,15,pen);
                for(int i=0;i<4;i++){line(c,9,2,9,5);line(c,15,2,15,5);c.rotate(90,12,12);}
                break;
            case "Connections":
                for(int r=5;r<=11;r+=3)c.drawArc(12-r,15-r,12+r,15+r,222,96,false,pen);
                c.drawCircle(12,15,1,pen);line(c,12,16,12,21);
                break;
            case "Sidekey setup":
                line(c,3,7,7,7);line(c,12,7,21,7);c.drawCircle(9.5f,7,2.5f,pen);
                line(c,3,17,12,17);line(c,17,17,21,17);c.drawCircle(14.5f,17,2.5f,pen);
                break;
            case "battery":
                c.drawRoundRect(1,6,20,18,2,2,pen);line(c,23,10,23,14);
                pen.setStyle(Paint.Style.FILL);
                c.drawRoundRect(3.4f,8.4f,3.4f+14.2f*getLevel()/10000f,15.6f,1,1,pen);
                pen.setStyle(Paint.Style.STROKE);
                break;
            case "check":line(c,4,12,10,18,20,6);break;
            case "close":line(c,6,6,18,18);line(c,18,6,6,18);break;
            case "back":line(c,15,5,8,12,15,19);break;
            case "right":line(c,9,6,15,12,9,18);break;
        }
        c.restore();
    }
    public void setAlpha(int a){pen.setAlpha(a);}
    public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    public void setColorFilter(ColorFilter f){pen.setColorFilter(f);}
}
