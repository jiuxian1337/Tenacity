# Tenacity

Minecraft 1.8（MCP）客户端 **Tenacity 5.1** 源码存档，已迁移到 **Gradle 9.9.4 + JDK 8** 构建。

## 项目概览

| 项 | 值 |
| --- | --- |
| 客户端版本 | 5.1（`src/main/java/dev/tenacity/Tenacity.java` 中的 `VERSION`） |
| 游戏版本 | Minecraft 1.8（启动参数 `--assetIndex 1.8`） |
| 启动入口 | `src/main/java/Start.java` → `net.minecraft.client.main.Main` |
| 构建工具 | Gradle 9.9.4（已附带 wrapper，`./gradlew`） |
| 编译 JDK | JDK 8（由 Gradle toolchain 指定，见下文） |
| 依赖来源 | Maven Central、Mojang libraries、ViaVersion、JitPack |
| 本地依赖 | 仅 `libs/IntentGuard-Annotations-1.0.jar`（无公开 Maven 坐标，编译期注解） |
| 运行时资源 | 音效/语言/图标等约 109MB 由 Gradle 自动下载；纹理/模型在仓库 `assets/` |

## 构建

```bash
./gradlew build              # 编译 + 打包，产物在 build/libs/Tenacity-5.1.jar
./gradlew downloadMcAssets   # 下载 Minecraft 运行时资源（音效/语言/图标等）
./gradlew run                # 启动客户端（自动下载资源、解压当前平台 natives）
./gradlew clean              # 清理
```

首次构建会从远程 Maven 仓库下载全部依赖，并自动解压 LWJGL 2 / jinput 本地库到 `build/natives/`。
`run` 任务以项目根目录为工作目录，因此 `assets/` 能被正确加载。

指定其他平台的 natives：

```bash
./gradlew run -PtargetOs=windows   # windows / linux / osx，默认按当前系统自动判断
```

## Minecraft 运行时资源（自动下载）

Minecraft 1.8 的资源分两部分：

1. **纹理 / 模型 / blockstates / 字体 / shader / en_US 语言**：在仓库 `assets/` 里（同时作为 classpath 资源打进构建产物）。这部分与官方 1.8.9 client jar 有 61 处真实差异（`mojang.png` 换成了 Tenacity logo、玻璃板模型、shaders 等），是 OptiFine/客户端定制过的版本，因此保留在仓库中，不做替换。
2. **音效 / 音乐 / 多语言 / 图标 / pack.mcmeta**：官方 asset index 中的 ~109MB 资源，仓库里没有，由 Gradle 自动下载。

```bash
./gradlew downloadMcAssets
```

- 下载 1.8 asset index（734 条、722 个对象，共 109.39MB）到本地缓存：
  `~/.gradle/caches/tenacity-mc-assets/1.8.9/assets/`（`indexes/1.8.json` + `objects/xx/<sha1>`）
- 已缓存且大小一致的对象会跳过；中断后重跑自动续传；下载完成后再执行会显示 `UP-TO-DATE`
- 第一次 `./gradlew run` 会自动触发该任务

运行时的读取方式：`run` 通过 `-Dtenacity.assetsDir=<缓存目录>` 启动客户端，`Start.java` 读取该属性（默认 `assets`），游戏用 `ResourceIndex` 从缓存目录加载音效/语言，纹理等仍从 classpath 的仓库 `assets/` 加载。

可配置参数：

```bash
./gradlew downloadMcAssets -PmcVersion=1.8.9          # 默认 1.8.9
./gradlew downloadMcAssets -PmcAssetsCache=/some/dir  # 自定义缓存根目录
```

不通过 Gradle 启动（例如 IDEA）时默认仍使用项目根目录的 `assets/`（没有音效）；需要音效可在 VM options 加 `-Dtenacity.assetsDir=~/.gradle/caches/tenacity-mc-assets/1.8.9/assets`。

### JDK 要求

- 运行 Gradle 本身需要 JDK 17+（本机默认 JDK 即可）。
- 编译游戏源码需要 **JDK 8**：反编译的 Minecraft 1.8 代码依赖 Nashorn（`jdk.nashorn`）、`com.sun.net.httpserver` 等 JDK 8 自带 API。Gradle 会通过 toolchain 自动探测本机已安装的 JDK 8；若未安装请先安装（如 `brew install --cask zulu@8`）。

## 目录结构

```
build.gradle.kts          Gradle 构建脚本（依赖、打包、运行时资源下载、运行配置）
settings.gradle.kts       工程名
gradle/wrapper/           Gradle 9.9.4 wrapper
src/main/java/            全部 Java 源码
  Start.java              启动入口，负责拼装 Minecraft 启动参数
  dev/tenacity/           客户端本体
    module/               功能模块（combat / movement / player / render / exploit / misc）
    ui/                   ClickGUI、备用账号管理器、主菜单、搜索栏、通知等界面
    hackerdetector/       内部检测系统
    scripting/            脚本 API
    config/               配置与拖拽布局管理
    viamcp/               ViaVersion 多版本兼容
    intent/               云端配置、IRC、账号相关服务
  com/altening/           TheAltening 认证
  net/minecraft/          Minecraft 1.8 反编译源码（MCP 命名）
  net/minecraftforge/     FML / Forge 客户端类
src/main/resources/       运行期 classpath 资源（log4j2.xml、pack.png）
assets/                   游戏纹理/模型等资源（同时作为 classpath 资源打进构建产物）
libs/                     IntentGuard 注解 jar（唯一保留的本地依赖）
```

## 依赖迁移说明

原先 `libs/` 下的 63 个 jar 已全部改为 Maven 坐标，**不再需要把 jar 提交进仓库**：

| 原本地 jar | Maven 坐标 |
| --- | --- |
| LWJGL 2 / lwjgl_util / 各平台 natives | `org.lwjgl.lwjgl:*:2.9.4-nightly-20150209` |
| jinput / jinput-platform | `net.java.jinput:*:2.0.5` / `*:2.0.5:natives-*`（libraries.minecraft.net） |
| authlib | `com.mojang:authlib:1.5.21` |
| paulscode 声音库（soundsystem、codecjorbis 等） | `com.paulscode:*`（libraries.minecraft.net） |
| oshi-core | `oshi-project:oshi-core:1.1`（libraries.minecraft.net） |
| ViaVersion / ViaBackwards / ViaRewind | `com.viaversion:viaversion:4.4.2` 等（repo.viaversion.com） |
| discord-game-sdk4j | `com.github.JnCrMx:discord-game-sdk4j:0.5.4`（JitPack） |
| 其余 commons / guava / gson / log4j / netty / jackson / httpclient 等 | 与文件名版本一致的 Maven Central 坐标 |
| `IntentGuard-Annotations-1.0.jar` | 无公开坐标，保留为 `libs/` 下的唯一本地依赖 |

旧 `libs/`（除 IntentGuard）与 `natives/` 目录已不再被构建使用，也不再纳入版本控制；本地如不需要可直接删除。

## 说明

- 本仓库为本地源码备份，供学习与研究客户端架构之用；代码版权归原作者所有。
- 首次运行客户端需要可用的显示环境（`run` 会自动下载音效等运行时资源）；无头环境请勿执行 `run`。
- 请勿用于违反游戏服务条款或从事其他不当用途。
