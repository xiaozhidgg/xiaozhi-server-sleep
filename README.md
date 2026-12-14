# XiaoZhi ServerSleep（睡觉加速）

一个**服务端** Minecraft Mod，用于自定义「睡觉跳过夜晚」的机制：可设置需要的睡觉玩家比例，并支持两种跳过方式。MC **26.4**、**1.21.1** 和 **1.20.1** 均支持 NeoForge、Fabric、Forge。

- Mod ID：`xiaozhiserversleep`
- 版本：`1.1.2`
- 双端说明：**纯服务端**，客户端无需安装；未装本 Mod 的客户端也能正常加入（各平台均已用 `IGNORE_ALL_VERSION` / `server` 环境声明）。

---

## 功能

1. **睡觉比例**：所需深睡人数为「主世界非观察者人数 × 比例」，向上取整，至少 1 人。默认 **50%**，例如 5 人在线需 3 人深睡。
2. **比例只允许 10 的倍数**：`10/20/30/.../100`。
3. **两种跳过方式**：
   - `instant`（原版）：达到人数后直接跳到早晨。
   - `accelerate`（加速）：达到人数后把时间平滑推进到早晨（可调速）。
4. **统计规则**：只统计 **主世界且非观察者** 的玩家；须等玩家真正深睡后才计入，与原版行为一致。
5. **指令持久化**：指令改动写回配置文件，重启仍生效。

## 指令（需要 OP 权限等级 3）

| 指令 | 说明 |
|------|------|
| `/sleep` / `/sleep help` | 查看帮助 |
| `/sleep ratio [10~100 的倍数]` | 查看/设置睡觉比例 |
| `/sleep mode [instant\|accelerate]` | 查看/设置跳过方式 |
| `/sleep speed [倍速]` | 查看/设置加速倍速 |
| `/sleep status` | 查看当前设置 |

示例：`/sleep ratio 60`、`/sleep mode accelerate`、`/sleep speed 10`、`/sleep status`

---

## 26.4、1.21.1 和 1.20.1 版本（jar 命名 `<modid>-<版本>-<loader>-<MC版本>.jar`）

| 平台 | MC | 目录 | 产物 | 配置文件 |
|---|---|---|---|---|
| **NeoForge** | 26.4 | `mc264/neoforge/` | `dist-264/xiaozhiserversleep-1.1.2-neoforge-26.4.jar` | `config/xiaozhiserversleep-server.toml` |
| **Fabric** | 26.4 | `mc264/fabric/` | `dist-264/xiaozhiserversleep-1.1.2-fabric-26.4.jar` | `config/xiaozhiserversleep-server.properties` |
| **Forge** | 26.4 | `mc264/forge/` | `dist-264/xiaozhiserversleep-1.1.2-forge-26.4.jar` | `<世界目录>/serverconfig/xiaozhiserversleep-server.toml` |
| **NeoForge** | 1.21.1 | 仓库根目录 | `build/libs/xiaozhiserversleep-1.1.2-neoforge-1.21.1.jar` | `config/xiaozhiserversleep-server.toml` |
| **Fabric** | 1.21.1 | `fabric/` | `fabric/build/libs/xiaozhiserversleep-1.1.2-fabric-1.21.1.jar` | `config/xiaozhiserversleep-server.properties` |
| **Forge** | 1.21.1 | `forge/` | `forge/build/libs/xiaozhiserversleep-1.1.2-forge-1.21.1.jar` | `config/xiaozhiserversleep-server.toml` |
| **NeoForge** | 1.20.1 | `neoforge1201/` | `neoforge1201/build/libs/xiaozhiserversleep-1.1.2-neoforge-1.20.1.jar` | `<世界目录>/serverconfig/xiaozhiserversleep-server.toml` |
| **Forge** | 1.20.1 | `forge1201/` | `forge1201/build/libs/xiaozhiserversleep-1.1.2-forge-1.20.1.jar` | `<世界目录>/serverconfig/xiaozhiserversleep-server.toml` |
| **Fabric** | 1.20.1 | `fabric1201/` | `fabric1201/build/libs/xiaozhiserversleep-1.1.2-fabric-1.20.1.jar` | `config/xiaozhiserversleep-server.properties` |

> 想要上手最快：直接拿对应平台的 jar 放进服务器 `mods/` 即可。

---

## 构建与安装

运行时：26.4 使用 **Java 25**；1.21.1 使用 **Java 21**；1.20.1 使用 **Java 17**。构建 1.20.1 时使用 JDK 21 和 Gradle 8.14，生成 Java 17 字节码。

