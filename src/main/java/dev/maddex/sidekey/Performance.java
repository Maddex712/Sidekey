package dev.maddex.sidekey;

import java.util.*;
import java.util.regex.*;
import java.util.function.ToIntFunction;

/** Parsers for the read-only Android diagnostics collected by Control. */
final class Performance {
    private static final Pattern LAYER_METADATA=Pattern.compile(
        " (?:parentId=|relativeParentId=|mirrorId=|!handle|z=|layerStack=).*");
    private static final Pattern CPU_ZONE=Pattern.compile(
        "(?:^|[^a-z0-9])cpu(?:ss|big|little|prime|cluster|core)?(?:[^a-z]|$)",Pattern.CASE_INSENSITIVE);
    private static final Pattern CPU_READING=Pattern.compile(
        "Temperature\\{mValue=([^,}]+),\\s*mType=(?:0|CPU),");

    static List<String> layers(String app,String dump){
        if(app.isEmpty())return Collections.emptyList();
        Pattern owner=Pattern.compile("(?<![\\w.])"+Pattern.quote(app)+"(?![\\w.])");
        List<String> result=new ArrayList<>();
        for(String line:dump.split("\n")){
            String name=line.trim();
            // Android 15 --list can print RequestedLayerState rather than the
            // exact name that --latency compares against.
            if(name.startsWith("RequestedLayerState{")&&name.endsWith("}")){
                name=name.substring("RequestedLayerState{".length(),name.length()-1);
                name=LAYER_METADATA.matcher(name).replaceFirst("");
            }
            if(!owner.matcher(name).find()||name.startsWith("Background for ")
                ||name.startsWith("ActivityRecord{")||name.startsWith("InputSink ")
                ||name.startsWith("Splash Screen ")||name.contains("ActivityRecordInputSink")
                ||name.startsWith("Dim Layer")||name.startsWith("Bounds for "))continue;
            result.add(name);
        }
        // Prefer game buffers to the main app window. Newer surfaces often
        // occur later in the list after rotation or a renderer restart.
        Collections.reverse(result);
        result.sort(Comparator.comparingInt((String name)->
            (name.contains("SurfaceView")?0:2)+(name.contains("BLAST")?0:1)));
        return result;
    }

    static final class FrameSampler {
        private List<String> candidates=Collections.emptyList();
        private int cursor;
        void update(List<String> names){
            if(candidates.equals(names))return;
            candidates=names;
            cursor=0;
        }
        int sample(ToIntFunction<String> read){
            // Keep using a working surface. If it stalls, rotate through the
            // others without spawning a process for every layer in one tick.
            int attempts=Math.min(2,candidates.size());
            for(int i=0;i<attempts;i++){
                int rate=read.applyAsInt(candidates.get(cursor));
                if(rate>0)return rate;
                cursor=(cursor+1)%candidates.size();
            }
            return -1;
        }
    }

    static int fps(String dump,long now){
        long first=0,last=0;
        int count=0;
        for(String line:dump.split("\n")){
            String[] fields=line.trim().split("\\s+");
            if(fields.length<3)continue;
            long shown;
            try{shown=Long.parseLong(fields[1]);}catch(NumberFormatException e){continue;}
            // The first line is refresh period. Only completed, recent
            // presentations in column two count, never pending fences.
            if(shown<=last||shown>now||now-shown>1_200_000_000L)continue;
            if(count++==0)first=shown;
            last=shown;
        }
        if(count<3||now-last>500_000_000L)return -1;
        return (int)Math.round((count-1)*1e9/(last-first));
    }

    static boolean cpuZone(String name){
        return name!=null&&(name.regionMatches(true,0,"cpu",0,3)||CPU_ZONE.matcher(name).find());
    }
    static double degrees(String raw){
        if(raw==null)return 0;
        try{
            double value=Double.parseDouble(raw);
            if(value>=1000)value/=1000;
            return value>0&&value<130?value:0;
        }catch(NumberFormatException e){return 0;}
    }
    static double thermalCpu(String dump){
        // Cached temperatures can lag until the throttling status changes.
        // Read the live HAL section, never a threshold, battery or skin value.
        int current=dump.indexOf("Current temperatures");
        if(current<0&&dump.contains("Cached temperatures"))return 0;
        double hottest=0;
        for(String line:dump.substring(Math.max(0,current)).split("\n")){
            if(line.contains("Current cooling")||line.contains("thresholds"))break;
            Matcher reading=CPU_READING.matcher(line);
            if(reading.find())hottest=Math.max(hottest,degrees(reading.group(1)));
        }
        return hottest;
    }
}
