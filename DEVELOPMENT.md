# ServerSleep 开发者文档

本文件面向想维护、修改或重新构建本 mod 的开发者。记录了：技术栈、目录结构、构建方式、功能实现架构，以及**开发过程中踩到的坑与注意事项**（第 7 节是重点，很多是在特定环境下才出现的，但 API/逻辑类的坑对任何 1.21.1 三平台开发都通用）。

---

## 1. 概览与技术栈

**三个平台版本**（MC **1.21.1**，Mod ID `xiaozhiserversleep`，纯服务端）：

| 平台 | 目录 | 构建插件 | 映射 | 构建 Gradle | 关键前置 |
|------|------|----------|------|------|------|
| **NeoForge** | 仓库根目录 | ModDevGradle `2.0.144` | 官方(mojmap) | `8.12` | Java 21 |
| **Fabric** | `fabric/` | fabric-loom `1.11.8` | 官方(mojmap) | `8.14` | Java 21 |
| **Forge** | `forge/` | ForgeGradle `7.0.3` | 官方(mojmap) | `9.3.1` | Java 21 + **构建工具需 Java 25** |

- **关键点**：三个平台都用了 **Mojang 官方(mojmap)映射**，因此**核心逻辑代码完全一致**，只需按各平台改「入口类 + 配置类 + Mixin 声明 + 构建脚本」。
- 显示名：`XiaoZhi ServerSleep`；类型：纯服务端逻辑（Mixin + 事件 + 服务端配置）。

### 1.1 命名规范（重要）

**这是本项目既定命名规范，新增 mod / 改版本时务必遵守：**

- **Mod ID**：`xiaozhiserversleep`（author 前缀 `xiaozhi` + 功能名 `serversleep`）
- **显示名（displayName）**：`XiaoZhi ServerSleep`
- **jar 文件名格式**：`<modid>-<mod版本>-<loader>-<游戏版本>.jar`
  - 例：`xiaozhiserversleep-1.1.1-neoforge-1.21.1.jar`、`...-fabric-1.21.1.jar`、`...-forge-1.21.1.jar`
- **配置文件**：NeoForge/Forge 用 `config/xiaozhiserversleep-server.toml`；Fabric 用 `config/xiaozhiserversleep-server.properties`
- **指令**：`/sleep`（与 mod id 无关，保持简洁）

配置位置（改名称/版本只需改这一处，其余自动同步）：
- **唯一来源：各平台 `gradle.properties` 的 `mod_id`、`mod_version`、`minecraft_version`**
- 各平台 `build.gradle`：`version = "${mod_version}-<loader>-${minecraft_version}"` + `base { archivesName = mod_id }`
- 各平台 mod 元数据里的 `version` 用 `${version}` 占位符，构建时自动填充

> **改版本号**：把各平台 `gradle.properties` 的 `mod_version` 改成新版本，jar 文件名和 mod 内 `version` 都会自动变（无需手动改多处）。例如 `mod_version=1.1.1` → 各平台产物自动为 `xiaozhiserversleep-1.1.1-<loader>-1.21.1.jar`。

---

## 2. 目录结构

```
xiaozhi server sleep/
├─ build.gradle
├─ settings.gradle
├─ gradle.properties
├─ build.cmd                     # Windows 一键构建（带镜像参数）
├─ gradlew / gradlew.bat
├─ gradle/
│  ├─ wrapper/                   # gradle wrapper
│  └─ neoforged-mirror.init.gradle  # maven.neoforged.net -> forgecdn 镜像重定向（init script）
├─ README.md                     # 面向玩家的使用说明
├─ DEVELOPMENT.md                # 本文档
└─ src/main/
   ├─ java/com/xiaozhiserversleep/
   │  ├─ ServerSleepMod.java         # @Mod 入口：注册配置/命令事件
   │  ├─ command/SleepCommands.java  # /sleep 指令（中文提示 + mode tab 补全）
   │  ├─ config/SleepConfig.java     # ModConfigSpec；SkipMode + 持久化
   │  ├─ config/SkipMode.java        # INSTANT / ACCELERATE 枚举
   │  ├─ handler/ServerSleepManager.java  # 阈值判定 + 深睡计数 + 两种跳过逻辑
   │  └─ mixin/ServerLevelMixin.java # Mixin：接管原版跳过
   └─ resources/
      ├─ META-INF/neoforge.mods.toml
      ├─ serversleep.mixins.json
      └─ pack.mcmeta
```

> 上图是**根目录（NeoForge 版）**的结构。同级还有两个独立子项目，结构与它类似：
> - `fabric/`：Fabric 1.21.1 版（`fabric.mod.json` 入口、`serversleep.mixins.json`、简单 Properties 配置，Loom `1.11.8` + Gradle `8.14`）。
> - `forge/`：Forge 1.21.1 版（`META-INF/mods.toml` 入口、`xiaozhiserversleep.mixins.json`、ForgeConfigSpec 配置，ForgeGradle `7.0.3` + Gradle `9.3.1`）。
> - `forge1201/`：Forge **1.20.1** 版（同样的 `mods.toml` / `xiaozhiserversleep.mixins.json` / ForgeConfigSpec，ForgeGradle `6.0.54` + Gradle `8.14` + reobf；**额外带 `xiaozhiserversleep.refmap.json`**）。
> 四个子项目各自有**独立 gradlew**；**核心逻辑类（`ServerSleepManager` / `ServerLevelMixin` / `SleepCommands` / `SkipMode`）完全相同**，仅入口类、配置类、mod 元数据、构建脚本不同。