**安装 1.1.2**：从 [GitHub Release](https://github.com/xiaozhidgg/xiaozhi-server-sleep/releases/tag/v1.1.2) 下载与游戏版本和服务端加载器匹配的一个 JAR，移除旧版并放入 `mods/`。保留原配置。Fabric 服还需对应版本的 Fabric API。

### Minecraft 26.4（三个加载器）

在仓库根目录运行 `python -B mc264/build.py`，需要 Python 3.11+、JDK 25，且 `javac` 在 PATH 中。产物写入 `dist-264/`，按游戏版本、加载器和模组版本选择一个 JAR。26.4 使用原版世界时钟和 `WAKE_UP_FROM_SLEEP` 时间标记，不假定一天固定为 24,000 刻。

### NeoForge 1.21.1（仓库根目录）
```bash
gradlew build            # 一般网络
gradlew --init-script gradle\neoforged-mirror.init.gradle build   # 受限网络（含国内）用镜像
```
产物：`build/libs/xiaozhiserversleep-1.1.2-neoforge-1.21.1.jar` → 放入服务器 `mods/`。

### Fabric（`fabric/` 目录）
```bash
cd fabric
gradlew build            # 使用 Gradle 8.14 + Loom
```
产物：`fabric/build/libs/xiaozhiserversleep-1.1.2-fabric-1.21.1.jar` → 放入服务器 `mods/`。
- 依赖：`fabric-loader` + `fabric-api`（须装在服务器）。

### Forge（`forge/` 目录）
```bash
cd forge
gradlew build            # 使用 Gradle 9.3.1 + ForgeGradle
```
产物：`forge/build/libs/xiaozhiserversleep-1.1.2-forge-1.21.1.jar` → 放入服务器 `mods/`。
- 注意：ForgeGradle 7 的构建工具需要 **Java 25**（尽管游戏运行时是 Java 21）。若未自动检测到 JDK 25，请设置环境变量 `JAVA25_HOME` 指向其安装目录。
- 依赖：`forge` + `minecraft`（须装在服务器）。

### NeoForge 1.20.1（`neoforge1201/` 目录）

目标版本为 **NeoForge 47.1.106**。此版本的依赖坐标是 `net.neoforged:forge:1.20.1-47.1.106`，加载器仍使用 `forge` 作为模组 ID。复用 `forge1201/` 的 Java 源码和 Mixin 映射，针对 NeoForge 单独编译并重映射。

```bash
# 从仓库根目录运行，Windows 下可使用 fabric\gradlew.bat
bash fabric/gradlew -p neoforge1201 build reobfJar
```

### Fabric 1.20.1（`fabric1201/` 目录）
复用 `fabric/src/main/java` 和图标，独立配置游戏依赖、加载器元数据和 Mixin。Loom 按 1.20.1 的映射重新编译并重映射；使用 `build/libs/` 的正式包，不要使用开发包。

```bash
# 从仓库根目录运行，Windows 下使用 fabric\gradlew.bat
bash fabric/gradlew -p fabric1201 build
```
依赖：Fabric Loader 和 Fabric API（构建目标：Loader 0.19.3、Fabric API 0.92.13+1.20.1）。

### Forge 1.20.1（`forge1201/` 目录）
```bash
# 从仓库根目录运行，复用同一套 Gradle 8.14 wrapper
bash fabric/gradlew -p forge1201 build reobfJar
```
产物：`forge1201/build/libs/xiaozhiserversleep-1.1.2-forge-1.20.1.jar` → 放入服务器 `mods/`。
- 依赖：Forge **1.20.1-47.x**（`mods.toml` 里声明 `loaderVersion="[47,)"`）。
- 与 1.21.1 版的关键差异：1.20.1 运行时是 SRG 成员名，所以 jar 里**必须带 refmap**（`xiaozhiserversleep.refmap.json`，由 `xiaozhiserversleep.mixins.json` 的 `refmap` 字段引用）；ForgeGradle 6 会额外跑一次 reobf 把类名/描述符映射到 SRG。缺 refmap 的包在 1.20.1 上会静默不生效。

> 各平台 wrapper 的 `distributionUrl` 已指向国内可达的 Gradle 镜像，方便一键构建。

---

## 配置说明

配置文件首次启动自动生成。Fabric 使用服务器的 `config/` 目录；Forge 和 NeoForge 1.20.1 使用世界目录下的 `serverconfig/`。

- NeoForge / Forge（TOML）：`xiaozhiserversleep-server.toml`（具体路径见上表）
  ```toml
  [sleep]
      sleepPercentage = 50      # 睡觉比例（10-100 的倍数）
      skipMode = "INSTANT"      # INSTANT 或 ACCELERATE
      accelerateSpeed = 5       # 加速模式每服务器 tick 推进的时间刻度
  ```
- Fabric（Properties）：`config/xiaozhiserversleep-server.properties`
  ```properties
  sleepPercentage=50
  skipMode=INSTANT
  accelerateSpeed=5
  ```

`/sleep speed` 可调：越小越平滑、越慢；越大越快、但光照越易有台阶感（推荐 2~5）。

---

## 技术说明

用 Mixin 把 `ServerLevel.tick` 里原版「人够不够睡」的两个判定（`SleepStatus.areEnoughSleeping` / `areEnoughDeepSleeping`）替换成本 mod 的比例判定，**判定通过后仍由原版代码执行跳时间、唤醒与清雨**（因此 `doDaylightCycle`/`doWeatherCycle`、`onSleepFinished` 事件都与原版一致）；`accelerate` 模式由 `ServerSleepManager` 在每 tick 小步推进时间，最后一格同样交回原版收尾。各平台仅入口/配置实现不同，核心逻辑一致。
