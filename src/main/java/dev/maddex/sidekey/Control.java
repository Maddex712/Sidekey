package dev.maddex.sidekey;

import android.content.*;
import android.os.*;
import android.view.InputDevice;
import android.view.InputEvent;
import android.view.KeyEvent;
import android.net.wifi.*;
import android.bluetooth.*;
import java.util.*;
import java.io.*;
import org.json.*;

// Runs as a Shizuku user service. Never accept arbitrary command lines.
// These operations run in the separately authorized Shizuku shell service.
// Do not request shell permissions from the foreground application.
@android.annotation.SuppressLint("MissingPermission")
public final class Control extends IControl.Stub {
    public void destroy(){ if(recorder!=null&&recorder.isAlive())record(2); System.exit(0); }
    private boolean run(String... args) throws Exception {
        java.lang.Process p = new ProcessBuilder(args).redirectErrorStream(true).start();
        if (!p.waitFor(3, java.util.concurrent.TimeUnit.SECONDS)) {
            p.destroyForcibly();
            return false;
        }
        return p.exitValue()==0;
    }
    public boolean set(String key,String value) {
        try {
            switch (key) {
                case "wifi": case "bluetooth":
                    if(!value.equals("enable") && !value.equals("disable")) return false;
                    return run("/system/bin/svc",key,value);
                case "fan_mode":
                    if (!value.matches("[145]")) return false;
                    break;
                case "performance_mode":
                    if (!value.matches("[012]")) return false;
                    break;
                case "min_refresh_rate": case "peak_refresh_rate":
                    float hz=Float.parseFloat(value);
                    if (!(hz>=24 && hz<=360)) return false;
                    break;
                default: return false;
            }
            return run("/system/bin/settings","put","system",key,value);
        } catch(Exception e) { return false; }
    }