---

## 3. 开发环境与网络注意事项（重要）

这是本机（国内网络 + 受限沙箱）实际遇到的问题。**前两条对国内开发者普遍适用**。

### 3.1 `maven.neoforged.net` 是被墙，不是下线
- 现象：下载 Gradle 依赖时 `Connection reset` / `Remote host terminated the handshake`，时好时坏；用 `web_search` 查到社区结论：官方仓库在国内被墙。
- 解决：改用镜像 `https://neoforged.forgecdn.net/`。MDG 在 `net.neoforged.moddevgradle.internal.RepositoriesPlugin` 中硬编码 `maven.neoforged.net` 并 `sortFirst` 排到最前。方案：
  - 本项目做法：`gradle/neoforged-mirror.init.gradle` 通过 **`settings.dependencyResolutionManagement.repositories.all`** 和 **`beforeProject { project.repositories.all }`** 把含 `maven.neoforged.net` 的仓库 URL 改写为 `neoforged.forgecdn.net`。命令：
    ```bash
    gradlew --init-script gradle\neoforged-mirror.init.gradle build
    ```
  - 补充（如需直连官方）：改 hosts `104.21.89.226 maven.neoforged.net`（社区验证可行，但属系统级修改）。

### 3.2 `services.gradle.org` 下载 Gradle 分发版会卡死
- 现象：下载 `gradle-8.12-bin.zip` 时 `Connection reset` / 超时。
- 解决：用腾讯镜像 `https://mirrors.cloud.tencent.com/gradle/gradle-8.12-bin.zip`；本项目 `gradle/wrapper/gradle-wrapper.properties` 的 `distributionUrl` 已指向它。

### 3.3 沙箱里 curl / .NET 无法做 HTTPS（`SEC_E_NO_CREDENTIALS`）
- 现象：`curl.exe` 与 PowerShell `Invoke-WebRequest`（走 schannel）报 `SEC_E_NO_CREDENTIALS` / `基础连接关闭`；但普通 HTTP 能通。
- 结论：**用 Java（SunJSSE / `java.net.http.HttpClient`）做 HTTPS 下载**，它不受 schannel 影响（本 mod 开发时写了个带重试的 `tools/dl.java` 下载器）。

### 3.4 PowerShell 写文件带 BOM
- `Set-Content -Encoding UTF8` 会写 BOM；Java 直接执行源码时报 `非法字符: '\ufeff'`。
- 解决：`[System.IO.File]::WriteAllText(path, txt, (New-Object System.Text.UTF8Encoding($false)))`。

### 3.5 命令行传 `-D` 被 Gradle 误当成任务名
- 现象：`gradle -Dorg.gradle.vfs.watch=false ... build`（配合 PowerShell 反引号续行）报 `Task '.gradle.vfs.watch=false' not found`。
- 解决：**不要把 JVM/系统属性写在命令行**，放进 `gradle.properties` 的 `org.gradle.jvmargs`。

### 3.6 网络不稳定，首次连接常失败
- `gradle.properties` 里已加：
  ```
  org.gradle.jvmargs=-Xmx3G -Dorg.gradle.internal.http.connectionTimeout=120000 -Dorg.gradle.internal.http.socketTimeout=120000
  org.gradle.vfs.watch=false
  ```
- 注意 Gradle 内部用的 Apache HttpClient **重试不如 Java `HttpClient` 强**，所以个别依赖可能需重跑一次 `build` 才能全部拉齐。

### 3.7 原生 File watcher 线程报错（无害）
- 现象：`Caught exception: Couldn't open current thread, error = 5` / `Exception in thread "File watcher server"`。
- 结论：沙箱限制原生线程，**不影响构建结果**；用 `org.gradle.vfs.watch=false` 可避免。

---

## 4. 构建命令（按平台）

**NeoForge（根目录）**
```bash
# 一般网络
gradlew build
# 受限网络（含国内）：官方 maven.neoforged.net 被墙，用镜像
gradlew --init-script gradle\neoforged-mirror.init.gradle build
# Windows 一键：双击 build.cmd（已内置镜像参数）
```
产物：`build/libs/xiaozhiserversleep-1.1.1-neoforge-1.21.1.jar`

**Fabric（`fabric/`，Gradle 8.14 + Loom 1.11.8）**
```bash
# 本机已验证可用的命令（用 .tools 里的发行版，绕开 wrapper 下载）
cd fabric && ../.tools/gradle-8.14/gradle-8.14/bin/gradle build
```
产物：`fabric/build/libs/xiaozhiserversleep-1.1.1-fabric-1.21.1.jar`
- 运行需安装 `fabric-loader` + `fabric-api`。

