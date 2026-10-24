# MSServer

MSServer 是一个基于 [Minestom](https://minestom.net/) 1.21.11 构建的 Minecraft 服务端工程，在原生 Minestom 之上实现了一套模块化的 RPG 服务端框架。

> 本项目不是 Bukkit / Spigot / Paper 插件，不能放入 `plugins/` 目录运行，需要作为独立服务端启动。

## 功能特性

| 模块 | 说明 |
| --- | --- |
| 玩家体系 | `RPGPlayer` 扩展玩家对象，提供等级经验、魔力、装备/技能槽位、主 HUD 与背包界面 |
| 属性系统 | 属性定义、属性映射、编译分组、NBT 持久化，以及属性增删改事件 |
| 战斗系统 | 战斗组与伤害公式配置，伤害计算事件与攻击者快照 |
| 技能框架 | YAML 单行技能 DSL，支持机制、目标选择器、条件表达式、冷却/魔力/失败回调、投射物与图腾回调 |
| 物品库 itemLib | 节点化物品定义与渲染，支持原版组件、NBT、属性、技能、家具组件，以及随机节点、重骰和实例更新策略 |
| 附魔 | 附魔定义与脚本，物品附魔组件 |
| 家具 | 家具定义、数据编解码与实体模型展示 |
| 物品空间 | 个人物品空间/仓库，含存取事件与界面 |
| 任务系统 | 任务模板、任务组、任务记录，支持击杀、破坏方块、进入区域等目标类型 |
| 地牢副本 | 地牢模板与主题、深度配置、脚本运行时、结算记录与专用 UI |
| 组队 | 队伍创建、邀请、投票、事件与队伍 HUD |
| 对话 | 对话主题、会话节点、回复选项与对话 UI |
| 登录注册 | 账号注册/登录、密码规则、登录超时与自动登录 IP |
| 世界管理 | `LOBBY` / `DUNGEON` 世界实例、自动加载与区块卸载、区域触发器 |
| 占位符 | 统一的占位符注册、解析与带类型的占位符结果 |
| 持久化 | MySQL / SQLite 二选一，HikariCP 连接池，`AbstractDataModule` 统一数据模块，可选 Redis 跨服缓存 |
| ArcartX | 客户端表现层：实体模型、动画、UI、按键、音效与自定义网络包 |
| 基础设施 | `MSLogger` 日志、调度器、GraalJS 脚本、YAML 配置、性能监控 |

## 技术栈

| 类别 | 依赖 |
| --- | --- |
| 服务端 | Minestom 1.21.11 |
| 语言 | Java（根包 `org.qiuhua.server`），Lombok |
| 构建 | Gradle 9.6.1（Kotlin DSL）+ ShadowJar |
| 配置 | SnakeYAML，项目内 YAML 配置封装 |
| 日志 | Logback + SLF4J + `MSLogger` |
| 数据库 | HikariCP、MySQL Connector/J、SQLite JDBC、Lettuce（Redis） |
| 脚本 | GraalVM JS、EvalEx |
| 其他 | Gson、JNoise、Netty、Commons Math、Jakarta JSON |

## 环境要求

- JDK 21 或更高版本
- 可访问 Maven Central / JitPack / CodeMC 等依赖仓库的网络环境
- 与 Minestom 1.21.11 对应的 Minecraft 客户端

## 快速开始

### 1. 构建

```bash
# Linux / macOS
./gradlew build

# Windows
gradlew.bat build
```

`build` 任务依赖 `shadowJar`，会生成包含全部运行依赖的可执行 Jar。

注意 [build.gradle.kts](file:///workspace/build.gradle.kts#L50-L57) 中 `shadowJar` 的输出目录被固定为 `D:\Server-Minestom`（Windows 路径）。在 Linux / macOS 或其他路径下构建时，请先修改：

```kotlin
shadowJar {
    destinationDirectory.set(layout.buildDirectory.dir("libs"))
    archiveClassifier.set("")
    mergeServiceFiles()
}
```

默认产物为 `MSServer-1.0-SNAPSHOT.jar`。

### 2. 运行

新建一个空目录作为数据目录，将 Jar 放入其中并启动：

```bash
java -jar MSServer-1.0-SNAPSHOT.jar
```

`FileUtils` 以进程工作目录（`user.dir`）作为数据目录。首次启动时会把内置资源释放到工作目录，包括服务端配置与各业务模块的示例 YAML。

### 3. 连接

默认监听 `0.0.0.0:25565`，且默认关闭正版验证（`Server.onlineMode: false`）。玩家进入后需要先完成注册/登录流程。

管理员名称在 `config.yml` 的 `Server.adminList` 中配置，管理员可使用各模块指令。

## 目录结构

```text
MSServer/
├── src/main/java/org/qiuhua/server/
│   ├── Main.java              # 启动入口：配置加载、Manager 初始化、服务器启动
│   ├── ServerStatus.java      # 周期性能输出
│   ├── arcartx/               # ArcartX 客户端表现层子系统
│   ├── base/                  # 公共抽象与接口（命令、配置、数据库、技能、触发器、实体等）
│   ├── entity/                # 通用实体实现
│   ├── module/                # 业务模块，按业务域划分
│   ├── utils/                 # 日志、调度器、脚本、YAML、工具类
│   └── ...
├── src/main/resources/        # 各模块默认配置与示例 YAML
├── docs/                      # 技能、物品库、通用 Trigger 设计文档
├── build.gradle.kts
└── settings.gradle.kts
```

### 业务模块一览

`src/main/java/org/qiuhua/server/module/` 下按业务域划分：`attribute`、`buff`、`combat`、`conversation`、`database`、`dungeon`、`enchantment`、`furniture`、`itemlib`、`itemspace`、`login`、`monster`、`party`、`placeholder`、`player`、`quest`、`skill`、`world`。

每个模块通常包含：

- `XxxManager`：静态入口，负责初始化、注册与对外 API
- `config/`：配置定义与 YAML 解析
- `command/`：基于 `AbstractCommand` 的指令
- `event/`：模块事件
- `database/`：`AbstractDataModule` 数据模块
- `ui/`：容器界面与 HUD
- `listener/`：事件监听器

## 配置说明

配置位于服务端工作目录，首次启动自动释放。主要配置项：

| 路径 | 说明 |
| --- | --- |
| `config.yml` | 服务端基础配置：正版验证、压缩阈值、监听地址、日志等级、管理员列表、JS 导入、Minestom Flag |
| `database/config.yml` | 持久化方式（`mysql` / `sqlite`）、MySQL 连接池、Redis 缓存、自动保存与数据加载延迟 |
| `login/config.yml` | 用户名/密码规则、登录超时、最大尝试次数、自动登录 IP 与提示消息 |
| `attribute/` | 属性定义与模块配置 |
| `combat/` | 战斗组与伤害机制示例 |
| `skills/` | 技能组配置，使用单行技能 DSL |
| `itemlib/` | 物品库配置：`config.yml`、`items/`、`globalsections/` |
| `enchantment/` | 附魔定义与脚本 |
| `furniture/` | 家具配置 |
| `itemspace/` | 物品空间配置与 UI |
| `monster/` | 怪物、NPC、训练假人配置 |
| `party/` | 组队配置与 HUD |
| `player/` | 玩家等级、主 HUD 与背包 UI 配置 |
| `quest/` | 任务模板 |
| `dungeon/` | 地牢模板、主题、脚本与 UI |
| `worlds/` | 世界配置与 UI |
| `conversation/` | 对话主题与 UI |
| `arcartx/` | ArcartX 各子功能示例配置（模型、动画、UI、相机、全息等） |

配置统一通过 `ConfigManager` / `IConfig` / `ConfigMapper` 加载。管理员可使用 `/server reload` 重载全部配置；`config.yml` 中的服务端基础配置不支持热重载，修改后需重启。

## 常用指令

所有指令默认仅管理员与控制台可用（需先完成登录）。

| 指令 | 子指令 | 说明 |
| --- | --- | --- |
| `/server` | `status`、`stop`、`reload`、`gamemode` | 服务器状态、关闭、重载配置、切换游戏模式 |
| `/itemlib` | `give`、`inspect`、`refresh`、`reroll`、`serialize`、`ui` | 物品库调试与管理 |
| `/skill` | `cast` | 释放指定技能 |
| `/attribute` | `info`、`look` | 查看玩家或视线目标属性 |
| `/buff` | `info`、`look` | 查看玩家或视线目标 Buff |
| `/quest` | `accept`、`fail`、`restart`、`complete`、`cancelled`、`info` | 任务状态管理 |
| `/dungeon` | `create`、`info`、`finish`、`open` | 地牢开启、查询、结算与界面 |
| `/world` | `ui`、`create`、`remove`、`tp` | 世界创建、移除与传送 |
| `/monster` | `create` | 生成怪物 |
| `/party` | `create`、`leave`、`disband`、`join`、`inviteJoin`、`refuse`、`vote` | 组队操作 |
| `/space` | `open`、`create` | 打开/创建物品空间 |
| `/conversation` | `open` | 打开对话界面 |
| `/player` | `exp` | 调整玩家经验 |

## 文档

| 文档 | 内容 |
| --- | --- |
| [itemLib 使用手册](<docs/item/itemLib 使用手册.md>) | 物品库配置模型、组件与渲染顺序 |
| [节点语法与完整节点表](<docs/item/节点语法与完整节点表.md>) | itemLib 节点语法与节点清单 |
| [更新刷新和重骰](<docs/item/更新刷新和重骰.md>) | 物品实例更新策略与重骰机制 |
| [物品更新通知设计](<docs/item/物品更新通知设计.md>) | 物品定义变更后的通知设计 |
| [技能框架使用说明](<docs/skill/技能框架使用说明.md>) | 技能组字段、单行语法、调度、回调与触发器 |
| [技能机制列表](<docs/skill/技能机制列表.md>) | 全部技能机制与参数 |
| [技能目标选择器列表](<docs/skill/技能目标选择器列表.md>) | 全部目标选择器 |
| [技能条件列表](<docs/skill/技能条件列表.md>) | 全部技能条件 |
| [通用 Trigger 系统设计](<docs/通用Trigger系统设计.md>) | 通用触发系统设计草案（尚未实现） |

## 开发约定

项目开发规则详见 [AGENTS.md](file:///workspace/AGENTS.md)，核心约定：

- 优先复用现有 Manager、基类、配置、事件与数据模块，保持现有架构和公共 API 稳定。
- 新增 Manager、指令、监听器必须接入 `Main` 的初始化与注册流程。
- 配置统一使用 `ConfigManager` / `IConfig` / `ConfigMapper`，保持现有配置路径与键名。
- 日志统一使用 `MSLogger`，禁止 `System.out` / `System.err` / `printStackTrace()`。
- 玩家、实体、实例等游戏状态只能在所属 tick 线程修改；数据库、Redis、文件、网络等阻塞操作必须异步执行。
- 数据访问统一使用 `DatabaseManager`、`AbstractDataModule`、`SqlDataSource` 与 `CacheManager`，不另建连接池或持久化流程。
