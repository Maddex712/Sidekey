package dev.maddex.sidekey;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.*;
import android.os.*;
import android.provider.Settings;
import android.view.accessibility.AccessibilityEvent;
import android.widget.TextView;
import java.util.*;
import org.json.*;

final class GameRules {
    final Keys keys;
    String last="";
    final Handler handler=new Handler(Looper.getMainLooper());
    GameRules(Keys service){keys=service;}
    SharedPreferences prefs(){return Setup.prefs(keys);}
    Set<String> enabled(){return new HashSet<>(prefs().getStringSet("gamePackages",Collections.emptySet()));}
    boolean watchingProfiles;
    void watch(){
        watchingProfiles=!enabled().isEmpty();
        updateEvents();
    }
    void updateEvents(){
        AccessibilityServiceInfo info=keys.getServiceInfo();
        if(info==null)return;
        int types=watchingProfiles||keys.overview.listening()?AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED:0;
        if(Build.VERSION.SDK_INT>=34){
            int sources=keys.overview.active()?android.view.InputDevice.SOURCE_JOYSTICK:0;
            if(info.eventTypes==types&&info.getMotionEventSources()==sources)return;
            info.setMotionEventSources(sources);
        }else if(info.eventTypes==types)return;
        info.eventTypes=types;
        keys.setServiceInfo(info);
    }
    void window(AccessibilityEvent e){
        if(e.getEventType()!=AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED||e.getPackageName()==null)return;
        if(Build.VERSION.SDK_INT>=33&&e.getDisplayId()>0)return;
        String app=e.getPackageName().toString();
        if(app.equals("com.android.systemui")||app.equals("android"))return;
        if(app.equals(last))return;
        handler.removeCallbacksAndMessages(null);
        if(!enabled().contains(app)){last="";return;}
        handler.postDelayed(()->apply(app),550);
    }
    void apply(String app){
        String rule=prefs().getString("game:"+app,"");
        if(rule.isEmpty())return;
        Bridge.bind(keys);
        Bridge.queue.execute(()->{
            try{
                if(Bridge.helper==null||!app.equals(Bridge.helper.foreground()))return;
                JSONObject data=new JSONObject(rule);
                String mode=data.getString("performance_mode"),fan=data.getString("fan_mode");
                boolean ok=true;
                if(!mode.equals(Settings.System.getString(keys.getContentResolver(),"performance_mode"))){
                    ok=Bridge.set(keys,"performance_mode",mode);
                    Thread.sleep(500);
                }
                if(!fan.equals(Settings.System.getString(keys.getContentResolver(),"fan_mode")))
                    ok&=Bridge.set(keys,"fan_mode",fan);
                String id=data.optString("id");
                boolean success=ok;
                handler.post(()->{
                    if(!enabled().contains(app))return;
                    last=app;
                    if(!id.isEmpty())Tuning.active(keys,(current,limits)->{
                        if(app.equals(last)&&!id.equals(current)&&enabled().contains(app))Tuning.call(keys,id,()->{});
                    });
                    if(!success)Bridge.toast(keys,"Some hardware settings were unavailable");
                });
            }catch(Exception e){handler.post(()->Bridge.toast(keys,"Could not apply game profile"));}
        });
    }
    void remove(String name){
        Set<String> saved=enabled();saved.remove(name);
        prefs().edit().remove("game:"+name).putStringSet("gamePackages",saved).apply();
        if(name.equals(last))last="";
        watch();
    }
    void page(Panel p){
        int token=p.generation;
        TextView status=p.message("Checking the foreground app…");
        p.row(p.list,"Refresh","",()->p.show(9));
        Bridge.queue.execute(()->{
            String app;
            try{app=Bridge.helper.foreground();}catch(Exception e){app="";}
            String name=app;
            Bridge.ui.post(()->{
                if(!p.live(token))return;
                if(!p.ayn||name.isEmpty()||name.equals(keys.getPackageName())){
                    status.setText(R.string.profile_required);return;
                }
                String label=label(keys,name);
                status.setText(keys.getString(R.string.profile_status,label,p.performance(),p.fan()));
                Tuning.active(keys,(id,limits)->{
                    if(!p.live(token))return;
                    String preset="";
                    JSONArray profiles=Tuning.profiles(keys);
                    for(int i=0;i<profiles.length();i++){
                        JSONObject item=profiles.optJSONObject(i);
                        if(id.equals(item.optString("id")))preset=item.optString("name");
                    }
                    boolean use=!preset.isEmpty()&&!id.isEmpty();
                    status.append("\n"+(use?preset:"Keep current CPU limits"));
                    p.note("Save these settings for future launches. Sidekey checks foreground app names locally. Settings stay in effect after exit.");
                    p.row(p.list,enabled().contains(name)?"Update profile":"Save for this app","",()->{
                        try{
                            JSONObject data=new JSONObject().put("performance_mode",p.read("performance_mode",-1))
                                .put("fan_mode",p.read("fan_mode",-1)).put("id",use?id:"");
                            Set<String> saved=enabled();saved.add(name);
                            prefs().edit().putStringSet("gamePackages",saved).putString("game:"+name,data.toString()).apply();
                            last=name;watch();p.show(9);
                        }catch(Exception e){Bridge.toast(keys,"Could not save profile");}
                    });
                    if(enabled().contains(name))p.row(p.list,"Remove profile","",()->{remove(name);p.show(9);});
                });
            });
        });
    }
    static String label(Context c,String pkg){
        try{return c.getPackageManager().getApplicationLabel(c.getPackageManager().getApplicationInfo(pkg,0)).toString();}
        catch(Exception e){return pkg;}
    }
}