**Forge（`forge/`，Gradle 9.3.1 + ForgeGradle 7.0.3）**
```bash
# JDK 25 放在 PATH 里，不要设 JAVA_HOME（MSYS 下 gradle 启动脚本只认 $JAVA_HOME/bin/java，找不到 java.exe 会报 invalid directory）
cd forge && export PATH="$(cd ../.tools/jdk-25/jdk-25.0.4.1+1/bin && pwd):$PATH" && unset JAVA_HOME \
  && ../.tools/gradle-9.3.1/gradle-9.3.1/bin/gradle build
```
产物：`forge/build/libs/xiaozhiserversleep-1.1.1-forge-1.21.1.jar`
- 运行需安装 `forge` + `minecraft`。
- **构建前置**：ForgeGradle 7 的 mavenizer 工具要求 **Java 25**（游戏运行时是 Java 21）。本机若无 Java 25，请安装 JDK 25 并在 `gradle.properties` 的 `org.gradle.java.installations.paths` 指向它。
- 首次构建要 mavenize Forge（下载 + 反编译），**约 7 分钟**，之后有缓存。

**Forge 1.20.1（`forge1201/`，Gradle 8.14 + ForgeGradle 6.0.54）**
```bash
cd forge1201 && ../.tools/gradle-8.14/gradle-8.14/bin/gradle build --no-daemon --console=plain
```
产物：`forge1201/build/libs/xiaozhiserversleep-1.1.1-forge-1.20.1.jar`
- 编译用 **JDK 21** 跑 Gradle，但 `sourceCompatibility/targetCompatibility = 17`（1.20.1 运行时是 Java 17）；本机没有 JDK 17 也能构建。
- **FG6 与 FG7 的三处硬差异**（移植时最容易踩）：
  1. **必须 reobf**：1.20.1 运行时是 SRG 成员名（类名仍是 mojmap）。FG6 的 `reobfJar` 会自动跑，jar 里 `ServerLevelMixin` 的注解字符串**仍是 named**，不会被改写。
  2. **必须自带 refmap**：FG6 不生成 refmap，也不会给 dev run 自动加 `mixin.env.remapRefMap`（jar 里搜不到该字符串）。所以 `src/main/resources/xiaozhiserversleep.refmap.json` 是手写的，并由 `xiaozhiserversleep.mixins.json` 的 `"refmap"` 字段引用；**漏了它 mod 在 1.20.1 上会静默不生效**。
  3. **`runs` 语法**：FG6 不接受 `runs { configureEach { workingDir = ... } }`（`MissingPropertyException: workingDir` + `Could not create domain object 'client'`），要用命名的 `client {}` / `server {}` 块 + `workingDirectory project.file('run')`。
- `pluginManagement` 只留 `maven.minecraftforge.net` + `mavenCentral`，FG 版本写死 `6.0.54`；写成动态区间 `[6.0,6.2)` 会去 plugins.gradle.org 解析而卡死 10 分钟以上（该域在本机是 404/不可达）。
- 首次构建约 48 秒（decompile + mcp 映射生成），产物 17.7 KB。

> 各平台 wrapper 的 `distributionUrl` 已指向国内可达的 Gradle 镜像（腾讯），但在本机实测 **wrapper 下载会拿到损坏的 zip**（`zip END header not found`），因此 fabric/forge 直接用 `.tools/` 里的 Gradle 发行版；根目录的 NeoForge wrapper 正常。

---

## 5. 功能实现架构（数据流）

```
服务器每 tick（主世界）
  └─ ServerLevel.tick(BooleanSupplier)
       ├─ [Mixin @Redirect] sleepStatus.areEnoughSleeping(...)      -> 换成 mod 判定
       ├─ [Mixin @Redirect] sleepStatus.areEnoughDeepSleeping(...)  -> 换成 mod 判定
       │      → 两个条件都为 true 时，原版那段「setDayTime(下一 dawn) + wakeUpAllPlayers + resetWeatherCycle」
       │        原样执行（含 EventHooks.onSleepFinished），mod 不再手写跳时间/唤醒
       └─ [Mixin @Inject @At("TAIL")]
            └─ if (dimension() == OVERWORLD) ServerSleepManager.tick(level)
                  └─ 只负责 ACCELERATE 的小步推进：
                       已有加速状态且未到最后一格 → setDayTime(now+speed)
                       到最后一格 → 什么都不做，下一 tick 的 @Redirect 返回 true 交给原版收尾
                       有人提前下床（深睡人数 < required）→ 取消加速
（INSTANT 模式完全不用写时间/唤醒：@Redirect 直接放行原版代码）
```

配置流程：

```
启动 → ModConfigEvent.Loading（mod 总线）捕获 ModConfig
     → 指令修改 ConfigValue.set(x) → SleepConfig.save() → ILoadedConfig.save() 写盘
```

---

## 6. 关键集成点详解

