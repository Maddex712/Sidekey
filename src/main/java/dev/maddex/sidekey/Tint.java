package dev.maddex.sidekey;

import android.content.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.*;

final class Tint {
    static final int[] hues={-1,210,265,327,9,38,146,179};
    static final String[] names={"Neutral","Ocean","Iris","Rose","Coral","Honey","Mint","Lagoon"};
    static final String[] labels={"Panel","Buttons","Icons"};
    static final int DEFAULT=78;
    final Set<Glass> layers=Collections.newSetFromMap(new WeakHashMap<>());
    final SharedPreferences preferences;
    final int[] hue={210,265,265}, strength={0,DEFAULT,0};
    int active=1;
    Tint(Context c){
        preferences=Setup.prefs(c);
        reload();
    }
    void reload(){
        for(int i=0;i<3;i++){
            hue[i]=preferences.getInt("hue"+i,i==1?preferences.getInt("hue",265):hue[i]);
            strength[i]=preferences.getInt("strength"+i,i==1?preferences.getInt("strength",DEFAULT):strength[i]);
        }
        for(Glass layer:layers)layer.recolor();
    }
    int tone(int i,int alpha,float saturation,float value){
        return Color.HSVToColor(alpha,new float[]{hue[i],saturation*strength[i]/100f,value});
    }
    int icon(){return tone(2,255,.49f,.99f);}
    int accent(){return tone(1,255,.48f,1);}
    int index(int i){
        if(strength[i]==0)return 0;
        for(int n=1;n<hues.length;n++)if(hues[n]==hue[i])return n;
        return -1;
    }
    String name(){return index(1)<0?"Custom":names[index(1)];}
    void save(){
        SharedPreferences.Editor e=preferences.edit();
        for(int i=0;i<3;i++)e.putInt("hue"+i,hue[i]).putInt("strength"+i,strength[i]);
        e.apply();
    }
    void editor(Surface p){
        Bar[] bars=new Bar[5];
        Runnable refresh=()->{
            for(Glass g:layers)g.recolor();
            for(Bar b:bars)b.refresh();
        };
        for(int i=0;i<5;i++){
            Bar b=bars[i]=new Bar(p,i,refresh);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,p.dp(i<3?44:56));
            lp.bottomMargin=p.dp(i==2?8:4);
            p.list.addView(b,lp);
            b.refresh();
        }
        for(int i=0;i<3;i++)bars[i].edit=bars[3];
        View reset=p.row(p.list,"Reset colors","Clear + Iris",()->{
            hue[0]=210;hue[1]=hue[2]=265;
            strength[0]=strength[2]=0;strength[1]=DEFAULT;
            refresh.run();save();
        });
        reset.setMinimumHeight(p.dp(42));
        ((LinearLayout.LayoutParams)reset.getLayoutParams()).bottomMargin=0;
    }
    final class Bar extends LinearLayout {
        final int mode,part;
        final TextView title;
        final View track;
        View edit;
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        final Runnable refreshAll;
        final float d;
        Shader gradient;
        int gradientHue=-1;
        Bar(Surface p,int row,Runnable refreshAll){
            super(p.c);
            part=row;mode=row<3?0:row-2;this.refreshAll=refreshAll;d=getResources().getDisplayMetrics().density;
            setOrientation(this.mode==0?HORIZONTAL:VERTICAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setPadding(p.dp(12),p.dp(4),p.dp(12),p.dp(4));
            p.focus(this);
            setFocusableInTouchMode(true);
            title=p.label("",14,Surface.WHITE);
            if(this.mode==0){
                addView(title,new LayoutParams(p.dp(84),-1));
                setOnFocusChangeListener((v,on)->{if(on){active=part;refreshAll.run();}});
            }else addView(title,new LayoutParams(-1,p.dp(22)));
            track=new View(p.c){
                @Override protected void onDraw(Canvas c){drawTrack(c,getWidth(),getHeight());}
                @Override protected void onSizeChanged(int w,int h,int a,int b){gradient=null;}
            };
            addView(track,this.mode==0?new LayoutParams(0,-1,1):new LayoutParams(-1,0,1));
            setOnTouchListener((v,e)->{
                int action=e.getActionMasked();
                if(action==MotionEvent.ACTION_DOWN){
                    requestFocus();getParent().requestDisallowInterceptTouchEvent(true);
                }
                if(action==MotionEvent.ACTION_CANCEL){save();return true;}
                float x=e.getX()-track.getLeft(),w=track.getWidth();
                float t=Math.max(0,Math.min(1,(x-12*d)/Math.max(1,w-24*d)));
                if(mode==0&&x<0){if(action==MotionEvent.ACTION_UP)save();return true;}
                change(mode==0?(int)(x*hues.length/w):Math.round(t*(mode==1?359:100)));
                if(action==MotionEvent.ACTION_UP){save();performClick();}
                return true;
            });
            setOnKeyListener((v,k,e)->{
                if(mode==0&&(k==KeyEvent.KEYCODE_BUTTON_A||k==KeyEvent.KEYCODE_ENTER||k==KeyEvent.KEYCODE_DPAD_CENTER)){
                    if(e.getAction()==KeyEvent.ACTION_UP&&!e.isCanceled())edit.requestFocus();
                    return true;
                }
                if(k!=21&&k!=22)return false;
                if(e.getAction()==KeyEvent.ACTION_DOWN){
                    int dir=k==21?-1:1;
                    if(mode==0)change(Math.floorMod(index(active)<0?(dir>0?0:-1):index(active)+dir,hues.length));
                    else if(mode==1)change(Math.floorMod(hue[active]+dir*(e.getRepeatCount()>5?5:1),360));
                    else change(strength[active]+dir);
                    save();
                }
                return true;
            });
        }
        void change(int n){
            int oldHue=hue[active],oldStrength=strength[active];
            if(mode==0){
                int pick=hues[Math.max(0,Math.min(n,hues.length-1))];
                if(pick<0)strength[active]=0;
                else{
                    hue[active]=pick;
                    if(strength[active]==0)strength[active]=DEFAULT;
                }
            }else if(mode==1){
                hue[active]=n;
                if(strength[active]==0)strength[active]=DEFAULT;
            }else strength[active]=Math.max(0,Math.min(n,100));
            if(oldHue!=hue[active]||oldStrength!=strength[active])refreshAll.run();
        }
        void refresh(){
            if(mode==0){
                title.setText(labels[part]);
                title.setTextColor(part==active?Color.WHITE:0xffd3d3da);
                title.setTypeface(Typeface.create(part==active?"sans-serif-medium":"sans-serif",Typeface.NORMAL));
                {
                    int ink=part==0?0xffe4e4e4:part==1?accent():icon();
                    title.setCompoundDrawables(new Glyph(getContext(),part==0?"panel":part==1?"buttons":"Hardware",ink,18),null,null,null);
                    title.setCompoundDrawablePadding((int)(6*d));
                }
            }else title.setText(getResources().getString(mode==1?R.string.color_hue:R.string.color_intensity,
                labels[active],mode==1?hue[active]:strength[active]));
            track.invalidate();
        }
        int swatch(int h){return Color.HSVToColor(new float[]{h,.73f,1});}
        void drawTrack(Canvas c,float w,float h){
            float y=h/2;
            int hue=Tint.this.hue[active],strength=Tint.this.strength[active];
            if(mode==0){
                for(int i=0;i<hues.length;i++){
                    float x=w*(i+.5f)/hues.length;
                    paint.setColor(i==0?(part==0?0xff444446:0xffdfdfe2):swatch(hues[i]));
                    c.drawCircle(x,y,Math.min(10*d,w/21),paint);
                    if(index(part)==i){
                        paint.setColor(Color.WHITE);paint.setStyle(Paint.Style.STROKE);
                        paint.setStrokeWidth(2*d);c.drawCircle(x,y,Math.min(13*d,w/17),paint);
                        paint.setStyle(Paint.Style.FILL);
                    }
                }
                return;
            }
            float l=12*d,r=w-l;
            if(gradient==null||(mode==2&&gradientHue!=hue)){
                gradientHue=hue;
                int[] colors=mode==1?new int[]{swatch(0),swatch(60),swatch(120),swatch(180),swatch(240),swatch(300),swatch(0)}
                    :new int[]{0xff949494,swatch(hue)};
                gradient=new LinearGradient(l,0,r,0,colors,null,Shader.TileMode.CLAMP);
            }
            paint.setShader(gradient);
            c.drawRoundRect(0,y-4*d,w,y+4*d,7*d,7*d,paint);
            paint.setShader(null);
            float x=l+(r-l)*(mode==1?hue/359f:strength/100f);
            paint.setColor(0x48000000);c.drawCircle(x,y+d,12*d,paint);
            paint.setColor(Color.WHITE);c.drawCircle(x,y,11*d,paint);
            paint.setColor(mode==1?swatch(hue):tone(active,255,.73f,1));c.drawCircle(x,y,8*d,paint);
        }
    }
}
