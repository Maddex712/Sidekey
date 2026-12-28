package dev.maddex.sidekey;

public class RecentsSessionTest {
    static final String LAUNCHER="com.android.launcher3", RECENTS="com.android.quickstep.RecentsActivity";
    static final int A=96,B=97,X=99;
    public static void main(String[] args){
        RecentsSession s=new RecentsSession();
        assert s.move(-1,0)==0;
        s.begin();
        assert s.move(1,0)==0;
        s.window(LAUNCHER,RECENTS);
        assert s.move(-1,0)==-1;
        assert s.move(-1,0)==0;
        assert s.move(1,0)==1;
        assert s.move(0,0)==0;
        assert s.move(0,.4f)==0;
        assert s.move(0,.9f)==1;
        assert s.move(0,.55f)==0;
        assert s.move(0,1)==0;
        assert s.move(-1,1)==-1;
        s.window("example.game","GameActivity");
        assert s.move(1,0)==0;
        s.begin();
        s.window(LAUNCHER,RECENTS);
        assert s.move(-1,0)==-1;
        s.reset();
        // An ordinary launch of the launcher or an app mimicking the class cannot arm the filter.
        s.window(LAUNCHER,RECENTS);
        assert !s.listening();
        s.begin();
        s.window(LAUNCHER,"com.android.launcher3.Launcher");
        assert !s.active();
        s.window("example.game",RECENTS);
        assert !s.active();
        s.down(X,0,true);
        s.window(LAUNCHER,RECENTS);
        assert s.active();
        assert !s.up(X,25,false,true);
        s.down(X,50,true);
        assert !s.up(X,70,true,true);
        s.down(X,100,true);
        assert s.up(X,1500,false,true);
        assert !s.up(X,1501,false,true);
        s.down(X,1550,true);
        assert !s.up(X,1600,false,true);
        s.down(B,1601,false);
        assert s.up(B,1610,false,false);
        s.down(A,1620,false);
        assert s.up(A,1630,false,false);
        s.down(X,2000,true);
        s.window("example.game","GameActivity");
        assert !s.listening();
        assert !s.up(X,2060,false,true);
        s.begin();
        s.window(LAUNCHER,RECENTS);
        s.down(A,2300,false);
        s.reset();
        assert !s.active()&&!s.up(A,2400,false,false);
        System.out.println("Recents activation, button routing and exit checks passed");
    }
}
