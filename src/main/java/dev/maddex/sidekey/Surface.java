package dev.maddex.sidekey;

import android.content.*;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.StateListAnimator;
import static android.graphics.drawable.GradientDrawable.Orientation.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;

class Surface extends LinearLayout {
    final Context c;
    final Tint tint;
    static final int MINT=0xffbcecff,WHITE=0xfff0f5fc,MUTED=0xffd2dcea,INK=0xff101722;
    final LinearLayout list;
    View first;
    Surface(Context context){
        super(context);
        c=context;
        tint=new Tint(c);
        setOrientation(VERTICAL);
        setBackground(backdrop(false));
        setClickable(true);
        setPadding(dp(16),dp(9),dp(16),dp(6));
        list=new LinearLayout(c);
        list.setOrientation(VERTICAL);
        list.setClipChildren(false);
        setClipToPadding(false);
    }
    int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    void hint(LinearLayout group,String key,String text){
        TextView cap=label(key,12,INK);
        cap.setGravity(Gravity.CENTER);
        int fill=key.equals("A")?tint.accent():0xffeeeeef;
        cap.setBackground(gradient(TOP_BOTTOM,9,fill,fill));
        lift(cap,9,2);
        group.addView(cap,new LayoutParams(dp(key.length()>1?32:18),dp(18)));
        TextView t=label(text,12,WHITE);t.setPadding(dp(5),0,dp(12),0);
        group.addView(t);
    }
    TextView label(String title,int size,int color){
        TextView t=new TextView(c);
        t.setText(title);t.setTextColor(color);t.setTextSize(size);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setTypeface(Typeface.create(size>=15?"sans-serif-medium":"sans-serif",Typeface.NORMAL));
        t.setIncludeFontPadding(true);
        t.setPadding(dp(1),0,dp(1),0);
        t.setFontFeatureSettings("tnum");
        return t;
    }
    GradientDrawable gradient(GradientDrawable.Orientation direction,int radius,int... colors){
        GradientDrawable d=new GradientDrawable(direction,colors);
        d.setCornerRadius(dp(radius));
        return d;
    }
    Glass glass(Glass.Kind kind){return new Glass(getResources().getDisplayMetrics().density,kind,tint);}
    Drawable tintedGlass(){return glass(Glass.Kind.SHEET);}
    Drawable backdrop(boolean blur){
        if(this instanceof Panel){
            return tintedGlass();
        }
        return gradient(TL_BR,0,0xff202024,0xff151518,0xff131315);
    }
    Drawable tile(boolean focused,boolean pressed){
        return glass(pressed?Glass.Kind.DOWN:focused?Glass.Kind.FOCUS:Glass.Kind.BUTTON);
    }
    void lift(View v,int radius,int elevation){
        v.setOutlineProvider(new ViewOutlineProvider(){
            public void getOutline(View view,Outline outline){
                outline.setRoundRect(0,0,view.getWidth(),view.getHeight(),dp(radius));
                outline.setAlpha(.55f);
            }
        });
        v.setElevation(dp(elevation));
        if(android.os.Build.VERSION.SDK_INT>=28){
            v.setOutlineAmbientShadowColor(0xff020716);
            v.setOutlineSpotShadowColor(0xff010511);
        }
    }
    private ObjectAnimator motion(View v,float depth,float scale,long duration){
        ObjectAnimator a=ObjectAnimator.ofPropertyValuesHolder(v,
            PropertyValuesHolder.ofFloat(View.TRANSLATION_Z,depth),
            PropertyValuesHolder.ofFloat(View.SCALE_X,scale),
            PropertyValuesHolder.ofFloat(View.SCALE_Y,scale));
        a.setInterpolator(new android.view.animation.PathInterpolator(.2f,0f,0f,1f));
        return a.setDuration(duration);
    }
    // This listener only moves focus. Returning false leaves click detection
    // and performClick to View, including cancellation on a scroll.
    @android.annotation.SuppressLint("ClickableViewAccessibility")
    static void focusOnTouch(View v){
        v.setFocusableInTouchMode(true);
        v.setOnTouchListener((item,event)->{
            if(event.getActionMasked()==MotionEvent.ACTION_DOWN)item.requestFocus();
            return false;
        });
    }
    void focus(View v){
        int[] pressed={android.R.attr.state_pressed},focused={android.R.attr.state_focused};
        StateListDrawable states=new StateListDrawable();
        states.addState(pressed,tile(true,true));
        states.addState(focused,tile(true,false));
        states.addState(new int[]{},tile(false,false));
        v.setBackground(states);v.setFocusable(true);
        v.setDefaultFocusHighlightEnabled(false);
        lift(v,18,2);
        StateListAnimator animation=new StateListAnimator();
        animation.addState(pressed,motion(v,-dp(2),.977f,78));
        animation.addState(focused,motion(v,dp(2),1f,180));
        animation.addState(new int[]{},motion(v,0f,1f,175));
        v.setStateListAnimator(animation);
        if(first==null)first=v;
        v.setOnKeyListener((view,key,e)->{
            if(key!=KeyEvent.KEYCODE_BUTTON_A && key!=KeyEvent.KEYCODE_DPAD_CENTER && key!=KeyEvent.KEYCODE_ENTER)return false;
            if(e.getAction()==KeyEvent.ACTION_UP&&!e.isCanceled())view.performClick();
            return true;
        });
    }
    LinearLayout row(ViewGroup parent,String title,String detail,Runnable click){
        LinearLayout r=new LinearLayout(c);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(dp(52));r.setPadding(dp(16),dp(4),dp(16),dp(4));
        TextView caption=label(title,15,WHITE);
        if(this instanceof Panel && (title.equals("Hardware")||title.equals("ClusterTune")||title.equals("Connections")||title.equals("Sidekey setup"))) icon(caption,title);
        r.addView(caption,new LayoutParams(0,-2,1));
        TextView value=label(detail,13,MINT);
        if(detail.endsWith("›")){
            value.setText(detail.substring(0,detail.length()-1).trim());
            value.setTextColor(MUTED);
            value.setCompoundDrawables(null,null,new Glyph(c,"right",MINT,16),null);
            value.setCompoundDrawablePadding(dp(6));
        }
        value.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
        value.setMaxWidth(dp(164));
        value.setPadding(dp(3),dp(2),dp(2),dp(2));
        r.addView(value);
        r.setOnClickListener(v->click.run());
        focus(r);
        LayoutParams p=new LayoutParams(-1,-2);
        p.bottomMargin=dp(8);
        parent.addView(r,p);
        return r;
    }
    void icon(TextView v,String name){
        v.setCompoundDrawables(new Glyph(c,name,tint.icon(),22),null,null,null);
        v.setCompoundDrawablePadding(dp(12));
    }
    void heading(String s){
        TextView section=label(s,13,MUTED);

        section.setPadding(dp(12),dp(8),0,dp(7));list.addView(section);
    }
    void scroll(){
        ScrollView sv=new ScrollView(c);
        sv.setVerticalScrollBarEnabled(false);
        sv.setClipToPadding(false);
        sv.setPadding(dp(8),dp(3),dp(8),dp(5));
        sv.setFocusable(false);
        sv.addView(list);
        LayoutParams frame=new LayoutParams(-1,0,1);
        frame.leftMargin=frame.rightMargin=-dp(8);
        addView(sv,frame);
    }
    void open(Intent i){
        try {c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}
        catch(Exception e){Bridge.toast(c,"Unavailable on this device");}
    }
}
