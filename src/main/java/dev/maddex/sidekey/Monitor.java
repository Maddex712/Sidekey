package dev.maddex.sidekey;

import android.content.*;
import android.os.*;
import android.graphics.PixelFormat;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;

final class Monitor {
    final Keys service;
    final WindowManager wm;
    final Handler main=new Handler(Looper.getMainLooper());
    final ExecutorService io=Executors.newSingleThreadExecutor();
    TextView hud,note;
    volatile boolean pinned;
    boolean recording,busy,disposed;
    volatile TextView[] details;
    long started,nextBind;
    String summary;
    Monitor(Keys s){
        service=s;wm=s.getSystemService(WindowManager.class);
        summary=s.getString(R.string.monitor_sampling);
    }
    void page(Panel p){
        String[] names={"Presented frames","CPU temperature","Battery temperature","Battery power","Estimated time"};
        details=new TextView[names.length];
        for(int i=0;i<names.length;i++){
            LinearLayout line=new LinearLayout(service);
            line.setPadding(p.dp(8),0,p.dp(8),0);
            line.addView(p.label(names[i],14,Surface.MUTED),new LinearLayout.LayoutParams(0,-1,1));
            details[i]=p.label("—",15,Surface.WHITE);
            line.addView(details[i],new LinearLayout.LayoutParams(-2,-1));
            LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(-1,p.dp(35));
            if(i==names.length-1)size.bottomMargin=p.dp(16);
            p.list.addView(line,size);
        }
        p.row(p.list,pinned?"Hide performance overlay":"Show during play",pinned?"On":"Off",()->{
            pinned=!pinned;display();p.show(7);
        });
        note=p.message(service.getString(R.string.monitor_sampling));
        tick();
    }
    void leave(){details=null;note=null;}
    void dispose(){
        disposed=true;main.removeCallbacksAndMessages(null);pinned=false;leave();
        if(recording&&Bridge.helper!=null)Bridge.queue.execute(()->{try{Bridge.helper.record(2);}catch(Exception ignored){}});
        recording=false;display();io.shutdownNow();
    }
    void display(){
        if(!recording&&!pinned){
            if(hud!=null){wm.removeView(hud);hud=null;}
            return;
        }
        if(hud==null){
            hud=new TextView(service);
            hud.setTextColor(0xffffffff);hud.setTextSize(12);
            hud.setBackgroundColor(0xd5111116);hud.setPadding(20,10,20,10);
            WindowManager.LayoutParams params=new WindowManager.LayoutParams(-2,-2,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE|
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
            params.setTitle("Sidekey status");
            params.gravity=Gravity.TOP|Gravity.START;params.x=24;params.y=22;
            try{wm.addView(hud,params);}catch(RuntimeException e){hud=null;return;}
        }
        long seconds=(SystemClock.elapsedRealtime()-started)/1000;
        String stats=pinned?summary:"";
        hud.setText(recording?service.getString(R.string.recording_status,seconds/60,seconds%60,stats):stats);
    }
    String[] sample(){
        String fps="—",cpu="—";
        IControl helper=Bridge.helper;
        boolean connected=false;
        if(helper!=null)try{
            String[] data=helper.metrics().split(",");
            if(data.length==2){
                connected=true;
                if(!data[0].equals("-1"))fps=data[0];
                if(!data[1].equals("0"))cpu=data[1]+" °C";
            }
        }catch(RemoteException|RuntimeException ignored){}
        BatteryManager b=service.getSystemService(BatteryManager.class);
        Intent info=service.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int amps=b.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
        int charge=b.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER);
        int voltage=info==null?0:info.getIntExtra(BatteryManager.EXTRA_VOLTAGE,0);
        boolean plugged=info!=null&&info.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)!=0;
        String temp=info==null||!info.hasExtra(BatteryManager.EXTRA_TEMPERATURE)?"—":String.format(Locale.ROOT,"%.1f °C",info.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,0)/10f);
        String power=amps==Integer.MIN_VALUE||voltage<=0?"—":String.format(Locale.ROOT,"%.1f W",Math.abs((double)amps)*voltage/1e9);
        long minutes=amps< -10000&&amps!=Integer.MIN_VALUE&&charge>0?60L*charge/(-amps):0;
        String time=plugged?"Plugged in":minutes==0?"Unavailable":(minutes/60)+" h "+(minutes%60)+" min";
        int help=!connected?R.string.monitor_connect:
            fps.equals("—")||cpu.equals("—")?R.string.monitor_unavailable:R.string.monitor_help;
        String overlay=connected?service.getString(R.string.monitor_overlay,fps,cpu,power)
            :service.getString(R.string.monitor_offline,power);
        return new String[]{overlay,fps+" FPS",cpu,temp,power,time,service.getString(help)};
    }
    final Runnable next=this::tick;
    void tick(){
        if(disposed||busy||(!recording&&!pinned&&details==null))return;
        busy=true;main.removeCallbacks(next);
        IControl helper=Bridge.helper;
        long now=SystemClock.elapsedRealtime();
        if((pinned||details!=null)&&now>=nextBind&&(helper==null||!helper.asBinder().isBinderAlive())){
            nextBind=now+10000;
            Bridge.bind(service);
        }
        io.execute(()->{
            String[] result=null;
            try{if(details!=null||pinned)result=sample();}catch(Exception ignored){}
            String[] stats=result;
            main.post(()->{
                busy=false;if(disposed)return;
                if(stats!=null){
                    summary=stats[0];
                    if(details!=null){
                        for(int i=0;i<details.length;i++)details[i].setText(stats[i+1]);
                        note.setText(stats[stats.length-1]);
                    }
                }
                if(recording&&SystemClock.elapsedRealtime()-started>=179000)record(false);
                display();
                if(recording||pinned||details!=null)main.postDelayed(next,1200);
            });
        });
    }
    boolean changing;
    void record(boolean start){
        if(changing)return;
        changing=true;
        Bridge.queue.execute(()->{
            String r;
            try{r=Bridge.helper.record(start?1:2);}catch(Exception e){r="Connect Shizuku to record";}
            String message=r;
            main.post(()->{
                changing=false;
                if(disposed||!service.getSystemService(PowerManager.class).isInteractive()){
                    if(message.equals("Recording"))Bridge.queue.execute(()->{try{Bridge.helper.record(2);}catch(Exception ignored){}});
                    recording=false;display();return;
                }
                recording=message.equals("Recording");
                if(recording)started=SystemClock.elapsedRealtime();
                else Bridge.toast(service,message);
                display();tick();
            });
        });
    }
}
