package dev.maddex.sidekey;

import android.content.*;
import android.graphics.drawable.*;
import static android.graphics.drawable.GradientDrawable.Orientation.*;
import android.hardware.display.DisplayManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.function.*;
import org.json.*;

final class Panel extends Surface {
    final Runnable close;
    final ContentResolver cr;
    final AudioManager audio;
    final TextView title;
    final LinearLayout help;
    final ImageView nav;
    final TextView tools;
    final Keys keys;
    final Wireless wireless=new Wireless(this);
    final ArrayDeque<Integer> history=new ArrayDeque<>();
    final ScrollView scroll;
    final boolean ayn=Build.MODEL.equalsIgnoreCase("AYN Thor")||Build.MODEL.equalsIgnoreCase("Odin3");
    int page, generation;
    boolean applying;
    final List<Runnable> hardwareSync=new ArrayList<>();
    @Override void focus(View v){
        super.focus(v);
        v.setFocusableInTouchMode(true);
        v.setOnTouchListener((item,e)->{
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN)item.requestFocus();
            return false;
        });
    }
    Panel(Context context,Runnable dismiss,int destination){
        super(context);
        close=dismiss;keys=(Keys)context;
        cr=c.getContentResolver();
        audio=c.getSystemService(AudioManager.class);
        setPadding(dp(14),dp(8),dp(14),dp(5));
        lift(this,32,8);
        LinearLayout head=new LinearLayout(c);
        nav=new ImageView(c);nav.setImageDrawable(new Glyph(c,"back",MINT,22));nav.setScaleType(ImageView.ScaleType.CENTER);
        nav.setBackground(glass(Glass.Kind.CIRCLE));
        nav.setOnClickListener(v->back());
        nav.setContentDescription("Previous page");
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(6),0,dp(3),0);
        LayoutParams backSize=new LayoutParams(dp(35),dp(35));
        backSize.rightMargin=dp(8);
        head.addView(nav,backSize);
        title=label("Sidekey",21,WHITE);

        title.setMaxLines(1);
        title.setAutoSizeTextTypeUniformWithConfiguration(14,21,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        title.setTypeface(android.graphics.Typeface.create("sans-serif-medium",android.graphics.Typeface.NORMAL));
        head.addView(title,new LayoutParams(0,-1,1));
        tools=label("Tools",13,WHITE);
        tools.setGravity(Gravity.CENTER);
        tools.setCompoundDrawables(new Glyph(c,"tools",tint.icon(),17),null,null,null);
        tools.setCompoundDrawablePadding(dp(4));
        tools.setPadding(dp(9),0,dp(10),0);
        focus(tools);
        tools.setOnClickListener(v->show(6));
        LayoutParams toolSize=new LayoutParams(-2,dp(35));
        toolSize.rightMargin=dp(9);
        head.addView(tools,toolSize);
        int battery=c.getSystemService(BatteryManager.class).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
        TextView charge=label(battery>=0&&battery<=100?battery+"%":"",13,WHITE);
        Glyph cell=new Glyph(c,"battery",battery<16?0xffffb067:MINT,18);
        cell.setLevel(Math.min(100,Math.max(0,battery))*100);
        charge.setCompoundDrawables(cell,null,null,null);
        charge.setCompoundDrawablePadding(dp(5));
        head.addView(charge,new LayoutParams(-2,-1));
        ImageView x=new ImageView(c);x.setImageDrawable(new Glyph(c,"close",MUTED,20));
        x.setContentDescription("Close");
        x.setScaleType(ImageView.ScaleType.CENTER);x.setOnClickListener(v->close.run());
        x.setBackground(glass(Glass.Kind.CIRCLE));
        LayoutParams closeSize=new LayoutParams(dp(35),dp(35));
        closeSize.leftMargin=dp(11);
        head.addView(x,closeSize);
        addView(head,new LayoutParams(-1,dp(54)));
        scroll();
        scroll=(ScrollView)list.getParent();
        help=new LinearLayout(c);
        help.setGravity(Gravity.CENTER);
        View hairline=new View(c);hairline.setBackground(gradient(LEFT_RIGHT,0,0x00ffffff,0x50ffffff,0x36ffffff,0x00ffffff));
        addView(hairline,new LayoutParams(-1,1));
        addView(help,new LayoutParams(-1,dp(34)));
        page=destination;
        show(destination);
    }
    void hint(String key,String text){
        TextView cap=label(key,12,INK);
        cap.setGravity(Gravity.CENTER);
        cap.setBackground(key.equals("A")?gradient(TOP_BOTTOM,9,tint.accent(),tint.accent())
            :gradient(TOP_BOTTOM,9,0xffeeeeef,0xffeeeeef));
        lift(cap,9,2);
        help.addView(cap,new LayoutParams(dp(key.length()>1?32:18),dp(18)));
        TextView t=label(text,12,WHITE);t.setPadding(dp(5),0,dp(12),0);
        help.addView(t);
    }
    boolean live(int token){return generation==token&&isAttachedToWindow();}
    @Override protected void onDetachedFromWindow(){
        generation++;wireless.stop();keys.monitor.leave();
        super.onDetachedFromWindow();
    }
    void back(){if(history.isEmpty())close.run();else render(history.pop());}
    void show(int next){
        if(page!=next)history.push(page);
        render(next);
    }
    void render(int next){
        wireless.stop();keys.monitor.leave();
        int prev=page;
        page=next;
        int token=++generation;
        hardwareSync.clear();
        list.removeAllViews();
        first=null;
        nav.setVisibility(page==0?GONE:VISIBLE);
        tools.setVisibility(page==0?VISIBLE:GONE);
        title.setText(new String[]{"Sidekey","Hardware","ClusterTune","Connections","Wi-Fi","Bluetooth",
            "Tools","Monitor","Switch apps","Game profile","Join network","Device","Record screen"}[page]);
        hints(false);
        View target=null;
        if(page==0){
            for(int id:Dashboard.order(c)){
                View item=control(id);
                if((id==2&&prev==0&&list.getChildCount()<=3)||(prev==id-1&&id>=2&&id<=4))target=item;
            }
            if(prev==6)target=tools;
        }else if(page==1)hardware();
        else if(page==2)tuning();
        else if(page==3)connections();
        else if(page==4)wireless.wifi();
        else if(page==5)wireless.bluetooth();
        else if(page==6){
            for(int id=5;id<Dashboard.names.length;id++){
                View item=control(id);
                item.setMinimumHeight(dp(48));
                ((LayoutParams)item.getLayoutParams()).bottomMargin=dp(6);
                if(prev==id+2)target=item;
            }
            List<Integer> visible=Dashboard.order(c);
            for(int i=0;i<=4;i++)if(!visible.contains(i))control(i);
        }else if(page==7)keys.monitor.page(this);
        else if(page==8)switchApps();
        else if(page==9)keys.rules.page(this);
        else if(page==10)wireless.join();
        else if(page==11)wireless.device();
        else if(page==12){
            note("Record the screen without audio for up to three minutes. Notifications and other apps can appear in the video. Reopen Tools to stop.");
            row(list,"Start recording","",()->{
                close.run();Bridge.ui.postDelayed(()->{if(Keys.active==keys&&keys.getSystemService(PowerManager.class).isInteractive())keys.monitor.record(true);},350);
            });
            row(list,"Cancel","",this::back);
        }
        View selected=target==null?first:target;
        if(selected!=null){
            selected.post(()->{if(generation==token){scroll.scrollTo(0,0);selected.requestFocus();}});
        }
        if(prev!=page){
            list.animate().cancel();
            list.setTranslationX(dp(prev==0?30:-30));
            list.setAlpha(.5f);
            list.animate().translationX(0).alpha(1).setDuration(140).start();
        }
    }
    String performance(){return switch(read("performance_mode",-1)){
        case 0->"Standard";case 1->"Performance";case 2->"High";default->"Custom";};}
    String fan(){return switch(read("fan_mode",-1)){
        case 1->"Quiet";case 4->"Smart";case 5->"Sport";default->"Custom";};}
    TextView message(String s){
        TextView t=label(s,13,MUTED);t.setPadding(dp(3),dp(7),dp(3),dp(12));list.addView(t);return t;
    }
    void note(String s){message(s);}
    View control(int id){
        String name=Dashboard.names[id];
        int stream=AudioManager.STREAM_MUSIC;
        switch(id){
            case 0:return slider(list,name,255,Math.max(1,read("screen_brightness",128)),v->{
                if(!Settings.System.canWrite(c)){
                    launch(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,Uri.parse("package:"+c.getPackageName())));return;
                }
                try{Settings.System.putInt(cr,"screen_brightness",Math.max(1,v));}
                catch(Exception e){Bridge.toast(c,"Brightness unavailable");}
            });
            case 1:return slider(list,name,audio.getStreamMaxVolume(stream),audio.getStreamVolume(stream),v->{
                try{audio.setStreamVolume(stream,v,0);}catch(Exception e){Bridge.toast(c,"Volume unavailable");}
            });
            case 2:
                Display display=c.getSystemService(DisplayManager.class).getDisplay(0);
                return module(1,name,ayn?performance()+" · "+fan():Math.round(display.getRefreshRate())+" Hz");
            case 3:
                int count=Tuning.profiles(c).length();
                return module(2,name,count==0?"Set up":count==1?"1 preset":count+" presets");
            case 4:return module(3,name,"Wi-Fi & Bluetooth");
            case 5:return module(7,name,"FPS & battery");
            case 6:return module(9,name,"Save settings");
            case 7:return module(8,name,"Running");
            case 8:return row(list,name,"Capture",()->{
                close.run();
                Bridge.ui.postDelayed(()->{
                    if(Build.VERSION.SDK_INT<28||!keys.performGlobalAction(Keys.GLOBAL_ACTION_TAKE_SCREENSHOT))
                        Bridge.toast(c,"Screenshot unavailable");
                },350);
            });
            case 9:return row(list,name,keys.monitor.recording?"Stop":"Start  ›",()->{
                if(keys.monitor.recording){close.run();keys.monitor.record(false);}else show(12);
            });
            default:
                boolean muted=audio.isStreamMute(stream);
                return row(list,muted?"Unmute":"Mute","Media",()->{
                    try{audio.adjustStreamVolume(stream,muted?AudioManager.ADJUST_UNMUTE:AudioManager.ADJUST_MUTE,0);show(page);}
                    catch(RuntimeException e){Bridge.toast(c,"Volume unavailable");}
                });
        }
    }
    void switchApps(){
        int token=generation;
        row(list,"Recent apps","Android  ›",()->{close.run();keys.performGlobalAction(Keys.GLOBAL_ACTION_RECENTS);});
        TextView status=message("Looking up running apps…");
        post(()->Bridge.queue.execute(()->{
            String result;
            try{result=Bridge.helper.tasks(-1);}catch(Exception e){result="";}
            String response=result;
            Bridge.ui.post(()->{
                if(!live(token))return;
                try{
                    JSONArray tasks=new JSONArray(response);
                    status.setText("Running apps");
                    for(int i=0;i<tasks.length();i++){
                        JSONObject task=tasks.getJSONObject(i);
                        int id=task.getInt("id");
                        String pkg=task.getString("app");
                        row(list,GameRules.label(c,pkg),"Switch",()->{
                            close.run();
                            Bridge.queue.execute(()->{
                                try{if("OK".equals(Bridge.helper.tasks(id)))return;}catch(Exception ignored){}
                                Bridge.ui.post(()->keys.performGlobalAction(Keys.GLOBAL_ACTION_RECENTS));
                            });
                        });
                    }
                }catch(Exception e){status.setText("Connect Shizuku for individual app shortcuts.");}
            });
        }));
    }
    void setup(){row(list,"Sidekey setup","Open   ›",()->launch(new Intent(c,Setup.class)));}
    void hardware(){
        if(Bridge.helper==null){
            Bridge.bind(c);
            note("Connect Shizuku to change hardware settings here.");
            row(list,"Quick Settings","Open   ›",()->{close.run();((Keys)c).performGlobalAction(Keys.GLOBAL_ACTION_QUICK_SETTINGS);});
            setup();
            postDelayed(()->{if(page==1&&isAttachedToWindow()&&Bridge.helper!=null)show(1);},800);
            return;
        }
        if(ayn){
            choice("Performance","performance_mode",new int[]{0,1,2},new String[]{"Standard","Performance","High"});
            choice("Fan","fan_mode",new int[]{1,4,5},new String[]{"Quiet","Smart","Sport"});
        }else note("Fan and performance modes require AYN Thor or Odin 3 firmware.");
        Display d=c.getSystemService(DisplayManager.class).getDisplay(0);
        TreeMap<Integer,Float> rates=new TreeMap<>();
        for(Display.Mode m:d.getSupportedModes())if(m.getPhysicalWidth()==d.getMode().getPhysicalWidth()&&m.getPhysicalHeight()==d.getMode().getPhysicalHeight())
            rates.put(Math.round(m.getRefreshRate()),m.getRefreshRate());
        if(rates.size()>1){
            ArrayList<Integer> options=new ArrayList<>(rates.keySet());
            String peak="peak_refresh_rate",min="min_refresh_rate";
            picker("Refresh rate",options.stream().map(h->h+" Hz").toArray(String[]::new),()->{
                try{return options.indexOf(Math.round(Settings.System.getFloat(cr,peak,d.getRefreshRate())));}
                catch(Exception e){return options.indexOf(Math.round(d.getRefreshRate()));}
            },n->{
                String hz=Float.toString(rates.get(options.get(n)));
                if(!ayn)return Bridge.set(c,peak,hz);
                String old=Settings.System.getString(cr,peak);
                if(!Bridge.set(c,peak,hz))return false;
                if(Bridge.set(c,min,hz))return true;
                if(old!=null)Bridge.set(c,peak,old);
                return false;
            });
        }else note("Fixed refresh rate");
        View settings=row(list,"Sidekey setup","Open   ›",()->launch(new Intent(c,Setup.class)));
        ((LayoutParams)settings.getLayoutParams()).topMargin=dp(16);
    }
    void choice(String label,String key,int[] ids,String[] names){
        picker(label,names,()->{
            int value=read(key,-1);
            for(int i=0;i<ids.length;i++)if(ids[i]==value)return i;
            return -1;
        },n->Bridge.set(c,key,""+ids[n]));
    }
    void picker(String name,String[] names,IntSupplier readIndex,IntPredicate setIndex){
        heading(name);
        LinearLayout r=new LinearLayout(c);
        r.setPadding(dp(5),dp(5),dp(5),dp(5));
        focus(r);
        list.addView(r,new LayoutParams(-1,dp(57)));
        TextView[] buttons=new TextView[names.length];
        Runnable sync=()->{
            int current=readIndex.getAsInt();
            for(int i=0;i<names.length;i++){
                buttons[i].setTextColor(i==current?INK:WHITE);
                buttons[i].setBackground(i==current?glass(Glass.Kind.SELECTION):null);
                lift(buttons[i],13,i==current?3:0);
            }
        };
        IntConsumer change=next->{
            if(applying||next==readIndex.getAsInt())return;
            applying=true;
            r.setAlpha(.65f);
            Bridge.update(c,()->setIndex.test(next),()->{
                applying=false;r.setAlpha(1);
                hardwareSync.forEach(Runnable::run);
                Bridge.ui.postDelayed(()->hardwareSync.forEach(Runnable::run),550);
                if(readIndex.getAsInt()!=next)Bridge.toast(c,"Setting did not change");
            });
        };
        for(int i=0;i<names.length;i++){
            int index=i;
            TextView t=buttons[i]=label(names[i],13,WHITE);
            t.setGravity(Gravity.CENTER);
            t.setOnClickListener(v->{r.requestFocus();change.accept(index);});
            t.setFocusable(false);
            r.addView(t,new LayoutParams(0,-1,1));
        }
        sync.run();
        hardwareSync.add(sync);
        r.setOnKeyListener((v,k,e)->{
            if(k!=21 && k!=22 && k!=96 && k!=23 && k!=66)return false;
            if(e.getAction()==0&&e.getRepeatCount()==0){
                int current=readIndex.getAsInt();
                int next=k==21?Math.max(0,current-1):k==22?Math.min(current+1,names.length-1):(current+1)%names.length;
                change.accept(next);
            }
            return true;
        });
    }
    void tuning(){
        JSONArray profiles=Tuning.profiles(c);
        int token=generation;
        if(profiles.length()==0){note("Import your ClusterTune profiles in Sidekey setup.");setup();return;}
        TextView status=label("Reading CPU limits…",13,MUTED);
        icon(status,"ClusterTune");
        status.setPadding(dp(3),dp(6),0,dp(16));list.addView(status);
        Map<String,TextView> values=new LinkedHashMap<>();
        Runnable update=()->Tuning.active(c,(id,limits)->{
            if(generation!=token)return;
            status.setText(limits);
            values.forEach((key,t)->{
                t.setText(key.equals(id)?"●   Active":"Apply");
                t.setTextColor(key.equals(id)?MINT:MUTED);
            });
        });
        for(int i=0;i<profiles.length();i++){
            JSONObject p=profiles.optJSONObject(i);
            String id=p.optString("id");
            LinearLayout r=row(list,p.optString("name"),"Apply",()->{
                if(applying)return;
                applying=true;status.setText("Applying "+p.optString("name")+"…");
                Tuning.call(c,id,()->{applying=false;update.run();});
            });
            values.put(id,(TextView)r.getChildAt(1));
        }
        update.run();
        for(int i=0;i<4;i++){
            int slot=i;
            String name=Setup.prefs(c).getString("label"+i,null);
            if(name!=null) row(list,name,"Apply  ›",()->Setup.fire(c,slot));
        }
        row(list,"Manage profiles","ClusterTune  ›",()->{
            Intent i=c.getPackageManager().getLaunchIntentForPackage(Setup.CT);
            if(i!=null) launch(i);else Bridge.toast(c,"Install ClusterTune to manage profiles");
        });
    }
    void connections(){
        heading("Browse");
        row(list,"Wi-Fi","Networks  ›",()->show(4));
        row(list,"Bluetooth","Devices  ›",()->show(5));
        if(Bridge.helper==null){note("Connect Shizuku to manage networks here.");setup();}
        else{
            heading("Radio power");
            radio("Wi-Fi","wifi",Settings.ACTION_WIFI_SETTINGS);
            radio("Bluetooth","bluetooth",Settings.ACTION_BLUETOOTH_SETTINGS);
        }
    }
    void radio(String title,String key,String action){
        BooleanSupplier on=()->Settings.Global.getInt(cr,key+"_on",0)==1;
        LinearLayout r=row(list,title,"",()->launch(new Intent(action)));
        TextView val=(TextView)r.getChildAt(1);
        Runnable sync=()->{
            val.setText((on.getAsBoolean()?"●   On":"○   Off")+(Bridge.helper==null?"  ›":""));
            val.setTextColor(on.getAsBoolean()?MINT:MUTED);
        };
        sync.run();
        if(Bridge.helper!=null){
            r.setOnClickListener(v->{
                if(r.getTag()!=null)return;
                r.setTag(true);
                boolean enable=!on.getAsBoolean();
                val.setText("Switching…");
                Bridge.update(c,()->Bridge.set(c,key,enable?"enable":"disable"),new Runnable(){
                    int attempts;
                    public void run(){
                        if(on.getAsBoolean()!=enable&&++attempts<12){Bridge.ui.postDelayed(this,350);return;}
                        r.setTag(null);sync.run();
                        if(on.getAsBoolean()!=enable)Bridge.toast(c,title+" did not change");
                    }
                });
            });
        }
    }

    void launch(Intent intent){close.run();open(intent);}
    int read(String key,int def){
        try{return Settings.System.getInt(cr,key,def);}catch(Exception e){return def;}
    }
    void hints(boolean vertical){
        help.removeAllViews();
        if(vertical)hint("‹  ›","Adjust");
        else if(page==1)hint("‹  ›","Adjust");
        if(!vertical)hint("A",page==1?"Cycle":page==2?"Apply":"Select");
        hint("B",page==0?"Close":"Back");
    }
    View module(int destination,String name,String summary){
        LinearLayout tile=row(list,name,summary+"  ›",()->show(destination));
        tile.setMinimumHeight(dp(56));
        TextView value=(TextView)tile.getChildAt(1);
        // Give the text its natural width. Single-line scrolling clipped the
        // leading glyph when the chevron occupied part of a wrap-content view.
        value.setPadding(dp(4),dp(2),dp(2),dp(2));
        value.setMaxWidth(dp(132));
        value.setHorizontallyScrolling(false);
        if(destination==1&&page==0&&list.getChildCount()==3)((LayoutParams)tile.getLayoutParams()).topMargin=dp(12);
        tile.setOnFocusChangeListener((v,on)->{if(on)hints(false);});
        return tile;
    }
    View slider(LinearLayout parent,String title,int max,int initial,IntConsumer update){
        LinearLayout r=new LinearLayout(c);
        r.setPadding(dp(16),0,dp(16),0);
        r.setGravity(Gravity.CENTER_VERTICAL);
        ImageView glyph=new ImageView(c);
        glyph.setImageDrawable(new Glyph(c,title,tint.icon(),22));
        r.addView(glyph,new LayoutParams(dp(22),dp(22)));
        TextView percent=label("",13,WHITE);
        percent.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
        percent.setText(Math.round(100f*initial/Math.max(1,max))+"%");
        SeekBar bar=new GlassSlider(c,title,tint.accent());
        if(title.equals("Brightness"))bar.setMin(1);
        bar.setMax(max);bar.setProgress(initial);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar b){r.requestFocus();}
            public void onStopTrackingTouch(SeekBar b){}
            public void onProgressChanged(SeekBar b,int v,boolean fromUser){
                percent.setText(Math.round(100f*v/Math.max(1,max))+"%");
                b.invalidate();
                update.accept(v);
            }
        });
        LayoutParams track=new LayoutParams(0,-1,1);
        track.leftMargin=dp(12);
        track.rightMargin=dp(4);
        r.addView(bar,track);
        percent.setMinWidth(dp(40));
        r.addView(percent,new LayoutParams(-2,-1));
        r.setId(View.generateViewId());
        r.setOnFocusChangeListener((v,on)->{if(on)hints(true);});
        focus(r);r.setFocusableInTouchMode(true);
        r.setOnKeyListener((view,key,e)->{
            if(key!=21 && key!=22)return false;
            if(e.getAction()==0){
                int step=Math.max(1,Math.round(max/20f));
                int current=bar.getProgress();
                int target=current+(key==21?-step:step);
                bar.setProgress(Math.min(max,Math.max(title.equals("Brightness")?1:0,target)));
            }
            return true;
        });
        LayoutParams size=new LayoutParams(-1,dp(56));
        size.bottomMargin=dp(8);
        parent.addView(r,size);
        return r;
    }
}
