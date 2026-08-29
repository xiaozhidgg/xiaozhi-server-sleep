# ServerSleep（服务器睡觉优化）

一个面向 **NeoForge 1.21.1** 的服务器 Mod，用于自定义「睡觉跳过夜晚」的机制：可设置需要的睡觉玩家比例，并支持两种跳过方式。

- Mod ID：`xiaozhiserversleep`
- 版本：`1.1.0`
- 依赖：NeoForge 21.1.x（MC 1.21.1）、Java 21

## 功能

1. **睡觉比例**：达到「当前主世界中、非观察者、且在床上的玩家数 × 比例」即触发跳过夜晚。默认 **50%**。
2. **比例只允许 10 的倍数**：`10/20/30/.../100`。
3. **两种跳过方式**：
   - `instant`（直接跳过）：达到人数后直接跳到早晨（类似原版）。
   - `accelerate`（加速）：达到人数后开始把时间快进到早晨（画面可见的昼夜加速轮换，而非瞬移）。倍速可调，默认 5。
4. **统计规则**：只统计 **主世界且非观察者** 的玩家；且须等玩家**真正深睡（闭眼）**后才计入，与原版行为一致。
5. **指令持久化**：用指令改动的参数会写回 `xiaozhiserversleep-server.toml`，重启仍生效。

## 指令（需要 OP 权限等级 3）

| 指令 | 说明 |
|------|------|
| `/sleep` / `/sleep help` | 查看帮助 |
| `/sleep ratio [10-100 的倍数]` | 查看/设置睡觉比例 |
| `/sleep mode [instant\|accelerate]` | 查看/设置跳过方式 |
| `/sleep speed [倍速]` | 查看/设置加速模式的倍速 |
| `/sleep status` | 查看当前全部设置 |

示例：

```
/sleep ratio 60         # 设置 60% 的人睡觉就跳过夜晚
/sleep mode accelerate  # 改用「加速时间到早晨」
/sleep speed 10         # 加速模式时间更快（数值越大越快）
/sleep status           # 查看当前设置
```

## 配置文件

服务器配置文件：`config/xiaozhiserversleep-server.toml`（首次启动自动生成）

```toml
[sleep]
    sleepPercentage = 50      # 睡觉比例（10-100 的倍数）
    skipMode = "INSTANT"      # INSTANT 或 ACCELERATE
    accelerateSpeed = 5       # 加速模式每服务器 tick 推进的时间刻度
```

## 构建

需要 **Java 21** 与 Gradle（项目已带 Gradle wrapper）。

```bash
gradlew build
```

也可以直接双击项目根目录的 `build.cmd`。

产物：`build/libs/xiaozhiserversleep-1.1.0-neoforge-1.21.1.jar`，放入服务端 `mods/` 即可。

## 实现概述

- `ServerLevel` 的 Mixin（`ServerLevelMixin`）：
  - 将原版「自动跳过并唤醒」的分支判定 `SleepStatus.areEnoughSleeping(...)` 重定向为 `false`，从而完全接管跳过逻辑，避免与原版 / 加速模式冲突。
  - 在主世界每个 tick 末尾调用 `ServerSleepManager.tick()`。
- `ServerSleepManager`：
  - 统计主世界非观察者、已**深睡**（`isSleepingLongEnough`）的玩家数。
  - 达到比例后：`instant` 直接设时间到下一个早晨；`accelerate` 记录状态并每 tick 平滑推进时间直到早晨。
- 配置用 NeoForge `ModConfigSpec`（ServerConfig），指令改动后通过 `ILoadedConfig.save()` 持久化。