    private Context shell;
    private synchronized Context context() throws Exception {
        if(shell==null){
            Class<?> at=Class.forName("android.app.ActivityThread");
            Object thread=at.getMethod("currentActivityThread").invoke(null);
            Context system=(Context)at.getMethod("getSystemContext").invoke(thread);
            shell=system.createPackageContext("com.android.shell",0);
        }
        return shell;
    }
    private WifiManager wifi() throws Exception {
        // A user service runs as the Android shell. Use that package for the Wi-Fi
        // service as the system context's application belongs to a different UID.
        Context caller=new ContextWrapper(context()){
            @Override public String getOpPackageName(){return "com.android.shell";}
            @Override public Context getApplicationContext(){return this;}
        };
        Class<?> api=Class.forName("android.net.wifi.IWifiManager");
        IBinder binder=(IBinder)Class.forName("android.os.ServiceManager").getMethod("getService",String.class).invoke(null,"wifi");
        Object service=Class.forName(api.getName()+"$Stub").getMethod("asInterface",IBinder.class).invoke(null,binder);
        return WifiManager.class.getConstructor(Context.class,api,Looper.class).newInstance(caller,service,Looper.getMainLooper());
    }
    private String error(Exception e){
        android.util.Log.w("SidekeyService","Operation unavailable: "+e.getClass().getSimpleName());
        return "Unavailable on this firmware";
    }
    private static String plain(String s){
        if(s==null)return "";
        return s.length()>1&&s.startsWith("\"")&&s.endsWith("\"")?s.substring(1,s.length()-1):s;
    }
    private static String quote(String s){
        return "\""+s.replace("\\","\\\\").replace("\"","\\\"")+"\"";
    }
    private static String security(String flags){
        if(flags.contains("EAP")||flags.contains("WEP")||flags.contains("WAPI"))return "Advanced";
        if(flags.contains("PSK"))return "WPA2";
        if(flags.contains("SAE"))return "WPA3";
        if(flags.contains("OWE"))return "OWE";
        return "Open";
    }
    @SuppressWarnings("deprecation")
    public String networks(boolean rescan){
        long token=Binder.clearCallingIdentity();
        try{
            WifiManager wifi=wifi();
            if(!wifi.isWifiEnabled())return "Wi-Fi is off";
            boolean started=rescan&&wifi.startScan();
            if(started)Thread.sleep(2400);
            WifiInfo info=wifi.getConnectionInfo();
            Map<String,Integer> saved=new LinkedHashMap<>();
            for(WifiConfiguration config:wifi.getConfiguredNetworks()){
                if(config.SSID!=null)saved.put(plain(config.SSID),config.networkId);
            }
            List<ScanResult> scans=new ArrayList<>(wifi.getScanResults());
            scans.sort((a,b)->Integer.compare(b.level,a.level));
            JSONArray rows=new JSONArray();
            Set<String> seen=new HashSet<>();
            if(info!=null&&info.getNetworkId()>=0){
                String name=plain(info.getSSID());
                seen.add(name);
                rows.put(new JSONObject().put("name",name).put("active",true));
            }
            for(ScanResult r:scans){
                String name=r.SSID;
                if(name==null||name.isEmpty()||!seen.add(name))continue;
                rows.put(new JSONObject().put("name",name).put("id",saved.getOrDefault(name,-1))
                    .put("type",security(r.capabilities)).put("db",r.level));
            }
            for(String name:saved.keySet())if(seen.add(name))
                rows.put(new JSONObject().put("name",name).put("id",saved.get(name)).put("type","Saved"));
            return new JSONObject().put("rows",rows).put("fresh",started).toString();
        }catch(Exception e){return error(e);}
        finally{Binder.restoreCallingIdentity(token);}
    }
    @SuppressWarnings("deprecation")
    public String join(String ssid,int id,String type,String password){
        long token=Binder.clearCallingIdentity();
        try{
            WifiManager wifi=wifi();
            if(!wifi.isWifiEnabled())return "Wi-Fi is off";
            if(id<0){
                WifiConfiguration network=new WifiConfiguration();
                network.SSID=quote(ssid);
                if("Open".equals(type))network.allowedKeyManagement.set(WifiConfiguration.KeyMgmt.NONE);
                else if("WPA2".equals(type)){
                    network.allowedKeyManagement.set(WifiConfiguration.KeyMgmt.WPA_PSK);
                    network.preSharedKey=password.matches("[0-9a-fA-F]{64}")?password:quote(password);
                }else if(Build.VERSION.SDK_INT>=30&&("WPA3".equals(type)||"OWE".equals(type))){
                    boolean sae="WPA3".equals(type);
                    network.setSecurityParams(sae?WifiConfiguration.SECURITY_TYPE_SAE:WifiConfiguration.SECURITY_TYPE_OWE);
                    if(sae)network.preSharedKey=quote(password);
                }else return "Use Android for this network type";
                id=wifi.addNetwork(network);
            }
            if(id<0||!wifi.enableNetwork(id,true))return "Connection request refused";
            for(int i=0;i<15;i++){
                Thread.sleep(800);
                WifiInfo current=wifi.getConnectionInfo();
                if(current!=null&&current.getNetworkId()==id&&current.getSupplicantState()==SupplicantState.COMPLETED)
                    return "Connected";
            }
            return "Not connected yet. Check signal and password.";
        }catch(Exception e){return error(e);}
        finally{Binder.restoreCallingIdentity(token);}
    }
    public String bluetooth(String address,boolean connect){
        long token=Binder.clearCallingIdentity();
        try{
            BluetoothDevice d=context().getSystemService(BluetoothManager.class).getAdapter().getRemoteDevice(address);
            if(d.getBondState()!=BluetoothDevice.BOND_BONDED)return "Pair the device first";
            Object result=BluetoothDevice.class.getMethod(connect?"connect":"disconnect").invoke(d);
            if(Boolean.FALSE.equals(result)||result instanceof Integer n&&n!=0)return "Bluetooth request refused";
            return connect?"Connection requested":"Disconnect requested";
        }catch(Exception e){return error(e);}
        finally{Binder.restoreCallingIdentity(token);}
    }
    private String output(String... args)throws Exception{
        java.lang.Process p=new ProcessBuilder(args).redirectErrorStream(true).start();
        try(BufferedReader reader=new BufferedReader(new InputStreamReader(p.getInputStream()))){
            StringBuilder b=new StringBuilder();
            String line;
            while((line=reader.readLine())!=null&&b.length()<2000000)b.append(line).append('\n');
            return b.toString();
        }finally{p.destroy();}
    }
    public String foreground(){
        try{
            for(String s:output("/system/bin/dumpsys","activity","activities").split("\n")){
                if(!s.contains("topResumedActivity=")&&!s.contains("mResumedActivity:"))continue;
                int slash=s.indexOf('/');
                if(slash>0)return s.substring(s.lastIndexOf(' ',slash)+1,slash);
            }
        }catch(Exception ignored){}
        return "";
    }
    public String tasks(int switchTo){
        long token=Binder.clearCallingIdentity();
        try{
            android.app.ActivityManager am=context().getSystemService(android.app.ActivityManager.class);
            JSONArray list=new JSONArray();
            for(android.app.ActivityManager.RunningTaskInfo task:am.getRunningTasks(24)){
                if(task.topActivity==null||task.id<0)continue;
                if(switchTo>=0&&task.id==switchTo){
                    if(Build.VERSION.SDK_INT>=29){
                        Object manager=Class.forName("android.app.ActivityTaskManager").getMethod("getService").invoke(null);
                        int status=(Integer)Class.forName("android.app.IActivityTaskManager")
                            .getMethod("startActivityFromRecents",int.class,Bundle.class).invoke(manager,task.id,null);
                        if(status<0)return "Could not switch tasks";
                    }else am.moveTaskToFront(task.id,0);
                    return "OK";
                }
                list.put(new JSONObject().put("id",task.id).put("app",task.topActivity.getPackageName()));
            }
            return switchTo<0?list.toString():"App is no longer running";
        }catch(Exception e){return error(e);}
        finally{Binder.restoreCallingIdentity(token);}
    }