### 6.1 `ServerLevelMixin`（`mixin/ServerLevelMixin.java`）
```java
@Unique
private boolean serversleep$vanillaSkipAllowed() {
    ServerLevel self = (ServerLevel)(Object)this;
    return self.dimension() == Level.OVERWORLD && ServerSleepManager.vanillaShouldSkip(self);
}

// 条件 1：床上睡着人数 -> mod 比例判定
@Redirect(method = "tick(Ljava/util/function/BooleanSupplier;)V",
    at = @At(value="INVOKE", target="Lnet/minecraft/server/players/SleepStatus;areEnoughSleeping(I)Z"))
private boolean serversleep$enoughSleeping(SleepStatus s, int pct) { return serversleep$vanillaSkipAllowed(); }

// 条件 2：深睡人数 -> 同样交给 mod（否则游戏规则比例会二次拦截）
@Redirect(method = "tick(Ljava/util/function/BooleanSupplier;)V",
    at = @At(value="INVOKE", target="Lnet/minecraft/server/players/SleepStatus;areEnoughDeepSleeping(ILjava/util/List;)Z"))
private boolean serversleep$enoughDeepSleeping(SleepStatus s, int pct, List<ServerPlayer> players) {
    return serversleep$vanillaSkipAllowed();
}

// announceSleepStatus 里的同一判定 -> 让 "skipping night" 标题按 mod 阈值显示
@Redirect(method = "announceSleepStatus()V",
    at = @At(value="INVOKE", target="Lnet/minecraft/server/players/SleepStatus;areEnoughSleeping(I)Z"))
private boolean serversleep$announce(SleepStatus s, int pct) { return serversleep$vanillaSkipAllowed(); }

// TAIL：只做 ACCELERATE 的小步推进
@Inject(method = "tick(Ljava/util/function/BooleanSupplier;)V", at = @At("TAIL"))
private void serversleep$onTick(BooleanSupplier hasTime, CallbackInfo ci) {
    ServerLevel self = (ServerLevel)(Object)this;
    if (self.dimension() == Level.OVERWORLD) ServerSleepManager.tick(self);
}
```
要点：
- 用 `method= "tick(Ljava/util/function/BooleanSupplier;)V"` 的**完整描述符**消除 `tick` 的重载歧义（`ServerLevel` 没有无参 `tick()`，但父类 `Level` 可能有 `tick()`）。
- **必须同时替换两个条件**：只改 `areEnoughSleeping` 没用，`areEnoughDeepSleeping` 仍会用游戏规则比例二次拦截（真实玩家几乎不满足 100% 深睡），表现为「躺下不跳过」。
- `vanillaShouldSkip` 按 `level.getGameTime()` 缓存同一 tick 的结果，三个 @Redirect 共用一次判定，避免重复扫描玩家列表。
- 不再返回 `false` 短路原版——这是本版本的**核心设计**：跳时间、唤醒（`wakeUpAllPlayers` → `removeAllSleepers` + `stopSleepInBed(false,false)`）、清雨（`resetWeatherCycle`）全部复用原版，并与 `doDaylightCycle` / `doWeatherCycle` 游戏规则保持一致。

### 6.2 `SleepStatus`（原版判定，只需理解，不改）
```java
public int sleepersNeeded(int pct) { return Math.max(1, Mth.ceil(activePlayers * pct / 100F)); }
public boolean update(List<ServerPlayer> players) {
    for (ServerPlayer p : players) {
        if (!p.isSpectator()) { activePlayers++; if (p.isSleeping()) sleepingPlayers++; }
    }
}
```
- `activePlayers` 是**当前维度**内非观察者玩家数（不是全服在线），所以我的 `ServerSleepManager` 也按 `level.players()` 过滤 `!isSpectator()` 来保持一致。
- 比例来自**游戏规则** `GameRules.RULE_PLAYERS_SLEEPING_PERCENTAGE`（1.21.1 已不再是 server.properties 的一个字段）。
- 注意：原版跳过需 `areEnoughSleeping`（`isSleeping`）**且** `areEnoughDeepSleeping`（`isSleepingLongEnough`）同时满足；因为深睡者 ⊆ 床上睡着者，所以我只判「深睡人数 ≥ 所需」即可等价（见 6.4）。

### 6.3 时间（`ServerSleepManager.nextMorning`）
```java
long target = ((dayTime / 24000L) + 1) * 24000L;  // 下一个 24000 的倍数 = 下一个黎明
```
- `getDayTime()` 是完整 dayTime（含天数），`% 24000` 才是当天的时刻。床只能在夜晚睡，所以目标就是下一个黎明。

### 6.4 深睡判定（匹配原版，重要）
原版的「跳过夜晚」不是一到床上就立刻触发，而是等玩家**真正睡着（闭眼）**后才触发。对应方法是：

```java
// Player.java (原版)
public boolean isSleepingLongEnough() { return this.isSleeping() && this.sleepCounter >= 100; }
```

- `sleepCounter` 每 tick +1，在床到 **100 tick（约 5 秒）** 才算「深睡」；这与原版跳过前那段「画面渐暗/闭眼」的停顿一致。
- 我的 `ServerSleepManager` 统计睡觉人数时用 `p.isSleepingLongEnough()`（而非 `isSleeping()`），所以**两种模式都会等玩家闭眼后才跳过**，行为与原版一致。
- 教训：一开始我用 `isSleeping()`（一躺即 true）导致「一上床就立刻跳过」，与玩家预期不符 —— 已在开发中修正。

