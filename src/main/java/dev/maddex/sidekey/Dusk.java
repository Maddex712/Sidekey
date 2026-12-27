package dev.maddex.sidekey;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import java.util.Random;

/** Scenery for the practice sliders. Render once per size, dim only the artwork. */
final class Dusk extends Drawable {
    final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    Bitmap landscape;
    int light=85;
    private void gradient(float y,float bottom,int... colors){
        ink.setAlpha(255);ink.setShader(new LinearGradient(0,y,0,bottom,colors,null,Shader.TileMode.CLAMP));
    }
    private void shade(int color){ink.setShader(null);ink.setColor(color);}
    private void peak(Canvas c,float x,float y,float size,int base,int face){
        Path side=new Path();
        side.moveTo(x-size,y+size);
        side.lineTo(x-size*.48f,y+size*.54f);
        side.lineTo(x-size*.37f,y+size*.52f);
        side.lineTo(x,y);
        side.lineTo(x+size*.38f,y+size*.34f);
        side.lineTo(x+size*.5f,y+size*.35f);
        side.lineTo(x+size*1.18f,y+size);
        side.close();shade(base);c.drawPath(side,ink);
        side.reset();side.moveTo(x,y);
        side.lineTo(x+size*.38f,y+size*.34f);
        side.lineTo(x+size*.5f,y+size*.35f);
        side.lineTo(x+size*1.18f,y+size);
        side.lineTo(x+size*.13f,y+size*.49f);
        side.lineTo(x+size*.18f,y+size*.41f);
        side.lineTo(x-size*.06f,y+size*.26f);
        side.close();shade(face);c.drawPath(side,ink);
    }
    private void pine(Canvas c,float x,float y,float h){
        Path tree=new Path();
        tree.moveTo(x,y-h);
        for(int i=1;i<=5;i++){
            float w=(.025f+i*.021f)*h;
            tree.lineTo(x+w,y-h*(.82f-.14f*i));
            tree.lineTo(x+w*.4f,y-h*(.9f-.14f*i));
        }
        tree.lineTo(x+h*.018f,y);tree.lineTo(x-h*.018f,y);
        for(int i=5;i>=1;i--){
            float w=(.025f+i*.021f)*h;
            tree.lineTo(x-w*.4f,y-h*(.9f-.14f*i));
            tree.lineTo(x-w,y-h*(.82f-.14f*i));
        }
        tree.close();c.drawPath(tree,ink);
    }
    private void paint(Canvas c,int width,int height){
        Random rng=new Random(48);
        float w=width*410f/height;
        c.scale(height/410f,height/410f);
        float sun=w*.595f;
        gradient(0,250,0xff211b46,0xff7258a2,0xffe4899c,0xffffbb83,0xffffdc9c);
        c.drawRect(0,0,w,410,ink);
        for(int i=0;i<90;i++){
            shade(0x80fff3ec);c.drawCircle(rng.nextFloat()*w,rng.nextFloat()*93,rng.nextFloat()*.9f,ink);
        }
        ink.setAlpha(255);ink.setShader(new RadialGradient(sun,144,144,0xbfffc57b,0x00ffab74,Shader.TileMode.CLAMP));
        c.drawRect(0,0,w,270,ink);
        shade(0xffffe2a7);c.drawCircle(sun,144,37,ink);
        for(int i=0;i<22;i++){
            float x=rng.nextFloat()*w,y=88+rng.nextFloat()*85;
            shade(0x28ffeac9);
            c.drawOval(x,y,x+20+rng.nextFloat()*106,y+.6f+rng.nextFloat()*3.4f,ink);
        }
        for(int i=0;i<4;i++){
            float x=sun-60+i*11,y=104-7*i+(i%2)*11;
            shade(0xff47315b);
            Path bird=new Path();bird.moveTo(x-5,y-2);bird.quadTo(x-1,y-2,x,y);
            bird.quadTo(x+2,y-3,x+5,y-3);bird.lineTo(x,y+1.4f);c.drawPath(bird,ink);
        }
        c.save();c.clipRect(0,0,w,247);
        for(float x=0;x<w+120;x+=75)
            peak(c,x,169+rng.nextFloat()*30,113,0xffc37b91,0xffe5998d);
        peak(c,sun-110,119,173,0xff72578e,0xffaf7490);
        peak(c,sun+98,133,148,0xff99678c,0xff6d5488);
        peak(c,sun+222,85,215,0xff745789,0xff473d74);
        peak(c,sun-183,140,150,0xff4f4175,0xff765085);
        c.restore();
        gradient(246,410,0xffd9959c,0xff765d98,0xff29264d);
        c.drawRect(0,246,w,410,ink);
        for(int i=0;i<185;i++){
            float y=246+rng.nextFloat()*150;
            float x=sun+(float)rng.nextGaussian()*(7+(y-246)*.25f);
            shade(y<284?0x90ffe3a6:0x55ffb794);
            c.drawRect(x-7,y,x+7+rng.nextFloat()*14,y+rng.nextFloat()*1.5f,ink);
        }
        for(int i=0;i<3;i++){
            float y=251+i*30;
            shade(new int[]{0xff514577,0xff322e57,0xff171931}[i]);
            for(int side:new int[]{-1,1}){
                float start=sun+side*(i==1?37:72)+i*10;
                Path bank=new Path();bank.moveTo(start,y);
                for(int j=0;j<550;j+=3){
                    float x=start+side*j,py=y-j*(.28f+i*.06f)-(float)Math.sin(j*.05)*7;
                    bank.lineTo(x,py);
                    pine(c,x,py+2,Math.min(j*.5f,(4+rng.nextFloat()*11)*(i+1)));
                }
                bank.lineTo(start+side*550,y+18);bank.close();c.drawPath(bank,ink);
            }
        }
        shade(0xff101325);
        for(int i=0;i<140;i++){
            float x=rng.nextFloat()*w;
            float y=405-76*Math.abs(x-sun)/Math.max(1,w*.45f);
            pine(c,x,y,8+rng.nextFloat()*50);c.drawRect(x-10,y-8,x+10,410,ink);
        }
        pine(c,sun-114,405,145);pine(c,sun-87,405,91);
        pine(c,w-37,411,202);pine(c,w-72,411,146);
        ink.setAlpha(255);ink.setShader(new LinearGradient(0,0,w,0,
            new int[]{0xff11121d,0xfc11121d,0xe011121d,0x0711121d,0x2411121d},
            new float[]{0,.25f,.42f,.59f,1},Shader.TileMode.CLAMP));
        c.drawRect(0,0,w,410,ink);
        ink.setAlpha(255);ink.setShader(new LinearGradient(0,300,0,410,0x0011121d,0xf911121d,Shader.TileMode.CLAMP));
        c.drawRect(0,300,w,410,ink);
    }
    @Override protected void onBoundsChange(Rect b){
        if(b.isEmpty())return;
        float scale=Math.min(1f,1920f/Math.max(b.width(),b.height()));
        landscape=Bitmap.createBitmap(Math.max(1,(int)(b.width()*scale)),Math.max(1,(int)(b.height()*scale)),Bitmap.Config.ARGB_8888);
        paint(new Canvas(landscape),landscape.getWidth(),landscape.getHeight());
    }
    @Override public void draw(Canvas c){
        if(landscape==null)return;
        shade(Color.WHITE);c.drawBitmap(landscape,null,getBounds(),ink);
        c.drawColor(Color.argb((100-light)*2,8,9,19));
    }
    @Override public void setAlpha(int alpha){}
    @Override public void setColorFilter(ColorFilter filter){}
    @Override public int getOpacity(){return PixelFormat.OPAQUE;}
}
