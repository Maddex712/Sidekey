package dev.maddex.sidekey;

/** Only a dedicated Android overview activity may own these buttons. */
final class RecentsSession {
    private boolean waiting,active;
    private int pressed, direction;
    private long dismissReadyAt;

    static boolean isOverview(String pkg,String name){
        if("com.android.quickstep.RecentsActivity".equals(name))
            return "com.android.launcher3".equals(pkg)||"com.google.android.apps.nexuslauncher".equals(pkg);
        return "com.android.systemui".equals(pkg)&&"com.android.systemui.recents.RecentsActivity".equals(name);
    }
    void begin(){
        reset();
        waiting=true;
    }
    void reset(){
        waiting=active=false;
        pressed=direction=0;
        dismissReadyAt=0;
    }
    boolean listening(){return waiting||active;}
    boolean active(){return active;}
    void window(String pkg,String name){
        if(!listening())return;
        if(isOverview(pkg,name)){
            waiting=false;
            active=true;
        }else if(active)reset();
    }
    // HAT_X is the D-pad on controllers that don't send arrow keys. One
    // step per tilt, with a dead zone so stick drift cannot move a card.
    int move(float hat,float stick){
        if(!active)return 0;
        float x=Math.abs(hat)>=.5f?Math.signum(hat):stick;
        if(Math.abs(x)<.35f)direction=0;
        int next=x<=-.7f?-1:x>=.7f?1:0;
        if(next==0||next==direction)return 0;
        return direction=next;
    }
    void down(int code,long time,boolean dismiss){
        if(active&&(!dismiss||time>=dismissReadyAt))pressed=code;
    }
    boolean up(int code,long time,boolean canceled,boolean dismiss){
        if(!active||pressed!=code)return false;
        pressed=0;
        if(canceled)return false;
        // Only rate-limit dismissals. B must always exit immediately.
        if(dismiss)dismissReadyAt=time+320;
        return true;
    }
}
