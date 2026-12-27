package dev.maddex.sidekey;

import android.app.ActivityManager;
import android.app.ActivityManager.RunningTaskInfo;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.pm.PackageManager;
import android.net.wifi.WifiManager;
import android.os.*;
import java.util.List;

/** Only used inside the Shizuku service, after clearing the incoming Binder identity. */
final class ShellServices {
    static final String SWITCHED="OK", FOCUS_CHANGED="Focus changed";
    private static final String FAILED="Could not switch tasks";
    private static final String SHELL="com.android.shell";
    private final Context supplied;
    private Context shell;

    ShellServices(Context supplied){this.supplied=supplied;}

    synchronized Context context() throws Exception {
        if(shell!=null)return shell;
        if(supplied!=null){
            try{shell=supplied.createPackageContext(SHELL,0);}
            catch(PackageManager.NameNotFoundException | RuntimeException ignored){
                // A server can supply a context with limited package visibility.
            }
        }
        if(shell==null)shell=legacyContext().createPackageContext(SHELL,0);
        return shell;
    }

    // createPackageContext can inherit the original AppOps identity. The package
    // name alone doesn't mean that a manager will make calls as the shell.
    private static boolean shellCaller(Context ctx){
        return Build.VERSION.SDK_INT>=29 && SHELL.equals(ctx.getOpPackageName())
            && ctx.getApplicationInfo().uid==android.os.Process.myUid();
    }

    WifiManager wifi() throws Exception {
        Context ctx=context();
        try{
            if(shellCaller(ctx)){
                WifiManager manager=ctx.getSystemService(WifiManager.class);
                if(manager!=null)return manager;
            }
        }catch(RuntimeException ignored){
            // Only retry manager acquisition. Never replay addNetwork or enableNetwork.
        }
        return legacyWifi(ctx);
    }

    // REORDER_TASKS belongs to the service process, never the Sidekey app.
    @androidx.annotation.RequiresPermission(value=android.Manifest.permission.REORDER_TASKS,conditional=true)
    String switchTask(ActivityManager am,RunningTaskInfo target,int previous) throws Exception {
        Context ctx=context();
        boolean modern=Build.VERSION.SDK_INT>=29;
        if(modern&&!shellCaller(ctx))return startFromRecents(target.id);
        if(ctx.checkSelfPermission(android.Manifest.permission.REORDER_TASKS)
                !=PackageManager.PERMISSION_GRANTED)
            return modern?startFromRecents(target.id):FAILED;
        try{
            am.moveTaskToFront(target.id,0);
        }catch(SecurityException denied){
            // Permission can change between the check and the call.
            if(!modern)return FAILED;
        }
        if(!modern)return SWITCHED;
        // A void return can also mean Android ignored the request. Only
        // retry if focus didn't change and the same task is still running.
        List<RunningTaskInfo> current=am.getRunningTasks(24);
        if(current.isEmpty())return FAILED;
        int top=current.get(0).id;
        if(top==target.id)return SWITCHED;
        if(top!=previous)return FOCUS_CHANGED;
        for(RunningTaskInfo task:current){
            if(task.id==target.id&&target.topActivity.equals(task.topActivity))
                return startFromRecents(target.id);
        }
        return FAILED;
    }

    // Compatibility paths for older servers and mismatched caller identities.
    private static Context legacyContext() throws ReflectiveOperationException {
        Class<?> at=Class.forName("android.app.ActivityThread");
        Object thread=at.getMethod("currentActivityThread").invoke(null);
        return (Context)at.getMethod("getSystemContext").invoke(thread);
    }

    private static WifiManager legacyWifi(Context ctx) throws ReflectiveOperationException {
        Context caller=new ContextWrapper(ctx){
            @Override public String getOpPackageName(){return SHELL;}
            @Override public Context getApplicationContext(){return this;}
        };
        Class<?> api=Class.forName("android.net.wifi.IWifiManager");
        IBinder binder=(IBinder)Class.forName("android.os.ServiceManager")
            .getMethod("getService",String.class).invoke(null,Context.WIFI_SERVICE);
        Object service=Class.forName(api.getName()+"$Stub").getMethod("asInterface",IBinder.class).invoke(null,binder);
        return WifiManager.class.getConstructor(Context.class,api,Looper.class).newInstance(caller,service,Looper.getMainLooper());
    }

    private static String startFromRecents(int id) throws ReflectiveOperationException {
        Object manager=Class.forName("android.app.ActivityTaskManager").getMethod("getService").invoke(null);
        int status=(Integer)Class.forName("android.app.IActivityTaskManager")
            .getMethod("startActivityFromRecents",int.class,Bundle.class).invoke(manager,id,null);
        return status>=0?SWITCHED:FAILED;
    }
}
