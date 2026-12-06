# XiaoZhi ServerSleep — GTNH / Minecraft 1.7.10 版

把 1.21.1 版的“按比例判定睡觉跳过夜晚”移植到 **1.7.10 + GTNH**。
产物：`build/libs/xiaozhiserversleep-1.2.0.jar`（正式包，已 reobf）。

---

## 1. 做什么

原版 1.7.10 要求**全员上床**才能跳过夜晚（`WorldServer.areAllPlayersAsleep()`）。
本 mod 只替换**这一个判定**，让“跳到黎明 + 唤醒 + 清雨”继续走原版代码：

* `INSTANT`：达到比例立刻跳过（一次性置到下一黎明）。
* `ACCELERATE`：达到比例后每 tick 推进 `speed` 刻直到黎明，玩家能看到天在加速变亮。
* 比例可配（10~100 的 10 倍数），默认 50%。
* 深睡判定可关：默认要闭眼 5 秒（`sleepTimer >= 100`），关掉则躺下即算。
* 旁观者/创造模式/已死亡玩家不计入分母。

设计原则与 1.21 版一致：**不短路原版的跳过块，只替换判定**，这样原版的
`wakeAllPlayers()`（内含 `resetRainAndThunder()`）、`setWorldTime` 的黎明对齐逻辑
以及其它 mod 对 `wakeUpPlayer` 的挂钩都照旧生效。

---

## 2. 安装

GTNH 自带 UniMixins（0.3.1，已在 `runtimeClasspath` 里），所以：

```
<jar> 丢进 mods/            # GTNH 客户端或服务端都行
```

* 纯服务端逻辑：客户端没有这个 mod 也能进服（`acceptableRemoteVersions = "*"`）。
* 若在**非 GTNH 的纯净 Forge 1.7.10** 上使用，需要先装 UniMixins / MixinBooter
  （jar 的 MANIFEST 声明了 `TweakClass: org.spongepowered.asm.launch.MixinTweaker`，
  没有 mixin 引导会启动失败）。

---

## 3. 配置

首次启动生成 `config/xiaozhiserversleep.cfg`：

```cfg
sleep {
    I:accelerateSpeed=5          # ACCELERATE 每 tick 推进的时间刻数（1~100000）
    B:announcePercentage=true    # 达到比例时是否在聊天栏公告
    B:requireDeepSleep=true      # 是否要求“闭眼 5 秒”（false = 躺下即算）
    S:skipMode=INSTANT           # INSTANT / ACCELERATE
    I:sleepPercentage=50         # 10~100，必须是 10 的倍数
}
```

命令改动会**立即写回**该文件。

---

## 4. 命令

`/serversleep`（别名 `/sleep`），需要权限等级 3（OP / 控制台）：

```
/serversleep ratio [10~100]        查看/设置睡觉比例
/serversleep mode [instant|accelerate]
/serversleep speed [1~100000]
/serversleep status
/serversleep help
```

---

## 5. 实现（1.7.10 版）

| 文件 | 作用 |
| --- | --- |
| `ServerSleepMod.java` | `@Mod` 入口、`@SidedProxy`、注册命令 |
| `config/SleepConfig.java` | Forge `Configuration`（1.7.10 的 `net.minecraftforge.common.config`） |
| `config/SkipMode.java` | `INSTANT` / `ACCELERATE` |
| `handler/ServerSleepManager.java` | 比例判定、同 tick 缓存、ACCELERATE 步进 |
| `mixin/WorldServerMixin.java` | `@Redirect` 替换 `areAllPlayersAsleep()`，`@Inject(TAIL)` 做步进 |
| `command/CommandServerSleep.java` | 管理命令 |

注入点（`net/minecraft/world/WorldServer.java` 的 `tick()`）：

```java
if (this.areAllPlayersAsleep()) {          // <-- @Redirect 接管这里
    if (getGameRules().getGameRuleBooleanValue("doDaylightCycle")) {
        long i = worldInfo.getWorldTime() + 24000L;
        worldInfo.setWorldTime(i - i % 24000L);   // 对齐到下一黎明
    }
    this.wakeAllPlayers();                  // 内部 resetRainAndThunder()
}
```

**1.7.10 的 refmap 是手写映射之外的自动生成**：mixin 注解处理器在编译期把
`areAllPlayersAsleep` / `tick` 映射成 SRG 名并写进
`mixins.xiaozhiserversleep.refmap.json`：