### 6.5 各平台差异（多平台移植）

因为三平台都用**官方(mojmap)映射**，核心逻辑（`ServerSleepManager` / `ServerLevelMixin` / `SleepCommands` / `SkipMode`）**完全一致**，无需改动。差异集中在四类文件：

| 差异点 | NeoForge（根） | Fabric（`fabric/`） | Forge（`forge/`） |
|--------|------|------|------|
| 入口类 | `@Mod(IEventBus, ModContainer)` | `ModInitializer.onInitialize()` | `@Mod(FMLJavaModLoadingContext)` |
| 指令注册 | `RegisterCommandsEvent`（NeoForge game bus） | `CommandRegistrationCallback.EVENT`（fabric-command-api-v2） | `RegisterCommandsEvent`（Forge `MinecraftForge.EVENT_BUS`） |
| 配置 | `ModConfigSpec`（.toml）+ `getLoadedConfig().save()` | 简单 `Properties`（.properties）+ `Files` 读写 | `ForgeConfigSpec`（.toml）+ `ModConfig.save()` |
| 配置取回 | 订阅 `ModConfigEvent.Loading` 拿 `ModConfig` | 静态字段 + `load()/save()` | 订阅 `ModConfigEvent` 拿 `ModConfig` |
| Mixin 声明 | `neoforge.mods.toml` `[[mixins]]` | `fabric.mod.json` `"mixins"` | `mods.toml` `[[mixins]]` |
| Mixin refmap | 不需要（mojmap 运行时） | **需要**（Loom 自动生成 `xiaozhiserversleep-refmap.json`） | 不需要（mojmap 运行时） |
| mod 元数据 | `neoforge.mods.toml` | `fabric.mod.json` | `META-INF/mods.toml` |
| 客户端适配 | `displayTest=IGNORE_ALL_VERSION`（服务端友好） | `"environment":"server"` | `displayTest=IGNORE_ALL_VERSION` |

核心逻辑文件在三个项目里同名同内容，改功能时**只需改核心类 + 三个入口/配置类**即可同步三平台。

### 6.6 Forge 1.20.1 的额外差异（`forge1201/`）

0. **（最容易死人的一条）mixin 配置必须挂在 jar 的 MANIFEST 上**，`META-INF/mods.toml` 里写 `[[mixins]] config="..."` 在 Forge 上**不生效**：

   ```groovy
   jar {
       manifest {
           attributes(['MixinConfigs': 'xiaozhiserversleep.mixins.json'])
       }
   }
   ```

   现象是**静默失效**：服务器照常启动、日志里一个 mixin 字都没有、mod 配置也正常生成，只是睡觉逻辑完全没接管。我一开始只写了 `mods.toml` 的 `[[mixins]]`，jar 能装能跑，实际一点作用都没有。
   验证方法（负向对照，比「看没报错」可靠得多）：把 refmap 里 `tick` 的 SRG 名临时改成 `m_999999_` 再打一个包塞进 `mods/`——**必须**崩在
   `Critical injection failure: @Redirect annotation on serversleep$enoughSleeping could not find any targets matching 'Lnet/minecraft/server/level/ServerLevel;m_999999_(...)...' ... Using refmap xiaozhiserversleep.refmap.json`。
   只有崩了，才说明「配置被发现 + refmap 被用上」；不崩就是没应用。

   补充证据：把 Forge 1.20.1 服务端 `libraries/` 下所有 jar 掏出来 grep，除 `mixin-0.8.5.jar` 外没有任何类出现 `MixinConfigs` / `mixins` 字样——`mods.toml` 的 `[[mixins]]` 从来不是 Forge 的能力（那是 NeoForge 的）。

1.20.1 的**类名是 mojmap、成员名是 SRG**，所以核心 Java 源码可以原样复用，但 jar 必须带 refmap。要在 1.20.1 上新增/修改注入点时，照下表查 SRG（权威来源是构建产物 `forge1201/build/createMcpToSrg/output.tsrg`，格式是 tsrg2，左列 named、右列 srg）：

| named | SRG |
|---|---|
| `ServerLevel#tick(Ljava/util/function/BooleanSupplier;)V` | `m_8793_` |
| `ServerLevel#announceSleepStatus()V` | `m_143315_` |
| `ServerLevel#setDayTime(J)V` | `m_8615_` |
| `SleepStatus#areEnoughSleeping(I)Z` | `m_144002_` |
| `SleepStatus#areEnoughDeepSleeping(ILjava/util/List;)Z` | `m_144004_` |
| `SleepStatus#removeAllSleepers()V` | `m_144001_` |
| `Player#isSleepingLongEnough()Z` | `m_36317_` |

写法照 `xiaozhiserversleep.refmap.json`：`mappings` 与 `data.searge` 两份、键是 mixin 类的内部名 `com/xiaozhiserversleep/mixin/ServerLevelMixin`、值写成 `Lowner;name(desc)` 完整形式。注意 `announceSleepStatus()V` 这种**不带 owner 的裸键**，值里要补上 owner。

