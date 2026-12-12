# Tenacity

Minecraft 1.8.9（MCP）客户端 **Tenacity 5.1** 源码，Gradle 9.9.4 + JDK 8 构建。

## 构建

```bash
./gradlew build              # 编译打包，产物 build/libs/Tenacity-5.1.jar
./gradlew runClient          # 启动客户端（自动准备 natives 和运行时资源）
./gradlew downloadMcAssets   # 单独预下载 Minecraft 运行时资源
./gradlew clean
```

- 依赖全部来自 Maven 仓库，只有 `libs/IntentGuard-Annotations-1.0.jar` 是本地依赖。
- 编译需要本机 JDK 8（Gradle toolchain 自动探测），运行 Gradle 需要 JDK 17+。
- 其他平台 natives：`./gradlew runClient -PtargetOs=windows|linux|osx`，默认按当前系统判断。

## 运行时资源

仓库 `assets/` 只包含纹理、模型、en_US 语言等（OptiFine 定制过的版本，保留在仓库）；音效、音乐、多语言、图标约 109MB 由 Gradle 从 Mojang 下载到 `~/.gradle/caches/tenacity-mc-assets/1.8.9/assets`，`runClient` 通过 `-Dtenacity.assetsDir` 指向该目录。已下载的文件不会重复下载。

## 目录结构

```
src/main/java/         Java 源码（Start.java、dev/tenacity 客户端、net.minecraft 反编译源码）
src/main/resources/    log4j2.xml、pack.png
assets/                游戏纹理/模型等资源，同时作为 classpath 资源打进产物
libs/                  IntentGuard 注解 jar
gradle/wrapper/        Gradle 9.9.4 wrapper
```

## 依赖迁移

原 `libs/` 下 63 个 jar 已全部替换为 Maven 坐标（Maven Central、libraries.minecraft.net、repo.viaversion.com、JitPack）。旧 `libs/`（除 IntentGuard）与 `natives/` 已从版本控制移除，本地文件可直接删除。

## 说明

- 本地源码备份，供学习研究客户端架构；代码版权归原作者所有。
- 请勿用于违反游戏服务条款的用途。
