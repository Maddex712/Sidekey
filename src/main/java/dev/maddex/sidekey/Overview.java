package dev.maddex.sidekey;

import android.os.*;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import java.util.concurrent.*;
import static android.accessibilityservice.AccessibilityService.*;

/** Adds controller actions to Android's own task carousel, without reading its contents. */
final class Overview {
    // Connection scans and recordings can occupy the normal bridge for seconds.
    private static final ExecutorService actions=Executors.newSingleThreadExecutor();
    private final Keys keys;
    private final RecentsSession session=new RecentsSession();
    private final Handler main=new Handler(Looper.getMainLooper());
    private final Runnable timeout=this::stop;
    private final Runnable showHelp=this::showHelp;
    private Surface help;
    private volatile int generation;

    Overview(Keys keys){this.keys=keys;}
    boolean listening(){return session.listening();}
    boolean active(){return session.active();}
    void open(){
        if(Keys.active!=keys||!keys.unlocked())return;
        keys.dismiss();
        stop();
        Bridge.bind(keys);
        session.begin();
        keys.rules.updateEvents();
        main.postDelayed(timeout,2400);
        if(!keys.performGlobalAction(GLOBAL_ACTION_RECENTS)){
            stop();
            Bridge.toast(keys,"Recent apps unavailable");
        }
    }
    void stop(){
        if(!listening()&&help==null)return;
        finish();
    }
    private void finish(){
        generation++;
        main.removeCallbacks(timeout);
        main.removeCallbacks(showHelp);
        if(help!=null){
            keys.getSystemService(WindowManager.class).removeView(help);
            help=null;
        }
        session.reset();
        if(Keys.active==keys)keys.rules.updateEvents();
    }
    void window(AccessibilityEvent event){
        if(!listening()||event.getEventType()!=AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED)return;
        if(Build.VERSION.SDK_INT>=33&&event.getDisplayId()>0)return;
        String pkg=String.valueOf(event.getPackageName()),name=String.valueOf(event.getClassName());
        boolean wasActive=session.active();
        session.window(pkg,name);
        if(!wasActive&&session.active()){
            keys.rules.updateEvents();
            renew();
            main.postDelayed(showHelp,230);
        }else if(!listening()){
            finish();
        }
    }
    private void renew(){
        // Disarm even if a firmware drops the window change on exit.
        main.removeCallbacks(timeout);
        main.postDelayed(timeout,60_000);
    }
    private void showHelp(){
        if(!session.active()||help!=null||!keys.unlocked())return;
        WindowManager wm=keys.getSystemService(WindowManager.class);
        android.util.DisplayMetrics metrics=keys.getResources().getDisplayMetrics();
        if(metrics.heightPixels>metrics.widthPixels||metrics.heightPixels<388*metrics.density)return;
        Surface bar=new Surface(keys);
        bar.setOrientation(Surface.HORIZONTAL);
        bar.setGravity(Gravity.CENTER);
        bar.setPadding(bar.dp(12),0,0,0);
        bar.setBackground(bar.gradient(GradientDrawable.Orientation.TOP_BOTTOM,16,0xf02a292e,0xf017171b));
        bar.hint(bar,"‹  ›","Browse");
        if(Build.VERSION.SDK_INT>=33||Bridge.helper!=null)bar.hint(bar,"A","Open");
        bar.hint(bar,"X",Bridge.helper!=null?"Dismiss":"Needs Shizuku");
        bar.hint(bar,"B","Back");
        bar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        WindowManager.LayoutParams params=new WindowManager.LayoutParams(-2,bar.dp(31),
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE|
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
        params.gravity=Gravity.CENTER;
        params.y=Math.round(metrics.heightPixels*.345f);
        params.setTitle("Sidekey recent apps");
        try{wm.addView(bar,params);}catch(RuntimeException unavailable){return;}
        help=bar;
        bar.setAlpha(0);bar.animate().alpha(1).setDuration(120).start();
    }
    void motion(MotionEvent event){
        if(!active()||!event.isFromSource(InputDevice.SOURCE_JOYSTICK))return;
        if(event.getActionMasked()==MotionEvent.ACTION_CANCEL){session.move(0,0);return;}
        if(event.getActionMasked()!=MotionEvent.ACTION_MOVE)return;
        for(int i=0;i<event.getHistorySize();i++)
            move(event.getHistoricalAxisValue(MotionEvent.AXIS_HAT_X,i),event.getHistoricalAxisValue(MotionEvent.AXIS_X,i));
        move(event.getAxisValue(MotionEvent.AXIS_HAT_X),event.getAxisValue(MotionEvent.AXIS_X));
    }
    private void move(float hat,float stick){
        int direction=session.move(hat,stick);
        if(Build.VERSION.SDK_INT<34||direction==0)return;
        if(!keys.unlocked()){stop();return;}
        renew();
        keys.performGlobalAction(direction<0?GLOBAL_ACTION_DPAD_LEFT:GLOBAL_ACTION_DPAD_RIGHT);
    }
    boolean button(KeyEvent event){
        if(!session.active())return false;
        int code=event.getKeyCode();
        if(event.getAction()==KeyEvent.ACTION_DOWN)renew();
        if(code!=KeyEvent.KEYCODE_BUTTON_A&&code!=KeyEvent.KEYCODE_BUTTON_X&&code!=KeyEvent.KEYCODE_BUTTON_B)return false;
        if(!keys.unlocked()){stop();return false;}
        boolean dismiss=code==KeyEvent.KEYCODE_BUTTON_X;
        if(event.getAction()==KeyEvent.ACTION_DOWN&&event.getRepeatCount()==0)
            session.down(code,event.getEventTime(),dismiss);
        if(event.getAction()==KeyEvent.ACTION_UP&&session.up(code,event.getEventTime(),event.isCanceled(),dismiss)){
            if(code==KeyEvent.KEYCODE_BUTTON_B){
                stop();
                keys.performGlobalAction(GLOBAL_ACTION_BACK);
            }else if(code==KeyEvent.KEYCODE_BUTTON_A&&Build.VERSION.SDK_INT>=33
                    &&keys.performGlobalAction(GLOBAL_ACTION_DPAD_CENTER)){
                opening();
            }else send(dismiss);
        }
        return true;
    }
    // A successful key dispatch may only give the first card focus. Let
    // the window change end the session, with a short fallback on exit.
    private void opening(){
        main.removeCallbacks(timeout);
        main.postDelayed(timeout,2400);
    }
    private void send(boolean dismiss){
        int token=generation;
        long at=SystemClock.uptimeMillis();
        Bridge.bind(keys);
        actions.execute(()->{
            if(token!=generation)return;
            IControl control=Bridge.helper;
            boolean ok=false;
            if(control!=null&&SystemClock.uptimeMillis()-at<300&&keys.unlocked()){
                try{ok=control.overviewKey(dismiss);}catch(RemoteException|RuntimeException ignored){}
            }
            boolean sent=ok;
            main.post(()->{
                if(token!=generation)return;
                if(!sent)Bridge.toast(keys,control==null?"Connect Shizuku for this button":"Recent apps action unavailable");
                else if(!dismiss)opening();
            });
        });
    }
}
