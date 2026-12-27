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
    public static void main(String[] args){
        tap(0,0);g.advance(374);expect();g.advance(375);expect(BACK);
        tap(1,400);expect(HOME);
        tap(0,500);g.press(0,630,false);expect(OPEN);
        g.release(0,710,false);g.advance(1200);expect();
        g.press(0,1300,true);g.release(0,1350,false);expect(RETURN);
        g.closed=1350;tap(0,1420);g.advance(1900);expect();
        g.press(1,2000,false);g.advance(2549);expect();
        g.advance(2550);g.advance(2900);g.release(1,3200,false);expect(RECENTS);
        g.press(1,4000,false);g.release(1,4090,true);g.advance(5100);expect();
        g.configure(BACK_THREE,HOME_TWO,220,350);
        tap(0,0);tap(0,150);tap(0,300);expect(OPEN);
        tap(1,500);tap(1,660);expect(RECENTS);
        tap(0,900);tap(0,1010);g.advance(1300);expect(BACK);
        g.configure(BOTH,HOME_HOLD,330,550);
        for(int first=0;first<2;first++){
            g.press(first,0,false);g.press(1-first,160,false);expect(OPEN);
            g.advance(800);g.release(first,810,false);g.release(1-first,870,false);expect();
        }
        g.configure(BACK_HOLD,BACK_TWO,330,550);
        tap(0,0);tap(0,120);expect(RECENTS);
        g.press(0,500,false);g.release(0,1100,false);expect(OPEN);
        g.configure(HOME_TWO,HOME_THREE,330,550);
        tap(1,0);tap(1,140);expect();g.advance(600);expect(OPEN);
        tap(1,650);tap(1,810);tap(1,980);expect(RECENTS);
        tap(1,1400);g.reset();g.advance(2100);expect();
        g.configure(OFF,OFF,330,550);
        if(g.handles(0)||g.handles(1))throw new AssertionError("Disabled shortcuts intercepted");
        g.bind(BACK_HOLD,CAPTURE);g.bind(BACK_TWO,MUTE);g.bind(HOME_THREE,SWITCH);g.bind(BOTH,RECORD);
        tap(0,0);tap(0,180);expect(MUTE);
        g.press(0,400,false);g.advance(960);g.release(0,1000,false);expect(CAPTURE);
        tap(1,1400);tap(1,1520);tap(1,1630);expect(SWITCH);
        g.press(0,1900,false);g.press(1,1950,false);g.release(0,2000,false);g.release(1,2100,false);expect(RECORD);
        System.out.println("Back and Home shortcut checks passed");
    }
}
