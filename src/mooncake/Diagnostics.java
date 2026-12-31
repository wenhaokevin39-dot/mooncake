package mooncake;

import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.ModList;
import org.lwjgl.opengl.GL11C;

import java.io.IOException;
import java.lang.management.BufferPoolMXBean;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryUsage;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

final class Diagnostics {
    static final int RING_CAPACITY = 300;
    static final long OVER_33MS_NS = 33_333_333L;
    static final long OVER_50MS_NS = 50_000_000L;
    static final long OVER_100MS_NS = 100_000_000L;

    static final List<String> VIDEO_KEYS = List.of(
        "renderDistance", "simulationDistance", "maxFps", "enableVsync",
        "fullscreen", "graphicsMode", "fov", "entityDistanceScaling",
        "particles", "mipmapLevels", "biomeBlendRadius", "cloudStatus"
    );

    static final List<String> KEY_MODS = List.of(
        "minecraft", "forge", "mooncake", "tangyuan", "shanhaiscroll", "tourbillon",
        "fangtang", "qingtuan", "niangao", "diting", "embeddium", "rubidium",
        "oculus", "iris", "create", "flywheel", "modernfix", "ferritecore",
        "distanthorizons", "acceleratedrendering", "colorwheel", "createbetterfps",
        "journeymap", "jmi", "mapfrontiers", "quark", "ftbchunks", "mts", "mtsrender",
        "memorysweeper", "alltheleaks", "catalogue"
    );

