package mooncake;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.*;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11C;
import java.lang.management.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

@Mod.EventBusSubscriber(modid="mooncake",value=Dist.CLIENT)
public final class Client {
    static Run run;
    static GpuTimer gpu;
    static long ready, last, lastCpu, lastAlloc, tickStart, nextMemory;
    static Probes.Mode mode=Probes.Mode.STANDARD;
    static boolean useGpu=true, withFlight;
    static CompletableFuture<String> saving;
    static CompletableFuture<String> diagSaving;
    static volatile String lastRunSummary;
    static final Diagnostics.FrameRing frameRing=new Diagnostics.FrameRing();
    static ThreadMXBean thread;
    static com.sun.management.ThreadMXBean extended;
    static List<GarbageCollectorMXBean> collectors;
    static BufferPoolMXBean direct;
    static final Set<String> settings=Set.of("enableVsync","maxFps","fullscreen","renderDistance",
        "simulationDistance","graphicsMode","fov","entityDistanceScaling","particles","mipmapLevels");

    static Minecraft mc(){return Minecraft.m_91087_();}
    static int say(String msg){
        mc().f_91065_.m_93076_().m_93785_(Component.m_237113_("§6[月饼] §f"+msg));
        return 1;
    }
    static LiteralArgumentBuilder<CommandSourceStack> cmd(String s){
        return LiteralArgumentBuilder.literal(s);
    }
    @SubscribeEvent
    public static void commands(RegisterClientCommandsEvent e){
        var seconds=RequiredArgumentBuilder.<CommandSourceStack,Integer>argument("seconds",IntegerArgumentType.integer(1,600));
        seconds.executes(c->start(IntegerArgumentType.getInteger(c,"seconds"),"test"));
        seconds.then(RequiredArgumentBuilder.<CommandSourceStack,String>argument("label",StringArgumentType.greedyString())
            .executes(c->start(IntegerArgumentType.getInteger(c,"seconds"),StringArgumentType.getString(c,"label"))));
        e.getDispatcher().register(cmd("mooncake")
            .executes(c->say("start [秒数] [标签]  |  stop  |  status  |  diag  |  gpu on/off  |  jfr on/off  |  mode light/standard/deep"))
            .then(cmd("start").executes(c->start(60,"test")).then(seconds))
            .then(cmd("stop").executes(c->stop()))
            .then(cmd("diag").executes(c->diag()))
            .then(cmd("status").executes(c->say(run==null?(saving==null?"空闲":"报告写入中"):
                (last==0?"预热中":Run.fmt("%s  %.1f / %d 秒  %d 帧",run.label,run.duration/1e9,run.seconds,run.n)))))
            .then(cmd("mode").executes(c->say("下一轮 "+mode))
                .then(cmd("light").executes(c->select(Probes.Mode.LIGHT)))
                .then(cmd("standard").executes(c->select(Probes.Mode.STANDARD)))
                .then(cmd("deep").executes(c->select(Probes.Mode.DEEP))))
            .then(cmd("jfr").then(cmd("on").executes(c->flightMode(true))).then(cmd("off").executes(c->flightMode(false))))
            .then(cmd("gpu").then(cmd("on").executes(c->gpuMode(true))).then(cmd("off").executes(c->gpuMode(false)))));
    }

