package mooncake;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.time.*;
import java.time.format.DateTimeFormatter;

final class Run {
    final String label;
    final int seconds;
    final long[] frame, render, cpu, gpu, tick, alloc;
    final byte[] flags;
    final List<String> memory = new ArrayList<>();
    final StringBuilder info = new StringBuilder();
    int n;
    long duration;
    long peak;
    String lastDirName, lastHeadline;
    Probes probes;
    Flight flight;
    final CollectionsLog collections=new CollectionsLog();

    Run(String name, int seconds) {
        this.seconds=seconds;
        label=name.replaceAll("[^\\p{L}\\p{N}_-]", "_").codePoints().limit(40)
            .collect(StringBuilder::new,StringBuilder::appendCodePoint,StringBuilder::append).toString();
        int size=Math.min(300000, seconds*1200+16);
        frame=new long[size]; render=new long[size]; cpu=new long[size];
        gpu=new long[size]; tick=new long[size]; alloc=new long[size];
        flags=new byte[size];
        Arrays.fill(cpu,-1);
        Arrays.fill(alloc,-1);
        Arrays.fill(render,-1);
    }

    boolean add(long interval) {
        frame[n++]=interval;
        duration+=interval;
        return n==frame.length || duration>=seconds*1_000_000_000L;
    }

    static String fmt(String format,Object...args) {
        return String.format(Locale.ROOT,format,args);
    }
    static double percentile(long[] sorted,int p) {
        return sorted[(sorted.length*p+99)/100-1]/1e6;
    }
    private String stats(String title,long[] data,long min) {
        long[] a=Arrays.stream(data,0,n).filter(x->x>=min).sorted().toArray();
        if (a.length==0) return title+"  N/A\n";
        return fmt("%s  %d/%d   %.3f   %.3f   %.3f   %.3f   %.3f%n",
            title,a.length,n,Arrays.stream(a).average().orElseThrow()/1e6,
            percentile(a,50),percentile(a,95),percentile(a,99),a[a.length-1]/1e6);
    }
    String headline() {
        if (n==0) return "没有完整帧";
        long[] a=Arrays.copyOf(frame,n);
        Arrays.sort(a);
        int k=(n+99)/100;
        double slow=Arrays.stream(a,n-k,n).average().orElseThrow();
        return fmt("%.1f FPS  |  1%% Low %.1f FPS  |  P99 %.2f ms",
            n*1e9/duration,1e9/slow,percentile(a,99));
    }
    private long above(long ns) {
        return Arrays.stream(frame,0,n).filter(x->x>ns).count();
    }

    String save(Path root,String reason) throws IOException {
        Files.createDirectories(root);
        String stamp=LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS"));
        Path dir=Files.createDirectory(root.resolve(stamp+"-"+label));
        if(flight!=null){
            try{flight.save(dir.resolve("sample.jfr"));}
            catch(IOException|RuntimeException e){info.append("JFR export failed ").append(e).append("\n");}
        }
        try (BufferedWriter w=Files.newBufferedWriter(dir.resolve("frames.csv"))) {
            w.write("frame,start_ns,interval_ns,render_wall_ns,thread_cpu_ns,gpu_span_ns,client_tick_ns,thread_alloc_bytes,screen_open,unfocused\n");
            long t=0;
            for(int i=0;i<n;i++) {
                w.write(i+","+t+","+frame[i]+","+value(render[i])+","+value(cpu[i])+","+
                    (gpu[i]>0?Long.toString(gpu[i]):"")+","+tick[i]+","+value(alloc[i])+","+
                    (flags[i]&1)+","+((flags[i]>>1)&1)+"\n");
                t+=frame[i];
            }
        }
        probes.context(dir,frame,n);
        Files.write(dir.resolve("memory.csv"),memory);
        int menu=0,blur=0;
        for(int i=0;i<n;i++){ menu+=flags[i]&1; blur+=(flags[i]>>1)&1; }
        String title=headline();
        String summary="月饼 "+Mooncake.VERSION+"    "+label+"    "+stamp+"\n"+title+
            fmt("%n%d 帧 / %.3f 秒，目标 %d 秒，结束原因 %s%n",n,duration/1e9,seconds,reason)+
            fmt("超过 16.67 / 25 / 50 / 100 ms 的帧数  %d / %d / %d / %d%n",
                above(16666666),above(25000000),above(50000000),above(100000000))+
            "打开界面帧数 "+menu+"，失焦帧数 "+blur+"（均保留）\n\n"+
            "毫秒    有效帧/总帧    平均    P50    P95    P99    最大\n"+
            stats("整帧间隔",frame,1)+stats("渲染阶段",render,0)+stats("线程 CPU",cpu,0)+
            stats("GPU 区间",gpu,1)+stats("客户端 tick 合计",tick,0)+
            "\n渲染线程累计分配字节数 "+(Arrays.stream(alloc,0,n).anyMatch(x->x>=0)?
            Long.toString(Arrays.stream(alloc,0,n).filter(x->x>=0).sum()):"N/A")+
            "\n1% Low 按最慢 1% 帧的平均间隔取倒数。GPU 时间戳区间可能包括等待。\n"+info+
            fmt("已采样堆峰值 %.1f MiB / 上限 %.1f MiB%n",peak/1048576.0,Runtime.getRuntime().maxMemory()/1048576.0)+
            collections.save(dir,duration)+probes.save(dir,n);
        Files.writeString(dir.resolve("summary.txt"),summary);
        lastDirName=dir.getFileName().toString();
        lastHeadline=title;
        return title+"  |  mooncake/"+lastDirName;
    }
    private static String value(long v) {return v<0?"":Long.toString(v);}
}
