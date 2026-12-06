# XiaoZhi ServerSleep — Minecraft 1.7.10 / GTNH 工程

本目录是 **XiaoZhi ServerSleep** 的 Minecraft **1.7.10 + GTNH** 实现，
基于 [GTNewHorizons/ExampleMod1.7.10](https://github.com/GTNewHorizons/ExampleMod1.7.10)
的构建骨架（RetroFuturaGradle + GTNHGradle convention），后续被改写为本 mod。

完整说明（安装、配置、命令、实现原理、实测验证记录、本机构建环境）见
**[README-GTNH.md](README-GTNH.md)**。

源码位于 `src/main/java/com/xiaozhiserversleep/`：

| 文件 | 作用 |
| --- | --- |
| `ServerSleepMod.java` | `@Mod` 入口、`@SidedProxy`、注册命令 |
| `config/SleepConfig.java`、`config/SkipMode.java` | Forge `Configuration` 与跳过方式枚举 |
| `handler/ServerSleepManager.java` | 比例判定、同 tick 缓存、ACCELERATE 步进 |
| `mixin/WorldServerMixin.java` | `@Redirect` 替换 `WorldServer.tick()` 内的 `areAllPlayersAsleep()` |
| `command/CommandServerSleep.java` | `/serversleep`（别名 `/sleep`）管理命令 |

## 构建

```bash
export GRADLE_USER_HOME='D:/桌面/xiaozhi mod/xiaozhi server sleep/_gradle_home'
export PATH="<jdk25>/bin:$PATH" && unset JAVA_HOME && export VERSION=1.2.0
<gradle-9.3.1>/bin/gradle --no-daemon --console=plain build
```

产物：`build/libs/xiaozhiserversleep-1.2.0.jar`（reobf 正式包）。

> 本机为中文路径环境，已在 `gradle.properties` 固定 `forceToolchainVersion = 8`
> 并关闭 spotless/checkstyle 以绕开 Gradle worker 的 `@argfile` 编码问题，详见
> [README-GTNH.md](README-GTNH.md) 第 7 节。
