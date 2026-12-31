<p align="center">
  <img src="docs/icon-512.png" alt="Mooncake icon" width="128" height="128">
</p>

<h1 align="center">月饼 Mooncake 0.4.0</h1>

<p align="center">
  适用于 Minecraft 1.20.1 / Forge 47 的零入侵客户端帧时间与阶段性能采样工具<br>
  Zero-intrusion client frame-time &amp; stage performance profiler for Minecraft 1.20.1 (Forge 47)
</p>

<p align="center">
  <a href="https://github.com/wenhaokevin39-dot/mooncake">GitHub</a> ·
  <a href="https://github.com/wenhaokevin39-dot/mooncake/issues">Issues</a> ·
  <a href="LICENSE">LICENSE</a>
</p>

---

## 授权摘要 · License TL;DR

版权所有 © 2026 **Wenhao_Kevin39** · **All Rights Reserved with Limited Exceptions**（完整条款见 [LICENSE](LICENSE)，以英文正文为准）：

- ✅ 允许个人非商业学习与本地自用修改（严禁公开发布任何修改版、补丁或衍生 Mod）
- ✅ 允许整合包纳入**官方未修改本体**（支持 CurseForge / Modrinth 官方分发与创作者分成）
- ✅ 允许视频 / 直播 / 评测 / 教程创作变现，以及公益 / 含赞助机制服务器推荐或要求玩家安装官方未修改本体
- ❌ 严禁任何个人、团体或项目（含免费开源项目）借鉴、复制、反编译、逆向或基于本项目核心源码/算法/架构开发同类竞争优化或性能诊断/采样 Mod
- ❌ 严禁倒卖、打包进付费整合包 / 付费客户端 / 收费启动器，或未经授权的第三方搬运再分发（允许范围内使用需保留署名 `Wenhao_Kevin39` 与官方发布页链接）

---

## 核心特性

- **零入侵纯客户端采样**：适用于 Minecraft 1.20.1、Forge 47（基于 Forge 47.4.11 编译）、Java 17+，无需服务端安装，零网络上传，不依赖 AR、MTS 或 Spark。
- **52 阶段细分耗时与分配**：通过客户端 Mixin 覆盖渲染、客户端 tick、主线程任务队列、区块解码与卸载、光照更新、缓冲创建/释放及 Embeddium 可选网格阶段；支持 `light` / `standard` / `deep` 三档采样力度。
- **常驻 300 帧零分配环形缓冲**：随时在游戏内记录最近帧上下文，无需提前手动开启录制即可生成诊断快照。
- **一键脱敏诊断报告**：`/mooncake diag` 导出 `mooncake/diag-*.md`，包含脱敏后的运行环境与最近 300 帧关键指标，可直接贴入 GitHub Issue 反馈。
- **GPU 时间戳与 JFR 可选对齐**：默认开启 32 对延迟回收 GL 时间戳查询（不主动阻塞等待）；可选开启本地 `sample.jfr`（64 MiB 滚动上限）并与首帧时间线近似对齐。

## 安装

将官方发布的 `mooncake-0.4.0.jar` 放入客户端实例的 `mods/` 目录（请只保留一个版本），启动游戏进入世界后在聊天栏使用 `/mooncake` 命令。

## 命令速查表

| 命令 | 说明 |
| --- | --- |
| `/mooncake start` | 等待 5 秒后采集 60 秒 |
| `/mooncake start 60 B-飞行-v71` | 采集 1 至 600 秒，支持中文场景标签（请勿在标签中写入隐私信息） |
| `/mooncake status` | 查看当前采集状态 |
| `/mooncake stop` | 提前结束并仅保存完整帧；尚无完整帧则取消 |
| `/mooncake diag` | 一键导出脱敏环境与最近 300 帧诊断报告（`mooncake/diag-*.md`），可随时调用并直接贴入 Issue |
| `/mooncake mode` / `light` / `standard` / `deep` | 查看或切换下一轮采样档位（重启后恢复默认 `standard`） |
| `/mooncake gpu on` / `off` | 为下一轮开启或关闭 GPU 时间戳计时（重启后默认开启） |
| `/mooncake jfr on` / `off` | 仅为下一轮启用或取消本地 `sample.jfr` 录制（默认关闭） |

### 采样档位（`/mooncake mode`）

