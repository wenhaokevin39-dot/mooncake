package mooncake;

import java.io.*;
import java.nio.file.*;
import java.util.Arrays;

// Only the recording thread may update a page. No allocation per invocation.
public final class Probes {
    public static final int RENDER=0,TICK=1,TASKS=2,BLIT=3,DISPLAY=4,SWAP=5,
        CHUNK=6,UNLOAD=7,ENTITY=8,BLOCK=9,
        CHUNK_APPLY=10,
        CHUNK_LOAD_EVENT=11,
        CHUNK_UNLOAD_EVENT=12,
        CHUNK_DATA=13,
        SECTION_READ=14,
        LIGHT_APPLY=15,
        LIGHT_SECTIONS=16,
        LIGHT_ENGINE=17,
        LIGHT_QUEUE=18,
        CHUNK_NOTIFY=19,
        TICK_WORLD=20,
        TICK_ENTITIES=21,
        TICK_ENTITY=22,
        TICK_ANIMATE=23,
        TICK_BLOCK_ENTITIES=24,
        TICK_FULL=25,
        TICK_PRE_EVENT=26,
        TICK_POST_EVENT=27,
        TICK_PARTICLES=28,
        TICK_GAMEMODE=29,
        TICK_CONNECTION=30,
        TASK=31,
        SECTION_DIRTY=32,
        MESH_SCHEDULE=33,
        MESH_UPDATE=34,
        MESH_UPLOAD=35,
        MESH_CREATE=36,
        UNLOAD_CACHE=37,
        UNLOAD_WORLD=38,
        UNLOAD_BLOCKS=39,
        UNLOAD_LIGHT=40,
        UNLOAD_ENTITIES=41,
        UNLOAD_QUEUE=42,
        GAME_RENDER=43,
        WORLD_RENDER=44,
        HAND_RENDER=45,
        HUD_RENDER=46,
        LEVEL_RENDER=47,
        PARTICLE_RENDER=48,
        SKY_SOURCES=49,
        BUFFER_BUILD=50,
        BUFFER_RELEASE=51;
    static final String[] names={"render","tick","tasks","blit","display","swap","chunk","unload","entity","block",
        "chunk_apply",
        "chunk_load_event",
        "chunk_unload_event",
        "chunk_data",
        "section_read",
        "light_apply",
        "light_sections",
        "light_engine",
        "light_queue",
        "chunk_notify",
        "tick_world",
        "tick_entities",
        "tick_entity",
        "tick_animate",
        "tick_block_entities",
        "tick_full",
        "tick_pre_event",
        "tick_post_event",
        "tick_particles",
        "tick_gamemode",
        "tick_connection",
        "task",
        "section_dirty",
        "mesh_schedule",
        "mesh_update",
        "mesh_upload",
        "mesh_create",
        "unload_cache",
        "unload_world",
        "unload_blocks",
        "unload_light",
        "unload_entities",
        "unload_queue",
        "game_render",
        "world_render",
        "hand_render",
        "hud_render",
        "level_render",
        "particle_render",
        "sky_sources",
        "buffer_build",
        "buffer_release"};
    public enum Mode { LIGHT, STANDARD, DEEP }
    final Mode mode;
    private final boolean[] timed=new boolean[names.length];
    private final java.util.WeakHashMap<Object,Integer> live=new java.util.WeakHashMap<>();
    private int frame, missedRelease, skipped, paired, created, peak, maxAge;
    private final String[][] taskNames;
    private static final int EXTRA=4;
    static final int N=names.length, PAGE=8192;
    static volatile Probes current;
    private final long[][][] pages;
    private final int[] depth=new int[N];
    private final long[] started=new long[N], before=new long[N];
    private final Thread owner=Thread.currentThread();
    private final com.sun.management.ThreadMXBean bean;
    private long[][] page;
    private int slot;
    int unmatched;
    Probes(int size,com.sun.management.ThreadMXBean bean){
        this(size,bean,Mode.STANDARD);
    }
    Probes(int size,com.sun.management.ThreadMXBean bean,Mode mode){
        this.mode=mode;
        this.bean=bean;
        taskNames=new String[(size+PAGE-1)/PAGE][];
        for(int id=0;id<N;id++){
            boolean hot=id==BLOCK || id==ENTITY || id==SECTION_READ || id==SECTION_DIRTY ||
                id==MESH_SCHEDULE || id==TICK_ENTITY || id==BUFFER_BUILD || id==BUFFER_RELEASE;
            timed[id]=mode==Mode.DEEP || (mode==Mode.STANDARD && !hot) ||
                id<=UNLOAD || id==TICK_FULL || id==TICK_BLOCK_ENTITIES || id==TASK;
        }
        pages=new long[(size+PAGE-1)/PAGE][][];
        pages[0]=new long[3*N+Metrics.LIMIT+EXTRA][Math.min(size,PAGE)];
    }
    void open(int index){
        int p=index/PAGE;
        if(pages[p]==null) pages[p]=new long[3*N+Metrics.LIMIT+EXTRA][PAGE];
        frame=index;
        if(taskNames[p]==null)taskNames[p]=new String[PAGE];
        page=pages[p];
        slot=index%PAGE;
        current=this;
    }
    void seal(){
        if(mode==Mode.DEEP)page[3*N+Metrics.LIMIT+3][slot]=live.size();
        for(int i=0;i<N;i++) if(depth[i]!=0){unmatched++;depth[i]=0;}
    }
    boolean active(){return Thread.currentThread()==owner;}
    public static void begin(int id){
        Probes p=current;
        if(p==null || !p.active()) return;
        p.page[id*3][p.slot]++;
        if(!p.timed[id])return;
        if(p.depth[id]++==0){
            p.before[id]=p.bytes();
            p.started[id]=System.nanoTime();
        }
    }
    public static void queue(boolean after){
        Probes p=current;
        if(p==null || !p.active())return;
        p.page[3*N+Metrics.LIMIT+(after?1:0)][p.slot]=net.minecraft.client.Minecraft.m_91087_().m_18696_();
    }
    private long bytes(){return bean==null?-1:bean.getCurrentThreadAllocatedBytes();}
    public static void buffer(Object token,boolean build){
        Probes p=current;
        if(p==null || !p.active() || p.mode!=Mode.DEEP || token==null)return;
        if(build){
            p.created++;
            if(p.live.size()>=4096){p.skipped++;return;}
            p.live.put(token,p.frame);
            p.peak=Math.max(p.peak,p.live.size());
        }else{
            Integer start=p.live.remove(token);
            if(start==null)p.missedRelease++;
            else{p.paired++;p.maxAge=Math.max(p.maxAge,p.frame-start);}
        }
        p.page[3*N+Metrics.LIMIT+3][p.slot]=p.live.size();
    }
    public static void end(int id){end(id,null);}
    public static void end(int id,Object task){
        Probes p=current;
        if(p==null || !p.active()) return;
        if(!p.timed[id])return;
        if(p.depth[id]==0){p.unmatched++;return;}
        if(--p.depth[id]==0){
            long elapsed=System.nanoTime()-p.started[id];
            p.page[id*3+1][p.slot]+=elapsed;
            if(id==TASK){
                long[] max=p.page[3*N+Metrics.LIMIT+2];
                if(elapsed>max[p.slot]){
                    max[p.slot]=elapsed;
                    if(task!=null)p.taskNames[p.frame/PAGE][p.slot]=task.getClass().getName();
                }
            }
            long b=p.bytes();
            if(p.before[id]>=0 && b>=p.before[id]) p.page[id*3+2][p.slot]+=b-p.before[id];
        }
    }
    final String[] labels=new String[Metrics.LIMIT];
    void add(int id,long v){page[3*N+id][slot]+=v;}
    void set(int id,long v){page[3*N+id][slot]=v;}
    long get(int f,int col){return pages[f/PAGE][col][f%PAGE];}

