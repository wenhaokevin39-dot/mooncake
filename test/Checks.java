package mooncake;

import java.nio.file.*;
import java.util.*;

public class Checks {
    public static void main(String[] args) throws Exception {
        Locale.setDefault(Locale.GERMAN);
        Run r=new Run("../B-飞行",2);
        r.probes=new Probes(r.frame.length,null);
        assert !Metrics.add("test",1);
        r.probes.open(0);
        Probes.begin(Probes.TASKS);
        Probes.begin(Probes.TASK);
        Probes.begin(Probes.CHUNK);
        Probes.begin(Probes.CHUNK_APPLY);
        Probes.begin(Probes.CHUNK_LOAD_EVENT);
        Probes.end(Probes.CHUNK_LOAD_EVENT);
        Probes.end(Probes.CHUNK_APPLY);
        Probes.end(Probes.CHUNK);
        Probes.end(Probes.TASK);
        Probes.end(Probes.TASKS);
        Thread foreign=new Thread(()->{Probes.begin(Probes.TASK);Probes.end(Probes.TASK);});
        foreign.start();foreign.join();
        assert r.probes.get(0,3*Probes.TASK)==1;
        assert Probes.N==52;
        assert Metrics.add("engine_draws",3);
        assert Metrics.add("engine_draws",4);
        assert !Metrics.add("bad,header",1);
        r.probes.seal();
        assert r.probes.unmatched==0;
        assert r.probes.get(0,3*Probes.TASKS+1)>=r.probes.get(0,3*Probes.CHUNK+1);
        Probes.current=null;
        assert r.label.equals("___B-飞行");
        assert r.headline().equals("没有完整帧");
        for(int i=0;i<99;i++) assert !r.add(10_000_000);
        r.add(110_000_000);
        assert r.headline().equals("90.9 FPS  |  1% Low 9.1 FPS  |  P99 10.00 ms"):r.headline();
        r.gpu[5]=3_000_000;
        r.flags[6]=3;
        r.save(Path.of(args[0],"sample"),"提前停止");
        try(var stream=Files.list(Path.of(args[0],"sample"))){
            var dir=stream.findFirst().orElseThrow();
            var rows=Files.readAllLines(dir.resolve("frames.csv"));
            assert rows.size()==101;
            assert rows.get(1).equals("0,0,10000000,,,,0,,0,0");
            assert rows.get(6).contains(",3000000,");
            assert rows.get(7).endsWith(",1,1");
            var stages=Files.readAllLines(dir.resolve("stages.csv"));
            var head=Arrays.asList(stages.get(0).split(","));
            assert head.contains("tick_full_ns") && head.contains("mesh_upload_ns");
            assert Long.parseLong(stages.get(1).split(",")[head.indexOf("task_max_ns")])==r.probes.get(0,3*Probes.TASK+1);
            assert stages.size()==101 && stages.get(1).endsWith(",7") && stages.get(2).endsWith(",0");
            assert stages.get(0).split(",").length==stages.get(1).split(",").length;
            assert Files.exists(dir.resolve("gc.csv"));
            assert Files.readString(dir.resolve("summary.txt")).contains("GPU 区间  1/100");
        }
        for(var mode:Probes.Mode.values()){
            var p=new Probes(8,null,mode);
            Object token=new Object();
            for(int i=0;i<8;i++){
                p.open(i);
                Probes.begin(Probes.MESH_SCHEDULE);
                Probes.end(Probes.MESH_SCHEDULE);
                if(i==0)Probes.buffer(token,true);
                if(i==1)Probes.buffer(token,false);
                p.seal();
            }
            Path dir=Files.createDirectory(Path.of(args[0],mode.name()));
            p.save(dir,8);
            var lines=Files.readAllLines(dir.resolve("stages.csv"));
            var h=Arrays.asList(lines.get(0).split(","));
            var cells=lines.get(1).split(",",-1);
            assert cells.length==h.size() && cells[h.indexOf("mesh_schedule_count")].equals("1");
            assert cells[h.indexOf("mesh_schedule_ns")].isEmpty()==(mode!=Probes.Mode.DEEP);
            assert cells[h.indexOf("buffer_live")].equals(mode==Probes.Mode.DEEP?"1":"");
            if(mode==Probes.Mode.DEEP)assert lines.get(2).endsWith(",0");
            p.context(dir,new long[]{1,2,3,4,5,6,7,26000000},8);
            assert Files.readAllLines(dir.resolve("slow.csv")).size()==5;
            Probes.current=null;
        }
        Run cap=new Run("limit",1);
        while(!cap.add(10)){}
        assert cap.n==cap.frame.length;
        Run exact=new Run("test",1);
        assert exact.add(1_000_000_000);
        Probes pages=new Probes(10000,null);
        pages.open(8191);
        Probes.begin(Probes.ENTITY);
        Probes.begin(Probes.ENTITY);
        Probes.end(Probes.ENTITY);
        Probes.end(Probes.ENTITY);
        pages.seal();
        pages.open(8192);
        assert pages.get(8191,3*Probes.ENTITY)==2 && pages.get(8192,3*Probes.ENTITY)==0;
        Probes.current=null;
        // Standalone test JVM only. Never request GC from the game.
        var gc=new CollectionsLog();
        gc.listen(java.lang.management.ManagementFactory.getGarbageCollectorMXBeans());
        gc.start(System.nanoTime());
        try(Flight flight=Flight.start(2)){
            flight.mark(System.nanoTime());
            java.util.concurrent.locks.LockSupport.parkNanos(8000000L);
            Object lock=new Object();
            synchronized(lock){lock.wait(8);}
            Thread.sleep(200);
            System.gc();
            Path sample=Path.of(args[0],"check.jfr");
            flight.save(sample);
            var events=jdk.jfr.consumer.RecordingFile.readAllEvents(sample);
            for(String key:List.of("mooncake.Origin","jdk.ThreadPark","jdk.JavaMonitorWait"))
                assert events.stream().anyMatch(e->e.getEventType().getName().equals(key)):key;
            assert events.stream()
                .anyMatch(e->e.getEventType().getName().equals("jdk.GCPhasePause"));
        }
        System.gc();
        Thread.sleep(400);
        gc.close();
        System.out.println(gc.save(Path.of(args[0]),Long.MAX_VALUE));
        checkDiagnostics(Path.of(args[0]));
        System.out.println("Mooncake checks passed");
    }

