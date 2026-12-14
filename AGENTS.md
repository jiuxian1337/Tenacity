# Tenacity 仓库规范

本文件是项目级 agent 指令（DSH 会在会话开始时自动加载）。面向用户的项目说明见 [README.md](README.md)。

## 1. 仓库内容边界（必须遵守）

- 仓库只保留产品相关内容：`src/`（含 `src/main/resources/assets/`）、构建脚本与依赖声明、面向用户的 `README.md` 等。
- **任何 agent/AI 生成的非面向用户文档，一律不得提交或推送进仓库。** 包括但不限于：
  - 代码分析、比对报告、调研笔记、方案草稿、设计/实施计划、任务拆解、TODO 清单；
  - 验证日志、调试输出、运行截图、临时脚本、agent 之间的中间产物（如 `analysis/`、`notes/`、`*.agent.md`）。
- 这类内容需要保留时，写到仓库之外（例如系统临时目录，或工作区外的独立目录）。确有必要放在仓库内时，必须同时加入 `.gitignore` 且不执行 `git add`。
- 只有**用户明确要求交付**的文档，才允许放进仓库（默认放 `docs/`），并在交付说明中注明其用途。
- 提交前必须检查 `git status`（含未跟踪文件），确认没有任何 agent 产物被暂存。

## 2. 构建与运行

- 客户端：Minecraft 1.8.9（MCP 反编译源码在 `src/main/java/net/`），JDK 21 toolchain（`--release 21`），Gradle wrapper 9.9.4。
- 常用命令：
  - `./gradlew build` → 产物 `build/libs/Tenacity-5.1.jar`
  - `./gradlew runClient` → 启动客户端
- 本机若出现 `Gradle Worker Daemon ... finished with non-zero exit value -1`，改用进程内编译：
  `.\gradlew.bat clean build --offline --no-daemon --max-workers=1 "-Dorg.gradle.java.compile.in-process=true"`
- 不要同时运行两个 Gradle 任务（会抢 `build/` 目录，报 `Unable to delete directory 'build'`）。

## 3. 代码约定

- 源码 UTF-8 编码；只使用 Java 21 语法与 API（`--release 21`，不要引入 Java 22+ 的语法/方法）。
- 脚本引擎使用 `org.openjdk.nashorn.*`（`nashorn-core` 依赖），不要改回已移除的 `jdk.nashorn.*`；用户脚本是 Nashorn 语义，脚本 API 不得改成缺少功能的替代实现。
- 客户端代码放 `src/main/java/dev/tenacity/`，MC 反编译代码放 `src/main/java/net/`，两者不要混放。
- **代码里不要写注释**：不写行注释（`//`）、块注释（`/* */`）和 Javadoc（`/** */`）。用清晰的类名/方法名/变量名和结构表达意图，不要用注释解释代码。
  - 重写或整体替换文件时，不要保留注释。
  - 不要保留被注释掉的旧代码；要删就删干净（需要时用 git 历史找回）。
  - 例外：版权/许可证头、工具或编译器强制要求的指令（如 `//noinspection`、`// NOPMD`）。
- 新增资源放 `src/main/resources/assets/minecraft/Tenacity/`（Gradle 默认打包进 classpath，不再需要 `processResources` 手动映射）。
- 不要提交生成物或本地状态：`build/`、`.gradle/`、`run/`、`logs/`、`saves/`、`Tenacity/`、`ViaMCP/`、本地 `libs/*.jar` 等均已在 `.gitignore` 中。
- Microsoft client_secret 按用户要求**写死**在 `src/main/java/dev/tenacity/microsoft/MicrosoftLogin.java` 的 `CLIENT_SECRET` 常量里；不要改成环境变量/外部文件读取，也不要删除该常量。
- 该硬编码密钥会触发 GitHub Push Protection：推送时由仓库 owner 在 GitHub Desktop 弹窗里手动 **Bypass**，或在仓库 Settings → Code security 关闭该仓库的 push protection（public 仓库推送后密钥即公开，务必使用可随时轮换的应用注册）。
- 密钥被吊销或轮换时，在 Azure Portal 重新生成后直接更新 `CLIENT_SECRET` 常量。
- 其它账号 token、refresh token、API key、日志、crash report 等仍不得提交。

## 4. 变更与提交

- 小步提交；提交信息写清「为什么改」和「影响面」，不要只写「update」。
- 改动涉及构建、依赖或资源布局时，同步更新 `README.md` 中对应说明。
- 修复/功能完成后至少跑一次 `./gradlew build`；涉及客户端行为的改动建议 `./gradlew runClient` 手测。