> **验证方式（离线、无需真服）**：用 mixin 自己的解析器读 refmap 再对照 srg jar 的常量池即可，比跑服快得多——
> `ReferenceMapper.read(reader, name)` → `remapWithContext("searge", 类内部名, 键)`，得到 `Lnet/minecraft/server/level/ServerLevel;m_143315_()V` 这种串，再确认 srg jar 里对应 class 的常量池同时含该名字和描述符。编译该测试程序要加 `-proc:none`（mixin jar 自带注解处理器，否则抛 `NoClassDefFoundError: com/google/gson/JsonParseException`），运行时 classpath 还需要 gson + guava。

---

## 7. 开发中遇到的坑与注意事项（重点）

### 7.1 NeoForge 1.21.1 API / 逻辑类（通用，任何开发者都应知道）

1. **`ServerLevel` 没有无参 `tick()`**。睡觉逻辑在 `void tick(BooleanSupplier)`。Mixin 要写描述符 `tick(Ljava/util/function/BooleanSupplier;)V`，否则因重载歧义而 `require=1` 匹配失败 → **游戏加载时崩溃**。

2. **`mixins.json` 必须 `required:true` + `injectors.defaultRequire:1` 时，只要 `@Inject`/`@Redirect` 目标没命中就崩溃**。target 字符串必须和字节码完全一致。我靠 `javap` 反查确认：
   ```
   public void tick(java.util.function.BooleanSupplier);
   public boolean areEnoughSleeping(int);
   ```

3. **NeoForge 1.21.1 运行时用 Mojang 官方映射（mojmap）**，Mixin **不需要 refmap**，MDG 也不会生成，构建没有 reobf 任务，产出 jar **直接可用**。若在 `serversleep.mixins.json` 里写了 `"refmap": "xxx.json"` 而文件不存在，会打 "refmap not found" 警告 → 建议**省略 refmap 字段**。

4. **`modContainer.registerConfig(...)` 返回 `void`**，拿不到 `ModConfig`。要持化必须订阅 **`ModConfigEvent.Loading`**（mod 总线）并用 `event.getConfig()` 拿到引用。`ModConfig` **没有 `save()`**，用 `modConfig.getLoadedConfig().save()`。

5. **事件总线注册的坑**：`modEventBus.register(this)` 会扫描类里**所有** `@SubscribeEvent` 方法。若类里含游戏总线事件（如 `RegisterCommandsEvent`，它并**不是** `IModBusEvent`），mod 构造即报
   `"argument is not valid for this busclass ... RegisterCommandsEvent"` 而崩溃。
   - 解决：**别把 mod 总线与游戏总线的方法混在一个 `register(this)` 里**。用：
     ```java
     modEventBus.addListener(this::onConfigLoading);          // mod 总线事件
     NeoForge.EVENT_BUS.addListener(this::onRegisterCommands); // 游戏总线事件
     ```
     这里 `addListener(Consumer)` 只按单个方法引用注册，互不污染。（第一版就是踩了这个，服务器冒烟测试抓出来的。）

6. **不要「短路」原版跳过块，要「替换它的判定」**：原版 `tick` 里那段做三件事——`setDayTime(下一个 dawn)` + `wakeUpAllPlayers()`（内含 `sleepStatus.removeAllSleepers()`）+ `resetWeatherCycle()`。
   - 早期版本把 `areEnoughSleeping` `@Redirect` 成 `false` 来接管，结果这三件事都得自己重写：`wakeAll()` 手写、**清雨丢失**、`EventHooks.onSleepFinished` 不触发（Phantom/其他 mod 的睡觉钩子全哑）；而且只有 `isSleeping` 条件被短路，`areEnoughDeepSleeping` 仍会按游戏规则（默认 100%）二次拦截 → 「躺下不跳过」。
   - 现在改为两个判定都 @Redirect 到 mod 自己的比例判定，**放行原版那段代码**：清雨、唤醒、`onSleepFinished`、`doDaylightCycle=false` 时不跳时间，全部免费获得。
   - `wakeUpAllPlayers` 会 `removeAllSleepers()`，所以 mod 不需要、也不应该再手动 `stopSleepInBed`（重复唤醒会和原版抢状态）。

7. **`announceSleepStatus` 里也调用 `areEnoughSleeping`**（决定显示 `sleep.skipping_night` 还是 `sleep.players_sleeping`）。额外对它做一次同名 `@Redirect`，才能让「正在跳过夜晚」的标题按 mod 阈值出现，否则会出现「时间已经跳了、标题还写着 N 名玩家在睡觉」的不一致。

8. **唤醒玩家用 `ServerPlayer.stopSleepInBed(false, false)`**（与原版 `wakeUpAllPlayers` 一致），会比 `stopSleeping()` 更完整地离开床。

9. **计数的“总人数”是当前维度而非全局**：`SleepStatus.update(players)` 里的 `activePlayers` 是该维度内非观察者。我的 `ServerSleepManager` 用 `level.players()` + `!p.isSpectator()` 保持一致（只统计主世界）。

