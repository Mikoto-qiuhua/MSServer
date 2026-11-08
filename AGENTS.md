# MSServer 全局开发规则

## 1. 核心原则

1. 以现有源码、构建脚本、资源配置和项目文档为最高优先级。
2. 修改前先搜索现有实现，优先复用已有 Manager、基类、工具类、事件、配置和数据模块。
3. 保持现有架构、公共 API、配置键、资源路径、技能 DSL、数据结构和生命周期不变，除非明确要求修改。
4. 保持最小改动，禁止无关重构、批量格式化和不必要的依赖升级。
5. 不确定设计意图时优先根据调用关系和现有实现推断；无法确认时保持现状，并指出不确定点。
6. 修改功能后检查其相关调用方、配置、资源和文档。
7. 新增公共 API、字段或复杂流程时添加必要的中文注释。
8. 读写、搜索和检查项目文件时必须优先使用 IDEA MCP 服务；仅在该服务不可用或无法完成对应操作时使用其他方式，并说明回退原因。

## 1.1 IDEA MCP 使用协议

本仓库已配置名为 `idea` 的 IDEA MCP 服务。项目路径固定为 `D:\我的世界插件\MSServer`。凡是 IDEA MCP 能够完成的操作，必须先调用 IDEA MCP，不得先使用 Shell、脚本或其他文件工具处理后再补调用 IDEA MCP。

1. **读取与目录浏览**
   - 浏览目录优先使用 `list_directory_tree`。
   - 读取源码、配置、资源和文档优先使用 `read_file`。
   - 调用 IDEA MCP 时，如果参数支持 `projectPath`，必须传入 `D:\我的世界插件\MSServer`；项目内文件优先使用相对项目根目录的路径。

2. **搜索与代码导航**
   - 按文件名查找使用 `search_file`，按文本或正则查找使用 `search_text` / `search_regex`。
   - 查找类、方法、字段和构造器优先使用 `search_symbol` / `get_symbol_info`。
   - 分析调用方和被调用方优先使用 `analyze_calls`，不要用全文搜索替代实际调用层级分析。
   - 修改前先搜索目标实现、调用方、注册位置、配置引用和相关资源；不能只根据单个文件做结论。

3. **文件修改与重构**
   - 修改已有文件优先使用 `apply_patch`，新建文件使用 `create_new_file`，符号重命名使用 `rename_refactoring`。
   - 不得使用 `cat`、`Get-Content`、`Set-Content`、`Out-File`、`sed`、`awk`、Perl、Python 或其他 Shell/脚本命令直接读写或批量改写项目文件，除非 IDEA MCP 明确不可用或不支持该操作。
   - 修改前必须读取目标文件的当前内容；修改后必须通过 IDEA MCP 重新读取修改结果，并检查受影响的调用方和资源。
   - 不得通过 IDEA MCP 之外的工具进行无关格式化、批量替换或大范围重构。

4. **问题检查、构建与验收**
   - 验收统一使用 IDEA MCP，验收层级按第 7 节执行，只做与本次修改类型对应的最低必要验证，不叠加全部检查。
   - 编译验证优先使用 `build_project`；需要定位具体文件问题时再用 `get_file_problems` / `lint_files`。
   - 测试必须通过 IDEA MCP 的 `get_run_configurations` 和 `execute_run_configuration` 使用 IDEA 运行入口执行；禁止通过任何终端直接运行 Gradle 或其他测试命令。IDEA 运行入口不可用时报告阻塞，不得回退到终端。
   - 执行 Git 或其他非测试类终端专用命令时，优先使用 IDEA MCP 的 `execute_terminal_command`；仅在该能力不可用时才使用外部 Shell。
   - 对于编译等非测试验证，仅当 IDEA MCP 服务未连接、调用失败且重试后仍不可用，或不支持对应验证时，才手动执行 Gradle 等命令，并按本节第 5 条记录回退原因。

5. **回退条件与记录**
   - 只有以下情况允许回退到其他工具：IDEA MCP 服务未连接、调用失败且重试后仍不可用，或 IDEA MCP 不支持目标操作。
   - 回退前先确认失败原因；回退后在过程说明或最终结果中注明使用了哪个工具以及原因。
   - IDEA MCP 恢复可用后，后续读取、搜索、编辑和检查操作必须立即切回 IDEA MCP。

## 2. 技术栈与架构

* Gradle Kotlin DSL；版本以项目实际配置为准。
* 核心平台：Minestom 1.21.11。
* 根包：`org.qiuhua.server`。
* 业务代码位于 `module/<业务域>`；实体位于 `entity`；基础设施位于 `utils`；公共抽象/接口位于 `base`。
* ArcartX 保持在 `arcartx` 子系统内，避免与普通业务模块耦合。
* 优先使用项目现有 Java、Lombok、Adventure、Gson、SnakeYAML、Logback、HikariCP、SQLite、MySQL、Redis、GraalVM JS 等依赖。
* 未经明确要求，不新增框架、ORM、缓存客户端或脚本引擎，不随意修改 ShadowJar、Main-Class 和输出目录。

## 3. 生命周期与业务接口

