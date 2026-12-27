package dev.maddex.sidekey;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** A translucent sheet and control faces with independent tints. */
final class Glass extends Drawable {
    enum Kind { SHEET, BUTTON, FOCUS, DOWN, SELECTION, CIRCLE }
    private final Kind kind;
    private final float density;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF face=new RectF();
    private Shader body,rim;
    private float radius,stroke;
    private int opacity=255;
    private final Tint tint;

    Glass(float density,Kind kind,Tint tint){
        this.density=density;this.kind=kind;this.tint=tint;
        tint.layers.add(this);
    }
    void recolor(){onBoundsChange(getBounds());invalidateSelf();}
    @Override protected void onBoundsChange(Rect b){
        if(b.isEmpty())return;
        boolean sheet=kind==Kind.SHEET,focus=kind==Kind.FOCUS;
        stroke=density*(focus?1.45f:.65f);
        face.set(b);
        face.inset(stroke/2,stroke/2);
        radius=Math.min(face.height()/2,(sheet?32:kind==Kind.SELECTION?13:18)*density);
        int[] colors=switch(kind){
            case SHEET -> new int[]{tint.tone(0,209,.74f,.16f),tint.tone(0,197,.72f,.09f)};
            case FOCUS -> new int[]{tint.tone(1,222,.68f,.65f),tint.tone(1,222,.74f,.54f)};
            case SELECTION -> new int[]{0xffffffff,tint.tone(1,255,.2f,1)};
            case DOWN -> new int[]{tint.tone(1,240,.7f,.49f),tint.tone(1,240,.7f,.44f)};
            case CIRCLE -> new int[]{0x22ffffff,0x16ffffff};
            default -> new int[]{tint.tone(1,165,.62f,.43f),tint.tone(1,155,.62f,.36f)};
        };
        body=new LinearGradient(0,b.top,0,b.bottom,colors,null,Shader.TileMode.CLAMP);
        rim=new LinearGradient(0,b.top,0,b.bottom,focus?0xffffffff:sheet?0x70ffffff:0x36ffffff,
            focus?tint.accent():0x12ffffff,Shader.TileMode.CLAMP);
    }
    @Override public void draw(Canvas c){
        if(body==null)return;
        paint.setAlpha(opacity);
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(body);
        c.drawRoundRect(face,radius,radius,paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
        paint.setShader(rim);
        c.drawRoundRect(face,radius,radius,paint);
    }
    @Override public void getOutline(Outline outline){
        outline.setRoundRect(getBounds(),radius);
        outline.setAlpha(.55f);
    }
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    @Override public void setAlpha(int a){opacity=a;invalidateSelf();}
    @Override public void setColorFilter(ColorFilter f){paint.setColorFilter(f);invalidateSelf();}
}