10. **加速语义**：`setDayTime(now + speed)` 在 TAIL，而 vanilla `tickTime()` 每 tick 还 +1，所以实际约 `speed+1` 倍。把 `speed` 理解为“每 tick 追加的时间刻度”更准确，而不是严格“加速 X 倍”。

11. **枚举配置**用 `builder.defineEnum("skipMode", SkipMode.INSTANT)`，读出来是 `ConfigValue<SkipMode>`。

12. **`Component.literal("...\n...")`** 中的 `\n` 会在聊天里换行，适合做多行 `help`/`status`；但这是**硬编码中文**，不随客户端语言切换（若要国际化需 `lang/zh_cn.json` + `en_us.json` + `Component.translatable`）。

13. **权限**：`src.hasPermission(3)` = OP 等级 3。

14. **只在主世界处理**：mixin TAIL 里 `if (self.dimension() == Level.OVERWORLD)`，否则 nether/end 的 tick 也会跑我这段逻辑（该维度没玩家能睡 2.1.1，实际不会触发，但保险起见还是限定）。

> **补充（指令 API）**：`SuggestionsBuilder.suggest(String, Message)` 的第二个参数是 **`Message`**，不能直接传 `String`（会报 `String 无法转换为 Message`）。要用 `builder.suggest("instant", Component.literal("原版：直接跳到早晨"))`（`Component` 实现了 `com.mojang.brigadier.Message`）。本 mod 的 `/sleep mode` 用 `.suggests(...)` 实现 tab 补全。

### 7.2 Gradle / MDG 类（构建环境）

15. **`RunModel.programArgument()` 只接受单个字符串**：`programArgument '--port', '25566'` 会报
    `Could not find method programArgument() for arguments [--port, 25566]`。用 `programArgs = [...]` 或分开调用。

16. **命令行别传 `-D`**（见 3.5），统一放 `gradle.properties`。

17. **服务器冒烟测试**：`gradle runServer` 需要
    - `run/eula.txt` 内 `eula=true`（否则拒绝启动）；
    - 无头加 `programArgument '--nogui'`；
    - 世界生成于 `run/world`，服务端配置生成于 `run/config/xiaozhiserversleep-server.toml`。
    - 验证点：Mod List 出现 `XiaoZhi ServerSleep 1.1.1 (xiaozhiserversleep)`，日志出现 `Done (...)!`，且无 “Mixin apply failed / InvalidInjectionException”。

### 7.3 代码 / 工程类

18. **`gradle.properties` 的 JVM 参数**要含 `-Dfile.encoding=UTF-8`（Windows 下编码相关日志/资源）。

19. **别把构建产物、运行目录、本地工具放进 Git**：`.gitignore` 已忽略 `build/`、`run/`、`.gradle/`、`.tools/`、IDE 目录。

20. **`raw.githubusercontent.com` 也不稳定**（取 MDK 模板/源码常失败）。核对 MC 方法签名/源码，`raw` 不可靠；改用 MDG 反编译出的 `build/moddev/artifacts/neoforge-21.1.249-sources.jar` / `neoforge-21.1.249.jar`（用 `javap` / `jar xf` 提取 `ServerLevel`、`SleepStatus`、`ServerPlayer`）。

### 7.4 多平台移植 / 工具链（这次的坑）

21. **Loom 版本和 Gradle 强绑定**：Fabric Loom `1.11.8` 要求 **Gradle ≥8.14**，而 Neoforge（MDG）用 8.12。所以**每个平台用各自的 Gradle**（Fabric 8.14 / Forge 9.3.1 / NeoForge 8.12），别共用同一个 wrapper。各平台目录放了独立 `gradlew`，`distributionUrl` 指向腾讯镜像。

22. **ForgeGradle 7 的构建工具要求 Java 25**：Forge 1.21.1 的官方 MDK 用 FG `[7.0.3,8)`，其内部 `mavenizer` 需要 **Java 25**（但游戏运行时是 Java 21）。本机若只有 Java 21，会报 `Cannot find a Java installation matching: {languageVersion=25,...}`。需要装 JDK 25，并在 `gradle.properties` 设 `org.gradle.java.installations.paths` 指向它，且 `org.gradle.java.installations.auto-download=false`。

23. **别让 Gradle 的 foojay 工具链自动下载 JDK**：默认 foojay 探测找不到本机 JDK 时，会去 **github.com 下载 JDK**（本环境被墙、超时）。解决：禁用自动下载 + 用 `installations.paths` 指明本机 JDK（for 各平台）。Forge 甚至可以不用 `java.toolchain`，改 `sourceCompatibility/targetCompatibility=21` 直接用运行 JDK（但 FG7 内部仍要 Java 25 跑 mavenizer，所以 Forge 还是得装 25）。

