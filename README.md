# Tenacity

Minecraft 1.8.9（MCP）客户端 **Tenacity 5.1** 源码，Gradle 9.9.4 + JDK 21 构建与运行。

## 构建

```bash
./gradlew build              # 编译打包，产物 build/libs/Tenacity-5.1.jar
./gradlew runClient          # 启动客户端（自动准备运行时资源）
./gradlew downloadMcAssets   # 单独预下载 Minecraft 运行时资源
./gradlew clean
```

- 依赖全部来自 Maven 仓库，不再有本地 jar 依赖。
- 编译与运行都需要本机 JDK 21：Gradle 通过 toolchain 自动探测 JDK 21，并按 `--release 21` 编译（产物 class 文件版本 65）；Gradle 自身需要 JDK 17+。
- 运行时不需要任何 `--add-opens` / `--add-exports` 等额外 JVM 参数。
- 图形/输入层使用 **LWJGL 3**（见下方「LWJGL 3 迁移」），natives 由 Pylon 的 jar 自带并在运行时自动解包，不再需要 `-Djava.library.path` 或 `extractNatives` 任务。

## LWJGL 3 迁移

Minecraft 1.8.9 的渲染与输入代码是按 LWJGL 2 的 API 写的（`org.lwjgl.opengl.Display`、`org.lwjgl.input.Keyboard/Mouse`、
`org.lwjgl.util.glu`、`org.lwjgl.util.vector` 等）。直接换成 LWJGL 3 意味着这些类全部消失，所以这里用
[Pylon](https://github.com/notdevcody/pylon) 作为 **LWJGL 2 → LWJGL 3 的兼容层**：

- Pylon 提供 `org.lwjgl.opengl.Display`、`org.lwjgl.input.*`、`org.lwjgl.util.*` 等 LWJGL 2 类的 LWJGL 3 实现，
  并把 LWJGL 3（3.4.3）与其全平台 natives 一起打进 jar，用 SDL3 开窗。
- 它同时补齐了 LWJGL 3 缺失的 LWJGL 2 便利方法（`GL11.glGetInteger/glGetFloat`、`glVertexPointer(size,stride,buffer)`、
  `ARBShaderObjects.glUniform1ARB` 等）以及对 `EXT_framebuffer_object` 的回退处理。
- 上下文仍是 **OpenGL 兼容模式**（本机实测 `4.6.0 Compatibility Profile`），所以固定管线、显示列表、`glBegin/glEnd` 都照常工作，
  这是 1.8.9 渲染不出错的前提。

因此 `Minecraft`、`GlStateManager`、OptiFine 等 2000+ 个源文件里对 `org.lwjgl.*` 的调用基本不用改，只处理了几处
API 差异：`GlDebugHandler`（调试回调接口）、`Keyboard.KEY_*` 不能用作 `switch` 标签、`ARBShaderObjects` 的 uniform
方法名、以及两处 `catch (LWJGLException)` 已不再抛出。声音仍然走 paulscode 的 `LibraryLWJGLOpenAL`，由 Pylon 补回的
`AL.create()/AL10.*` 驱动（日志里可见 `OpenAL initialized` / `Sound engine started`）。

全屏与窗口尺寸也做了相应处理：F11 改用 `Display.setFullscreen(true)`（Pylon 的 borderless 全屏，退出时由 Pylon 恢复原窗口尺寸），
不再依赖 LWJGL 2 私有的 `org.lwjgl.opengl.Window.undecorated` 属性（Pylon 不读取它）；`checkWindowResize()` 改为每帧比对
窗口 framebuffer 尺寸，因此全屏状态下的尺寸变化（多显示器、改分辨率、DPI）以及 Pylon 在 macOS 上异步投递的尺寸更新都会正确重建 framebuffer。

注意：`pl.tomgirl:pylon` 只能通过 Clover 仓库 `https://maven.cloverclient.com/releases` 获取；不要同时引入
`org.lwjgl.lwjgl:lwjgl` 等 LWJGL 2 依赖（`librarylwjglopenal` 的传递依赖已用 `exclude(group = "org.lwjgl.lwjgl")` 排除）。
Pylon 以 LGPL-3.0 发布，对外分发带它的客户端时需要按 LGPL 要求随包提供其许可证与可替换的独立 jar（当前仓库只把它当普通依赖引用）。

## Java 21 迁移

源码与运行环境已从 JDK 8 迁移到 **JDK 21**（`java { toolchain 21 }`，编译加 `options.release = 21`，class 文件版本 65）。迁移中改动过的代码点：

- **脚本引擎**：JDK 15 移除了内置 Nashorn（`jdk.nashorn.api.scripting.*`）。改用 OpenJDK 独立的
  [`org.openjdk.nashorn:nashorn-core:15.7`](https://github.com/openjdk/nashorn)，import 换成 `org.openjdk.nashorn.api.scripting.*`。
  引擎仍是同一个 Nashorn（ES 5.1 + 部分 ES6，支持 `Java.type`、`Java.extend`、`for each` 等），用户已有的 `.js` 脚本不需要改动，
  `ScriptFilter` 的类白名单、`JSObject` 回调、`ClassFilter` 语义都不变。
- **Lombok**：升级到 1.18.48（旧版注解处理器不支持 javac 21）。
- **局域网世界发现**：JDK 13 起 `MulticastSocket` 改为 NIO 实现，未指定网卡时可能选到只有 IPv6 的虚拟网卡并抛
  `Network interface not configured for IPv4`。`LanServerDetector` 现在显式挑选启用的 IPv4 组播网卡、把 socket 绑定到 IPv4 通配地址，
  并用 `joinGroup/leaveGroup(SocketAddress, NetworkInterface)` 加入/退出组播组，局域网扫描保持可用。
- **F3 的 Native 内存显示**：OptiFine 原先通过反射 `sun.misc.SharedSecrets` / `jdk.internal.misc.VM.maxDirectMemory()` 读取直接内存，
  这两个入口在 JDK 21 已不可用（CNFE / `InaccessibleObjectException`），F3 会显示 `Native: 0/0MB`。现改为
  `java.lang.management.BufferPoolMXBean` 统计 direct buffer 用量，最大直接内存取 `-XX:MaxDirectMemorySize` 或 `Runtime.maxMemory()`，
  恢复真实数值，且不需要 `--add-opens`。
- **默认字符集（JEP 400）**：JDK 18 起默认字符集固定为 UTF-8（旧客户端在中文 Windows 上是 GBK）。脚本、配置文件、`options.txt`、
  着色器配置、JSON、HTTP 读写的字符集全部显式指定为 UTF-8；`FileUtils.readFile` 在 UTF-8 解码失败时回退到平台原生编码
  （`sun.jnu.encoding`），旧客户端写下的 GBK 脚本/文件仍可读取。
- **已验证在 JDK 21 上可用的功能**：LWJGL 3 / Pylon 窗口与 OpenAL 声音、OptiFine 着色器与材质、局域网世界扫描、Nashorn 脚本
  （加载、设置项、事件回调、ClassFilter 拦截）、ViaMCP 协议映射与本地集成服务器连接、配置/拖拽/好友/Alt 存档读写、
  F3 调试界面、Discord RPC（JNI）、OSHI/JNA、Netty、`com.sun.net.httpserver` OAuth 回调、JNDI DNS SRV 查询。
- 仍然存在的过时 API（可编译、可运行，只有编译警告）：`finalize()`、`new Integer(...)` 等装箱构造器、`Class.newInstance()`、
  `new URL(...)`、`Runtime.exec(String)` 等，均来自 1.8.9 反编译源码或旧依赖，JDK 21 上行为不变。

## 运行时资源

仓库 `src/main/resources/assets/` 只包含纹理、模型、en_US 语言等（OptiFine 定制过的版本，保留在仓库）；音效、音乐、多语言、图标约 109MB 由 Gradle 从 Mojang 下载到项目根目录 `run/assets`，`runClient` 通过 `-Dtenacity.assetsDir` 指向该目录。已下载的文件不会重复下载。

## 运行目录

`run`/`runClient` 的工作目录为项目根目录 `run/`，游戏运行过程中生成的日志、存档、截图等都落在这里。`run/` 已被 `.gitignore` 忽略，可以随时删除；删除后下次运行会重新生成目录、重新下载资源。

## 目录结构

```
src/main/java/         Java 源码（Start.java、dev/tenacity 客户端、net.minecraft 反编译源码）
src/main/resources/   标准 Gradle 资源目录（assets/ 游戏纹理/模型等 + log4j2.xml、pack.png）
run/                   运行目录：Gradle 下载的原版运行时资源（run/assets）与游戏生成的文件（不入库）
libs/                  （已清空，当前无本地 jar 依赖）
gradle/wrapper/        Gradle 9.9.4 wrapper
```

## 依赖迁移

原 `libs/` 下 63 个 jar 已全部替换为 Maven 坐标（Maven Central、libraries.minecraft.net、repo.viaversion.com、JitPack）。旧 `libs/` 与 `natives/` 已从版本控制移除，本地文件可直接删除。JDK 21 迁移另外新增 `org.openjdk.nashorn:nashorn-core:15.7`（替代已移除的 JDK 内置 Nashorn），并把 lombok 升级到 1.18.48。

## 说明

- IntentGuard 保护、Intent 账号/云配置/云脚本/IRC 等 Intent 相关代码已移除；原本依赖 Intent 的功能（云配置、云脚本、IRC、Intent 账号）不再可用，本地配置/本地脚本功能保留。

- 本地源码备份，供学习研究客户端架构；代码版权归原作者所有。
- 请勿用于违反游戏服务条款的用途。