    private static void checkDiagnostics(Path tmp) throws Exception {
        // 1. FrameRing empty state
        Diagnostics.FrameRing ring=new Diagnostics.FrameRing();
        Diagnostics.FrameStats empty=ring.snapshot();
        assert empty.samples==0 && empty.totalNs==0 && empty.avgFps==0 && empty.avgMs==0;
        assert empty.p50Ms==0 && empty.p95Ms==0 && empty.p99Ms==0 && empty.onePercentLowFps==0 && empty.maxMs==0;
        assert empty.over33ms==0 && empty.over50ms==0 && empty.over100ms==0;

        // 2. Non-positive delta filtering & first-frame seeding (including t=0)
        long t=0;
        ring.record(t);
        assert ring.snapshot().samples==0;
        ring.record(t); // dt == 0 ignored
        ring.record(t-100); // dt < 0 ignored; lastFrameNs resets to -100
        assert ring.snapshot().samples==0;
        ring.record(10_000_000L-100L);
        assert ring.snapshot().samples==1;
        assert Math.abs(ring.snapshot().avgMs-10.0)<1e-6;

        // 3. Reset clears ring completely
        ring.reset();
        assert ring.snapshot().samples==0;

        // 4. Wrap-around overwrite: write 350 intervals (first 50 slow 120ms, last 300 fast 10ms)
        t=1_000_000_000L;
        ring.record(t);
        for(int i=0;i<50;i++){ t+=120_000_000L; ring.record(t); }
        for(int i=0;i<300;i++){ t+=10_000_000L; ring.record(t); }
        Diagnostics.FrameStats wrapped=ring.snapshot();
        assert wrapped.samples==Diagnostics.RING_CAPACITY && wrapped.samples==300;
        assert wrapped.totalNs==300L*10_000_000L;
        assert Math.abs(wrapped.avgMs-10.0)<1e-6;
        assert Math.abs(wrapped.avgFps-100.0)<1e-6;
        assert Math.abs(wrapped.maxMs-10.0)<1e-6;
        assert wrapped.over33ms==0 && wrapped.over50ms==0 && wrapped.over100ms==0;

        // 5. Exact percentiles, 1% Low, and spike thresholds
        ring.reset();
        t=5_000_000_000L;
        ring.record(t);
        for(int i=0;i<99;i++){ t+=10_000_000L; ring.record(t); }
        t+=110_000_000L; ring.record(t);
        Diagnostics.FrameStats dist=ring.snapshot();
        assert dist.samples==100;
        assert dist.totalNs==1_100_000_000L;
        assert Math.abs(dist.avgFps-(100*1e9/1_100_000_000.0))<1e-6;
        assert Math.abs(dist.avgMs-11.0)<1e-6;
        assert Math.abs(dist.p50Ms-10.0)<1e-6;
        assert Math.abs(dist.p95Ms-10.0)<1e-6;
        assert Math.abs(dist.p99Ms-10.0)<1e-6;
        assert Math.abs(dist.onePercentLowFps-(1e9/110_000_000.0))<1e-6;
        assert Math.abs(dist.maxMs-110.0)<1e-6;
        assert dist.over33ms==1 && dist.over50ms==1 && dist.over100ms==1;

        // Spike exact boundaries (> 33_333_333, > 50_000_000, > 100_000_000)
        ring.reset();
        t=10_000_000_000L;
        ring.record(t);
        long[] edges={33_333_333L, 33_333_334L, 50_000_000L, 50_000_001L, 100_000_000L, 100_000_001L};
        for(long dt:edges){ t+=dt; ring.record(t); }
        Diagnostics.FrameStats edgeStats=ring.snapshot();
        assert edgeStats.samples==6;
        assert edgeStats.over33ms==5:edgeStats.over33ms;
        assert edgeStats.over50ms==3:edgeStats.over50ms;
        assert edgeStats.over100ms==1:edgeStats.over100ms;

        // 6. Sanitization & shader probe pure path
        assert Diagnostics.sanitizeSingleLine("C:\\Users\\SecretName\\packs\\Photon_v1.4.zip").equals("Photon_v1.4.zip");
        assert Diagnostics.sanitizeSingleLine("/home/secret/.minecraft/shaderpacks/BSL_v8.zip\r\n").equals("BSL_v8.zip");
        assert Diagnostics.sanitizeSingleLine("  /tmp/my_pack/  ").equals("my_pack");
        assert Diagnostics.sanitizeSingleLine(null).isEmpty();
        assert Diagnostics.sanitizeSingleLine("\t\r\n ").isEmpty();
        Diagnostics.ShaderInfo noShader=Diagnostics.probeShaders(false);
        assert !noShader.installed && !noShader.inUse && noShader.packName.equals("Not installed");

        // 7. options.txt selective parsing
        Path opts=tmp.resolve("options.txt");
        Files.writeString(opts,"renderDistance:16\r\nmaxFps:120\r\nlastServer:secret.example.com\r\ncloudStatus:\"fast\"\r\n");
        var video=Diagnostics.readVideoSettings(opts);
        assert video.size()==3 && video.get("renderDistance").equals("16") && video.get("maxFps").equals("120");
        assert video.get("cloudStatus").equals("\"fast\"") && !video.containsKey("lastServer");

        // 8. Format uses Locale.ROOT dots under Locale.GERMAN and leaks no user paths
        var fixedTime=java.time.LocalDateTime.of(2026,12,31,17,30,0,123_000_000);
        Diagnostics.Snapshot snap=new Diagnostics.Snapshot(
            fixedTime, Mooncake.VERSION,
            "Test GPU/PCIe", "Test Vendor", "4.6.0",
            1920, 1080,
            "TestOS", "1.0", "amd64", 16,
            "17.0.10", "TestJDK", "G1 Young Generation, G1 Old Generation",
            512L*1048576L, 1024L*1048576L, 4096L*1048576L, 64L*1048576L, 128L*1048576L,
            new Diagnostics.ShaderInfo(true, true, Diagnostics.sanitizeSingleLine("C:\\Users\\SecretName\\packs\\Photon_v1.4.zip")),
            video, 42, List.of("minecraft 1.20.1", "mooncake 0.4.0"),
            dist, "mooncake/20261231-172900-000-test | 90.9 FPS  |  1% Low 9.1 FPS  |  P99 10.00 ms"
        );
        String md=Diagnostics.format(snap);
        for(String section:List.of(
            "# Mooncake Environment Diagnostics",
            "Mooncake 0.4.0",
            "## System & Graphics",
            "## JVM & Memory",
            "## Recent Frame Times (Ring Buffer)",
            "## Last Mooncake Sample",
            "## Video Settings (`options.txt`)",
            "## Loaded Key Mods (2 of 42 total)",
            "Photon_v1.4.zip",
            "90.9 FPS / 11.00 ms",
            "10.00 / 10.00 / 10.00 / 110.00 ms",
            "Spikes (>33.3ms / >50ms / >100ms)**: 1 / 1 / 1"
        )) assert md.contains(section):"Missing: "+section;
        assert !md.contains("SecretName") && !md.contains("C:\\Users") && !md.contains("secret.example.com");
        assert !md.contains("11,00 ms") && !md.contains("90,9 FPS");
        for(String sensitive:List.of("user.home","user.name","user.dir")){
            String val=System.getProperty(sensitive);
            if(val!=null && val.length()>=4) assert !md.contains(val):"Leaked "+sensitive;
        }

        // 9. Diagnostics.write UTF-8 output & same-second -SSS collision fallback
        Path diagRoot=tmp.resolve("diag_out");
        String firstRel=Diagnostics.write(diagRoot,snap);
        assert firstRel.equals("mooncake/diag-20261231-173000.md"):firstRel;
        Path firstFile=diagRoot.resolve("diag-20261231-173000.md");
        assert Files.isRegularFile(firstFile);
        assert Files.readString(firstFile,java.nio.charset.StandardCharsets.UTF_8).equals(md);
        String secondRel=Diagnostics.write(diagRoot,snap);
        assert secondRel.equals("mooncake/diag-20261231-173000-123.md"):secondRel;
        Path secondFile=diagRoot.resolve("diag-20261231-173000-123.md");
        assert Files.isRegularFile(secondFile);
        assert Files.readString(secondFile,java.nio.charset.StandardCharsets.UTF_8).equals(md);
        String thirdRel=Diagnostics.write(diagRoot,snap);
        assert thirdRel.equals("mooncake/diag-20261231-173000-123-2.md"):thirdRel;
        assert Files.isRegularFile(diagRoot.resolve("diag-20261231-173000-123-2.md"));
    }
}
