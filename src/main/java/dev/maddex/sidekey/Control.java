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
    private final ShellServices services;
    // Shizuku 13+ supplies a Context. Older servers require the no-arg constructor.
    public Control(Context context){services=new ShellServices(context);}
    public Control(){this(null);}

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
            WifiManager wifi=services.wifi();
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
            WifiManager wifi=services.wifi();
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
            BluetoothDevice d=services.context().getSystemService(BluetoothManager.class).getAdapter().getRemoteDevice(address);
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
            android.app.ActivityManager am=services.context().getSystemService(android.app.ActivityManager.class);
            JSONArray list=new JSONArray();
            List<android.app.ActivityManager.RunningTaskInfo> tasks=am.getRunningTasks(24);
            for(android.app.ActivityManager.RunningTaskInfo task:tasks){
                if(task.topActivity==null||task.id<0)continue;
                if(switchTo>=0&&task.id==switchTo){
                    return services.switchTask(am,task,tasks.get(0).id);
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
            Context ctx=services.context();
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
    private long nextScan;
    private static String readLine(File file)throws IOException{
        try(BufferedReader in=new BufferedReader(new FileReader(file))){return in.readLine();}
    }
    private double temperature()throws Exception{
        long now=SystemClock.elapsedRealtime();
        if(now>=nextScan){
            nextScan=now+60000;
            sensors.clear();
            File[] zones;
            try{zones=new File("/sys/class/thermal").listFiles();}
            catch(SecurityException ignored){zones=null;}
            if(zones!=null)for(File zone:zones){
                if(!zone.getName().startsWith("thermal_zone"))continue;
                try{
                    if(Performance.cpuZone(readLine(new File(zone,"type"))))sensors.add(new File(zone,"temp"));
                }catch(IOException|SecurityException ignored){}
            }
        }
        double hottest=0;
        for(File file:sensors)try{
            hottest=Math.max(hottest,Performance.degrees(readLine(file)));
        }catch(IOException|SecurityException ignored){}
        if(hottest>0)return hottest;
        return Performance.thermalCpu(output("/system/bin/dumpsys","-t","1","thermalservice"));
    }

    private final Performance.FrameSampler sampler=new Performance.FrameSampler();
    private long nextLayers;
    private String monitorApp(){
        // Some firmware omits topResumedActivity from dumpsys activity.
        long token=Binder.clearCallingIdentity();
        try{
            android.app.ActivityManager am=services.context().getSystemService(android.app.ActivityManager.class);
            ComponentName top=am.getRunningTasks(1).get(0).topActivity;
            if(top!=null)return top.getPackageName();
        }catch(Exception ignored){}
        finally{Binder.restoreCallingIdentity(token);}
        return foreground();
    }
    private int frameRate(String name){
        try{
            String dump=output("/system/bin/dumpsys","-t","1","SurfaceFlinger","--latency",name);
            return Performance.fps(dump,System.nanoTime());
        }catch(Exception ignored){return -1;}
    }
    private int frames()throws Exception{
        long now=SystemClock.elapsedRealtime();
        if(now>=nextLayers){
            String app=monitorApp();
            String dump=app.isEmpty()?"":output("/system/bin/dumpsys","-t","1","SurfaceFlinger","--list");
            sampler.update(Performance.layers(app,dump));
            nextLayers=now+5000;
        }
        return sampler.sample(this::frameRate);
    }
    public synchronized String metrics(){
        int fps=-1;
        double cpu=0;
        try{fps=frames();}catch(Exception ignored){}
        try{cpu=temperature();}catch(Exception ignored){}
        return fps+","+Math.round(cpu);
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
                File dir=new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),"Sidekey");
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
