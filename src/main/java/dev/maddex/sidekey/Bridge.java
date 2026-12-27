package dev.maddex.sidekey;

import android.content.*;
import android.os.*;
import android.provider.Settings;
import android.widget.Toast;
import rikka.shizuku.Shizuku;
import java.util.concurrent.*;

final class Bridge {
    static volatile IControl helper;
    static final ExecutorService queue=Executors.newSingleThreadExecutor();
    static final Handler ui=new Handler(Looper.getMainLooper());
    static boolean granted(){
        try { return Shizuku.pingBinder() && Shizuku.checkSelfPermission()==0; }
        catch(Exception e){return false;}
    }
    static final ServiceConnection connection=new ServiceConnection(){
        public void onServiceConnected(ComponentName n,IBinder b){helper=IControl.Stub.asInterface(b);}
        public void onServiceDisconnected(ComponentName n){helper=null;}
    };
    static void bind(Context c){
        if(helper!=null && !helper.asBinder().isBinderAlive())helper=null;
        if(granted() && helper==null) {
            try {
                Shizuku.bindUserService(new Shizuku.UserServiceArgs(new ComponentName(c,Control.class))
                    .daemon(false).processNameSuffix("controls").version(11),connection);
            } catch(Exception ignored){}
        }
    }
    static void toast(Context c,String s){Toast.makeText(c,s,Toast.LENGTH_SHORT).show();}
    static boolean set(Context c,String key,String value){
        if(helper==null && !key.equals("wifi")&&!key.equals("bluetooth")){
            try {
                if(Settings.System.putString(c.getContentResolver(),key,value)) return true;
            }catch(RuntimeException ignored){}
        }
        try {return helper!=null && helper.set(key,value);}
        catch(Exception e){helper=null;return false;}
    }
    static void update(Context c,Callable<Boolean> change,Runnable done){
        queue.execute(()->{
            boolean ok=false;
            try {ok=change.call();}catch(Exception ignored){}
            boolean success=ok;
            ui.postDelayed(()->{
                if(!success) toast(c,granted()?"Change unavailable on this firmware":"Open Sidekey setup and connect Shizuku");
                done.run();
            },350);
        });
    }
}
