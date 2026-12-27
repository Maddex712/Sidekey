package dev.maddex.sidekey;

import java.util.*;
import static dev.maddex.sidekey.BackGesture.Shortcut.*;
import static dev.maddex.sidekey.BackGesture.Action.*;

public class BackGestureTest {
    static final List<BackGesture.Action> results=new ArrayList<>();
    static final BackGesture g=new BackGesture(results::add);
    static void expect(BackGesture.Action... actions){
        if(!results.equals(Arrays.asList(actions)))throw new AssertionError("Unexpected "+results);
        results.clear();
    }
    static void tap(int key,long at){g.press(key,at,false);g.release(key,at+45,false);}
    static void migration(){
        for(BackGesture.Shortcut legacy:new BackGesture.Shortcut[]{HOME_TWO,HOME_THREE,HOME_HOLD,BOTH}){
            if(legacy.allowedForRecents())throw new AssertionError("Unsafe Recents option "+legacy);
            if(legacy.migrateRecents(EnumSet.of(BACK_TWO))!=BACK_HOLD)throw new AssertionError("Upgrade "+legacy);
            if(legacy.migrateRecents(EnumSet.of(BACK_HOLD))!=BACK_TWO)throw new AssertionError("Hold already taken");
            if(legacy.migrateRecents(EnumSet.of(BACK_TWO,BACK_HOLD))!=BACK_THREE)throw new AssertionError("Only triple available");
            if(legacy.migrateRecents(EnumSet.of(BACK_TWO,BACK_HOLD,BACK_THREE))!=OFF)throw new AssertionError("No free shortcut");
            g.configure(BACK_TWO,legacy,330,550);
            if(g.handles(1)||g.assigned(legacy))throw new AssertionError("Legacy Recents intercepted Home");
        }
        for(BackGesture.Shortcut valid:new BackGesture.Shortcut[]{BACK_TWO,BACK_THREE,BACK_HOLD,OFF}){
            if(!valid.allowedForRecents()||valid.migrateRecents(EnumSet.of(OFF))!=valid)
                throw new AssertionError("Custom shortcut changed "+valid);
        }
        if(BACK_HOLD.migrateRecents(EnumSet.of(BACK_TWO,BACK_HOLD))!=BACK_THREE)
            throw new AssertionError("Implicit default took an existing Back binding");
    }
    public static void main(String[] args){
        if(g.handles(1))throw new AssertionError("Default shortcuts intercepted Home");
        tap(0,0);g.advance(374);expect();g.advance(375);expect(BACK);
        tap(0,500);g.press(0,630,false);expect();
        g.release(0,710,false);expect(OPEN);g.advance(1200);expect();
        g.press(0,1300,true);g.release(0,1350,false);expect(RETURN);
        g.closed=1350;tap(0,1420);g.advance(1900);expect();
        g.press(0,2000,false);g.advance(2549);expect();
        g.advance(2550);expect(RECENTS);
        g.advance(2900);g.release(0,3200,false);g.advance(3600);expect();
        g.press(0,4000,false);g.release(0,4090,true);g.advance(5100);expect();
        g.press(0,5300,false);g.reset();g.advance(6200);g.release(0,6300,false);expect();
        tap(0,6500);g.press(0,6660,false);g.release(0,7300,false);expect(RECENTS);
        migration();
        g.configure(BACK_THREE,BACK_HOLD,220,350);
        tap(0,0);tap(0,150);tap(0,300);expect(OPEN);
        tap(0,900);tap(0,1010);g.advance(1300);expect(BACK);
        g.configure(BOTH,BACK_HOLD,330,550);
        for(int first=0;first<2;first++){
            g.press(first,0,false);g.press(1-first,160,false);expect(OPEN);
            g.advance(800);g.release(first,810,false);g.release(1-first,870,false);expect();
        }
        g.configure(BACK_HOLD,BACK_TWO,330,550);
        tap(0,0);tap(0,120);expect(RECENTS);
        g.press(0,500,false);g.release(0,1100,false);expect(OPEN);
        g.configure(BACK_TWO,BACK_THREE,330,550);
        tap(0,0);tap(0,140);expect();g.advance(600);expect(OPEN);
        tap(0,650);tap(0,810);tap(0,980);expect(RECENTS);
        // Other explicitly assigned Home gestures still work.
        g.configure(HOME_TWO,BACK_HOLD,330,550);g.bind(HOME_THREE,CAPTURE);
        tap(1,0);tap(1,140);expect();g.advance(600);expect(OPEN);
        tap(1,650);tap(1,810);tap(1,980);expect(CAPTURE);
        tap(1,1400);g.reset();g.advance(2100);expect();
        // Odin 3, hold followed by two short presses from the built-in Home button.
        g.configure(BACK_TWO,BACK_HOLD,330,550);g.bind(HOME_TWO,CAPTURE);
        g.press(1,0,false);g.release(1,1820,false);
        g.press(1,2007,false);g.release(1,2090,false);expect();
        g.press(1,2139,false);g.release(1,2222,false);g.advance(2700);expect(CAPTURE);
        // An isolated unassigned hold still goes Home.
        g.press(1,3200,false);g.release(1,4200,false);g.advance(4600);expect(HOME);
        g.bind(HOME_HOLD,MUTE);
        g.press(1,5000,false);g.release(1,5600,false);expect(MUTE);
        g.configure(OFF,OFF,330,550);
        if(g.handles(0)||g.handles(1))throw new AssertionError("Disabled shortcuts intercepted");
        g.bind(BACK_HOLD,CAPTURE);g.bind(BACK_TWO,MUTE);g.bind(HOME_THREE,SWITCH);g.bind(BOTH,RECORD);
        tap(0,0);tap(0,180);expect(MUTE);
        g.press(0,400,false);g.advance(960);g.release(0,1000,false);expect(CAPTURE);
        tap(1,1400);tap(1,1520);tap(1,1630);expect(SWITCH);
        g.press(0,1900,false);g.press(1,1950,false);g.release(0,2000,false);g.release(1,2100,false);expect(RECORD);
        System.out.println("Back shortcuts, Recents migration and optional Home checks passed");
    }
}