| 档位 | 采集范围 |
| --- | --- |
| `light` | 仅对 `render`、`tick`、`tasks`、`blit`、`display`、`swap`、`chunk`、`unload`、`tick_full`、`tick_block_entities`、`task` 计时，其余仅计数 |
| `standard` | 默认。高频的实体与方块实体绘制、读区段、区段标脏、单实体更新、网格请求及缓冲创建/释放仅计数 |
| `deep` | 52 个阶段全部计时，并在渲染线程使用弱引用跟踪 `RenderedBuffer` 创建与释放（最多 4096 项），适合短时卡顿定位 |

> **提示**：采集结束后结果会异步写入实例目录下的 `mooncake/时间戳-标签/`。请等待聊天栏提示保存完成后再关闭游戏。退出世界时会尝试提前保存，强制结束进程可能丢失当轮数据。单轮最多保存 300000 帧。

## 与山海域全家桶及 `mooncake.Metrics` 配合

月饼可与山海域优化项目下的渲染/内存组件（如 **汤圆 Tangyuan**、**山海书简 ShanhaiScroll** 等）协同使用，用于对照评估帧时间稳定性、GC 停顿与各阶段开销。

渲染引擎或其它协作模组可在采集期间从**渲染线程**软接入 `mooncake.Metrics`：

- `mooncake.Metrics.add("engine_draws", 1L)` — 同帧累加
- `mooncake.Metrics.gauge("key", value)` — 仅保留本帧最后写入值
- 每轮最多支持 32 个键（英文字母开头，可含数字与下划线，最长 48 字符），自动输出到 `stages.csv` 的 `custom_` 列。
- 未在采集中、非渲染线程调用或键名无效时安全返回 `false`。

## 报告文件与指标口径

| 文件 | 内容说明 |
| --- | --- |
| `summary.txt` | UTF-8 汇总摘要，含平均 FPS、P50 / P95 / P99（最近秩）、1% Low、有效样本数、选定配置快照与关键模组加载状态 |
| `frames.csv` | 每帧一行（时间单位纳秒，除以 `1000000` 得毫秒）：`frame`、`start_ns`、`interval_ns`、`render_wall_ns`、`thread_cpu_ns`、`gpu_span_ns`、`client_tick_ns`、`thread_alloc_bytes`、`screen_open`、`unfocused` |
| `stages.csv` | 按 `frame` 关联 `frames.csv`，记录各阶段调用次数、累计耗时、渲染线程分配字节及 `custom_` 自定义指标。父子阶段存在包含关系，**不能直接相加** |
| `slow.csv` | 自动导出超过 25 ms 的帧及前后各 3 帧（重叠区间合并，`slow=1` 标记慢帧） |
| `memory.csv` | 约每 0.5 秒记录已用堆、已提交堆、最大堆、JVM direct 缓冲池、非堆使用量及 GC Bean 累计计数/耗时 |
| `gc.csv` | JVM GC 通知与原因；起止毫秒以首帧为零点，`received_ns` 与 `frames.csv` 共用时间轴 |
| `diag-*.md` | 由 `/mooncake diag` 随时导出的脱敏环境与最近 300 帧 Markdown 诊断报告 |
| `sample.jfr` | 开启 `/mooncake jfr on` 时生成，记录分配采样、执行栈、GC 暂停及阈值 2 ms 的锁/等待/文件 I/O 事件（可能含本机路径，分享前请自行检查） |

### A/B 对照建议

1. 固定场景、相机视角、分辨率、光影、视距、垂直同步与限帧设置；吞吐测试建议关闭垂直同步并确认未触顶。
2. 先让区块、纹理和着色器充分加载，同一路线交替测试 A 与 B（每版至少 3 轮，每轮 60 秒）。
3. 优先对比 **P99 帧间隔、1% Low 与超过 50 ms 的帧数**，再看平均 FPS 与线程 CPU 均值；保持 GPU 计时与 JFR 开关一致。

## 问题反馈

遇到掉帧、卡顿、异常指标或兼容性问题时：

