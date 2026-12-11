# Tenacity

Minecraft 1.8（MCP）客户端 **Tenacity 5.1** 的完整源码存档。

## 项目概览

| 项 | 值 |
| --- | --- |
| 客户端版本 | 5.1（`dev/tenacity/Tenacity.java` 中的 `VERSION`） |
| 游戏版本 | Minecraft 1.8（启动参数 `--assetIndex 1.8`） |
| 启动入口 | `Start.java` → `net.minecraft.client.main.Main` |
| 核心类 | `dev/tenacity/Tenacity.java` |
| Java 源文件 | 约 2361 个 |
| 第三方依赖 | `libs/` 下 63 个 jar，`natives/` 为本地库 |

## 目录结构

```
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
assets/                 1.8 游戏资源
libs/                   依赖 jar
natives/                本地库（OpenAL / jinput / lwjgl 等）
```

## 在 IntelliJ IDEA 中运行

1. 用 IntelliJ IDEA 打开本目录，`Tenacity.iml` 已将根目录标记为源码根。
2. Project Structure → Libraries 中添加 `libs/*.jar`。
3. 新建 Application 运行配置：
   - Main class：`Start`
   - Working directory：项目根目录
   - 若提示本地库缺失，追加 VM 参数 `-Djava.library.path=natives`
4. 开启 Lombok 注解处理（Annotation Processing）。
5. 游戏需要 `assets/` 目录下的 1.8 资源才能正常启动。

## 说明

- 本仓库为本地源码备份，供学习与研究客户端架构之用；代码版权归原作者所有。
- 请勿用于违反游戏服务条款或从事其他不当用途。