```json
"Lnet/minecraft/world/WorldServer;areAllPlayersAsleep()Z": "Lnet/minecraft/world/WorldServer;func_73056_e()Z",
"tick": "Lnet/minecraft/world/WorldServer;func_72835_b()V"
```

MANIFEST 由 GTNH convention 插件写成：

```
MixinConfigs: mixins.xiaozhiserversleep.json
TweakClass: org.spongepowered.asm.launch.MixinTweaker
FMLCorePluginContainsFMLMod: true
ForceLoadAsMod: true
```

---

## 6. 实测验证（本机，RFG 开发服务端）

1. `gradle runServer` 正常启动：`Done (1.275s)! For help, type "help" or "?"`。
2. mixin 真的贴上了 WorldServer：
   ```
   [mixin]: Mixing WorldServerMixin from mixins.xiaozhiserversleep.json into net.minecraft.world.WorldServer
   ```
3. `@Redirect` 真的在 tick 里被调用（首次触发的探针日志）：
   ```
   [xiaozhiserversleep]: [ServerSleep] sleep hook active: WorldServer.tick 的睡觉判定已接管
   ```
4. 命令链实测（stdin 注入控制台）：
   ```
   /serversleep status            -> 睡觉比例： 50%
   /serversleep mode accelerate   -> 跳过方式： 加速（accelerate）
   /serversleep speed 100         -> 已将加速倍速设为 100
   /serversleep status            -> 比例 50% / 加速倍速 100
   ```
   并确认 `config/xiaozhiserversleep.cfg` 落盘为
   `skipMode=ACCELERATE, accelerateSpeed=100`。
5. 负向对照：把 `@Redirect` 的 target 改成不存在的方法
   （`serversleepNegativeControlXYZ`），注解处理器立刻警告
   `Unable to locate method mapping for @At(INVOKE.<target>)` —— 说明 target 名
   真的参与映射校验（正向包无此警告）。

---

## 7. 本机构建方式（沙箱环境专用）

沙箱路径含中文，触发了两个环境坑，已在 `gradle.properties` / `build.gradle.kts` 里处理：

```properties
# JDK 8 toolchain：JDK 8 的子 JVM 不支持 @argfile，避开“中文路径 + UTF-8 argfile
# 被 GBK 读取”导致的 GradleWorkerMain ClassNotFound
forceToolchainVersion = 8
org.gradle.java.installations.paths = D:/\u684c\u9762/.../_jdks/jdk8u514-b01
org.gradle.java.installations.auto-download = false
enableModernJavaSyntax = false
disableSpotless = true
```

`build.gradle.kts` 只做两件事：剥离 JDK 8 `javac` 不认识的 `--release` / `-Xplugin`
参数；关掉 checkstyle（其 worker 由 Gradle 自己的 JDK 启动，仍会踩 @argfile 编码问题）。

构建命令（`GRADLE_USER_HOME` 必须用 Windows 风格路径，MSYS 的 `/d/...` 会解析错）：

```bash
export GRADLE_USER_HOME='D:/桌面/xiaozhi mod/xiaozhi server sleep/_gradle_home'
export PATH="$(cd ../.tools/jdk-25/jdk-25.0.4.1+1/bin && pwd):$PATH"
unset JAVA_HOME
export VERSION=1.2.0
../.tools/gradle-9.3.1/gradle-9.3.1/bin/gradle --no-daemon --console=plain build
```

依赖下载：`retrofuturagradle`（48MB）在 nexus.gtnewhorizons.com 只有 ~20-70KB/s，
已用 16 线程 Range 下载预置到 `_localrepo/`，并在 `settings.gradle.kts` 的
`pluginManagement.repositories` 首位挂载本地仓库。

---

## 8. 已知限制

* 只统计**主世界**（`dimensionId == 0`）的玩家；下界/末地不参与判定（与 1.21 版一致）。
* GTNH 里若有其它 mod 也改睡觉（例如某些打包的“睡眠跳过”工具），二者会叠加；
  本 mod 不改配置就不会主动介入。
* `ACCELERATE` 直接改 `worldInfo` 的 worldTime，不做插值；倍速过大（>1000）时
  日落/日出会显得跳帧，这是预期。
