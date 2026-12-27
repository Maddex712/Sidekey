package dev.maddex.sidekey;

import android.content.*;
import android.view.*;
import android.widget.*;
import java.util.*;

final class Dashboard {
    static final String[] names={"Brightness","Media volume","Hardware","ClusterTune","Connections",
        "Monitor","Game profile","Switch apps","Screenshot","Screen recording","Mute"};
    static final String DEFAULT="0,1,2,3,4";
    static ArrayList<Integer> order(Context c){
        ArrayList<Integer> list=new ArrayList<>();
        for(String item:Setup.prefs(c).getString("dashboard",DEFAULT).split(",")){
            try{
                int id=Integer.parseInt(item);
                if(id>=0&&id<names.length&&!list.contains(id))list.add(id);
            }catch(NumberFormatException ignored){}
        }
        return list;
    }
    static void editor(Setup a){
        android.app.Dialog dialog=new android.app.Dialog(a,android.R.style.Theme_Material_NoActionBar);
        Surface s=new Surface(a);
        s.scroll();
        ArrayList<Integer> ids=order(a);
        class Editor {
            void show(int selected){
                s.list.removeAllViews();s.first=null;
                s.list.addView(s.label("Panel layout",24,Surface.WHITE));
                s.heading("Pinned controls appear first. Hidden items stay in Tools.");
                ArrayList<Integer> all=new ArrayList<>(ids);
                for(int i=0;i<names.length;i++)if(!ids.contains(i))all.add(i);
                View focus=null;
                for(int id:all){
                    int position=ids.indexOf(id);
                    LinearLayout row=s.row(s.list,names[id],position<0?"Hidden":(position+1)+"  ·  Pinned",()->{
                        String[] options=position<0?new String[]{"Pin to top","Add to bottom"}:new String[]{"Pin to top","Move up","Move down","Hide"};
                        new android.app.AlertDialog.Builder(a).setTitle(names[id]).setItems(options,(d,n)->{
                            if(n==3&&ids.size()==1){Bridge.toast(a,"Keep at least one visible control");return;}
                            ids.remove(Integer.valueOf(id));
                            if(n!=3){
                                int next=n==0?0:position<0?ids.size():position+(n==1?-1:1);
                                ids.add(Math.max(0,Math.min(next,ids.size())),id);
                            }
                            Setup.prefs(a).edit().putString("dashboard",android.text.TextUtils.join(",",ids)).apply();
                            show(id);
                        }).show();
                    });
                    if(id==selected)focus=row;
                }
                s.row(s.list,"Reset layout","",()->{
                    Setup.prefs(a).edit().remove("dashboard").apply();ids.clear();ids.addAll(order(a));show(0);
                });
                if(focus!=null){View target=focus;target.post(target::requestFocus);}
            }
        }
        new Editor().show(-1);
        s.row(s,"Done","",dialog::dismiss);
        dialog.setContentView(s);
        dialog.setOnKeyListener((d,key,e)->{
            if(key!=KeyEvent.KEYCODE_BUTTON_B)return false;
            if(e.getAction()==KeyEvent.ACTION_UP)dialog.dismiss();
            return true;
        });
        dialog.show();
        dialog.getWindow().setLayout(Math.min(s.dp(468),a.getWindow().getDecorView().getWidth()),-1);
    }
}