1. 新增 Manager、命令、监听器和数据模块必须接入现有初始化/注册流程。
2. 遵循现有 EventNode、EventListenerRegistry、AbstractCommand 等扩展方式。
3. 命令层不得绕过领域 API 直接修改玩家数据、任务记录或数据库对象。
4. `Manager` 静态 API、事件构造器、技能 DSL、配置 ID 和资源路径视为兼容性接口，不得随意修改。
5. 使用项目现有命名和类型约定，尤其是 `*Manager`、`*Config`、`*Data`、`*Event`、`Abstract*`、`I*`。

## 4. 配置与资源

1. 配置加载统一复用现有 `IConfig`、`ConfigManager`、`ConfigMapper`、`FileUtils` 和 YAML 工具。
2. 保持现有资源目录、运行时目录、配置键、一级节点、文件名及大小写约定。
3. 配置解析失败必须包含文件、模块/ID、字段和原因，并拒绝注册不完整对象。
4. 不为不可热重载的配置伪造热重载能力。
5. 修改配置结构时同步检查示例 YAML、解析器和相关文档。

## 5. 日志、并发与性能

1. 统一使用 `MSLogger`，禁止 `System.out`、`System.err`、`printStackTrace()`。
2. 异常必须在合适边界处理并保留上下文；不得静默吞异常。
3. Minestom 玩家、实体、实例、背包和游戏状态只能在所属 tick 线程安全修改。
4. 数据库、Redis、文件、网络和脚本等阻塞/耗时操作必须异步执行，并在完成后切回正确的 tick 线程。
5. 异步线程不得直接操作在线玩家的可变状态；跨线程数据使用快照或明确的线程安全结构。
6. 不在 tick、循环和粒子高频逻辑中输出大量日志或执行阻塞操作。
7. 优先使用现有调度器、线程池、监控和性能工具，不自行创建重复基础设施。

## 6. 数据库与缓存

1. 数据访问统一复用 `DatabaseManager`、`AbstractDataModule`、`SqlDataSource`、`SqlDialect` 和 `CacheManager`。
2. 玩家持久化优先使用独立 `AbstractDataModule`，不要将数据库逻辑直接写入 `RPGPlayer`。
3. 数据模块 ID 必须全局唯一，并按现有注册流程初始化。
4. `loadData` / `saveData` / `deleteData` 遵循现有 Redis、SQL、缓存回填和删除逻辑，不建立第二套持久化流程。
5. SQL 使用 PreparedStatement、try-with-resources 及现有事务/批处理机制。
6. 建表 SQL 遵循现有 MySQL 风格并交由 `SqlDialect` 处理；UPSERT 使用 `SqlDialect.buildUpsert()`。
7. 不在业务模块创建新的连接池、Redis 客户端或长期连接。
8. `extractData` 必须返回异步安全的数据快照。

## 7. 修改完成后的验收

验收统一通过 IDEA MCP 完成，按修改类型只执行对应层级，不做无关的叠加检查。

1. **代码修改且无需行为测试**：仅运行编译验证。优先 `build_project`；有具体报错文件时用 `get_file_problems` / `lint_files` 定位，编译通过即视为验收完成，不额外运行测试、不扫描全仓库。
2. **代码修改且需要行为测试**：在 `test` 模块中编写测试并运行固定主类验证；测试结束后保留本次测试代码和结果，下一次测试前按 7.1 清理。
3. **仅配置文件或文档修改**：只做语法校验（YAML/JSON/Kotlin DSL 可解析、Markdown 结构完整），不做编译和测试。

同时保持以下底线：

* 不存在明显且由本次修改引入的调用方/API/线程安全问题；
* 相关配置、资源和文档仍保持兼容；
* 没有引入无关修改或新的重复基础设施。

### 7.1 test 模块约定

1. `test` 是常驻的可复用测试模块，不是一次性脚本目录；测试代码、辅助类和必要的测试资源只写在该模块内。
2. 测试入口固定为 `test/src/main/java/org/qiuhua/server/test/test.java` 中的 `org.qiuhua.server.test.test`，每次测试必须运行该主类。不得删除或重命名主类文件；可以清理或修改其中的测试代码，但必须保留包声明、类声明和可运行的 `main` 方法。
3. 对固定主类使用 IDEA MCP 的 `get_run_configurations` 获取运行入口，并通过 `execute_run_configuration` 启动；即使 IDEA 内部委托 Gradle，也必须由 IDEA 运行入口触发。若运行配置使用 `:test:runVerification`，必须设置 `-PverificationMain=org.qiuhua.server.test.test`。
4. 每次测试结束后保留本次测试代码、辅助类和运行结果，无需立即清理；开始下一次测试前，清理上次多余的测试文件、辅助类、结果和主类中的测试代码，测试源代码只保留固定主类，再编写本次测试。
5. `test` 模块已在 `settings.gradle.kts` 中注册，`test/build.gradle.kts` 依赖根项目并复用其依赖；不得删除或改写 `test` 模块的构建配置，不新增测试框架依赖，也不得让 `test` 模块影响根项目的 ShadowJar 产物、Main-Class 和输出目录。