    // Only Enter/Delete, only to the system overview. Recheck foreground here
    // because a queued action can outlive the accessibility window event.
    public boolean overviewKey(boolean dismiss){
        long token=Binder.clearCallingIdentity();
        try{
            Context ctx=context();
            android.app.ActivityManager am=ctx.getSystemService(android.app.ActivityManager.class);
            List<android.app.ActivityManager.RunningTaskInfo> top=am.getRunningTasks(1);
            if(top.isEmpty())return false;
            ComponentName task=top.get(0).topActivity;
            if(task==null||!RecentsSession.isOverview(task.getPackageName(),task.getClassName()))return false;
            android.content.pm.ApplicationInfo app=ctx.getPackageManager().getApplicationInfo(task.getPackageName(),0);
            if((app.flags&android.content.pm.ApplicationInfo.FLAG_SYSTEM)==0)return false;
            Object input=ctx.getSystemService(Context.INPUT_SERVICE);
            int code=dismiss?KeyEvent.KEYCODE_DEL:KeyEvent.KEYCODE_ENTER;
            long now=SystemClock.uptimeMillis();
            KeyEvent down=new KeyEvent(now,now,KeyEvent.ACTION_DOWN,code,0,0,-1,0,0,InputDevice.SOURCE_KEYBOARD);
            KeyEvent up=KeyEvent.changeAction(down,KeyEvent.ACTION_UP);
            if(Build.VERSION.SDK_INT>=33){
                java.lang.reflect.Method send=input.getClass().getMethod("injectInputEvent",InputEvent.class,int.class,int.class);
                return (boolean)send.invoke(input,down,1,app.uid)&&(boolean)send.invoke(input,up,1,app.uid);
            }
            java.lang.reflect.Method send=input.getClass().getMethod("injectInputEvent",InputEvent.class,int.class);
            return (boolean)send.invoke(input,down,1)&&(boolean)send.invoke(input,up,1);
        }catch(Exception e){error(e);return false;}
        finally{Binder.restoreCallingIdentity(token);}
    }