    private static final DateTimeFormatter DISPLAY_TIME =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.ROOT);
    private static final DateTimeFormatter FILE_TIME =
        DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.ROOT);
    private static final DateTimeFormatter FILE_TIME_MS =
        DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS", Locale.ROOT);

    private Diagnostics() {}

    static final class FrameRing {
        private final long[] samples = new long[RING_CAPACITY];
        private int head;
        private int count;
        private long lastFrameNs;
        private boolean hasLast;

        /** Render-thread only. Zero heap allocation. */
        void record(long nowNs) {
            if (hasLast) {
                long dt = nowNs - lastFrameNs;
                if (dt > 0) {
                    samples[head] = dt;
                    head = (head + 1) % RING_CAPACITY;
                    if (count < RING_CAPACITY) count++;
                }
            } else {
                hasLast = true;
            }
            lastFrameNs = nowNs;
        }

        void reset() {
            head = 0;
            count = 0;
            lastFrameNs = 0L;
            hasLast = false;
        }

        FrameStats snapshot() {
            if (count == 0) return FrameStats.EMPTY;
            long[] sorted = Arrays.copyOf(samples, count);
            long totalNs = 0L;
            int over33 = 0, over50 = 0, over100 = 0;
            for (long dt : sorted) {
                totalNs += dt;
                if (dt > OVER_33MS_NS) over33++;
                if (dt > OVER_50MS_NS) over50++;
                if (dt > OVER_100MS_NS) over100++;
            }
            Arrays.sort(sorted);
            double avgFps = totalNs > 0 ? count * 1e9 / totalNs : 0.0;
            double avgMs = (totalNs / (double) count) / 1e6;
            double p50Ms = Run.percentile(sorted, 50);
            double p95Ms = Run.percentile(sorted, 95);
            double p99Ms = Run.percentile(sorted, 99);
            int k = (count + 99) / 100;
            double slowSum = 0.0;
            for (int i = count - k; i < count; i++) slowSum += sorted[i];
            double slowAvgNs = slowSum / k;
            double onePercentLowFps = slowAvgNs > 0 ? 1e9 / slowAvgNs : 0.0;
            double maxMs = sorted[count - 1] / 1e6;
            return new FrameStats(count, totalNs, avgFps, avgMs, p50Ms, p95Ms, p99Ms,
                onePercentLowFps, maxMs, over33, over50, over100);
        }
    }

    static final class FrameStats {
        static final FrameStats EMPTY =
            new FrameStats(0, 0L, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0, 0, 0);

        final int samples;
        final long totalNs;
        final double avgFps;
        final double avgMs;
        final double p50Ms;
        final double p95Ms;
        final double p99Ms;
        final double onePercentLowFps;
        final double maxMs;
        final int over33ms;
        final int over50ms;
        final int over100ms;

        FrameStats(int samples, long totalNs, double avgFps, double avgMs,
                   double p50Ms, double p95Ms, double p99Ms, double onePercentLowFps,
                   double maxMs, int over33ms, int over50ms, int over100ms) {
            this.samples = samples;
            this.totalNs = totalNs;
            this.avgFps = avgFps;
            this.avgMs = avgMs;
            this.p50Ms = p50Ms;
            this.p95Ms = p95Ms;
            this.p99Ms = p99Ms;
            this.onePercentLowFps = onePercentLowFps;
            this.maxMs = maxMs;
            this.over33ms = over33ms;
            this.over50ms = over50ms;
            this.over100ms = over100ms;
        }
    }

    static final class ShaderInfo {
        final boolean installed;
        final boolean inUse;
        final String packName;

        ShaderInfo(boolean installed, boolean inUse, String packName) {
            this.installed = installed;
            this.inUse = inUse;
            this.packName = packName;
        }
    }

    static final class Snapshot {
        final LocalDateTime capturedAt;
        final String modVersion;
        final String gpuRenderer, gpuVendor, gpuVersion;
        final int windowWidth, windowHeight;
        final String osName, osVersion, osArch;
        final int cpuThreads;
        final String javaVersion, javaVendor;
        final String gcNames;
        final long heapUsedBytes, heapCommittedBytes, heapMaxBytes;
        final long directUsedBytes, nonHeapUsedBytes;
        final ShaderInfo shader;
        final Map<String, String> videoSettings;
        final int totalMods;
        final List<String> keyMods;
        final FrameStats frameStats;
        final String lastRunSummary;

        Snapshot(LocalDateTime capturedAt, String modVersion,
                 String gpuRenderer, String gpuVendor, String gpuVersion,
                 int windowWidth, int windowHeight,
                 String osName, String osVersion, String osArch, int cpuThreads,
                 String javaVersion, String javaVendor, String gcNames,
                 long heapUsedBytes, long heapCommittedBytes, long heapMaxBytes,
                 long directUsedBytes, long nonHeapUsedBytes,
                 ShaderInfo shader, Map<String, String> videoSettings,
                 int totalMods, List<String> keyMods,
                 FrameStats frameStats, String lastRunSummary) {
            this.capturedAt = capturedAt;
            this.modVersion = modVersion;
            this.gpuRenderer = gpuRenderer;
            this.gpuVendor = gpuVendor;
            this.gpuVersion = gpuVersion;
            this.windowWidth = windowWidth;
            this.windowHeight = windowHeight;
            this.osName = osName;
            this.osVersion = osVersion;
            this.osArch = osArch;
            this.cpuThreads = cpuThreads;
            this.javaVersion = javaVersion;
            this.javaVendor = javaVendor;
            this.gcNames = gcNames;
            this.heapUsedBytes = heapUsedBytes;
            this.heapCommittedBytes = heapCommittedBytes;
            this.heapMaxBytes = heapMaxBytes;
            this.directUsedBytes = directUsedBytes;
            this.nonHeapUsedBytes = nonHeapUsedBytes;
            this.shader = shader;
            this.videoSettings = Collections.unmodifiableMap(new LinkedHashMap<>(videoSettings));
            this.totalMods = totalMods;
            this.keyMods = List.copyOf(keyMods);
            this.frameStats = frameStats;
            this.lastRunSummary = lastRunSummary;
        }
    }

    static String stripControlChars(String raw) {
        if (raw == null) return "";
        StringBuilder sb = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c >= 0x20 && c != 0x7F) sb.append(c);
        }
        return sb.toString().trim();
    }

    static String sanitizeSingleLine(String raw) {
        String s = stripControlChars(raw);
        while (s.endsWith("/") || s.endsWith("\\")) {
            s = s.substring(0, s.length() - 1).trim();
        }
        int sep = Math.max(s.lastIndexOf('/'), s.lastIndexOf('\\'));
        if (sep >= 0) s = s.substring(sep + 1).trim();
        return s;
    }

    static ShaderInfo probeShaders() {
        boolean loaded = false;
        try {
            ModList mods = ModList.get();
            loaded = mods.isLoaded("oculus") || mods.isLoaded("iris");
        } catch (Throwable ignored) {}
        return probeShaders(loaded);
    }

    static ShaderInfo probeShaders(boolean modLoaded) {
        if (!modLoaded) return new ShaderInfo(false, false, "Not installed");
        try {
            boolean inUse = readShaderInUse();
            if (!inUse) return new ShaderInfo(true, false, "None (disabled)");
            String pack = sanitizeSingleLine(readShaderPackName());
            if (pack.isEmpty()) pack = "Unknown";
            return new ShaderInfo(true, true, pack);
        } catch (Throwable ignored) {
            return new ShaderInfo(true, false, "Installed (probe unavailable)");
        }
    }

    private static boolean readShaderInUse() throws ReflectiveOperationException {
        try {
            Class<?> apiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object api = apiClass.getMethod("getInstance").invoke(null);
            Method inUse = apiClass.getMethod("isShaderPackInUse");
            return Boolean.TRUE.equals(inUse.invoke(api));
        } catch (Throwable first) {
            Class<?> irisClass = Class.forName("net.irisshaders.iris.Iris");
            Method inUse = irisClass.getMethod("isPackInUseQuick");
            return Boolean.TRUE.equals(inUse.invoke(null));
        }
    }

    private static String readShaderPackName() {
        for (String className : List.of("net.irisshaders.iris.Iris", "net.coderbot.iris.Iris")) {
            try {
                Class<?> irisClass = Class.forName(className);
                Method method = irisClass.getMethod("getCurrentPackName");
                Object value = method.invoke(null);
                if (value instanceof String s && !s.isEmpty()) return s;
            } catch (Throwable ignored) {}
        }
        return "";
    }

    static Map<String, String> readVideoSettings(Path optionsPath) {
        Map<String, String> found = new HashMap<>();
        if (optionsPath != null && Files.isRegularFile(optionsPath)) {
            try {
                for (String line : Files.readAllLines(optionsPath, StandardCharsets.UTF_8)) {
                    int idx = line.indexOf(':');
                    if (idx <= 0) continue;
                    String key = line.substring(0, idx).trim();
                    if (VIDEO_KEYS.contains(key)) {
                        found.put(key, stripControlChars(line.substring(idx + 1)));
                    }
                }
            } catch (Exception ignored) {}
        }
        Map<String, String> ordered = new LinkedHashMap<>();
        for (String key : VIDEO_KEYS) {
            String value = found.get(key);
            if (value != null) ordered.put(key, value);
        }
        return ordered;
    }

    private static String safeGlString(int name) {
        try {
            String value = stripControlChars(GL11C.glGetString(name));
            return value.isEmpty() ? "N/A" : value;
        } catch (Throwable ignored) {
            return "N/A";
        }
    }

    private static String prop(String key) {
        String value = stripControlChars(System.getProperty(key));
        return value.isEmpty() ? "Unknown" : value;
    }

    /** Called on the render thread. Does not perform report file writes. */
    static Snapshot capture(Minecraft mc, FrameRing ring, String lastRunSummary) {
        String renderer = safeGlString(GL11C.GL_RENDERER);
        String vendor = safeGlString(GL11C.GL_VENDOR);
        String glVersion = safeGlString(GL11C.GL_VERSION);
        int width = 0, height = 0;
        try {
            var win = mc.m_91268_();
            if (win != null) {
                width = win.m_85441_();
                height = win.m_85442_();
            }
        } catch (Throwable ignored) {}

        Set<String> gcSet = new LinkedHashSet<>();
        try {
            for (GarbageCollectorMXBean bean : ManagementFactory.getGarbageCollectorMXBeans()) {
                String name = stripControlChars(bean.getName());
                if (!name.isEmpty()) gcSet.add(name);
            }
        } catch (Throwable ignored) {}
        String gcNames = gcSet.isEmpty() ? "Unknown" : String.join(", ", gcSet);

        Runtime rt = Runtime.getRuntime();
        long heapCommitted = rt.totalMemory();
        long heapUsed = heapCommitted - rt.freeMemory();
        long heapMax = rt.maxMemory();
        long directUsed = -1L;
        try {
            for (BufferPoolMXBean pool : ManagementFactory.getPlatformMXBeans(BufferPoolMXBean.class)) {
                if ("direct".equals(pool.getName())) {
                    directUsed = pool.getMemoryUsed();
                    break;
                }
            }
        } catch (Throwable ignored) {}
        long nonHeapUsed = -1L;
        try {
            MemoryUsage nonHeap = ManagementFactory.getMemoryMXBean().getNonHeapMemoryUsage();
            if (nonHeap != null) nonHeapUsed = nonHeap.getUsed();
        } catch (Throwable ignored) {}

        Path optionsPath = null;
        try {
            if (mc.f_91069_ != null) optionsPath = mc.f_91069_.toPath().resolve("options.txt");
        } catch (Throwable ignored) {}
        Map<String, String> video = readVideoSettings(optionsPath);

        int totalMods = 0;
        List<String> keyMods = new ArrayList<>();
        try {
            var mods = ModList.get().getMods();
            totalMods = mods.size();
            Map<String, String> versions = new HashMap<>(mods.size() * 2);
            for (var mod : mods) {
                versions.put(mod.getModId(), stripControlChars(mod.getVersion().toString()));
            }
            for (String id : KEY_MODS) {
                String ver = versions.get(id);
                if (ver != null) keyMods.add(id + " " + ver);
            }
        } catch (Throwable ignored) {}

        ShaderInfo shader = probeShaders();
        FrameStats stats = ring == null ? FrameStats.EMPTY : ring.snapshot();
        String cleanLastRun = lastRunSummary == null ? "" : stripControlChars(lastRunSummary);

        return new Snapshot(
            LocalDateTime.now(), Mooncake.VERSION,
            renderer, vendor, glVersion, width, height,
            prop("os.name"), prop("os.version"), prop("os.arch"), rt.availableProcessors(),
            prop("java.version"), prop("java.vendor"), gcNames,
            heapUsed, heapCommitted, heapMax, directUsed, nonHeapUsed,
            shader, video, totalMods, keyMods, stats, cleanLastRun
        );
    }

    static String format(Snapshot s) {
        StringBuilder md = new StringBuilder(1024);
        md.append("# Mooncake Environment Diagnostics\n\n");
        md.append("- **Mod**: Mooncake ").append(stripControlChars(s.modVersion)).append('\n');
        md.append("- **Captured**: ").append(s.capturedAt.format(DISPLAY_TIME)).append("\n\n");

        md.append("## System & Graphics\n");
        md.append("- **OS**: ").append(s.osName).append(' ').append(s.osVersion)
            .append(" (").append(s.osArch).append(")\n");
        md.append("- **CPU Threads**: ").append(s.cpuThreads).append('\n');
        md.append("- **GPU**: ").append(s.gpuRenderer).append('\n');
        md.append("- **GPU Vendor**: ").append(s.gpuVendor).append('\n');
        md.append("- **OpenGL**: ").append(s.gpuVersion).append('\n');
        md.append("- **Resolution**: ").append(s.windowWidth).append(" x ").append(s.windowHeight).append('\n');
        md.append("- **Shaders**: ").append(s.shader.packName).append("\n\n");

        md.append("## JVM & Memory\n");
        md.append("- **Java**: ").append(s.javaVersion).append(" (").append(s.javaVendor).append(")\n");
        md.append("- **GC**: ").append(s.gcNames).append('\n');
        md.append(Run.fmt("- **Heap**: %.1f / %.1f / %.1f MiB (used / committed / max)%n",
            toMiB(s.heapUsedBytes), toMiB(s.heapCommittedBytes), toMiB(s.heapMaxBytes)));
        md.append("- **Direct Buffer**: ")
            .append(s.directUsedBytes >= 0 ? Run.fmt("%.1f MiB", toMiB(s.directUsedBytes)) : "N/A").append('\n');
        md.append("- **Non-Heap**: ")
            .append(s.nonHeapUsedBytes >= 0 ? Run.fmt("%.1f MiB", toMiB(s.nonHeapUsedBytes)) : "N/A").append("\n\n");

        md.append("## Recent Frame Times (Ring Buffer)\n");
        FrameStats fs = s.frameStats;
        if (fs.samples == 0) {
            md.append("- No complete frames recorded yet.\n\n");
        } else {
            md.append(Run.fmt("- **Samples**: %d frames (%.3f s)%n", fs.samples, fs.totalNs / 1e9));
            md.append(Run.fmt("- **Avg FPS / Frame Time**: %.1f FPS / %.2f ms%n", fs.avgFps, fs.avgMs));
            md.append(Run.fmt("- **1%% Low FPS**: %.1f FPS%n", fs.onePercentLowFps));
            md.append(Run.fmt("- **Percentiles (P50 / P95 / P99 / Max)**: %.2f / %.2f / %.2f / %.2f ms%n",
                fs.p50Ms, fs.p95Ms, fs.p99Ms, fs.maxMs));
            md.append(Run.fmt("- **Spikes (>33.3ms / >50ms / >100ms)**: %d / %d / %d%n%n",
                fs.over33ms, fs.over50ms, fs.over100ms));
        }

        md.append("## Last Mooncake Sample\n");
        if (s.lastRunSummary == null || s.lastRunSummary.isEmpty()) {
            md.append("- None\n\n");
        } else {
            md.append("- ").append(stripControlChars(s.lastRunSummary)).append("\n\n");
        }

        md.append("## Video Settings (`options.txt`)\n");
        if (s.videoSettings.isEmpty()) {
            md.append("- Unavailable\n\n");
        } else {
            for (var entry : s.videoSettings.entrySet()) {
                md.append("- `").append(entry.getKey()).append("`: ").append(entry.getValue()).append('\n');
            }
            md.append('\n');
        }

        md.append(Run.fmt("## Loaded Key Mods (%d of %d total)%n", s.keyMods.size(), s.totalMods));
        if (s.keyMods.isEmpty()) {
            md.append("- None detected\n");
        } else {
            for (String mod : s.keyMods) {
                md.append("- `").append(mod).append("`\n");
            }
        }
        return md.toString();
    }

    static String write(Path root, Snapshot s) throws IOException {
        Files.createDirectories(root);
        String content = format(s);
        LocalDateTime now = s.capturedAt != null ? s.capturedAt : LocalDateTime.now();
        String base = "diag-" + now.format(FILE_TIME) + ".md";
        Path target = root.resolve(base);
        if (!tryCreate(target, content)) {
            String msBase = "diag-" + now.format(FILE_TIME_MS);
            target = root.resolve(msBase + ".md");
            int seq = 2;
            while (!tryCreate(target, content)) {
                target = root.resolve(msBase + "-" + (seq++) + ".md");
            }
        }
        return "mooncake/" + target.getFileName();
    }

    private static boolean tryCreate(Path target, String content) throws IOException {
        try {
            Files.writeString(target, content, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
            return true;
        } catch (FileAlreadyExistsException e) {
            return false;
        }
    }

    private static double toMiB(long bytes) {
        return bytes / 1048576.0;
    }
}