24. **Fabric 用 `loom.officialMojangMappings()` 复用 mojmap 代码**：Fabric 默认用 Yarn 映射，类名方法名与 NeoForge(mojmap) 不同。改用 `mappings loom.officialMojangMappings()` 后，核心代码可与 NeoForge 完全复用；Loom 会自动生成 **mixin refmap**（mojmap→intermediary），Fabric 运行时用 intermediary，所以 **Fabric 的 mixin 必须带 refmap**（NeoForge/Forge 运行时是 mojmap，不需要 refmap）。

25. **Forge 的 mixin 配置方式（我原先写错，已实测纠正）**：`META-INF/mods.toml` 里的 `[[mixins]] config = "xxx.mixins.json"` 在 **Forge 上不生效**——那是 NeoForge 的能力。Forge 只认 mod jar **MANIFEST** 里的 `MixinConfigs` 属性：
    ```groovy
    jar {
        manifest {
            attributes(['MixinConfigs': 'xiaozhiserversleep.mixins.json'])
        }
    }
    ```
    靠「启动没报错」判断 mixin 有没有生效是**不可靠**的：配置根本没被发现时，服务器一切正常、日志干净、mod 配置照常生成，只是睡觉逻辑一行都没接管。判断办法见 6.6 的负向对照（故意写坏一个目标，必须崩）。**这一点我未做运行时验证**，如你在 Forge 服务器实测跳跃拦截不生效，可能需要换成 Forge 的另一套 mixin 声明方式（或 MixinExtras / accessor），到时再调。

26. **Fabric 没有 `ModConfigSpec`**：Fabric 用简单的 `Properties` 配置文件（`config/xiaozhiserversleep-server.properties`），读写靠 `Files`/`Properties`；因此三平台的配置**格式不同**（TOML vs Properties），需分别维护但值（sleepPercentage/skipMode/accelerateSpeed）一致。

27. **三平台指令/配置事件类名不同**：入口类构造参数不同（NeoForge `IEventBus+ModContainer`，Fabric `ModInitializer`，Forge `FMLJavaModLoadingContext`）；配置事件也不同（NeoForge `ModConfigEvent.Loading`，Forge `ModConfigEvent`）。移植时这几个类按各平台 API 单独写即可。

---

## 8. 如何验证「mod 能吃」而不崩

我用过的最快验证链：
1. `gradlew --init-script gradle\neoforged-mirror.init.gradle build` → 编译/打包成功。
2. 用 `javap` 核对 Mixin target 签名（`ServerLevel.tick(BooleanSupplier)`、`SleepStatus.areEnoughSleeping(int)`）。
3. `gradlew runServer` 冒烟：Mod List 出现 `XiaoZhi ServerSleep`、日志 `Done (...)!`、无 mixin 报错、`run/config/xiaozhiserversleep-server.toml` 生成。
   ```powershell
   # 准备 eula
   Set-Content run\eula.txt -Value "eula=true"
   gradlew --init-script gradle\neoforged-mirror.init.gradle runServer
   ```

---

## 9. 已知限制 / 可改进项

- **已解决（v1.1.0 起）**：跳过后清雨、`onSleepFinished` 事件、"skipping night" 标题不一致——现在都走原版代码（见 6.1、7.1 第 6/7 条）。
- **`doDaylightCycle=false` 时不跳时间**：原版行为如此（mod 也照做），此时睡觉只会唤醒玩家。若服务器关了昼夜循环又想要「跳过」，需要单独处理（当前不打算支持）。
- **ACCELERATE 的最后一格**：加速到最后一次「`now + speed >= target`」时故意不自己写时间，把这一格留给原版，从而保证加速与 INSTANT 走同一套唤醒/清雨逻辑；代价是收尾多等 1 tick。
- **消息硬编码中文**：如需跟随玩家语言，改成语言文件方案。
- **加速倍速语义**：`speed` 是“每 tick 追加的时间刻度”，实际约 `speed+1` 倍；如需精确“X 倍速”可调整。
- **深睡雾效**：已保留（我们等 `isSleepingLongEnough` 才跳过，玩家能看到闭眼渐暗）。
- **单服务器维度**：只对主世界生效（符合需求）。
- **1.20.1 版（`forge1201/`）的维护成本**：refmap 是**手写**的（FG6 不生成）。以后只要改动 `ServerLevelMixin` 里的注入目标（换方法名/描述符/新增 `@Redirect`），就必须同步改 `xiaozhiserversleep.refmap.json`，否则 1.20.1 上会**静默失效**（不崩、不报错，就是不生效）。改完按 6.6 的离线校验跑一遍。

---

## 10. 参考来源

- maven.neoforged.net 被墙 → 镜像 `neoforged.forgecdn.net`（社区 mcmod 论坛方案）。
- NeoForge `21.1.249` / ModDevGradle `2.0.144` / Gradle `8.12`。
- 反编译产物：`build/moddev/artifacts/neoforge-21.1.249-sources.jar`。
- Forge 1.20.1：Forge `1.20.1-47.3.0` / ForgeGradle `6.0.54` / Gradle `8.14` / JDK 17 运行时。
- 1.20.1 SRG 名来源：`forge1201/build/createMcpToSrg/output.tsrg`（tsrg2，named → srg），与 `joined-1.20.1-20230612.114412-srg.jar` 交叉验证。
