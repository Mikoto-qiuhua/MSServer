# ArcartX 上游同步差异清单

## 0. 对比基准

- 上游仓库：`https://github.com/17Artist/ArcartX_Plugin`
- 上游最新版本：`v2.10.100`（2026-10-07），包含 4 个功能/修复提交：
  - `d21a3d9` feat(overture): 支持配置物品提示类型
  - `435492b` perf(network): 降低主线程发包开销
  - `a807333` feat: 支持自定义玩家宿主与动态时装槽，完善客户端初始化同步
  - `e9cfa8e` fix(playerhost): 修复外观更新重入、配置快照与试穿恢复
- 上一个版本：`v2.7.92`（2026-09-27），与 `v2.7.81` 相比仅版本号变化，无功能提交。
- 本地工程：`/workspace`，ArcartX 子系统位于 [arcartx](file:///workspace/src/main/java/org/qiuhua/server/arcartx)。
- 本地已同步的部分：
  - `435492b` 的出站编码/队列/分发三件套，已适配 Minestom 的 `PlayerConnection` 和实体调度器。
  - `a807333` 中的网络/初始化部分：`CPackInitialized` 世界→实体分批同步、初始化完成事件延后到分片投递后。
  - `MessageID` 到 `CHAT_CARD_CONFIG(68)`、`SPackSettings` 旧字段，与 `v2.7.92` 基本一致。
- 本文不把本地化文本、Minestom 事件/调度器/实体替换、Bukkit API 替换等适配性改动列为缺失或异常。

---

## 一、缺少的功能

> 这些是上游 `v2.10.100` 已落地、本地完全没有或只有空壳的功能。按建议优先级排列。

| 优先级 | 功能 | 上游依据 | 本地现状 | 影响与建议 |
|---|---|---|---|---|
| P1 | 玩家宿主配置 `player_host` | `a807333` 新增 `PlayerHostProfiles`、`HostProfileValidation`、`示例.yml` | 无 `core/playerhost` 包，无配置目录，无加载/校验/重载 | 无法通过配置声明自定义玩家模型、部位、语义骨骼、定位器和时装槽。需要新增配置目录、注册表快照、配置版本号、校验与热重载。 |
| P1 | `PlayerAppearance` 统一外观模型 | `a807333` 新增 `PlayerAppearance`、`PlayerHostCostume`、`PlayerHostBinding`、`PlayerHostHide`、`PlayerHostAnchor`、`LegacyCostumeState` 等 | 只有分散的 `playerModel/playerModelScale/variant/animationPackId/costumeSuit/costumeSlots` 字段 | 模型、变体、动画包、套装、分槽时装各自更新，无法原子提交，也无法做新旧客户端投影。建议引入不可变外观快照作为唯一权威状态。 |
| P1 | 动态时装槽 API | `a807333` 新增 `setPlayerHost`、`equipCostume(String slotId, ...)`、`removeCostume(String slotId)`、`setAppearance`、`updateAppearance`、外观 revision | 仅固定 `CostumeSlot` 五部位 API，见 [ArcartXPlayer.java](file:///workspace/src/main/java/org/qiuhua/server/arcartx/core/entity/data/ArcartXPlayer.java#L227-L280) | 无法支持任意槽位 ID、槽位排序/名称、默认隐藏、按槽位配置绑定。建议在旧 API 之上新增重载，不破坏旧枚举 API。 |
| P1 | 时装绑定/隐藏/渲染根 | `a807333` 支持 `attach`/`mapped` 绑定、`source_root`、`bone_map`、`offset`、`anchor`、`hide.parts/bones`、`render_roots` 按槽筛选 | 无绑定、无骨骼映射、无部位隐藏、无 `render_roots` | 自定义宿主骨架无法正确挂接时装，也无法在旧客户端上裁剪 `render_roots` 槽位。建议按上游 DTO 与校验规则实现。 |
| P1 | 客户端能力协商 | `a807333` 在 `CPackConnection` 增加 `capabilities`，新增 `PlayerHostCapabilities` | [CPackConnection.java](file:///workspace/src/main/java/org/qiuhua/server/arcartx/network/packet/client/CPackConnection.java#L18-L103) 无 `capabilities` 字段 | 服务端无法判断客户端是否支持 `custom_player_host_v1` / `custom_costume_render_roots_v1`，只能按旧客户端逻辑发送，新功能不可用。 |
| P1 | `SPackPlayerAppearance` 与消息 ID 69 | `a807333` 新增 `PLAYER_APPEARANCE(69)` 和外观包 | [MessageID.java](file:///workspace/src/main/java/org/qiuhua/server/arcartx/network/message/MessageID.java#L196-L204) 到 68 截止；无 `SPackPlayerAppearance` | 即使补齐外观状态模型，也没有协议承载完整外观（revision、profile_revision、slots、legacy_costume）。 |
| P1 | `SPackSettings` 新字段 | `a807333` 增加 `player_host_profiles`、`player_host_registry_revision` | [SPackSettings.java](file:///workspace/src/main/java/org/qiuhua/server/arcartx/network/packet/server/SPackSettings.java#L45-L180) 无这两个字段 | 客户端收不到宿主配置注册表，无法在本地解析 `profile_id`、时装槽定义和默认隐藏。 |
| P1 | 外观变更事件与事务语义 | `a807333` 新增可取消 `PlayerAppearanceChangeEvent`；`e9cfa8e` 增加重入保护、深冻结快照、试穿恢复 | 无外观事件；旧事件在状态修改前触发且无事务保护 | 外部插件无法统一拦截一次完整外观变更；取消时容易留下半更新状态。建议新增 `PlayerAppearanceChangeEvent` 并让旧事件走合并/事务包装。 |
| P1 | 观察者同步与配置重载同步 | `a807333` 新增 `syncAppearanceProfiles`、`PlayerHostProfiles.syncPlayers`；重载后向所有在线玩家推送设置/外观 | 无 `syncAppearanceProfiles`；重载只通知触发者，见 [ArcartX.java](file:///workspace/src/main/java/org/qiuhua/server/arcartx/ArcartX.java#L56-L74) | 其他在线玩家继续使用旧配置；新观察者进入视野时缺少完整外观刷新。 |
| P1 | 旧客户端降级投影 | `a807333` 的 `legacyProjection`、`legacyAppearanceModelReset`、`forRenderRootsCapability` | 无 | 同一个状态需要能投影成旧版 `SPackCostume` + `setEntityModel` + variant + animation pack；否则新旧客户端混用会错位。 |
| P1 | 玩家退出外观清理 | `a807333`/`e9cfa8e` 的 `closeAppearance`（取消试穿任务、清空能力） | [ArcartXListener.java](file:///workspace/src/main/java/org/qiuhua/server/arcartx/listener/ArcartXListener.java#L101-L113) 只清理出站队列 | 试穿任务、外观临时状态、能力集合可能在退出后残留。 |
| P2 | `ArcartXAPI.getPlayerHostRegistry()` | `a807333` 新增注册表 API | 本地无 `api` 包/对应入口 | 外部插件无法运行时注册/注销宿主配置。 |
| P2 | 初始化时槽位缓存同步 | `a807333` 的 `slotCacheSyncSteps` | 本地无 ArcartX 槽位缓存（只有客户端槽位包），见 [ArcartXPlayer.java](file:///workspace/src/main/java/org/qiuhua/server/arcartx/core/entity/data/ArcartXPlayer.java#L515-L531) | 如果项目仍计划接入 ArcartX 槽位系统，需要补齐槽位缓存、序列化、初始化分批同步；如果由 itemspace 接管，可不迁移，但需要明确边界。 |
| P2 | Overture 物品提示类型 `arcartx:type` | `d21a3d9` 在 `OvertureLinker` 的 scalar tags 增加 `type`，写入根 NBT 并在重建/移除时清理 | 本地无 Overture 接入 | 仅当项目使用 Overture 物品库时需要；否则可不迁移。若需要，应补 `type` 元数据读写与清理。 |

### 历史未同步项（不属于最近两次更新，供参考）

| 优先级 | 功能 | 上游依据 | 本地现状 |
|---|---|---|---|
| P3 | 模型头颅不再保存/掉落原物品 | `9c1ec57`（`v2.7.81` 范围） | 本地只定义了 [SPackBlockModel.java](file:///workspace/src/main/java/org/qiuhua/server/arcartx/network/packet/server/SPackBlockModel.java) 与发送方法，没有方块模型头颅的放置/破坏处理。若需要该玩法需单独接入。 |

---

## 二、可以完善的功能

> 这些不一定是“完全缺失”，而是本地已有实现，但与上游最新设计相比有可优化点。
>
> **本次已完成：第 1、3、4、5、7 项**，对应 PR：[#1](https://github.com/Mikoto-qiuhua/MSServer/pull/1)。

1. ✅ **出站投递增加按字节预算（已完成）**
   - 上游 `435492b` 在投递阶段限制 `DELIVERY_BATCH_FRAMES = 128`、`DELIVERY_BATCH_BYTES = 256 KiB`。
   - 本地 [OutgoingPacketQueue.java](file:///workspace/src/main/java/org/qiuhua/server/arcartx/network/OutgoingPacketQueue.java#L203-L298) 只有包数量上限 `MAX_PACKETS_PER_BATCH = 128`，没有字节上限；单个超大包的所有分片会在同一批写出。
   - 建议补充分片字节预算，避免一次性向单连接写入过多数据。

2. **投递线程与编码线程分离（可选）**
   - 上游把“编码/压缩”放后台，把“玩家插件消息投递”放玩家调度器。
   - 本地在编码工作线程中直接 `playerConnection.sendPacket(...)`，见 [OutgoingPacketQueue.java](file:///workspace/src/main/java/org/qiuhua/server/arcartx/network/OutgoingPacketQueue.java#L264-L278)。
   - Minestom 下 Netty 写入通常是线程安全的，但与上游“玩家线程投递”的设计不一致；如果后续出现并发/时序问题，建议把投递切回实体调度器或明确线程契约。

3. ✅ **重复初始化请求合并（已完成）**
   - 上游 `OutgoingPacketQueue.submitInitialization` 在已有初始化游标时直接返回 `false`，不会排队第二次初始化。
   - 本地允许最多 `MAX_PENDING_INITIALIZATIONS = 16` 个初始化条目，见 [OutgoingPacketQueue.java](file:///workspace/src/main/java/org/qiuhua/server/arcartx/network/OutgoingPacketQueue.java#L17-L23)。
   - 客户端重复发送 `INITIALIZE` 时会重复同步世界/实体并重复触发完成事件。建议改为“已有初始化时忽略/合并”。

4. ✅ **初始化预算与普通包预算隔离（已完成）**
   - 上游初始化包有独立的 `MAX_INITIALIZATION_PACKETS` / `MAX_INITIALIZATION_BYTES` 预算。
   - 本地初始化和普通包共用 `pendingBytes` 上限，初始化峰值可能挤掉普通消息。建议拆分两组计数。

5. ✅ **减少 `pendingBytes` 的额外分配（已完成）**
   - 本地每次发送都会执行 `packetJson.getBytes(StandardCharsets.UTF_8).length` 只为取长度，见 [NetworkMessageSender.java](file:///workspace/src/main/java/org/qiuhua/server/arcartx/network/NetworkMessageSender.java#L1047-L1049)。
   - 上游使用 `json.length * 2` 估算。建议直接使用字符串长度估算，避免每个包多分配一份字节数组。

6. **异步包按玩家串行化**
   - 本地 `sendPacketAsync` 把序列化提交到 `SchedulerManager` 的缓存线程池，见 [NetworkMessageSender.java](file:///workspace/src/main/java/org/qiuhua/server/arcartx/network/NetworkMessageSender.java#L1021-L1027) 与 [SchedulerManager.java](file:///workspace/src/main/java/org/qiuhua/server/utils/scheduler/SchedulerManager.java#L35-L45)。
   - 同一玩家连续发出的两个异步包，可能因为线程调度而乱序入队（例如 `SETTING` 与 `RESOURCE_RELOAD`）。建议为每个玩家维护串行执行器，或在初始化/重载阶段使用同步快照路径。

7. ✅ **`startSeenBy` 发送完整状态（已完成）**
   - 上游玩家外观同步会无条件发送模型、时装、变体、动画包（首次观察者场景）。
   - 本地 [ArcartXPlayer.java](file:///workspace/src/main/java/org/qiuhua/server/arcartx/core/entity/data/ArcartXPlayer.java#L424-L462) 只有非空/非默认状态才发送。
   - 若客户端在实体离开视野后保留旧状态，重新进入视野可能出现残留模型/时装。建议首次观察者始终发送一份完整状态（含空值重置）。

8. **消息 ID 重复自检**
   - 上游 `MessageID.checkDuplicates()` 在启动时校验枚举 ID 唯一性。
   - 本地 [MessageID.java](file:///workspace/src/main/java/org/qiuhua/server/arcartx/network/message/MessageID.java#L1-L219) 无自检。建议在 `NetWorkManager` 初始化时调用一次。

9. **重载广播与配置版本**
   - 见“异常”第 6 条。重载时应遍历所有已完成连接的玩家发送 `SPackSettings(true)` / `SPackResourceReload(false)`，而不是只通知触发重载的管理员。

10. **补齐 `sendResourceReload(Map<String,String>)`**
    - 本地该重载仍是 TODO，只打印警告，见 [NetworkMessageSender.java](file:///workspace/src/main/java/org/qiuhua/server/arcartx/network/NetworkMessageSender.java#L68-L79)。
    - 上游已支持按文件映射下发增量资源更新。若需要资源热更新，应补齐协议实现。

11. **补充示例配置与文档**
    - 上游随 `player_host` 提供带注释的 `示例.yml`，说明 `parts`、`semantic_bones`、`locators`、`slots`、`default_hide`、`attach/mapped` 规则。
    - 本地若实现宿主系统，建议同步补齐配置示例，避免使用者只能看源码。

---

## 三、有异常的功能

> 以下是本地代码中可直接定位的问题，均不属于本地化或 Minestom 适配。

| 级别 | 问题 | 位置 | 说明与修复建议 |
|---|---|---|---|
| P0 | CRC 校验失败时不会踢出玩家 | [CPackConnection.java](file:///workspace/src/main/java/org/qiuhua/server/arcartx/network/packet/client/CPackConnection.java#L196-L215) | `rpgPlayer.scheduler().buildTask(...)` 只创建了任务构建器，没有 `.schedule()`，任务不会执行。非管理员客户端 CRC 不匹配时只返回 `false`，玩家仍留在服务器。应改为 `buildTask(...).schedule()`，或直接 `kick`。 |
| P0 | 试穿模型永远不会恢复，且时间单位错误 | [ArcartXPlayer.java](file:///workspace/src/main/java/org/qiuhua/server/arcartx/core/entity/data/ArcartXPlayer.java#L493-L513) | `tryModel` 先 `setModel(modelID, scale)`，此时 `playerModel/playerModelScale` 已被改成试穿模型；延时任务又调用 `setModel(playerModel, playerModelScale)`，恢复的是试穿模型本身。另外注释写 `time` 为毫秒，但使用 `TaskSchedule.seconds(time)`。建议先保存 `previousModel/previousScale`，按毫秒换算 tick（或 `time / 50`），并用独立 `appearancePreview` 标记试穿，避免覆盖正式外观。 |
| P1 | 分部位穿戴触发了错误的装扮事件类型 | [ArcartXPlayer.java](file:///workspace/src/main/java/org/qiuhua/server/arcartx/core/entity/data/ArcartXPlayer.java#L227-L242) | `equipCostume(CostumeSlot, ...)` 触发的是 `PlayerCostumeChangeEvent.Type.EQUIP_SUIT`，应为 `EQUIP_SLOT`。当前监听器无法区分套装和单部位操作。 |
| P1 | 动画包事件可取消但代码忽略取消结果 | [ArcartXPlayer.java](file:///workspace/src/main/java/org/qiuhua/server/arcartx/core/entity/data/ArcartXPlayer.java#L380-L401) | `setAnimationPack` / `clearAnimationPack` 调用 `PlayerAnimationPackChangeEvent` 后未检查 `isCancelled()`，事件取消无效。应与其他事件一致，取消时直接返回。 |
| P1 | 变体更新与模型更新不是原子操作 | [ArcartXPlayer.java](file:///workspace/src/main/java/org/qiuhua/server/arcartx/core/entity/data/ArcartXPlayer.java#L321-L366) | `setDefaultModel` / `setCustomModel` 先修改并广播 `variant`，再调用 `setModel`；如果 `PlayerModelUpdateEvent` 被取消，`variant` 已经变更并广播。上游 `PlayerAppearance` 事务是“事件通过后一次性提交”。建议改成先校验/触发两个事件，再统一提交，或合并为一个外观事件。 |
| P1 | 重载只通知触发者，其他在线玩家配置陈旧 | [ArcartX.java](file:///workspace/src/main/java/org/qiuhua/server/arcartx/ArcartX.java#L56-L74) | `ConfigManager.reloadAllConfig("arcartx")` 后只对 `rpgPlayer` 发送 `sendSettingReload` / `sendResourceReload`。上游 `ArcartXConfigs.reload` 会遍历所有在线玩家。建议重载后广播给所有已连接客户端，并同步外观配置（实现 playerhost 后）。 |
| P2 | 重复初始化会排队而不是合并 | [CPackInitialized.java](file:///workspace/src/main/java/org/qiuhua/server/arcartx/network/packet/client/CPackInitialized.java#L44-L79) 与 [OutgoingPacketQueue.java](file:///workspace/src/main/java/org/qiuhua/server/arcartx/network/OutgoingPacketQueue.java#L119-L152) | 本地最多缓存 16 个初始化条目，客户端重复 `INITIALIZE` 会重复同步世界/实体、重复触发 `ClientInitializedEvent.End`。上游在已有初始化时直接忽略。建议加“已有初始化则丢弃/合并”。 |
| P2 | 出站队列溢出时静默丢弃 | [OutgoingPacketQueue.java](file:///workspace/src/main/java/org/qiuhua/server/arcartx/network/OutgoingPacketQueue.java#L84-L117) | 队列满时只记录一次警告并丢弃后续包。模型、时装、状态包被丢弃会造成客户端与服务端状态不一致。建议与上游一致抛出拒绝异常，或至少对关键状态包做补偿同步。 |
| P2 | 观察者重进视野时状态可能残留 | [ArcartXPlayer.java](file:///workspace/src/main/java/org/qiuhua/server/arcartx/core/entity/data/ArcartXPlayer.java#L424-L462) | 只发送非空模型/非默认变体/非空动画包/有内容时装。若客户端不清空实体离屏缓存，重新进入视野会保留旧状态。建议首次观察者发送完整状态（含空值重置）。 |
| P2 | 缺少外观 API 重入保护 | [ArcartXPlayer.java](file:///workspace/src/main/java/org/qiuhua/server/arcartx/core/entity/data/ArcartXPlayer.java#L131-L154) | 旧事件在状态修改前触发，监听器在事件中再次调用 `setModel` / `equipCostume` 会形成递归或“后写覆盖先写”。上游 `e9cfa8e` 增加了 `appearanceCommitInProgress` / `appearanceEditInProgress` 保护。即使暂不实现 playerhost，也建议给旧外观 API 加同类保护或合并语义。 |

---

## 四、无需迁移或已适配的内容

以下项目上游同样存在，但本地已经用 Minestom 方式实现，不应计为缺失/异常：

- Bukkit `Player` / `World` / `ItemStack` → Minestom `RPGPlayer` / `Instance` / `ItemStack`。
- `Bukkit.getOnlinePlayers()`、`ensureMainThread`、`ensureAsyncThread` → Minestom 全局事件、`scheduleNextTick`、`SchedulerManager.submitAsync`。
- `PlayerJoinEvent` / `PlayerQuitEvent` → `PlayerSpawnEvent` / `PlayerDisconnectEvent`。
- `player.sendPluginMessage` → `PlayerConnection.sendPacket(new PluginMessagePacket(...))`。
- 上游语言文件/提示文本 → 本地中文字符串；`EXECUTE_ARIA` 在本地命名 `EXECUTE_SHIMMER`。
- Bukkit `HandlerList` 事件体系 → Minestom `GlobalEventHandler` + `CancellableEvent`。
- 上游的 Bukkit 附属生态接入（PlaceholderAPI、MythicMobs、TrMenu、Adyeshach、Rondo 等）本地未实现，属于项目范围差异，不列为最近更新的缺失。

---

## 五、建议同步顺序

1. **先修 P0/P1 异常**：CRC 踢出、`tryModel` 恢复与时间单位、`equipCostume` 事件类型、动画包取消、变体/模型原子性、重载广播。
2. **补协议与能力协商**：`MessageID.PLAYER_APPEARANCE(69)`、`CPackConnection.capabilities`、`PlayerHostCapabilities`、`SPackPlayerAppearance`、`SPackSettings` 两个新字段。
3. **引入 `player_host` 配置与注册表**：配置目录、校验、快照 revision、运行时 register/unregister、`ArcartXAPI` 入口、示例 YAML。
4. **引入 `PlayerAppearance` 与动态时装槽 API**：绑定/隐藏/`render_roots`、旧客户端投影、外观变更事件、revision。
5. **补观察者同步、重载同步、退出清理、初始化槽位同步**（若项目仍需 ArcartX 槽位系统）。
6. **网络层收尾**：投递字节预算、重复初始化合并、初始化/普通预算隔离、按玩家串行异步、减少长度估算分配。
7. **按需接入 Overture `arcartx:type` 与模型头颅修复**。

---

## 六、结论

本地并不是“完全停留在旧版”：`2.10.100` 的网络性能优化和初始化分批已经基本同步。真正的缺口集中在 **玩家宿主/动态时装槽/外观事务** 这一整块，以及 **能力协商、设置包新字段、外观包协议**；另外还有若干可直接修复的运行时异常（CRC 不踢出、试穿不恢复、事件类型错误、取消无效、重载范围不足）。

本次已通过 PR [#1](https://github.com/Mikoto-qiuhua/MSServer/pull/1) 完成“可以完善的功能”中的第 1、3、4、5、7 项；剩余的异步包按玩家串行化（第 6 项）尚未处理。
