package mooncake;

import java.nio.file.Path;
import java.time.Duration;
import jdk.jfr.Recording;

/** Optional local samples. Start during warmup, finish on the report writer. */
final class Flight implements AutoCloseable {
    private final Recording rec=new Recording();
    static Flight start(int seconds){
        Flight f=new Flight();
        try{
            f.rec.setName("Mooncake");
            f.rec.setMaxSize(64L<<20);
            f.rec.setDuration(Duration.ofSeconds(seconds+30L));
            f.rec.enable("jdk.ObjectAllocationSample").with("throttle","100/s").withStackTrace();
            f.rec.enable("jdk.GCPhasePause").withoutThreshold();
            f.rec.enable("jdk.GarbageCollection");
            f.rec.enable("jdk.ExecutionSample").withPeriod(Duration.ofMillis(20)).withStackTrace();
            for(String event:new String[]{"ThreadPark","JavaMonitorEnter","JavaMonitorWait","FileRead","FileWrite"})
                f.rec.enable("jdk."+event).withThreshold(Duration.ofMillis(2)).withStackTrace();
            f.rec.enable(Origin.class);
            f.rec.start();
            return f;
        }catch(RuntimeException|Error e){f.close();throw e;}
    }
    @jdk.jfr.Name("mooncake.Origin")
    static final class Origin extends jdk.jfr.Event {public long elapsedNanos;}
    void mark(long start){Origin e=new Origin();e.begin();e.elapsedNanos=System.nanoTime()-start;e.commit();}
    void save(Path file)throws java.io.IOException{
        if(rec.getState()==jdk.jfr.RecordingState.RUNNING)rec.stop();
        rec.dump(file);
    }
    public void close(){rec.close();}
}
