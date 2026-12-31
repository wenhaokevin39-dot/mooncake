package mooncake;

/** Frame counters and last-value gauges on the render thread. */
public final class Metrics {
    static final int LIMIT=32;
    private Metrics(){}
    public static boolean add(String key,long delta){
        return write(key,delta,false);
    }
    public static boolean gauge(String key,long value){
        return write(key,value,true);
    }
    private static boolean write(String key,long delta,boolean gauge){
        Probes p=Probes.current;
        if(p==null || !p.active() || key==null) return false;
        for(int i=0;i<LIMIT;i++){
            if(p.labels[i]==null){
                if(!key.matches("[a-zA-Z][a-zA-Z0-9_]{0,47}")) return false;
                p.labels[i]=key;
            }
            if(key.equals(p.labels[i])) {if(gauge)p.set(i,delta);else p.add(i,delta); return true;}
        }
        return false;
    }
}