    void context(Path dir,long[] intervals,int n)throws IOException{
        try(var out=Files.newBufferedWriter(dir.resolve("slow.csv"))){
            out.write("frame,start_ns,interval_ns,slow,task_max_ns,longest_task,chunk_count,unload_count,tick_count,render_ns,tasks_ns,tick_full_ns\n");
            long start=0;
            for(int i=0;i<n;i++){
                boolean include=false;
                for(int j=Math.max(0,i-3);j<=Math.min(n-1,i+3);j++)if(intervals[j]>25_000_000L){include=true;break;}
                if(include){
                    String name=taskNames[i/PAGE][i%PAGE];
                    out.write(i+","+start+","+intervals[i]+","+(intervals[i]>25_000_000L?1:0)+","+get(i,3*N+Metrics.LIMIT+2)+","+
                        (name==null?"":name.replace(',','_'))+","+get(i,CHUNK*3)+","+get(i,UNLOAD*3)+","+get(i,TICK*3)+","+
                        get(i,RENDER*3+1)+","+get(i,TASKS*3+1)+","+get(i,TICK_FULL*3+1)+"\n");
                }
                start+=intervals[i];
            }
        }
    }
    String save(Path dir,int frames) throws IOException {
        StringBuilder report=new StringBuilder("\n阶段累计（有嵌套，不能相加）  调用次数 / 毫秒 / MiB\n");
        long[] totals=new long[N*3];
        try(var out=Files.newBufferedWriter(dir.resolve("stages.csv"))){
            out.write("frame");
            for(String name:names) out.write(","+name+"_count,"+name+"_ns,"+name+"_alloc_bytes");
            out.write(",queue_before,queue_after,task_max_ns,buffer_live");
            for(String label:labels) if(label!=null) out.write(",custom_"+label);
            out.newLine();
            StringBuilder row=new StringBuilder(512);
            for(int f=0;f<frames;f++){
                row.setLength(0);
                row.append(f);
                for(int j=0;j<3*N;j++){
                    long value=get(f,j);
                    totals[j]+=value;
                    row.append(',');
                    if(j%3==0 || (timed[j/3] && (j%3!=2 || bean!=null))) row.append(value);
                }
                for(int j=0;j<EXTRA;j++){
                    row.append(',');
                    if(j==3 ? mode==Mode.DEEP : j==2 || get(f,3*TASKS)>0)row.append(get(f,3*N+Metrics.LIMIT+j));
                }
                for(int j=0;j<labels.length;j++) if(labels[j]!=null) row.append(',').append(get(f,3*N+j));
                out.write(row.toString());
                out.newLine();
            }
        }
        for(int i=0;i<N;i++){
            int j=i*3;
            report.append(names[i]).append("  ");
            if(totals[j]==0) report.append("无调用或未挂接\n");
            else if(!timed[i]) report.append(totals[j]).append(" 次，仅计数\n");
            else report.append(Run.fmt("%d / %.2f / %s%n",totals[j],totals[j+1]/1e6,
                bean==null?"N/A":Run.fmt("%.2f",totals[j+2]/1048576.0)));
        }
        if(mode==Mode.DEEP)report.append(Run.fmt("RenderedBuffer 创建 %d 配对 %d 未见创建 %d 跳过 %d 峰值 %d 最长配对间隔 %d 帧%n",created,paired,missedRelease,skipped,peak,maxAge));
        return report+"未配对探针 "+unmatched+"\n";
    }
}
