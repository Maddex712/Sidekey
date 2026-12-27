package dev.maddex.sidekey;

import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Build;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

@SuppressWarnings({"MissingPermission","deprecation"})
final class Wireless {
    static final ExecutorService worker=Executors.newSingleThreadExecutor();
    final Panel p;
    JSONObject network;
    BluetoothDevice device;
    BroadcastReceiver receiver;
    boolean scanning;
    Wireless(Panel panel){p=panel;}
    static String[] permissions(){
        return Build.VERSION.SDK_INT>=31?new String[]{"android.permission.BLUETOOTH_SCAN","android.permission.BLUETOOTH_CONNECT"}
            :new String[]{"android.permission.ACCESS_COARSE_LOCATION","android.permission.ACCESS_FINE_LOCATION"};
    }
    static boolean allowed(Context c){
        for(String permission:permissions())if(c.checkSelfPermission(permission)!=PackageManager.PERMISSION_GRANTED)return false;
        return true;
    }
    void stop(){
        if(receiver!=null){
            p.c.unregisterReceiver(receiver);
            receiver=null;
        }
        if(scanning)try{adapter().cancelDiscovery();}catch(Exception ignored){}
        scanning=false;
    }
    boolean ready(){
        if(Bridge.helper!=null)return true;
        p.note("Start Shizuku and authorize Sidekey to browse networks.");p.setup();return false;
    }
    void wifi(){
        if(!ready())return;
        int token=p.generation;
        p.row(p.list,"Scan again","Wi-Fi",()->p.show(4));
        TextView status=p.message("Looking for networks…");
        worker.execute(()->{
            String response;
            try{response=Bridge.helper.networks(true);}catch(Exception e){response="Wi-Fi service unavailable";}
            String data=response;
            Bridge.ui.post(()->{
                if(!p.live(token))return;
                try{
                    JSONObject reply=new JSONObject(data);
                    JSONArray rows=reply.getJSONArray("rows");
                    status.setText(rows.length()==0?"No networks found":reply.optBoolean("fresh")?"Nearby and saved networks":"Last scan and saved networks");
                    for(int i=0;i<rows.length();i++){
                        JSONObject item=rows.getJSONObject(i);
                        String name=item.getString("name");
                        boolean current=item.optBoolean("active");
                        String detail=current?"Connected":item.optInt("id",-1)>=0?"Saved":item.optString("type");
                        p.row(p.list,name,detail+(current?"":"  ›"),()->{
                            if(current){Bridge.toast(p.c,"Already connected");return;}
                            network=item;p.show(10);
                        });
                    }
                }catch(Exception e){status.setText(data.startsWith("{")?"Could not read scan results":data);}
            });
        });
    }
    void join(){
        String name=network.optString("name"),type=network.optString("type");
        int id=network.optInt("id",-1),token=p.generation;
        p.note(name+(network.has("db")?"   ·   "+network.optInt("db")+" dBm":""));
        if(id<0&&type.equals("Advanced")){p.note("Enterprise and legacy security require Android network settings.");return;}
        boolean needs=id<0&&type.startsWith("WPA");
        EditText field=new EditText(p.c);
        if(needs){
            field.setHint("Password");
            field.setSingleLine();
            field.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
            field.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
            field.setTextColor(Surface.WHITE);field.setHintTextColor(Surface.MUTED);
            field.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
            p.list.addView(field,new LinearLayout.LayoutParams(-1,p.dp(54)));
            p.first=field;
        }
        TextView status=p.message(id>=0?"Use the saved connection?":type.equals("Open")?"This network is unsecured.":type+" network");
        p.row(p.list,"Connect","",()->{
            if(p.applying)return;
            String key=field.getText().toString();
            if(needs&&key.isEmpty()){field.requestFocus();return;}
            p.applying=true;
            status.setText("Connecting…");field.setText("");
            worker.execute(()->{
                String result;
                try{result=Bridge.helper.join(name,id,type,key);}catch(Exception e){result="Connection unavailable";}
                String message=result;
                Bridge.ui.post(()->{
                    p.applying=false;
                    if(!p.live(token))return;
                    status.setText(message);
                    if(message.equals("Connected"))p.back();
                });
            });
        });
        p.row(p.list,"Cancel","",p::back);
    }
    BluetoothAdapter adapter(){return p.c.getSystemService(BluetoothManager.class).getAdapter();}
    String name(BluetoothDevice d){
        String n=d.getName();
        return n==null||n.isEmpty()?d.getAddress():n;
    }
    void bluetooth(){
        try{discover();}catch(SecurityException e){stop();p.note("Allow Nearby devices in Sidekey setup.");p.setup();}
    }
    void discover(){
        if(!allowed(p.c)){p.note("Allow Nearby devices in Sidekey setup first.");p.setup();return;}
        BluetoothAdapter a=adapter();
        if(a==null||!a.isEnabled()){p.note("Bluetooth is off.");return;}
        int token=p.generation;
        p.row(p.list,"Scan again","Bluetooth",()->p.show(5));
        TextView status=p.message("Looking for devices…");
        Set<String> seen=new HashSet<>();
        java.util.function.Consumer<BluetoothDevice> add=d->{
            if(d==null||!p.live(token)||!seen.add(d.getAddress()))return;
            p.row(p.list,name(d),d.getBondState()==BluetoothDevice.BOND_BONDED?"Paired  ›":"Pair  ›",()->{device=d;p.show(11);});
        };
        for(BluetoothDevice d:a.getBondedDevices())add.accept(d);
        receiver=new BroadcastReceiver(){
            public void onReceive(Context c,Intent i){
                if(!p.live(token))return;
                if(BluetoothDevice.ACTION_FOUND.equals(i.getAction()))add.accept(i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE));
                else {scanning=false;status.setText(seen.isEmpty()?"No devices found. Put the device in pairing mode.":"Scan complete");}
            }
        };
        IntentFilter filter=new IntentFilter(BluetoothDevice.ACTION_FOUND);
        filter.addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED);
        if(Build.VERSION.SDK_INT>=33)p.c.registerReceiver(receiver,filter,Context.RECEIVER_EXPORTED);
        else p.c.registerReceiver(receiver,filter);
        if(!a.isDiscovering()){
            scanning=a.startDiscovery();
            if(!scanning)status.setText("Showing paired devices. Discovery unavailable.");
        }
    }
    void device(){
        if(!allowed(p.c)){p.note("Nearby devices access is off.");return;}
        int token=p.generation;
        boolean paired=device.getBondState()==BluetoothDevice.BOND_BONDED;
        p.note(name(device));
        TextView status=p.message(paired?"Paired":"Ready to pair");
        if(!paired){
            p.row(p.list,"Pair","",()->{
                if(device.createBond()){
                    status.setText("Confirm the Android pairing prompt.");
                    p.postDelayed(new Runnable(){
                        int attempts;
                        public void run(){
                            if(!p.live(token))return;
                            if(device.getBondState()==BluetoothDevice.BOND_BONDED){p.show(11);return;}
                            if(++attempts<35)p.postDelayed(this,1000);else status.setText("Pairing did not finish.");
                        }
                    },1000);
                }else status.setText("Pairing could not start.");
            });
        }else{
            for(boolean connect:new boolean[]{true,false}){
                p.row(p.list,connect?"Connect":"Disconnect","",()->{
                    String address=device.getAddress();
                    worker.execute(()->{
                        String response;
                        try{response=Bridge.helper.bluetooth(address,connect);}catch(Exception e){response="Connect Shizuku first";}
                        String message=response;
                        Bridge.ui.post(()->{if(p.live(token))status.setText(message);});
                    });
                });
            }
        }
    }
}
