package mooncake;

import com.sun.management.GarbageCollectionNotificationInfo;
import java.lang.management.*;
import java.util.*;
import javax.management.*;
import javax.management.openmbean.CompositeData;
import java.nio.file.*;
import java.io.IOException;

final class CollectionsLog implements NotificationListener {
    private final List<NotificationEmitter> sources=new ArrayList<>();
    private final List<Event> events=new ArrayList<>();
    private long origin=-1, firstNano;
    private boolean closed;
    private int errors;
    private record Event(long start,long end,long received,String fields){}
    void listen(List<GarbageCollectorMXBean> beans){
        for(var bean:beans) if(bean instanceof NotificationEmitter emitter){
            try {
                emitter.addNotificationListener(this,null,null);
                sources.add(emitter);
            } catch(RuntimeException ex){errors++;}
        }
    }
    void start(long nano){firstNano=nano;origin=ManagementFactory.getRuntimeMXBean().getUptime();}
    private static String quote(String s){return "\""+s.replace("\"","\"\"")+"\"";}
    @Override public synchronized void handleNotification(Notification n,Object handback){
        if(closed || !GarbageCollectionNotificationInfo.GARBAGE_COLLECTION_NOTIFICATION.equals(n.getType())) return;
        try {
            var gc=GarbageCollectionNotificationInfo.from((CompositeData)n.getUserData());
            var info=gc.getGcInfo();
            events.add(new Event(info.getStartTime(),info.getEndTime(),System.nanoTime(),
                quote(gc.getGcName())+","+quote(gc.getGcAction())+","+quote(gc.getGcCause())+","+info.getId()));
        } catch(RuntimeException e){errors++;}
    }
    void close(){
        for(var source:sources) try {source.removeNotificationListener(this);}
        catch(Exception e){errors++;}
        synchronized(this){closed=true;}
    }
    String save(Path dir,long ns) throws IOException {
        int count=0;
        try(var out=Files.newBufferedWriter(dir.resolve("gc.csv"))){
            out.write("start_ms,end_ms,duration_ms,collector,action,cause,id,received_ns\n");
            for(var e:events){
                if(e.received<firstNano || e.start-origin>ns/1e6) continue;
                out.write((e.start-origin)+","+(e.end-origin)+","+(e.end-e.start)+","+e.fields+","+(e.received-firstNano)+"\n");
                count++;
            }
        }
        return "GC 通知源 "+sources.size()+"，事件 "+count+"，监听错误 "+errors+"（并发周期不等于停顿）\n";
    }
}