1. 在游戏内执行 **`/mooncake diag`** 生成脱敏报告 `mooncake/diag-*.md`；
2. 前往 [GitHub Issues](https://github.com/wenhaokevin39-dot/mooncake/issues) 提交新 Issue，并直接粘贴 `diag-*.md` 内容（若需补充长测数据，可另行说明采样档位与复现步骤）。

> 注意：若同时上传了 `sample.jfr`，其中文件 I/O 事件可能包含本机路径，请在提交前确认脱敏。

## 本地构建

环境要求：Windows PowerShell 5.1+、JDK 17+、已安装 Minecraft 1.20.1 / Forge 47.4.11 的 `.minecraft` 目录。

`build.ps1` 按以下优先级解析目录，不包含任何本机硬编码路径：

1. 命令行参数：`-Game` / `-Mods`
2. 同目录下可选的 `local.paths.ps1`（已被 `.gitignore` 忽略）
3. 环境变量：`$env:MC_GAME_DIR` / `$env:MC_MODS_DIR`
4. 未指定 `-Mods` 时默认使用 `<Game>\mods`

示例：

```powershell
# 方式一：直接传参
powershell -NoProfile -ExecutionPolicy Bypass -File .\build.ps1 -Game "C:\Path\To\.minecraft" -Mods "C:\Path\To\instance\mods"

# 方式二：创建 local.paths.ps1（不会被 Git 提交）
# if (-not $Game) { $Game = 'C:\Path\To\.minecraft' }
# if (-not $Mods) { $Mods = Join-Path $Game 'mods' }
powershell -NoProfile -ExecutionPolicy Bypass -File .\build.ps1
```

脚本会依次执行 Java 17 编译、`mooncake.Checks` 合成测试、ASM 回调目标校验（若 `$Mods` 下存在 `embeddium-*.jar` 则一并验证可选 `@Pseudo` 目标，否则自动跳过）、打包至 `build/mooncake-0.4.0.jar`、Jar 条目完整性检查及 NightConfig `TomlParser` 元数据校验。`test/GpuCheck.java` 为独立的 LWJGL 冒烟测试，不打入发布包。

---

## English Overview

**Mooncake (`0.4.0`)** is a zero-intrusion, client-side frame-time and stage performance profiler for **Minecraft 1.20.1 (Forge 47, Java 17+)**. It requires no server installation, uploads no data over the network, and has no runtime dependency on AR, MTS, or Spark.

### Highlights
- Profiles **52 nested client stages** (rendering, client tick, task loop, chunk decoding/unloading, lighting, buffer lifecycle, and optional Embeddium mesh phases) with `light`, `standard`, and `deep` modes.
- Keeps an always-on **300-frame zero-allocation ring buffer** so `/mooncake diag` can instantly export a sanitized Markdown diagnostic report (`mooncake/diag-*.md`) ready to paste into [GitHub Issues](https://github.com/wenhaokevin39-dot/mooncake/issues).
- Supports non-blocking GL timestamp queries (32 delayed query pairs, `/mooncake gpu on|off`), optional local JFR recordings (`/mooncake jfr on|off`, 64 MiB rolling cap), and soft integration via `mooncake.Metrics` (`add` / `gauge`, up to 32 custom keys).

### Quick Commands
- `/mooncake start [seconds] [label]` — Warm up 5s and capture 1–600s (default 60s)
- `/mooncake status` / `/mooncake stop` — Inspect status or stop early and flush complete frames
- `/mooncake diag` — Export sanitized environment + last 300 frames report (`mooncake/diag-*.md`)
- `/mooncake mode [light|standard|deep]` — Select next capture profile (default `standard`)
- `/mooncake gpu [on|off]` / `/mooncake jfr [on|off]` — Toggle GPU timing or local JFR for the next run

### Building from Source
Run `powershell -NoProfile -ExecutionPolicy Bypass -File .\build.ps1` with `-Game` (and optional `-Mods`), `$env:MC_GAME_DIR` / `$env:MC_MODS_DIR`, or an untracked `local.paths.ps1`. The script compiles with JDK 17, runs `mooncake.Checks`, verifies Mixin targets with ASM (skipping optional `@Pseudo` targets if `embeddium-*.jar` is absent), validates `META-INF/mods.toml` with Forge's bundled NightConfig `TomlParser`, and outputs `build/mooncake-0.4.0.jar`.

### License
Copyright © 2026 **Wenhao_Kevin39**. **All Rights Reserved with Limited Exceptions** — see [LICENSE](LICENSE) for the authoritative English license text and Chinese summary.
