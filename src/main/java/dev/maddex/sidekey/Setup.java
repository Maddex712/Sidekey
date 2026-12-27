package dev.maddex.sidekey;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import rikka.shizuku.Shizuku;
import org.json.JSONObject;
import java.util.*;
import dev.maddex.sidekey.BackGesture.Shortcut;

public class Setup extends Activity {
    static final String CT="com.aure.clustertune", PREFIX="com.twofortyfouram.locale.intent.",
        BUNDLE=PREFIX+"extra.BUNDLE", BLURB=PREFIX+"extra.BLURB";
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("actions",MODE_PRIVATE);}
    static boolean liveBlur(Context c){
        return prefs(c).getBoolean("liveBlur",false);
    }
    static Intent editor(){return new Intent(PREFIX+"action.EDIT_SETTING");}
    private final Shizuku.OnBinderReceivedListener ready=()->{if(!isDestroyed())render();};
    private final Shizuku.OnRequestPermissionResultListener listener=(code,result)->render();
    private Walkthrough tour;
    private void startTour(int step,boolean replay){
        tour=new Walkthrough(this,step,replay,()->{
            prefs(this).edit().putBoolean("tourDone",true).remove("tourStep").apply();
            tour=null;
            render();
        });
        setContentView(tour);
    }
    @Override protected void onSaveInstanceState(Bundle state){
        super.onSaveInstanceState(state);
        if(tour!=null){state.putInt("tour",tour.step());state.putBoolean("replay",tour.replay());}
    }
    @Override public void onBackPressed(){
        if(tour!=null)tour.back();else super.onBackPressed();
    }
    @Override public boolean dispatchKeyEvent(KeyEvent e){
        if(tour!=null&&e.getKeyCode()==KeyEvent.KEYCODE_BUTTON_B){
            if(e.getAction()==KeyEvent.ACTION_UP&&!e.isCanceled())tour.back();
            return true;
        }
        return super.dispatchKeyEvent(e);
    }
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] grants){
        super.onRequestPermissionsResult(request,permissions,grants);
        if(request==32)render();
    }
    public void onCreate(Bundle state){
        super.onCreate(state);
        Shizuku.addRequestPermissionResultListener(listener);
        Shizuku.addBinderReceivedListener(ready);
        getWindow().setStatusBarColor(Surface.INK);
        getWindow().setNavigationBarColor(Surface.INK);
        SharedPreferences saved=prefs(this);
        if(state!=null&&state.containsKey("tour"))startTour(state.getInt("tour"),state.getBoolean("replay"));
        else if(!saved.getBoolean("tourDone",false)){
            boolean update=false;
            try{
                PackageInfo info=getPackageManager().getPackageInfo(getPackageName(),0);
                update=info.firstInstallTime<info.lastUpdateTime;
            }catch(PackageManager.NameNotFoundException ignored){}
            if(update&&!saved.contains("tourStep"))saved.edit().putBoolean("tourDone",true).apply();
            else startTour(Math.min(Walkthrough.LAST,Math.max(0,saved.getInt("tourStep",0))),false);
        }
    }
    public void onWindowFocusChanged(boolean focus){
        super.onWindowFocusChanged(focus);
        if(focus&&tour!=null){
            tour.refresh();
            tour.postDelayed(()->{if(tour!=null)tour.refresh();},750);
        }else if(focus&&Keys.active!=null&&!shown){shown=true;render();}
    }
    boolean shown;
    public void onDestroy(){Shizuku.removeBinderReceivedListener(ready);Shizuku.removeRequestPermissionResultListener(listener);super.onDestroy();}
    public void onResume(){super.onResume();render();}
    private void render(){
        Bridge.bind(this);
        if(tour!=null){tour.refresh();return;}
        Surface s=new Surface(this);
        s.setFocusable(false);
        int inset=Math.max(s.dp(16),(getResources().getDisplayMetrics().widthPixels-s.dp(560))/2);
        s.setPadding(inset,s.dp(12),inset,s.dp(8));
        s.scroll();
        TextView title=s.label("Sidekey",29,Surface.WHITE);
        LinearLayout header=new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        TextView tutorial=s.label("Walkthrough",14,Surface.WHITE);
        tutorial.setPadding(s.dp(16),0,s.dp(16),0);
        tutorial.setOnClickListener(v->startTour(0,true));
        s.focus(tutorial);
        header.addView(tutorial,new LinearLayout.LayoutParams(-2,s.dp(42)));
        s.list.addView(header);
        s.heading("Button shortcuts");
        binding(s,0);
        binding(s,1);
        s.row(s.list,"More actions","Shortcuts  ›",()->{
            Dialog actions=new Dialog(this,android.R.style.Theme_Material_NoActionBar);
            Surface card=new Surface(this);card.scroll();
            card.heading("Additional button shortcuts");
            for(int i=2;i<actionsList.length;i++)binding(card,i);
            card.row(card.list,"Done","",actions::dismiss);
            actions.setContentView(card);
            actions.show();
            actions.getWindow().setLayout(Math.min(card.dp(460),getWindow().getDecorView().getWidth()),-1);
            actionsDialog=actions;
        });
        s.row(s.list,"Shortcut timing","Adjust  ›",this::timing);
        s.list.addView(s.label("Tap Back once to go back. In Recent apps, use the D-pad to browse, A to open and X to dismiss with Shizuku.",14,Surface.MUTED));
        s.heading("Quick access");
        s.row(s.list,"Open controls",Keys.active==null?"Enable shortcut first":"Try it  ›",()->{
            if(Keys.active!=null)Keys.active.show();
            else startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        });
        s.row(s.list,"Button access",Keys.active!=null?"Enabled":"Accessibility  ›",()->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        s.row(s.list,"Brightness access",Settings.System.canWrite(this)?"Allowed":"Allow  ›",()->s.open(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,Uri.parse("package:"+getPackageName()))));
        s.heading("Appearance");
        s.row(s.list,"Panel layout","Arrange  ›",()->Dashboard.editor(this));

        LinearLayout colors=s.row(s.list,"Colors",s.tint.name()+"  ›",()->{});
        s.icon((TextView)colors.getChildAt(0),"Colors");
        colors.setOnClickListener(v->showColors(s,colors));
        if(Build.VERSION.SDK_INT>=31){
            LinearLayout background=s.row(s.list,"Panel background",liveBlur(this)?"Live blur":"Tinted glass",()->{});
            background.setOnClickListener(v->{
                boolean enabled=!liveBlur(this);
                prefs(this).edit().putBoolean("liveBlur",enabled).apply();
                ((TextView)background.getChildAt(1)).setText(enabled?"Live blur":"Tinted glass");
            });
            s.list.addView(s.label("Use tinted glass if games flash or turn black behind the panel.",13,Surface.MUTED));
        }
        s.heading("Integrations");
        s.row(s.list,"Nearby devices",Wireless.allowed(this)?"Allowed":"Allow  ›",()->{
            if(!Wireless.allowed(this))requestPermissions(Wireless.permissions(),32);
        });
        s.row(s.list,"Game profiles","Manage  ›",()->{
            Set<String> saved=prefs(this).getStringSet("gamePackages",Collections.emptySet());
            if(saved.isEmpty()){
                new AlertDialog.Builder(this).setTitle("Game profiles").setMessage("Open Sidekey over a game. Choose Tools → Game profile to save the current performance mode, fan and active ClusterTune preset for that app.").setPositiveButton("OK",null).show();
                return;
            }
            String[] packages=saved.toArray(new String[0]);
            String[] names=new String[packages.length];
            for(int i=0;i<packages.length;i++)names[i]=GameRules.label(this,packages[i]);
            new AlertDialog.Builder(this).setTitle("Saved profiles").setItems(names,(d,n)->
                new AlertDialog.Builder(this).setTitle("Remove "+names[n]+"?").setPositiveButton("Remove",(dialog,button)->{
                    if(Keys.active!=null)Keys.active.rules.remove(packages[n]);
                    else{
                        Set<String> updated=new HashSet<>(saved);updated.remove(packages[n]);
                        prefs(this).edit().putStringSet("gamePackages",updated).remove("game:"+packages[n]).apply();
                    }
                }).setNegativeButton("Cancel",null).show()).show();
        });
        s.row(s.list,"Shizuku",Bridge.granted()?"Authorized":Shizuku.pingBinder()?"Authorize  ›":"Start Shizuku  ›",()->{
            if(Shizuku.pingBinder()&&!Bridge.granted())Shizuku.requestPermission(1);
            else {
                Intent i=getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");
                if(i==null)Bridge.toast(this,"Install Shizuku for protected controls");else s.open(i);
            }
        });
        s.list.addView(s.label("Optional ADB-level access for protected display, fan, performance and wireless switches.",13,Surface.MUTED));
        s.row(s.list,"ClusterTune presets",Tuning.profiles(this).length()==0?"Import  ›":"Refresh  ›",()->Tuning.call(this,null,()->{if(!isDestroyed())render();}));
        s.heading("Extra shortcuts");
        s.list.addView(s.label("Choose Apply profile in ClusterTune or another compatible automation plugin. Choose a slot again to replace or clear it.",14,Surface.MUTED));
        for(int i=0;i<4;i++){
            int slot=i;
            s.row(s.list,"Preset "+(i+1),prefs(this).getString("label"+i,"Assign  +"),()->choose(slot));
        }
        setContentView(s);
    }
    private Dialog actionsDialog;
    static final String[] actionsList={"Open Sidekey","Recent apps","Screenshot","Screen recording","Switch apps","Mute or unmute"};
    static final String[] actionKeys={"open","recent","capture","record","switch","mute"};
    static final BackGesture.Action[] extraActions={BackGesture.Action.CAPTURE,BackGesture.Action.RECORD,BackGesture.Action.SWITCH,BackGesture.Action.MUTE};
    private static final int RECENT=1;
    static Shortcut shortcut(SharedPreferences p,int index){
        Shortcut fallback=index==0?Shortcut.BACK_TWO:index==RECENT?Shortcut.BACK_HOLD:Shortcut.OFF;
        String saved=p.getString(actionKeys[index],fallback.name());
        Shortcut current=Shortcut.read(saved,fallback);
        if(index!=RECENT)return current;
        // The service can start before Setup. Resolve the old default here as
        // well as explicitly saved Home bindings so both see the same choice.
        EnumSet<Shortcut> taken=EnumSet.noneOf(Shortcut.class);
        for(int i=0;i<actionKeys.length;i++)if(i!=RECENT)taken.add(shortcut(p,i));
        Shortcut recent=current.migrateRecents(taken);
        if(!recent.name().equals(saved))p.edit().putString(actionKeys[index],recent.name()).apply();
        return recent;
    }
    private void binding(Surface s,int index){
        String label=actionsList[index];
        SharedPreferences p=prefs(this);
        LinearLayout row=s.row(s.list,label,shortcut(p,index).label+"  ›",()->{});
        row.setOnClickListener(v->{
            Shortcut current=shortcut(p,index);
            Dialog dialog=new Dialog(this,android.R.style.Theme_Material_NoActionBar);
            Surface card=new Surface(this);
            card.setBackground(card.tintedGlass());
            card.scroll();
            card.list.addView(card.label(label,21,Surface.WHITE));
            TextView note=card.label(index==RECENT?"Choose a Back shortcut for Recent apps.":
                "For Home + Back, press both together in either order.",13,Surface.MUTED);
            note.setPadding(card.dp(2),card.dp(6),card.dp(2),card.dp(12));
            card.list.addView(note);
            Shortcut[] choices=index==RECENT?
                new Shortcut[]{Shortcut.BACK_TWO,Shortcut.BACK_THREE,Shortcut.BACK_HOLD,Shortcut.OFF}:
                new Shortcut[]{Shortcut.BACK_TWO,Shortcut.HOME_TWO,Shortcut.BACK_THREE,Shortcut.HOME_THREE,
                    Shortcut.BACK_HOLD,Shortcut.HOME_HOLD,Shortcut.BOTH,Shortcut.OFF};
            LinearLayout pair=null;
            View selected=null;
            for(int i=0;i<choices.length;i++){
                Shortcut next=choices[i];
                if(i%2==0){
                    pair=new LinearLayout(this);
                    pair.setClipChildren(false);
                    card.list.addView(pair,new LinearLayout.LayoutParams(-1,-2));
                }
                TextView choice=card.label(next.label,14,Surface.WHITE);
                choice.setGravity(Gravity.CENTER);
                choice.setMinHeight(card.dp(48));
                choice.setPadding(card.dp(4),card.dp(6),card.dp(4),card.dp(6));
                card.focus(choice);
                if(next==current){
                    selected=choice;
                    choice.setCompoundDrawables(new Glyph(this,"check",Surface.WHITE,18),null,null,null);
                }
                LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(0,-2,1);
                size.leftMargin=i%2==1?card.dp(8):0;
                size.bottomMargin=card.dp(8);
                pair.addView(choice,size);
                choice.setOnClickListener(button->{
                    int conflict=-1;
                    for(int j=0;j<actionKeys.length;j++)if(j!=index&&next!=Shortcut.OFF&&shortcut(p,j)==next)conflict=j;
                    int other=conflict;
                    Shortcut replacement=other==RECENT&&!current.allowedForRecents()?Shortcut.OFF:current;
                    Runnable save=()->{
                        SharedPreferences.Editor edit=p.edit().putString(actionKeys[index],next.name());
                        if(other>=0)edit.putString(actionKeys[other],replacement.name());
                        edit.apply();
                        if(Keys.active!=null)Keys.active.reloadShortcuts();
                        dialog.dismiss();
                        if(actionsDialog!=null)actionsDialog.dismiss();
                        render();
                    };
                    if(other<0)save.run();
                    else if(replacement==Shortcut.OFF)new AlertDialog.Builder(this).setTitle("Move "+next.label+"?")
                        .setMessage("This turns off the shortcut for "+actionsList[other]+".")
                        .setPositiveButton("Move",(d,n)->save.run()).setNegativeButton("Cancel",null).show();
                    else new AlertDialog.Builder(this).setTitle("Swap with "+actionsList[other]+"?")
                        .setMessage(actionsList[other]+" will use "+replacement.label+".")
                        .setPositiveButton("Swap",(d,n)->save.run()).setNegativeButton("Cancel",null).show();
                });
            }
            card.row(card.list,"Cancel","",dialog::dismiss);
            dialog.setContentView(card);
            dialog.setCanceledOnTouchOutside(true);
            dialog.setOnKeyListener((d,key,e)->{
                if(key!=KeyEvent.KEYCODE_BUTTON_B)return false;
                if(e.getAction()==KeyEvent.ACTION_UP)dialog.dismiss();
                return true;
            });
            Window w=dialog.getWindow();
            w.setBackgroundDrawableResource(android.R.color.transparent);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setDimAmount(.76f);
            dialog.show();
            w.setLayout(Math.min(card.dp(436),getWindow().getDecorView().getWidth()-card.dp(24)),
                Math.min(card.dp(index==RECENT?260:372),getWindow().getDecorView().getHeight()-card.dp(24)));
            if(selected!=null)selected.requestFocus();
        });
    }
    private void timing(){
        SharedPreferences p=prefs(this);
        Surface sheet=new Surface(this);
        sheet.scroll();
        sheet.heading("Shortcut timing");
        sheet.list.addView(sheet.label("Tap interval controls how long Sidekey waits for another tap before sending a single press.",14,Surface.MUTED));
        timingRow(sheet,"Tap interval","gap",330,new int[]{220,270,330,400,500});
        timingRow(sheet,"Hold duration","hold",550,new int[]{350,450,550,700,900});
        sheet.row(sheet.list,"Restore default timing","330 / 550 ms",()->{
            p.edit().remove("gap").remove("hold").apply();
            if(Keys.active!=null)Keys.active.reloadShortcuts();
            timingDialog.dismiss();
        });
        timingDialog=new AlertDialog.Builder(this).setView(sheet).setPositiveButton("Done",null).create();
        timingDialog.show();
    }
    private AlertDialog timingDialog;
    private void timingRow(Surface sheet,String title,String key,int fallback,int[] times){
        SharedPreferences p=prefs(this);
        LinearLayout r=sheet.row(sheet.list,title,p.getInt(key,fallback)+" ms  ›",()->{});
        r.setOnClickListener(v->{
            String[] values=new String[times.length];
            for(int i=0;i<times.length;i++)values[i]=times[i]+" ms";
            new AlertDialog.Builder(this).setTitle(title).setSingleChoiceItems(values,
                Arrays.binarySearch(times,p.getInt(key,fallback)),(dialog,n)->{
                    p.edit().putInt(key,times[n]).apply();
                    if(Keys.active!=null)Keys.active.reloadShortcuts();
                    ((TextView)r.getChildAt(1)).setText(values[n]);
                    dialog.dismiss();
                }).setNegativeButton("Cancel",null).show();
        });
    }
    private void showColors(Surface home,LinearLayout row){
        Dialog dialog=new Dialog(this,android.R.style.Theme_Material_NoActionBar);
        Surface card=new Surface(this);
        card.setBackground(card.tintedGlass());
        LinearLayout header=new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(card.dp(8),0,card.dp(6),0);
        header.addView(card.label("Colors",23,Surface.WHITE),new LinearLayout.LayoutParams(0,-1,1));
        TextView done=card.label("Done",16,Surface.WHITE);
        done.setGravity(Gravity.CENTER);
        done.setOnClickListener(v->dialog.dismiss());
        done.setBackground(card.glass(Glass.Kind.BUTTON));
        header.addView(done,new LinearLayout.LayoutParams(card.dp(72),card.dp(38)));
        card.addView(header,new LinearLayout.LayoutParams(-1,card.dp(48)));
        card.scroll();
        card.setPadding(card.dp(16),card.dp(4),card.dp(16),card.dp(4));
        card.tint.editor(card);
        dialog.setContentView(card);
        dialog.setCanceledOnTouchOutside(true);
        dialog.setOnKeyListener((d,key,event)->{
            if(key!=KeyEvent.KEYCODE_BUTTON_B)return false;
            if(event.getAction()==KeyEvent.ACTION_UP&&!event.isCanceled())dialog.dismiss();
            return true;
        });
        dialog.setOnDismissListener(d->{
            home.tint.reload();
            home.icon((TextView)row.getChildAt(0),"Colors");
            TextView value=(TextView)row.getChildAt(1);
            value.setText(card.tint.name());
            row.requestFocus();
        });
        Window w=dialog.getWindow();
        w.setBackgroundDrawableResource(android.R.color.transparent);
        w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        w.setDimAmount(.78f);
        dialog.show();
        w.setLayout(Math.min(card.dp(448),getWindow().getDecorView().getWidth()-card.dp(24)),
                    Math.min(card.dp(380),getWindow().getDecorView().getHeight()-card.dp(24)));
        card.first.requestFocus();
    }
    private void choose(int slot){
        List<ResolveInfo> plugins=getPackageManager().queryIntentActivities(editor(),0);
        List<String> names=new ArrayList<>();
        for(ResolveInfo p:plugins)names.add(p.loadLabel(getPackageManager()).toString());
        if(plugins.isEmpty()){Bridge.toast(this,"No compatible preset plugin installed");return;}
        names.add("Clear shortcut");
        new AlertDialog.Builder(this).setTitle("Preset "+(slot+1)).setItems(names.toArray(new String[0]),(dialog,n)->{
            if(n==plugins.size()){
                prefs(this).edit().remove("label"+slot).remove("data"+slot).remove("pkg"+slot).apply();
                render();return;
            }
            ActivityInfo a=plugins.get(n).activityInfo;
            prefs(this).edit().putString("pending"+slot,a.packageName).apply();
            try{startActivityForResult(editor().setClassName(a.packageName,a.name),slot);}
            catch(Exception e){Bridge.toast(this,"Plugin unavailable");}
        }).show();
    }
    protected void onActivityResult(int slot,int code,Intent data){
        super.onActivityResult(slot,code,data);
        if(code!=RESULT_OK||data==null)return;
        try{
            Bundle b=data.getBundleExtra(BUNDLE);
            JSONObject values=new JSONObject();
            for(String key:b.keySet()){
                Object v=b.get(key);
                if(!(v instanceof String||v instanceof Integer||v instanceof Boolean))throw new IllegalArgumentException();
                values.put(key,v);
            }
            String name=data.getStringExtra(BLURB);
            prefs(this).edit().putString("data"+slot,values.toString()).putString("pkg"+slot,prefs(this).getString("pending"+slot,null))
                .putString("label"+slot,name==null?"Preset "+(slot+1):name).apply();
        }catch(Exception e){Bridge.toast(this,"Unsupported preset format");}
    }
    static void fire(Context c,int slot){
        try{
            JSONObject values=new JSONObject(prefs(c).getString("data"+slot,""));
            Bundle b=new Bundle();
            Iterator<String> keys=values.keys();
            while(keys.hasNext()){
                String k=keys.next();Object v=values.get(k);
                if(v instanceof String)b.putString(k,(String)v);
                if(v instanceof Integer)b.putInt(k,(Integer)v);
                if(v instanceof Boolean)b.putBoolean(k,(Boolean)v);
            }
            String pkg=prefs(c).getString("pkg"+slot,null);
            if(pkg==null)throw new IllegalArgumentException();
            Intent i=new Intent(PREFIX+"action.FIRE_SETTING").setPackage(pkg).putExtra(BUNDLE,b).addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
            if(CT.equals(pkg))i.setClassName(pkg,pkg+".plugin.PluginFireReceiver");
            c.sendBroadcast(i);
            Bridge.toast(c,"Preset sent to "+(CT.equals(pkg)?"ClusterTune":pkg));
        }catch(Exception e){Bridge.toast(c,"Reassign this preset in Sidekey");}
    }
}
