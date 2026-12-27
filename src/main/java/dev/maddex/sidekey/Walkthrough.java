package dev.maddex.sidekey;

import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

// Created by Setup with saved progress and a completion callback. Never inflated from XML.
@android.annotation.SuppressLint("ViewConstructor")
final class Walkthrough extends Surface {
    static final int LAST=4;
    private final Setup app;
    private final Dusk dusk=new Dusk();
    private final LinearLayout content,steps;
    private final TextView next,previous;
    private final ScrollView scroll;
    private final boolean wide;
    private final Runnable finish;
    private final boolean replay;
    private int page,volume=48;
    private boolean connected,brightness,nearby;
    private View primary;
    Walkthrough(Setup setup,int start,boolean replay,Runnable finish){
        super(setup);
        this.app=setup;this.finish=finish;this.replay=replay;
        wide=getResources().getConfiguration().screenWidthDp>=650;
        setClickable(false);
        setFocusable(false);
        setDescendantFocusability(FOCUS_AFTER_DESCENDANTS);
        setBackground(dusk);
        int edge=dp(wide?32:18);
        setPadding(edge,dp(6),edge,dp(9));
        LinearLayout head=line();
        TextView brand=label("Sidekey",19,WHITE);
        brand.setCompoundDrawables(new Glyph(c,"Sidekey setup",tint.accent(),24),null,null,null);
        brand.setCompoundDrawablePadding(dp(9));
        head.addView(brand,new LayoutParams(0,-2,1));
        TextView skip=button(replay?"Close tour":"Skip tour",finish);
        head.addView(skip,new LayoutParams(-2,dp(40)));
        addView(head,new LayoutParams(-1,dp(52)));
        scroll=new ScrollView(c);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setFocusable(false);
        content=new LinearLayout(c);
        content.setOrientation(wide?HORIZONTAL:VERTICAL);
        content.setGravity(Gravity.CENTER_VERTICAL);
        content.setClipChildren(false);
        content.setPadding(dp(2),dp(6),dp(2),dp(6));
        scroll.addView(content);
        addView(scroll,new LayoutParams(-1,0,1));
        LinearLayout foot=line();
        steps=line();
        foot.addView(steps,new LayoutParams(0,-2,1));
        previous=button("Back",this::back);
        foot.addView(previous,new LayoutParams(-2,dp(44)));
        next=button("Next",()->{if(page==LAST)finish.run();else display(page+1,true);});
        LayoutParams size=new LayoutParams(-2,dp(44));size.leftMargin=dp(10);
        foot.addView(next,size);
        addView(foot,new LayoutParams(-1,dp(58)));
        display(start,false);
    }
    int step(){return page;}
    boolean replay(){return replay;}
    void refresh(){
        if(connected!=(Keys.active!=null)||brightness!=Settings.System.canWrite(c)||nearby!=Wireless.allowed(c))
            display(page,false);
    }
    void back(){if(page>0)display(page-1,true);else finish.run();}
    private LinearLayout line(){
        LinearLayout l=new LinearLayout(c);l.setGravity(Gravity.CENTER_VERTICAL);l.setClipChildren(false);return l;
    }
    private TextView button(String name,Runnable action){
        TextView t=label(name,14,WHITE);
        t.setGravity(Gravity.CENTER);t.setPadding(dp(16),0,dp(16),0);
        t.setOnClickListener(v->action.run());focus(t);
        return t;
    }
    @Override void focus(View v){
        super.focus(v);
        focusOnTouch(v);
    }
    private void access(){
        if(Keys.active!=null)Keys.active.show();
        else app.startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
    }
    private void display(int n,boolean animate){
        int old=page;page=n;
        content.animate().cancel();
        if(!replay)Setup.prefs(c).edit().putInt("tourStep",page).apply();
        connected=Keys.active!=null;brightness=Settings.System.canWrite(c);nearby=Wireless.allowed(c);
        primary=next;
        steps.removeAllViews();
        for(int i=0;i<=LAST;i++){
            View mark=new View(c);
            int shade=i==page?tint.accent():i<page?0xffb8b4d2:0x55ffffff;
            mark.setBackground(gradient(android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,4,shade,shade));
            LayoutParams lp=new LayoutParams(dp(i==page?25:7),dp(7));lp.rightMargin=dp(6);
            steps.addView(mark,lp);
        }
        steps.setContentDescription("Step "+(n+1)+" of "+(LAST+1));
        next.setText(n==0?"Start tour":n==LAST?"Finish":"Next");
        previous.setVisibility(n==0?GONE:VISIBLE);
        content.removeAllViews();
        LinearLayout left=new LinearLayout(c);
        left.setOrientation(VERTICAL);left.setGravity(Gravity.CENTER_VERTICAL);
        left.setClipChildren(false);
        if(!wide){
            left.setBackground(glass(Glass.Kind.SHEET));
            left.setPadding(dp(18),dp(16),dp(18),dp(16));
        }
        content.addView(left,wide?new LayoutParams(0,-2,.49f):new LayoutParams(-1,-2));
        BackGesture.Shortcut shortcut=Setup.shortcut(Setup.prefs(c),0);
        String gesture=shortcut.label;
        String[] topics={"Welcome","Button access","Practice","Optional access","Your setup"};
        String[] titles={"Stay in the game","Open Sidekey","Try the sliders","Pick your controls",connected?"Ready to play":"One last step"};
        String[] text={
            "Try the panel here, then adjust brightness, volume and performance while you play.",
            connected?(shortcut==BackGesture.Shortcut.OFF?"The shortcut is off. Choose one under Button shortcuts in settings.":gesture+" to open the panel. Press B to close it. In Recent apps, browse with the D-pad, press A to open or X to dismiss with Shizuku."):
            "In Android Accessibility, choose Sidekey and turn it on. Sidekey handles your button shortcuts locally. It doesn’t read your screen.",
            "Drag the sliders or use the D-pad. Up and down select a row. Left and right adjust it. Only this scene changes.",
            "Choose what to enable now. You can come back later for hardware controls with Shizuku or CPU presets with ClusterTune.",
            connected?"Open Tools to check FPS or save a game profile. In the app, use Appearance to change colors and pin controls.":"Enable Sidekey in Accessibility when you’re ready to use it in a game. You can always find this tour in the app."
        };
        TextView topic=label(topics[n],14,tint.accent());
        left.addView(topic);
        TextView heading=label(titles[n],wide?30:25,WHITE);
        heading.setLetterSpacing(-.02f);heading.setPadding(0,dp(5),0,dp(8));
        left.addView(heading);
        TextView body=label(text[n],15,0xffe4e3f0);
        body.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));body.setLineSpacing(dp(3),1);
        left.addView(body);
        if(n==1||n==LAST){
            TextView tryIt=button(connected?"Open live panel":"Open Accessibility",this::access);
            LayoutParams lp=new LayoutParams(-2,dp(44));lp.topMargin=dp(14);
            left.addView(tryIt,lp);
        }
        if(wide)content.addView(new View(c),new LayoutParams(0,1,.51f));
        LinearLayout card=new LinearLayout(c);
        card.setOrientation(VERTICAL);card.setClipChildren(false);
        card.setPadding(dp(14),dp(14),dp(14),dp(14));
        card.setBackground(tintedGlass());lift(card,32,4);
        int width=Math.min(249,getResources().getConfiguration().screenWidthDp/3);
        LayoutParams cp=new LayoutParams(wide?dp(width):-1,-2);
        if(!wide)cp.topMargin=dp(14);
        content.addView(card,cp);
        if(n==1){
            caption(card,"Button shortcuts");
            shortcut(card,gesture,"Sidekey");
            shortcut(card,Setup.shortcut(Setup.prefs(c),1).label,"Recent apps");
            TextView status=label(connected?"Button access enabled":"Waiting for access",13,connected?tint.accent():MUTED);
            status.setPadding(dp(6),dp(5),0,0);card.addView(status);
        }else if(n==LAST){
            caption(card,"Tools");
            feature(card,"Hardware","Monitor","FPS, temperature and power");
            feature(card,"ClusterTune","Game profile","Save your settings per game");
            feature(card,"Sidekey setup","Panel layout","Pin or hide controls");
        }else if(n==3){
            caption(card,"Permissions");
            option(card,"Brightness",brightness?"Allowed":"Allow",()->{
                if(!brightness)app.startActivity(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,Uri.parse("package:"+c.getPackageName())));
            });
            option(card,"Nearby devices",nearby?"Allowed":"Allow",()->{
                if(!nearby)app.requestPermissions(Wireless.permissions(),32);
            });
            TextView note=label("Brightness changes the system setting. Nearby devices lets you browse Bluetooth gear.",12,MUTED);
            note.setPadding(dp(5),dp(4),dp(5),0);card.addView(note);
        }else{
            caption(card,"Sidekey");
            View light=slider(card,true);
            slider(card,false);
            if(n==2)primary=light;
            TextView hint=label("Practice panel",13,MUTED);
            hint.setGravity(Gravity.CENTER);hint.setPadding(0,dp(4),0,dp(2));card.addView(hint);
        }
        scroll.scrollTo(0,0);
        if(animate){
            content.setAlpha(.35f);content.setTranslationX(dp(n>old?16:-16));
            content.animate().alpha(1).translationX(0).setDuration(205).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
        }else if(n==0){
            card.setTranslationX(dp(60));card.setAlpha(0);
            card.animate().alpha(1).translationX(0).setDuration(400).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
        }
        post(()->{if(isAttachedToWindow())primary.requestFocus();});
    }
    private void caption(LinearLayout card,String name){
        TextView h=label(name,17,WHITE);
        h.setPadding(dp(6),0,0,dp(12));card.addView(h);
    }
    private void feature(LinearLayout card,String glyph,String name,String note){
        LinearLayout line=line();
        ImageView image=new ImageView(c);
        image.setImageDrawable(new Glyph(c,glyph,tint.accent(),21));
        line.addView(image,new LayoutParams(dp(28),dp(28)));
        LinearLayout words=new LinearLayout(c);words.setOrientation(VERTICAL);
        shortcut(words,name,note);
        line.addView(words,new LayoutParams(0,-2,1));
        card.addView(line);
    }
    private void shortcut(LinearLayout card,String action,String target){
        TextView text=label(action,15,WHITE);
        text.setPadding(dp(8),dp(5),0,0);card.addView(text);
        TextView caption=label(target,13,MUTED);
        caption.setPadding(dp(8),0,0,dp(8));card.addView(caption);
    }
    private void option(LinearLayout card,String label,String value,Runnable action){
        LinearLayout row=row(card,label,value,action);
        row.setPadding(dp(10),0,dp(8),0);
    }
    private View slider(LinearLayout card,boolean brightness){
        LinearLayout r=line();
        r.setPadding(dp(10),0,dp(10),0);
        String name=brightness?"Brightness":"Media volume";
        ImageView icon=new ImageView(c);icon.setImageDrawable(new Glyph(c,name,tint.icon(),19));
        r.addView(icon,new LayoutParams(dp(20),dp(20)));
        TextView percent=label("",12,WHITE);
        percent.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
        GlassSlider slider=new GlassSlider(c,"Practice "+name,tint.accent());
        slider.setMax(100);slider.setProgress(brightness?dusk.light:volume);
        percent.setText(c.getString(R.string.percent_value,slider.getProgress()));
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar b){r.requestFocus();}
            public void onStopTrackingTouch(SeekBar b){}
            public void onProgressChanged(SeekBar b,int value,boolean user){
                if(brightness){dusk.light=value;dusk.invalidateSelf();}else volume=value;
                percent.setText(c.getString(R.string.percent_value,value));b.invalidate();
            }
        });
        LayoutParams lp=new LayoutParams(0,-1,1);lp.leftMargin=dp(6);r.addView(slider,lp);
        r.addView(percent,new LayoutParams(dp(39),-1));
        focus(r);
        r.setOnKeyListener((v,k,e)->{
            if(k==96||k==23||k==66){
                if(e.getAction()==KeyEvent.ACTION_UP&&!e.isCanceled())next.performClick();
                return true;
            }
            if(k!=21&&k!=22)return false;
            if(e.getAction()==KeyEvent.ACTION_DOWN)slider.setProgress(slider.getProgress()+(k==22?5:-5));
            return true;
        });
        LayoutParams size=new LayoutParams(-1,dp(48));size.bottomMargin=dp(8);card.addView(r,size);
        return r;
    }
}
