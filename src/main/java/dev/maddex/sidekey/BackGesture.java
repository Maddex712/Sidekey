package dev.maddex.sidekey;

import java.util.function.Consumer;

/** Hardware-only recognition. All times use the input event's uptime clock. */
final class BackGesture {
    enum Action { BACK, HOME, OPEN, RECENTS, RETURN, CAPTURE, RECORD, SWITCH, MUTE }
    enum Shortcut {
        BACK_TWO("Double-tap Back",0,2), BACK_THREE("Triple-tap Back",0,3), BACK_HOLD("Hold Back",0,1),
        HOME_TWO("Double-tap Home",1,2), HOME_THREE("Triple-tap Home",1,3), HOME_HOLD("Hold Home",1,1),
        BOTH("Home + Back",2,0), OFF("Off",-1,0);
        final String label;
        final int key,count;
        Shortcut(String label,int key,int count){this.label=label;this.key=key;this.count=count;}
        static Shortcut read(String name,Shortcut fallback){
            try{return valueOf(name);}catch(IllegalArgumentException ex){return fallback;}
        }
        boolean allowedForRecents(){return key==BACK||this==OFF;}
        // Old installs could use Home or the two-button chord. Never take a
        // Back gesture away from another action when migrating those installs.
        Shortcut migrateRecents(java.util.Set<Shortcut> taken){
            if(this==OFF||allowedForRecents()&&!taken.contains(this))return this;
            if(!taken.contains(BACK_HOLD))return BACK_HOLD;
            if(!taken.contains(BACK_TWO))return BACK_TWO;
            if(!taken.contains(BACK_THREE))return BACK_THREE;
            return OFF;
        }
    }
    static final int BACK=0,HOME=1;
    static final long NEVER=Long.MAX_VALUE;
    static final class Button {
        boolean down,used,inside;
        int taps;
        long pressedAt,releasedAt,due=NEVER;
        void clear(){down=used=inside=false;taps=0;due=NEVER;}
    }
    final Button[] buttons={new Button(),new Button()};
    final Consumer<Action> send;
    final java.util.EnumMap<Shortcut,Action> bindings=new java.util.EnumMap<>(Shortcut.class);
    long gap=330,hold=550,closed=-1;
    BackGesture(Consumer<Action> send){this.send=send;configure(Shortcut.BACK_TWO,Shortcut.BACK_HOLD,330,550);}
    void configure(Shortcut panel,Shortcut tasks,long interval,long duration){
        reset();
        bindings.clear();
        bind(panel,Action.OPEN);bind(tasks,Action.RECENTS);
        gap=interval;hold=duration;
    }
    void bind(Shortcut s,Action action){
        if(action==Action.RECENTS&&!s.allowedForRecents())return;
        if(s!=Shortcut.OFF)bindings.putIfAbsent(s,action);
    }
    void reset(){for(Button b:buttons)b.clear();closed=-1;}
    boolean assigned(Shortcut s){return bindings.containsKey(s);}
    boolean matches(int key,int count){
        for(Shortcut s:bindings.keySet())if(s.key==key&&s.count==count)return true;
        return false;
    }
    boolean handles(int key){
        for(Shortcut s:bindings.keySet())if(s.key==key||s==Shortcut.BOTH)return true;
        return buttons[key].down;
    }
    void fire(int key,int count){
        for(Button b:buttons){
            b.used=b.down;
            b.due=NEVER;b.taps=0;
        }
        for(Shortcut s:bindings.keySet())if(s.key==key&&s.count==count){
            send.accept(bindings.get(s));
            break;
        }
    }
    void finish(int key){
        Button b=buttons[key];
        int taps=b.taps;
        b.clear();
        if(taps>=2&&matches(key,taps))fire(key,taps);
        else if(taps>0)send.accept(key==HOME?Action.HOME:Action.BACK);
    }
    long deadline(){return Math.min(buttons[0].due,buttons[1].due);}
    void advance(long at){
        for(int k=0;k<2;k++){
            Button b=buttons[k];
            if(b.due>at)continue;
            if(b.down)fire(k,1);else finish(k);
        }
    }
    void press(int key,long at,boolean inside){
        advance(at);
        Button b=buttons[key],other=buttons[1-key];
        // A long press with no hold binding can still go Home on its own,
        // but it cannot be the first tap of the next sequence.
        if(key==HOME&&b.taps>0&&b.releasedAt-b.pressedAt>=hold)b.taps=0;
        b.pressedAt=at;
        b.down=true;b.due=NEVER;b.used=false;b.inside=inside&&key==BACK;
        if(key==BACK&&!inside&&closed>=0&&at-closed<=180){
            closed=-1;b.used=true;return;
        }
        if(other.down&&!other.used&&assigned(Shortcut.BOTH)){fire(2,0);return;}
        if(b.inside)return;
        if(matches(key,1))b.due=at+hold;
        // With no hold or longer tap alternative, open on the final down.
        else if(matches(key,b.taps+1)&&!matches(key,b.taps+2))fire(key,b.taps+1);
    }
    void release(int key,long at,boolean canceled){
        Button b=buttons[key];
        if(!b.down)return;
        if(canceled){b.clear();return;}
        advance(at);
        b.down=false;b.releasedAt=at;b.due=NEVER;
        if(b.used){b.clear();return;}
        if(b.inside){b.clear();send.accept(Action.RETURN);return;}
        b.taps++;
        if(matches(key,3)&&b.taps<3||matches(key,2)&&b.taps<2)b.due=at+gap;
        else finish(key);
    }
}
