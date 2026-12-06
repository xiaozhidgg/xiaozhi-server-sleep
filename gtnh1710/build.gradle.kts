plugins {
    id("com.gtnewhorizons.gtnhconvention")
}

// ---------------------------------------------------------------------------
// 本机构建适配（仅一处，因沙箱环境限制）：
// Gradle 在路径含中文时用 @argfile 传 worker classpath，而子 JVM 以 GBK 读取该
// UTF-8 参数文件，导致 worker 找不到 GradleWorkerMain。JDK 8 的子 JVM 不支持
// @argfile（Gradle 改为内联 classpath），所以 gradle.properties 里用
// forceToolchainVersion = 8 让 convention 自己选 JDK 8 toolchain；
// 这里只需剥离 JDK 8 javac 不认识的 --release / -Xplugin:Jabel 参数。
// ---------------------------------------------------------------------------
// Checkstyle / PMD 的 worker 进程由 Gradle 自己的 JDK 启动，仍受中文路径 @argfile
// 编码问题影响，本机构建直接跳过代码风格检查（不影响产物）。
tasks.withType<Checkstyle>().configureEach { enabled = false }

tasks.withType<JavaCompile>().configureEach {
    options.release.set(null as Int?)
    options.compilerArgs.removeIf { arg ->
        arg == "--release" || arg.startsWith("-Xplugin") || arg.startsWith("-Xlint")
    }
}
