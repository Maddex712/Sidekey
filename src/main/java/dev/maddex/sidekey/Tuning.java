package dev.maddex.sidekey;

import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import org.json.*;
import java.util.concurrent.*;

final class Tuning {
    private static final ExecutorService io=Executors.newSingleThreadExecutor();
    private static final Uri API=Uri.parse("content://com.aure.clustertune.api");
    static void call(Context c,String id,Runnable done){
        io.execute(()->{
            String message;
            try{
                Bundle reply=c.getContentResolver().call(API,id==null?"profile.list":"profile.apply",id,null);
                if(reply==null)throw new IllegalStateException();
                if(!reply.getBoolean("ok"))message=reply.getString("message","Check ClusterTune access");
                else if(id==null){
                    JSONArray profiles=new JSONObject(reply.getString("data")).getJSONArray("profiles");
                    JSONArray shortcuts=new JSONArray();
                    for(int i=0;i<profiles.length();i++){
                        JSONObject p=profiles.getJSONObject(i);
                        shortcuts.put(new JSONObject().put("id",p.getString("id")).put("name",p.getString("name")));
                    }
                    Setup.prefs(c).edit().putString("profiles",shortcuts.toString()).apply();
                    message=profiles.length()+" shortcuts imported";
                }else message="ClusterTune applied profile";
            }catch(Exception e){message="Check ClusterTune installation and app access";}
            String result=message;
            Bridge.ui.post(()->{Bridge.toast(c,result);done.run();});
        });
    }
    static void active(Context c,java.util.function.BiConsumer<String,String> done){
        io.execute(()->{
            String id="", summary="Could not read active profile";
            try {
                Bundle reply=c.getContentResolver().call(API,"state.get",null,null);
                if(reply.getBoolean("ok")){
                    JSONObject data=new JSONObject(reply.getString("data"));
                    JSONObject profile=data.optJSONObject("profile");
                    id=profile==null?"":profile.optString("id");
                    StringBuilder line=new StringBuilder("CPU  ");
                    JSONArray cpu=data.getJSONArray("cpu");
                    for(int i=0;i<cpu.length();i++){
                        if(i>0)line.append("  /  ");
                        line.append(cpu.getJSONObject(i).optInt("max_khz")/1000);
                    }
                    summary=line+" MHz";
                    if(profile==null)summary="Custom  ·  "+summary;
                }else summary=reply.getString("message",summary);
            }catch(Exception ignored){}
            String active=id, text=summary;
            Bridge.ui.post(()->done.accept(active,text));
        });
    }
    static JSONArray profiles(Context c){
        try{return new JSONArray(Setup.prefs(c).getString("profiles","[]"));}
        catch(JSONException e){return new JSONArray();}
    }
}