    static int select(Probes.Mode next){mode=next;return say("下一轮 "+next);}
    static int flightMode(boolean enabled){
        withFlight=enabled;
        return say("下次采集 JFR "+(enabled?"开启":"关闭"));
    }
    static int diag(){
        if(diagSaving!=null) return say("诊断报告写入中，请稍候。");
        var m=mc();
        Diagnostics.Snapshot snap=Diagnostics.capture(m,frameRing,lastRunSummary);
        Path root=m.f_91069_.toPath().resolve("mooncake");
        diagSaving=CompletableFuture.supplyAsync(()->{
            try{return "诊断报告已保存："+Diagnostics.write(root,snap)+"（可直接粘贴至 GitHub Issue）";}
            catch(Exception ex){ex.printStackTrace();return "写入诊断报告失败，请检查日志。";}
        });
        return say("正在生成环境诊断报告...");
    }
    static int gpuMode(boolean enabled){
        useGpu=enabled;
        return say("下一轮 GPU 计时"+(enabled?"开启":"关闭"));
    }
    static int start(int seconds,String name){
        if(run!=null || saving!=null) return say("请等待本轮结束。");
        if(mc().f_91073_==null) return say("请进入世界后开始。");
        Run r=new Run(name,seconds);
        thread=ManagementFactory.getThreadMXBean();
        extended=thread instanceof com.sun.management.ThreadMXBean ext &&
            ext.isThreadAllocatedMemorySupported() && ext.isThreadAllocatedMemoryEnabled()?ext:null;
        collectors=ManagementFactory.getGarbageCollectorMXBeans();
        r.probes=new Probes(r.frame.length,extended,mode);
        r.info.append("Probe mode=").append(mode).append("\n");
        direct=ManagementFactory.getPlatformMXBeans(BufferPoolMXBean.class).stream()
            .filter(b->"direct".equals(b.getName())).findFirst().orElse(null);
        r.memory.add("elapsed_ns,used_heap_bytes,gc_count_total,gc_time_total_ms,committed_heap_bytes,max_heap_bytes,direct_bytes,nonheap_used_bytes");
        r.info.append("MemorySweeper loaded=").append(ModList.get().isLoaded("memorysweeper")).append("\n");
        var win=mc().m_91268_();
        r.info.append("Java ").append(System.getProperty("java.version")).append("  CPU threads ")
            .append(Runtime.getRuntime().availableProcessors()).append("  Xmx bytes ")
            .append(Runtime.getRuntime().maxMemory()).append("\n")
            .append(GL11C.glGetString(GL11C.GL_RENDERER)).append("  ")
            .append(GL11C.glGetString(GL11C.GL_VERSION)).append("\n")
            .append(win.m_85441_()).append("x").append(win.m_85442_()).append("  GPU timer requested=").append(useGpu).append("\n");
        ModList.get().getMods().stream().filter(m->Set.of("minecraft","forge","mooncake","tangyuan","diting","journeymap","jmi","mapfrontiers","quark","ftbchunks","mtsrender","mts","acceleratedrendering",
            "oculus","embeddium","distanthorizons","memorysweeper").contains(m.getModId()))
            .forEach(m->r.info.append(m.getModId()).append(" ").append(m.getVersion()).append("\n"));
        try {
            for(String line:Files.readAllLines(mc().f_91069_.toPath().resolve("options.txt")))
                if(settings.contains(line.split(":",2)[0])) r.info.append(line).append("\n");
        } catch(Exception ex){ r.info.append("options.txt unavailable\n"); }
        gpu=new GpuTimer(useGpu);
        r.collections.listen(collectors);
        if(withFlight){
            withFlight=false;
            try{r.flight=Flight.start(seconds);}
            catch(RuntimeException|LinkageError e){say("JFR 不可用，继续采集 CSV。");}
        }
        r.info.append("JFR enabled=").append(r.flight!=null).append("\n");
        run=r;
        last=tickStart=nextMemory=0;
        ready=System.nanoTime()+5_000_000_000L;
        return say(r.label+"  5 秒预热后记录 "+seconds+" 秒。结束后自动保存，可用 /mooncake stop 提前结束。");
    }
    static long cpu(){
        return thread.isCurrentThreadCpuTimeSupported() && thread.isThreadCpuTimeEnabled()?thread.getCurrentThreadCpuTime():-1;
    }
    static long alloc(){
        return extended==null?-1:extended.getCurrentThreadAllocatedBytes();
    }
    static void memory(){
        long count=0,time=0;
        for(var bean:collectors){
            count+=Math.max(0,bean.getCollectionCount());
            time+=Math.max(0,bean.getCollectionTime());
        }
        Runtime rt=Runtime.getRuntime();
        long committed=rt.totalMemory(),used=committed-rt.freeMemory();
        run.peak=Math.max(run.peak,used);
        run.memory.add(run.duration+","+used+","+count+","+time+","+committed+","+rt.maxMemory()+","+
            (direct==null?"":direct.getMemoryUsed())+","+ManagementFactory.getMemoryMXBean().getNonHeapMemoryUsage().getUsed());
        nextMemory=run.duration+500_000_000L;
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void begin(TickEvent.RenderTickEvent e){
        if(e.phase!=TickEvent.Phase.START) return;
        long now=System.nanoTime();
        frameRing.record(now);
        if(saving!=null && saving.isDone()){
            String result=saving.join();
            saving=null;
            say(result);
        }
        if(diagSaving!=null && diagSaving.isDone()){
            String result=diagSaving.join();
            diagSaving=null;
            say(result);
        }
        if(run==null) return;
        if(now<ready) return;
        long c=cpu(),a=alloc();
        if(last!=0){
            run.probes.seal();
            int i=run.n;
            if(lastCpu>=0 && c>=lastCpu) run.cpu[i]=c-lastCpu;
            if(lastAlloc>=0 && a>=lastAlloc) run.alloc[i]=a-lastAlloc;
            if(run.add(now-last)){
                finish(run.duration>=run.seconds*1_000_000_000L?"完成":"达到帧数上限");
                return;
            }
        }
        if(last==0){run.collections.start(now);if(run.flight!=null)run.flight.mark(now);}
        last=now; lastCpu=c; lastAlloc=a;
        run.probes.open(run.n);
        gpu.poll(run);
        if(run.duration>=nextMemory) memory();
        var m=mc();
        run.flags[run.n]=(byte)((m.f_91080_!=null?1:0) |
            (GLFW.glfwGetWindowAttrib(m.m_91268_().m_85439_(),GLFW.GLFW_FOCUSED)==0?2:0));
        Probes.begin(Probes.RENDER);
        gpu.begin(run.n);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void end(TickEvent.RenderTickEvent e){
        if(run!=null && last!=0 && e.phase==TickEvent.Phase.END){
            gpu.end();
            Probes.end(Probes.RENDER);
            run.render[run.n]=System.nanoTime()-last;
        }
    }
    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e){
        if(run==null || last==0) return;
        if(e.phase==TickEvent.Phase.START) {
            tickStart=System.nanoTime();
            Probes.begin(Probes.TICK);
        } else if(tickStart!=0){
            Probes.end(Probes.TICK);
            run.tick[run.n]+=System.nanoTime()-tickStart;
            tickStart=0;
        }
    }
    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut e){
        frameRing.reset();
        if(run!=null) finish("退出世界");
    }
    static int stop(){
        if(run==null) return say("当前没有测试。");
        boolean empty=run.n==0;
        finish("手动停止");
        return say(empty?"未采集完整帧，已取消。":"正在保存。");
    }
    static void finish(String reason){
        Run r=run;
        Probes.current=null;
        r.collections.close();
        gpu.close(r);
        gpu=null;
        if(r.n>0) memory();
        run=null;
        if(r.n==0){if(r.flight!=null)r.flight.close();return;}
        Path root=mc().f_91069_.toPath().resolve("mooncake");
        saving=CompletableFuture.supplyAsync(()->{
            try {
                String res=r.save(root,reason);
                if(r.lastDirName!=null) lastRunSummary="mooncake/"+r.lastDirName+" | "+r.lastHeadline;
                return res;
            }
            catch(Exception ex){ex.printStackTrace();return "写入报告失败，请检查日志。";}
            finally{if(r.flight!=null)r.flight.close();}
        });
    }
}
