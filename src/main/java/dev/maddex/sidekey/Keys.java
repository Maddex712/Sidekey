package dev.maddex.sidekey;

import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.content.*;
import android.graphics.PixelFormat;
import android.os.*;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.app.Dialog;

public class Keys extends AccessibilityService {
    static Keys active;
    private Dialog root;
    final GameRules rules=new GameRules(this);
    final Overview overview=new Overview(this);
    Monitor monitor;
    private long lastDismiss;
    private Panel panel;
    private void back(){if(panel!=null)panel.back();}
    private final BackGesture gesture=new BackGesture(this::dispatch);
    private final Handler timer=new Handler(Looper.getMainLooper());
    private final Runnable tick=()->{
        if(!unlocked()){gesture.reset();return;}
        gesture.advance(SystemClock.uptimeMillis());
        schedule();
    };
    private void schedule(){
        timer.removeCallbacks(tick);
        if(gesture.deadline()!=BackGesture.NEVER)timer.postAtTime(tick,gesture.deadline());
    }
    void reloadShortcuts(){
        timer.removeCallbacks(tick);
        SharedPreferences prefs=Setup.prefs(this);
        gesture.configure(Setup.shortcut(prefs,0),Setup.shortcut(prefs,1),
            prefs.getInt("gap",330),prefs.getInt("hold",550));
        for(int i=0;i<Setup.extraActions.length;i++)gesture.bind(Setup.shortcut(prefs,i+2),Setup.extraActions[i]);
    }
    private void dispatch(BackGesture.Action result){
        timer.post(()->{
            if(active!=this||!unlocked())return;
            switch(result){
                case OPEN -> show();
                case CAPTURE -> {
                    dismiss();
                    timer.postDelayed(()->{
                        if(unlocked()&&(Build.VERSION.SDK_INT<28||!performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)))
                            Bridge.toast(this,"Screenshot unavailable");
                    },350);
                }
                case SWITCH,RECORD -> {
                    if(result==BackGesture.Action.RECORD&&monitor.recording){dismiss();monitor.record(false);return;}
                    show(result==BackGesture.Action.SWITCH?8:12);
                }
                case MUTE -> {
                    android.media.AudioManager audio=getSystemService(android.media.AudioManager.class);
                    try{audio.adjustStreamVolume(android.media.AudioManager.STREAM_MUSIC,android.media.AudioManager.ADJUST_TOGGLE_MUTE,android.media.AudioManager.FLAG_SHOW_UI);}
                    catch(RuntimeException e){Bridge.toast(this,"Volume unavailable");}
                }
                case RETURN -> {
                    if(panel!=null && panel.page==0)gesture.closed=SystemClock.uptimeMillis();
                    back();
                }
                case BACK -> {
                    if(root==null){
                        overview.stop();
                        performGlobalAction(GLOBAL_ACTION_BACK);
                    }
                }
                case RECENTS -> overview.open();
                case HOME -> {
                    dismiss();
                    overview.stop();
                    if(!performGlobalAction(GLOBAL_ACTION_HOME))Bridge.toast(this,"System action unavailable");
                }
            }
        });
    }
    boolean unlocked(){
        return getSystemService(PowerManager.class).isInteractive() &&
            !getSystemService(KeyguardManager.class).isKeyguardLocked();
    }
    private final BroadcastReceiver screen=new BroadcastReceiver(){
        public void onReceive(Context c,Intent i){
            reset();
            if(monitor!=null&&monitor.recording)monitor.record(false);
        }
    };
    private final rikka.shizuku.Shizuku.OnBinderReceivedListener ready=()->Bridge.bind(this);
    protected void onServiceConnected(){
        active=this;
        if(monitor==null)monitor=new Monitor(this);
        rules.watch();
        reloadShortcuts();
        rikka.shizuku.Shizuku.addBinderReceivedListenerSticky(ready);
        registerReceiver(screen,new IntentFilter(Intent.ACTION_SCREEN_OFF));
        Bridge.bind(this);
    }
    public void onAccessibilityEvent(AccessibilityEvent event){
        overview.window(event);
        if(rules.watchingProfiles)rules.window(event);
    }
    public void onInterrupt(){ reset(); }
    private void reset(){
        timer.removeCallbacksAndMessages(null);
        overview.stop();
        gesture.reset();
        dismiss();
    }
    public void onDestroy(){
        rikka.shizuku.Shizuku.removeBinderReceivedListener(ready);
        if(active==this){active=null;unregisterReceiver(screen);}
        reset();
        rules.handler.removeCallbacksAndMessages(null);
        if(monitor!=null)monitor.dispose();
        super.onDestroy();
    }
    @Override public void onMotionEvent(MotionEvent event){
        if(root==null)overview.motion(event);
    }
    protected boolean onKeyEvent(KeyEvent e){
        if(root==null&&overview.button(e))return true;
        int key=switch(e.getKeyCode()){
            case KeyEvent.KEYCODE_BACK -> BackGesture.BACK;
            case KeyEvent.KEYCODE_HOME -> BackGesture.HOME;
            default -> -1;
        };
        if(key<0||!unlocked())return false;
        if(!gesture.handles(key)&&!(key==BackGesture.BACK&&root!=null)){
            if(overview.listening())overview.stop();
            return false;
        }
        if(e.getAction()==KeyEvent.ACTION_DOWN&&e.getRepeatCount()==0)
            gesture.press(key,e.getEventTime(),root!=null);
        else if(e.getAction()==KeyEvent.ACTION_UP)
            gesture.release(key,e.getEventTime(),e.isCanceled());
        schedule();
        return true;
    }
    void dismiss(){
        Dialog current=root;
        root=null;
        panel=null;
        if(current!=null){
            current.dismiss();
            lastDismiss=SystemClock.uptimeMillis();
        }
    }
    void show(){show(0);}
    void show(int destination){
        if(!unlocked()||active!=this)return;
        overview.stop();
        if(root!=null){
            if(destination!=0)panel.show(destination);
            return;
        }
        long remaining=230-(SystemClock.uptimeMillis()-lastDismiss);
        if(remaining>0){timer.postDelayed(()->show(destination),remaining);return;}
        Bridge.bind(this);
        Panel content=new Panel(this,this::dismiss,destination);
        Dialog drawer=new Dialog(this,R.style.SidekeyDrawer){
            @Override public boolean dispatchKeyEvent(KeyEvent e){
                int k=e.getKeyCode();
                if(k==KeyEvent.KEYCODE_BUTTON_B||k==KeyEvent.KEYCODE_BACK||k==KeyEvent.KEYCODE_ESCAPE){
                    if(e.getAction()==KeyEvent.ACTION_UP&&!e.isCanceled())back();
                    return true;
                }
                return super.dispatchKeyEvent(e);
            }
            @Override public boolean dispatchTouchEvent(MotionEvent e){
                // Keep the window touch-modal so dismissing never taps the game.
                if(e.getActionMasked()==MotionEvent.ACTION_DOWN &&
                        (e.getX()<0 || e.getX()>=getWindow().getDecorView().getWidth())){
                    Keys.this.dismiss();
                    return true;
                }
                return super.dispatchTouchEvent(e);
            }
        };
        drawer.setCancelable(false);
        Window window=drawer.getWindow();
        window.setType(WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY);
        window.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
        window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN |
                WindowManager.LayoutParams.FLAG_DIM_BEHIND | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED);
        window.setDimAmount(.17f);
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        window.setFormat(PixelFormat.TRANSLUCENT);
        window.setWindowAnimations(R.style.DrawerMotion);
        window.getAttributes().setTitle("Sidekey controls");
        window.getDecorView().setSystemUiVisibility(5894);
        android.widget.FrameLayout frame=new android.widget.FrameLayout(this);
        frame.setOnClickListener(v->dismiss());
        frame.setPadding(content.dp(7),content.dp(9),content.dp(10),content.dp(9));
        frame.setClipToPadding(false);
        frame.addView(content,new android.widget.FrameLayout.LayoutParams(-1,-1));
        drawer.setContentView(frame);
        window.setLayout(Math.min(content.dp(349),getResources().getDisplayMetrics().widthPixels),-1);
        content.setBackground(content.tintedGlass());
        if(Build.VERSION.SDK_INT>=31&&Setup.liveBlur(this)&&getSystemService(WindowManager.class).isCrossWindowBlurEnabled())
            window.setBackgroundBlurRadius(content.dp(19));
        root=drawer;panel=content;
        try {
            drawer.show();
            if(Build.VERSION.SDK_INT>=30){
                WindowInsetsController bars=window.getInsetsController();
                if(bars!=null){
                    bars.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                    bars.hide(WindowInsets.Type.systemBars());
                }
            }
        }
        catch(RuntimeException ex){
            root=null;panel=null;
            android.util.Log.e("Sidekey","Overlay unavailable",ex);
            Bridge.toast(this,"Could not open panel");
        }
    }
}