    private final ArrayList<File> sensors=new ArrayList<>();
    private boolean checked;
    private double temperature()throws Exception{
        if(!checked){
            checked=true;
            File[] zones=new File("/sys/class/thermal").listFiles();
            if(zones!=null)for(File zone:zones){
                if(!zone.getName().startsWith("thermal_zone"))continue;
                try(BufferedReader in=new BufferedReader(new FileReader(new File(zone,"type")))){
                    String name=in.readLine();
                    if(name!=null&&name.startsWith("cpu"))sensors.add(new File(zone,"temp"));
                }catch(IOException ignored){}
            }
        }
        double hottest=0;
        for(File file:sensors)try(BufferedReader in=new BufferedReader(new FileReader(file))){
            double t=Double.parseDouble(in.readLine())/1000;
            if(t>0&&t<130)hottest=Math.max(hottest,t);
        }catch(Exception ignored){}
        return hottest;
    }
    private String layer="";
    private long lastLayer;
    private double frames()throws Exception{
        long now=SystemClock.elapsedRealtime();
        if(layer.isEmpty()||now-lastLayer>5000){
            String app=foreground();
            lastLayer=now;layer="";
            if(app.isEmpty())return -1;
            for(String l:output("/system/bin/dumpsys","SurfaceFlinger","--list").split("\n")){
                if(!l.contains(app)||!l.contains("BLAST")||l.contains("Background"))continue;
                layer=l;
                if(l.contains("SurfaceView"))break;
            }
        }
        if(layer.isEmpty())return -1;
        String lines=output("/system/bin/dumpsys","SurfaceFlinger","--latency",layer);
        long end=System.nanoTime(),first=end,last=0;
        int count=0;
        for(String line:lines.split("\n")){
            String[] fields=line.trim().split("\\s+");
            if(fields.length<3)continue;
            long shown;
            try{shown=Long.parseLong(fields[1]);}catch(NumberFormatException ex){continue;}
            if(shown<=last||shown>end||end-shown>1_200_000_000L)continue;
            first=Math.min(first,shown);last=shown;count++;
        }
        return count<3||last==first||end-last>500_000_000L?-1:(count-1)*1e9/(last-first);
    }
    public synchronized String metrics(){
        double fps=-1,cpu=0;
        try{fps=frames();}catch(Exception ignored){}
        try{cpu=temperature();}catch(Exception ignored){}
        return Math.round(fps)+","+Math.round(cpu);
    }
    private java.lang.Process recorder;
    private int recorderPid;
    private File clip;
    public synchronized String record(int action){
        try{
            if(recorder!=null&&!recorder.isAlive())recorder=null;
            if(action==0)return recorder==null?"Idle":"Recording";
            if(action==1){
                if(recorder!=null)return "Recording";
                File dir=new File("/sdcard/Movies/Sidekey");
                if(!dir.isDirectory()&&!dir.mkdirs())return "Movies folder unavailable";
                clip=new File(dir,"Sidekey-"+System.currentTimeMillis()+".mp4");
                recorder=new ProcessBuilder("/system/bin/sh","-c",
                    "echo $$; exec /system/bin/screenrecord --time-limit 180 --bit-rate 12000000 \"$1\"",
                    "sidekey",clip.getAbsolutePath()).redirectErrorStream(true).start();
                BufferedReader in=new BufferedReader(new InputStreamReader(recorder.getInputStream()));
                recorderPid=Integer.parseInt(in.readLine());
                if(recorder.waitFor(350,java.util.concurrent.TimeUnit.MILLISECONDS))return "Recorder unavailable";
                return "Recording";
            }
            if(action==2&&recorder!=null){
                android.system.Os.kill(recorderPid,android.system.OsConstants.SIGINT);
                if(!recorder.waitFor(5,java.util.concurrent.TimeUnit.SECONDS))return "Still saving";
                recorder=null;
            }
            if(clip!=null&&clip.length()>0)return "Movies/Sidekey/"+clip.getName();
            return "No recording saved";
        }catch(Exception e){return error(e);}
    }
}
