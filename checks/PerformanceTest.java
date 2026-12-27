package dev.maddex.sidekey;

import java.util.*;

public class PerformanceTest {
    public static void main(String[] args){
        String app="com.example.game";
        String game="SurfaceView["+app+"/.Game](BLAST)#123";
        String old="SurfaceView - "+app+"/.Game#0";
        String window=app+"/.Game#50";
        String list=String.join("\n",
            "RequestedLayerState{"+game+" parentId=100 z=-2 layerStack=0}",
            "Background for "+game,old,"ActivityRecord{abc u0 "+app+"/.Game t23}#88",
            "SurfaceView[com.example.game.beta/.Game](BLAST)#22",
            "SurfaceView[another.com.example.game/.Game]#42",
            "RequestedLayerState{"+window+"}","Sidekey status#76");
        assert Performance.layers(app,list).equals(Arrays.asList(game,old,window));
        assert Performance.layers("",list).isEmpty();
        assert Performance.layers(app,game).equals(Collections.singletonList(game));
        assert Performance.layers(app,"RequestedLayerState{"+game+" relativeParentId=12 !handle}")
            .equals(Collections.singletonList(game));

        Performance.FrameSampler sampler=new Performance.FrameSampler();
        assert sampler.sample(name->60)==-1;
        List<String> layers=Arrays.asList(game,old,window);
        sampler.update(layers);
        List<String> probed=new ArrayList<>();
        assert sampler.sample(name->{probed.add(name);return -1;})==-1;
        assert probed.equals(Arrays.asList(game,old));
        sampler.update(layers);
        assert sampler.sample(name->name.equals(window)?60:-1)==60;
        assert sampler.sample(name->name.equals(window)?90:30)==90;
        assert sampler.sample(name->name.equals(game)?120:-1)==120;
        sampler.update(Collections.singletonList("another.app/.Game"));
        assert sampler.sample(name->name.equals(game)?120:-1)==-1;

        long now=9_000_000_000L;
        for(int hz:new int[]{24,30,60,90,120,144}){
            StringBuilder dump=new StringBuilder("8333333\n0 0 0\n");
            for(int i=hz;i>=0;i--)dump.append("1\t").append(now-1_000_000_000L*i/hz).append("\t2\n");
            dump.append("1 9000000000 2\n1 9223372036854775807 0\nbad input here\n");
            assert Performance.fps(dump.toString(),now)==hz;
            assert Performance.fps(dump.toString(),now+600_000_000L)==-1;
        }
        assert Performance.fps("16666666\n0 0 0\n",now)==-1;
        assert Performance.fps("1 8950000000 2\n1 8980000000 2\n1 9010000000 2",now)==-1;

        for(String name:new String[]{"cpu0","CPU-1-1-usr","soc_cpu0","cpuss-0-usr","CPU_BIG"})
            assert Performance.cpuZone(name):name;
        for(String name:new String[]{"gpu","skin","battery","soc","npu","noncpu0"})
            assert !Performance.cpuZone(name):name;
        assert Performance.degrees("53750")==53.75;
        assert Performance.degrees("62.5")==62.5;
        for(String invalid:new String[]{null,"NaN","unreadable","135000","-1","0"})
            assert Performance.degrees(invalid)==0;
        String cached="Cached temperatures:\nTemperature{mValue=99.0, mType=0, mName=cpu, mStatus=0}\n";
        String live="Current temperatures from HAL:\n"+
            "Temperature{mValue=81, mType=1, mName=GPU, mStatus=0}\n"+
            "Temperature{mValue=35, mType=2, mName=battery, mStatus=0}\n";
        assert Performance.thermalCpu(cached)==0;
        assert Performance.thermalCpu(cached+live)==0;
        assert Performance.thermalCpu(cached+live+
            "Temperature{mValue=52.1, mType=0, mName=big, mStatus=0}\n"+
            "Temperature{mValue=57.5, mType=0, mName=little, mStatus=0}\n"+
            "Current cooling devices from HAL:\nTemperature{mValue=98, mType=0, mName=test}")==57.5;
        System.out.println("Game layers, frame timing and CPU sensor checks passed");
    }
}
