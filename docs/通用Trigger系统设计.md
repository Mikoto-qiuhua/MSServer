# MSServer 通用 Trigger 系统设计草案

- 状态： **仅分析与设计，待人工审核，尚未实现**。
- 调查日期：2026-10-05。
- 调查对象：当前工作区源码、资源、构建配置、项目文档，以及 IDEA 解析到的 Minestom 1.21.11 / GraalJS 25.1.3 依赖源码。
- 本次变更范围：仅新增本设计文档；不修改 Java、JS、YAML、构建脚本或已有文档，不处理工作区原有未提交修改。
- 说明：收到的任务文本在第九节的 `* cha` 处截断。本稿覆盖已收到的要求，并补充触发链、线程、生命周期和验收方案；不假定截断部分另有要求。
- 本文中的新增类型、接口、配置、脚本注解和代码片段均为 **拟议契约**，不是当前可调用的 API。示例中的技能 ID 也不表示项目已存在对应技能。

- 快照说明：调查期间通用 Trigger 雏形被工作区其他操作修改。初期是 enum/空 Profile，收尾已是泛型 TriggerType<T>/技能 Pre 通道；空 ITriggerContext 曾出现后又被移除。本稿以收尾读取结果为当前现状，不将这些 Java 变化归为本次实现。

## 0. 先看结论

建议在现有 `base/trigger` 雏形上补齐公共契约，在 `module/trigger` 建立符合项目静态 Manager 风格的统一入口。Trigger 不依赖
Enchantment，不取代 Minestom EventNode，也不重新实现技能、战斗、Buff、属性、区域、任务或数据库系统。

核心执行关系建议调整为：

```text
现有业务流程 / Minestom Event
    ↓ 唯一且语义明确的桥接点
TriggerManager.fire(已注册的类型键, 类型匹配的上下文)
    ↓ 全局 Profile + 当前主体 Profile
按稳定顺序遍历 Handler
    ↓ 链检查 / 冷却资格 / Condition / 概率
Action[] 或 Java / JS Handler
    ↓ 调用现有领域 API，派生行为继承触发链
Skill / Combat / Buff / Attribute / Item / 其他业务
```

类型描述不是另一个执行器；不再增加功能重复的独立 Dispatcher、Action 调度线程池或脚本引擎。

**优先复用的结构：**

1. `ITriggerProfile` / `TriggerProfile`：补齐实体级注册容器，不另建 Player、Monster、Enchantment 三套容器。
2. `SkillMetadata` / `SkillExecution` / `SkillGroup`：承载技能与链继承，不虚构当前并不存在的 `SkillContext` /
   `SkillRuntime`。
3. `CombatData` 与现有计算事件：复用每次伤害的属性快照、参数和公式；新增提交后通知，绝不把计算结束冒充已扣血。
4. `ConditionExpression` / `ConditionFactory`、`SkillLineParser` / 机制工厂：适配已有条件和效果，不复制技能 DSL。
5. `JavaScript` 的共享 Engine / Source / parse / createContext，及地牢脚本“Source + 函数描述符 + 运行时 Context”模式。
6. `ConfigManager` / `IConfig` / `ConfigMapper` / YAML 工具、现有实体 scheduler、`MSLogger`。

**需人工确认的关键边界：**

- 保留现有两个 `TriggerChannel` enum；另加可注册、带上下文类型的键，避免直接把已有 enum 改成 class。
- 旧怪物 `Skills: ... ~onDamage` 保留计算 End 阶段的原行为；新 `damage_taken` 是提交后行为，两者不能别名化。
- `skill_post_cast` 表示技能通过检查并启动，不表示所有效果播放完成。
- 同步可变阶段只执行主体侧 Handler；攻击者侧后置通知切回攻击者 tick，不跨线程同步遍历双方可变状态。
- 当前伤害调用与数据恢复存在未统一的线程边界。全量接入前必须批准并完成最小边界治理，不能仅加一个监听器就宣称线程安全。
- 第一版不建立命名 Buff 模板库、完整附魔系统、万能变量数据库或全自动热重绑定。

## 1. 当前实现调查

本节区分“源码已实现”“已有占位”和“本稿建议”。证据编号对应附录 A 的定位，不以文档中的理想行为替代源码事实。

### 1.1 Manager、配置和生命周期

- `Main` 顺序初始化各静态 Manager，再启动服务器；`MonsterManager.init()` 在 `SkillManager.init()` 之前，
  `BuffManager.init()` 更晚（E01）。因此怪物 Trigger 中引用技能不能在读取 Monster YAML 时立即完成全部关联校验。
- 配置使用 `ConfigManager.loadConfig(namespace, id, IConfig)`；`ConfigMapper` 按注解字段映射，支持原始 List/Map，但不是嵌套
  Trigger 的工厂或完整 schema 校验器（E02）。
- `FileUtils.dataFolder` 是运行进程工作目录；资源相对路径即运行时路径。`loadFiles` 递归读 YAML，但返回 Map 的键为文件
  basename，不能据此宣称拿到了精确的物理相对路径（E03）。
- 现有 Monster、Skill 等 reload 清理并重建配置表；已有实体/机制可能仍持有旧配置。当前没有通用原子发布或已有实体自动重新绑定保证。
- 关闭流程会关闭共享 JS Engine。新增 Trigger 的注册、队列、脚本 Context 必须先关闭，不能等 Engine 已关闭后再清理回调。

### 1.2 已存在的两类 Trigger

| 结构                                                          | 当前状态                                                                                      | 设计处理                                    |
|---------------------------------------------------------------|-----------------------------------------------------------------------------------------------|---------------------------------------------|
| `base.trigger.TriggerType<T>` | 收尾为泛型 class；name、ConcurrentHashMap<String, Consumer<T>>、register/unregister/trigger；调用层级未发现 trigger 的业务调用方 | 复用类型对象，补 registry/阶段；执行状态归 Profile |
| `ITriggerProfile`                                             | 仅声明获取 Profile                                                                            | 复用，不改成附魔专属接口                    |
| `TriggerProfile` | 收尾持有 TriggerType<CastSkillEvent.Pre> SKILL_CAST_PRE，name 为 SKILL_PRE_CAST；没有统一 Manager 接入 | 复用 owner 容器和现有字段，避免第二套触发入口 |
| `module.skill.trigger.TriggerType`                            | 已工作的 `onDamage/onDeath/onKill/onSpawn/onTick`                                             | 保留旧技能触发语义和解析方式                |
| `ITriggerSkill` / `TriggerSkillData` / `TriggerSkillListener` | 怪物技能触发的实际实现                                                                        | 小范围增加链继承/防护，不立即迁移或双重执行 |
| `EnchantmentManager`                                          | 空类                                                                                          | 不是可复用的附魔运行时                      |
| 附魔 YAML / JS 示例                                           | 有资源雏形；注释 `@EnchantmentTrigger("SKILL_PRE_CAST")` 未有加载器，示例末尾有不完整函数声明 | 保留资源，不称其为已实现 DSL 或强行修复     |

旧技能触发器有以下重要细节（E04、E05）：

- `onDamage` 监听 `CombatDamageCalculateEvent.End`，发生在实际扣血前。
- 节点过滤对象是事件主体是否实现 `ITriggerSkill`。旧击杀分支也受死亡者这一过滤条件影响；当前 `RPGPlayer` 没有实现该接口。
- `TriggerSkillData.execute` 建立新 `SkillMetadata`，写入 `event`，执行一个解析好的机制，而不是通过完整
  `SkillGroup.execute` 的资源/冷却/条件门禁。
- `onSpawn`、`onTick` 的初始 targets 实际为自身；现有技能说明中“空目标”的描述与源码不一致。本稿按源码分析，但不在本次顺手改文档。
- 接口有 `getON_LOW_HEALTHTrigger()`，但旧 enum、配置解析及监听器没有形成对应可用流程，不能据此宣称已有低血量触发。

### 1.3 技能释放和实际 Context

当前没有查到 `SkillContext` 或 `SkillRuntime` 定义。真实结构如下（E06、E07）：

- `SkillMetadata`：caster、原有 trigger 实体、originPos、targets、poss、meta、event、aura、failureType。
- `SkillExecution`：一次执行的 UUID、机制推进、暂停/恢复、取消和任务集合。
- `SkillGroup`：检查与启动完整技能的入口。
- `SkillData` / `SkillComponent`：物品技能参数来源。

`SkillMetadata` 的复制构造器复制目标列表，但 **共享 meta 引用**，并继承 event/aura。Trigger 链不能作为普通变量偷偷写进
meta；后续子技能和回调必须通过专用字段继承。

真实释放顺序为：

```text
SkillGroup.execute(metadata)
  → 移除/死亡检查
  → CastSkillEvent.Pre
  → 全局冷却、技能冷却
  → caster/trigger 条件、目标过滤、无目标检查
  → 魔力检查与扣除
  → 设置技能冷却
  → SkillExecution.start()
  → CastSkillEvent.Post
  → 返回 true
```

- Pre 可以取消，且在冷却/条件/消耗之前。
- Post 在 `start()` 返回后触发；延时、循环、投射物、图腾、Aura 可能尚未结束。Post 的取消标记不会撤销技能。
- Pre 事件虽然允许替换 metadata 字段，`SkillGroup.execute` 后续实际继续使用方法原有 metadata 引用；新系统不能依赖“替换事件
  metadata 即替换释放对象”。
- 通过 IDEA 调用层级确认，`SkillSlot`、嵌套 Skill、RandomSkill、Projectile/Totem/Aura 回调等会直接进入 `SkillGroup.execute`
  。仅在 `SkillManager.castSkill` 插入触发点会漏掉真实调用方。
- 当前没有完整聚合的“所有技能效果完成”生命周期，不能用 Post 冒充 `skill_finished`。

### 1.4 战斗、命中和死亡

当前 RPG 伤害主要由 `DamageMechanic` 创建 `CombatData` 后调用 `LivingEntity.damage`，最终进入 `RPGPlayer.damage` 或
`AbstractMonsterEntity.damage`（E08、E09）。

`CombatData` 构造器复制参与方属性， **不会立刻计算伤害**；公式计算由目标 damage 方法中的 `calculateDamage()`
发起。它携带技能执行、额外参数、攻击者/防御者属性缓存。

```text
DamageMechanic：解析本次参数 → 构造 CombatData → 绑定 SkillExecution → target.damage
  → 受击间隔/死亡检查
  → CombatDamageCalculateEvent.Start，取消则退出
  → 写入 lastDamage
  → GraalJS 公式计算，原始结果 <= 0 则退出
  → CombatDamageCalculateEvent.End，取消则退出
  → 读取 End.damage
  → 动画/音效等
  → setHealth(currentHealth - End.damage)
      → 可能同步调用 kill()
          → 同步 EntityDeathEvent 与旧死亡/击杀逻辑
  → 全息展示/受击时间更新
  → 返回 true
```

不能混淆的事实：

1. End 是 **可修改、可取消、未提交**阶段。现有旧 `onDamage` 此时就可能再次释放伤害。
2. 最终扣血读取 `End.damage`；`CombatData.amount` 可能仍是公式结果。假人统计/展示也不能自动当作最终实际掉血值。
3. `lastDamage` 在成功扣血之前赋值；被后续取消的计算也可能留下归因记录。手动 kill 时不能无条件把它当作本次致死证明。
4. 两个 RPG override 只处理 `CombatData`，没有走 Minestom 默认 `EntityDamageEvent` 路径。只监听该默认事件不能覆盖当前战斗。
5. `HitInterval` 当前比较的是毫秒时间差；不能按字段名当成 tick。
6. Minestom `setHealth` 内部同步触发死亡事件，早于自定义 damage 返回（M01）。不能不改业务就承诺现有死亡事件在伤害后置
   Trigger 之后发生。
7. 项目普通攻击由客户端鼠标事件释放配置中的普通攻击技能；不是一条独立、统一的 vanilla EntityAttackEvent 战斗路径。
8. 投射物命中是碰撞/回调概念，不等同于成功扣血。现有 onHit 回调复制 Metadata 设置命中目标，但并不统一重写原有
   `metadata.trigger`。

### 1.5 Buff 与属性

Buff 已有 holder 侧 `IBuffEffect`、`AbstractBuffEffect`、属性 Buff、Aura、`BuffManager` 与持久化模块（E10）。但 **没有通用命名
Buff 模板配置库**。

- Buff Map 按 buffId 持有一个实例；叠层/刷新修改已有实例，并不替换成新传入对象。
- `AbstractBuffEffect.source` 是持有该 Buff 的实体，不是统一的“施加者”。需要施加者信息时必须由新增来源描述显式提供。
- 时长、interval 是 tick。
- `removeBuffEffect` / `BuffManager.removeBuff` **不调用 onEnd**；stop 路径调用 onEnd。
- 自然到期会在 update 中先执行 onEnd，再由外层 removeIf 删除 Map 项。
- 属性 Buff 按 `buff:<id>` 属性来源添加/移除贡献，并触发属性重算。
- 当前持久化只保存符合条件的 `AttributeBuffEffect` 数据；不保存脚本闭包、Trigger 绑定或任意 Aura。

属性通过 `IAttribute` 与 `EntityAttributesData` 按来源贡献重算（E11）。Add/Remove/Update 事件都是相应操作 **前置**事件；Update
不是“新属性值已经更新完成”。装备在 `RPGPlayer.updateAttribute` 中参与基础属性构建。

不能另建最终属性缓存直接写值，也不能在属性计算 Handler 里无保护地再次调用 update，形成同步重算递归。

### 1.6 Monster、装备和物品

怪物 ID 取 YAML basename，已有 `DisplayName/Type/Attributes/AIGroup/Settings/Skills/Drops` 等风格；`Skills` 末尾
`~trigger` 用于旧机制触发（E12）。新增结构应仅增加可选 `Triggers` 节点。

- `AbstractMonsterEntity` 已实现 `ITriggerSkill` 和 `IBuffEffect`，构造时创建旧 `TriggerSkillData`。
- `MonsterManager.getMonsterEntity` 只是构造对象；真正进入实例才发生 spawn。构造工厂不能重复发生成通知。
- 初始属性/回复发生在 `setInstance` 前，模型处理还涉及后续 future。`entity_spawn` 不保证 ArcartX 模型、所有 AI
  或客户端资源都已准备完毕。
- 已有怪物持有原 MonsterConfig，reload 不自动换成新模板。

装备使用自定义 Slot，vanilla inventory 部分只是展示映射（E13、E14）：

- Put/Take 是可取消前置事件；真正的 itemStack 更新在 `AbstractSlotData.put/take`。
- `PlayerEquipEvent.Changed` 的 item 实际是 **旧/取出的物品**，不是新物品。新值要取 slot 当前 ItemStack。
- 玩家数据恢复直接 `slot.put(item)`，绕过 PlayerEquipEvent 链；只监听 Changed 会漏绑定。
- `ItemData` 有 itemId、definitionHash、updatePolicy、属性 UUID 等， **没有统一的物品实例 UUID**（E15）。不能把 itemId 或属性
  UUID 当成运行时装备唯一身份。

### 1.7 JS、事件和其他类似机制

`JavaScript` 是共享 Engine + Source 缓存 + Context 创建工具（E16）：

- `executeInline/executeFile` 在 try-with-resources 内执行并返回 Value；Context 随后关闭。不能保存这种 Value 作为后续
  Trigger 回调。
- `precompile` 实际会 eval 顶层代码，并捕获异常，不是严格的“纯解析且错误使配置失败”校验。Trigger 加载应复用
  `parse(Source)`。
- `createContext` 由调用者负责关闭，项目注释已说明不能把 Value 留到 Context 关闭以后。
- HostAccess.ALL 与开放 host class lookup 不是安全沙箱。现有脚本是可信运营脚本；不能宣称用一个 ctx facade 就封住
  Java.type。
- executeFile 的 Source 获取路径仍检查/读文件；高频 Trigger 应保留加载好的 Source 描述符，不逐次读盘。

地牢脚本已有文件排序、Source + 函数描述符、按运行时创建持久 Context、异常禁用函数及 close 的可复用经验（E17）。复用该模式和公共
JS 工具，不让 Trigger 实例化或依赖 DungeonScriptRuntime 本身。

其他扩展机制（E18）：

- RegionTriggerManager/Router 管空间检测，RegionData 管进入/离开脚本；保留空间系统。通用系统未来可适配 RegionEvent，不能同时消费
  callback 和 event 导致双触发。
- Quest、Dungeon 的死亡监听承担任务/结算语义；不迁移为一套重复的击杀积分。
- Conversation、NPC、Furniture、Level、Loot、ItemSpace 等已有脚本字段按各自生命周期执行，不统一替换为 Trigger YAML。
- ArcartX callback 是 UI/客户端交互子系统，不向普通核心混入其对象模型。

**事件优先级风险（E19、M02）：** 当前 EventListenerRegistry 使用 `global.addChild(node).setPriority(...)`；该版本 addChild
返回父节点，因此这几行没有给各子节点设置预期优先级。不能把 MONITOR 当成已保证的“所有旧监听器之后”。本稿不顺手修复该问题，而让权威业务阶段在现有
event.call 返回后直接 fire，Trigger 内部独立排序。

## 2. 复用、扩展与不重复建设

| 项目能力       | 直接复用                                         | 必要扩展                                                   | 不做的事                                    |
|----------------|--------------------------------------------------|------------------------------------------------------------|---------------------------------------------|
| 技能           | Metadata、Execution、Group、工厂、选择器、占位符 | 类型化链字段及复制；关键阶段桥接；Action 构建完整 Metadata | 新 SkillRuntime、第二套技能解析/延时调度    |
| 战斗           | CombatData、公式、Start/End                      | 成功提交记录与后置通知；主体线程入口；链继承               | 第二套伤害公式、直接减血绕过 CombatData     |
| 条件           | 现有工厂、表达式、比较器                         | Trigger 条件接口与上下文适配、严格校验                     | 全新表达式引擎                              |
| Buff           | 现有 effect、Manager、持久化                     | 绑定句柄；所有移除路径撤销；叠层不重复绑定                 | 为本任务建立 Buff 模板库或改变数据库 schema |
| 属性           | 来源贡献、重算、EvalEx                           | 可控贡献 Action；前置阶段的暂存提交                        | 修改最终缓存或重入 update                   |
| 怪物           | 现有 YAML/Config/实体/AI                         | 可选 Triggers；运行时 Profile                              | 重写 Monster YAML/AIGroup/Skills            |
| 装备           | 自定义 Slot、ItemData、物品更新策略              | put/take 权威边界、恢复阶段静默重建                        | 以展示库存计数、假设物品已有唯一 UUID       |
| JS             | JavaScript、Source、parse、createContext         | 通用脚本描述符与 owner 生命周期 runtime                    | 新 Engine、复用已关闭 Context 的 Value      |
| 配置           | ConfigManager、IConfig、ConfigMapper、FileUtils  | 条件/Action 工厂；精确来源与字段路径                       | 通用加载器大重构、新 YAML 库                |
| 区域/任务/地牢 | 现有业务入口与事件                               | 可选单向适配器                                             | 复制检测器、任务推进或结算逻辑              |

### 2.1 建议代码位置（尚未创建）

```text
base/trigger/
  现有 ITriggerProfile / TriggerProfile / TriggerType<T>
  TriggerContext、TriggerHandler<C>
  TriggerRegistration、TriggerSource、TriggerExecutionContext
  Condition / Action 的小接口及必要上下文契约

module/trigger/
  TriggerManager
  context/       各领域上下文/只读提交快照
  condition/     内建条件与技能条件适配
  action/        现有领域 API 的适配
  config/        定义解析、校验与关联
  script/        描述符、owner 运行时
  listener/      仅适合由 Minestom 事件桥接的通知
```

不要求逐概念一类或为 Java/JS/YAML 分别建立 Manager。实际文件数量在获批后的实现阶段按最小需要决定。核心禁止 import
Enchantment、Dungeon、ArcartX；业务提供者依赖核心，不反向依赖。

## 3. TriggerType 与类型安全

### 3.1 推荐：扩展现有泛型对象 + 一个注册表

收尾源码中的 `base.trigger.TriggerType<T>` 已是泛型 class，因此直接复用它作为类型对象，不另建 TriggerKey、不再保留一个实际已被移除的 base enum。通用分发仍只有一个类型注册表和一套 Profile 桶。类型描述补齐：

- 稳定字符串 ID；内建使用 lower_snake_case，Java 模块扩展可用 `module:custom_event`。
- `Class<C>` 或等价的运行时上下文约束。
- 阶段与能力标记：前置可取消、伤害结果可写、只读提交后等。
- 提供者/可用状态，用于拒绝尚未接入的类型，而不是让配置注册后永远不触发。

保留 name、现有字符串名字和 constructor 的兼容意图；规范 ID 可作为新增描述字段，不直接改变 getName 返回值。旧 module.skill.trigger.TriggerType enum 仍用于旧技能后缀解析，不转换为通用类型对象。

当前 T 实际是 CastSkillEvent.Pre 等旧事件载荷，拟议新入口希望使用专用 Context。这里存在明确的 API 审核点，不能直接把已有 Profile.SKILL_CAST_PRE 泛型换掉并称“兼容”：

- 推荐 Q1 明确授权收敛这套尚未接入业务的雏形，使新增 Manager API 使用 TriggerType<SkillPreContext> 等专用 Context 类型，运行时 listener/冷却归 Profile，不归全局类型定义。
- 若要求保留当前 register(String, Consumer<T>)/unregister(String)/trigger(T) 及旧事件泛型，就用显式旧事件适配视图转入同一 canonical ID/桶，不运行两套 listener Map。现有 SKILL_CAST_PRE 字段与名字保留。
- 兼容视图中同 id register 的替换语义应保留；新 YAML 定义重复 id 则严格拒绝。直接 trigger(T) 的异常传播是否严格保留也归 Q1，不悄悄吞掉旧 Consumer 异常。
- 仅内建、已校验的旧载荷↔专用 Context 适配允许共享一个 ID；任意不匹配的 Class/阶段注册仍拒绝。

这是一项待批准的 API 收敛或适配方案，不是本次对源码的修改。已工作的 SkillManager、CombatData、旧技能触发 enum 和事件构造器保持不变。

选择理由：

| 方案 | 优点 | 本项目判断 |
| --- | --- | --- |
| 扩展当前泛型 TriggerType<T> | 复用正在形成的对象模型 | 推荐；补描述/registry，明确旧事件 Consumer 兼容 |
| 只用 enum | 简单、编译期枚举 | 当前 base 已非 enum；旧技能 enum 留原用途，通用扩展不回退 |
| 只用字符串 | YAML/JS 方便 | Context/阶段错误难发现，不作为 Java 分发身份 |
| 另建 TriggerKey | 可单独描述 Context | 与当前泛型类型对象重叠，首版不采用 |

获批后的新 Java 注册应形如 `register(profile, TriggerType<DamageTakenContext>, TriggerHandler<DamageTakenContext>)`，fire 同样配对。字符串来自 YAML/JS 时解析为已注册类型，在配置编译期校验 Context/阶段；旧事件视图必须显式适配，不进行 unchecked 分发。本文后续的“typed key”指这一现有类扩展后的类型对象，不是另一个新类。

### 3.2 注册限制与命名兼容

- Java 核心/模块在 bootstrap 注册新类型；重复 ID、冲突 Context、冲突能力直接拒绝。
- 第一版 JS/YAML 可以订阅已注册类型，不能凭字符串凭空创建一个可修改世界的类型。
- 不为“自定义 JS 类型”动态伪造 Java Context class；将来如需脚本自定义事件，另设计受限的只读 JSON payload 类型。
- 首次关联完成后冻结类型定义。运行时可以增删 Handler，不随意改变已注册类型的 Context/阶段。
- 当前字段 SKILL_CAST_PRE 的字符串 name 已为 SKILL_PRE_CAST，两种写法都可明确映射到 skill_pre_cast；保留原 getName，不把示例脚本注解当成已接入。
- 调查初期 enum 的 SKILL_CAST_POST、DAMAGE_CALCULATE_START/END、KILL/DEATH、EQUIP/UNEQUIP 可列入拟议名称兼容表，但不能宣称收尾 class 已有这些字段。
- attack_prepare 与 attribute_pre_update 的提供者在阶段语义获批前不启用；不因初期 ATTACK_PREPARE/PLAYER_ATTRIBUTE 名字而把它们解释为客户端输入或属性完成事件。
- 不把 `onDamage` 映射到 `damage_taken`，不提供歧义的 `damage_calculate` 别名。

## 4. 内建 Trigger 与桥接阶段

“首批”指获批并完成线程/链前置条件后接入；不是当前实现状态。装备/属性/JS 可分阶段交付，但本稿给出完整的契约边界。

| ID                                                                            | 主体与准确时机                                         | 能力                                       | 建议阶段                   |
|-------------------------------------------------------------------------------|--------------------------------------------------------|--------------------------------------------|----------------------------|
| `skill_pre_cast`                                                              | caster；旧 Pre.call 返回后、读取最终取消状态与门禁之前 | 同步取消；本次目标/参数受控修改            | 首批                       |
| `skill_post_cast`                                                             | caster；旧 Post.call 返回后；执行已启动                | 只读接受/启动通知；允许派生 Action         | 首批                       |
| `damage_calculate_start`                                                      | defender；旧 Start.call 返回后、公式前                 | 取消；修改本击属性缓存/公式额外参数        | 战斗线程方案获批后首批     |
| `damage_calculate_end`                                                        | defender；旧 End.call 返回后、读取最终结果前           | 取消；有限数值结果修改                     | 同上                       |
| `damage_taken`                                                                | defender；本次正向伤害已提交、受击状态更新后           | 只读结果与血量快照                         | 同上                       |
| `damage_dealt`                                                                | attacker；同一提交记录的攻击者视图，owner tick 投递    | 只读结果；不存在可靠 attacker 则不发主体版 | 同上                       |
| `entity_spawn`                                                                | 实体；真正 EntitySpawnEvent，而非构造工厂              | 只读；不承诺模型/所有初始化完成            | 首批                       |
| `entity_death`                                                                | 死者；观察原死亡事件；战斗提交中仅缓存新通知           | 只读；不能取消或复活已发生的死亡           | 首批                       |
| `entity_kill`                                                                 | 已确认的 killer；与死亡提交记录关联                    | 只读；不复制任务/结算归因规则              | 首批                       |
| `equip` / `unequip`                                                           | 玩家自定义槽位真实变更提交后                           | 只读 old/new item 和 slot                  | 第二批，覆盖恢复边界后     |
| `attribute_pre_update`                                                        | IAttribute 主体；旧 Update.call 返回、data.update 前   | 受控取消/暂存来源贡献，禁止递归 update     | 第二批                     |
| `health_changed`                                                              | 统一健康值写入边界，含 heal/kill/恢复等                | 只读 old/new/reason，嵌套去重              | 后续，不能仅靠受伤事件实现 |
| `attack_prepare`                                                              | 拟议为每次 RPG 单目标伤害构建完成、接受 damage 前      | 仅该次命中的参数准备，不代表整次点击/挥击  | 待独立确认                 |
| `projectile_hit` / `entity_tick` / `buff_added/removed` / Region/Dungeon 事件 | 由各自已有生命周期提供                                 | 类型专用                                   | 后续按实际需求增加         |

### 4.1 权威前置阶段不用普通监听器冒充最终点

在 `SkillGroup.execute` 以及两个 RPG damage 方法中，推荐顺序是：

```text
构建旧事件 → 旧 EventNode.call → 通用 fire → 读取合并后的取消/结果 → 原有后续流程
```

这样旧事件原有行为保留，通用 Trigger 可看到该事件调用已返回时的最终值，且不依赖 EventListenerRegistry 当前有问题的优先级设置。

只读 spawn/death 等通知可以采用单一事件适配器。一个事件只由一个适配器发通用 Trigger；不再在 Monster 工厂或第二个 Listener
中重复 fire。

### 4.2 取消与执行顺序

- 原事件已取消不能被 Trigger 恢复；取消按 OR 合并。
- 前置取消默认结束剩余非观察 Handler；只允许显式标记的只读观察者看到取消结果，观察者不能追加世界 Action。
- “停止此分发剩余 Handler”与“取消领域行为”是两个概念，后置阶段前者也不回滚已提交行为。
- 取消技能 Pre 不代表取消已经开始的另一个派生技能；取消计算 End 不代表回滚旧 Listener 此前已执行的副作用。
- Post 的原事件不暴露可写取消端口；不得用延迟 `CancelEventMechanic` 再去修改已经返回的旧事件。

### 4.3 新伤害通知与死亡通知的次序

推荐建立 **本次战斗提交范围内的小型通知缓冲**，不是通用事务框架：

1. 进入伤害写入前建立 operationId 和提交范围。
2. setHealth 内照常触发旧 EntityDeathEvent；旧技能、Quest、Dungeon 等仍在原时机执行。
3. 新死亡适配器若发现属于当前提交，仅记录只读死亡事实；不马上执行新通用死亡 Action。
4. damage 完成最终受击状态后冻结 DamageReceipt，再投递新 `damage_taken`、`damage_dealt`，然后 `entity_death`、`entity_kill`。
5. 本地主体先后顺序固定；跨 owner 队列只保证同一 owner 的提交序号顺序， **没有双方物理执行的全局先后保证**。

通知应先入 owner 队列，再执行任一可派生 Action，避免第一个反伤 Handler 抢先重入并影响尚未冻结的死亡/击杀记录。排空一个
owner 队列时按 FIFO，派生新通知排在当前批次之后。

若旧死亡回调已移除实体，仍可发送全局只读死亡事实；已关闭的实体 Profile 不再执行世界 Action。若 damage
在已发生死亡后异常退出，死亡事实仍须处理，但不能凭一个未确认完成的操作伪造成功伤害/击杀。

这一缓冲 **不调整旧事件先后顺序，不改变 Quest 或 Dungeon 奖励归因**。手动 kill 无有效本次致死证明时，killer 是空；可记录旧
lastDamage 为诊断信息，但不使用“死亡者本人”兜底伪造 killer。

## 5. TriggerContext：领域载荷与本次调用视图

### 5.1 不继承 SkillMetadata 做万能 Context

收尾时空 ITriggerContext 文件已被其他工作区操作移除，因此不能把它视为当前已存在的公共契约。本稿的 TriggerContext 是拟议的小公共抽象及概念统称；实现阶段若工作区又出现同类接口，先核对并复用，避免同义接口/基类并存。本次不创建或删除任何 Java 文件。

建议 `TriggerContext` 表示当前领域行为，专用 Context 包装已有对象。同步前置拥有受控编辑端口，后置持有不可变快照。Handler
的来源信息放在本次调用视图中，不在共享 Context 上反复覆写 source。

| 概念                                   | 内容                                                                | 所有权                       |
|----------------------------------------|---------------------------------------------------------------------|------------------------------|
| 领域 Context                           | key、operationId、主体角色、原因、领域载荷、TriggerExecutionContext | 一次领域分发                 |
| `TriggerInvocation<C>`，可为内部小包装 | Context + 本 Handler 的 owner/source/registrationId/只读局部视图    | 一次 Handler 调用            |
| `TriggerSource`                        | 注册来自哪个模块、定义、脚本/配置、槽位/Buff、绑定代次              | 一个运行时绑定               |
| 行为 origin                            | 玩家输入、AI、原技能、Trigger Action、恢复、手动 Java 等            | 当前行为原因，不等于注册来源 |

核心角色固定命名，避免“trigger”一词同时指施法触发者、事件类型和注册来源：

| 类型                   | subject  | actor                   | related                                          |
|------------------------|----------|-------------------------|--------------------------------------------------|
| 技能 Pre/Post          | caster   | caster                  | 原 SkillMetadata.trigger；不自动当成全部 targets |
| damage calculate/taken | defender | attacker，可空          | attacker，可空                                   |
| damage dealt           | attacker | attacker                | defender                                         |
| entity death           | 死者     | 经过确认的 killer，可空 | killer，可空                                     |
| entity kill            | killer   | killer                  | 死者                                             |
| equip/unequip          | 玩家     | 玩家                    | 无；物品通过 item 字段表达                       |

`owner` 指 Handler 所绑定的实体/全局来源；`source` 指该 Handler 的注册原因。通常实体 Handler 的 owner 就是
subject，但不把这两个概念合并成可随意访问双方状态的万能 Entity。

### 5.2 专用载荷

- **SkillTriggerContext**：skillId/SkillGroup 身份、本次 SkillMetadata 受控视图；后置为 skillId、executionId、目标/原点/参数快照。Pre
  发生时还没有 SkillExecution，不强造运行时对象。
- **DamageTriggerContext**：Start/End 复用 CombatData 的每击缓存及对应旧事件编辑端口；后置仅复用冻结的 DamageReceipt，不开放
  live CombatData / Entity / End event setter。
- **EntityDeathTriggerContext**：deathId、死者身份、当前提交证明/原因、可空 killer、位置等快照。
- **EntitySpawnTriggerContext**：entity/instance 身份与已就绪的必要字段；明确这不是“全部模型准备完毕”。
- **EquipTriggerContext**：slotId、oldItem/newItem 快照、old/new bindingGeneration、变更原因；不误用 Changed.item 作为
  newItem。
- **AttributeTriggerContext**：当前来源贡献视图、暂存贡献操作、取消端口；不是最终属性值已更新的证明。

同一概念可用 Pre/Post 子类型或独立类表达能力。Java typed key 应使 `damage_taken` Handler 在编译期拿不到 End
的写结果方法；字符串入口仍做运行时校验。

### 5.3 DamageReceipt 必须区分数值来源

建议至少包含：

- `calculatedDamage`：公式计算出的数值。
- `requestedDamage`：最后读取的 End.damage。
- `rawHealthBefore/rawHealthAfter`：本次 setHealth 前/返回后的观测值。
- `healthBefore/healthAfter`：对负血量归零的展示/条件值；`maxHealth` 快照。
- `observedHealthLoss = max(0, healthBefore - healthAfter)`；普通 overkill 不把超过剩余血量部分当作实际掉血。
- `accepted/deathDuringCommit`、attacker/defender 身份、skill/execution 信息、combat ID、参数必要快照、origin/chain。

`observedHealthLoss` 是该边界观察到的变化，不宣称在任意旧死亡回调自行治疗/重入伤害时，仍能精确隔离所有子操作；要实现严格 HP
写入归因，需要后续统一健康值边界。名称和日志必须保留这一限定。

新 `damage_taken/dealt` 仅对已完成的、有限且正向的请求并产生正向血量损失的 RPG 伤害通知。End 改为
0、负数或非有限值时不伪造正向伤害事实；本规则只限制 **新通知**，不借此悄悄改写当前 damage
的返回值、受击时间或旧事件行为。对这些旧流程的输入校验修复需单独批准。

### 5.4 存活范围与禁止项

- live 前置 Context 仅在同步 fire 内有效；返回后编辑端口失效。
- JS 条件、异步计算、日志与队列携带不可变快照/身份，不携带可取消旧事件。
- ItemStack 是快照载荷；Buff 传 buffId、holder、层数、时长、实例代次，来源施加者需显式补充。
- `SkillMetadata.event/aura` 原语义保留。旧技能机制可以继续访问旧 event；新后置 Action 只能使用新只读 Trigger 视图，不能把已结束的可变
  End event 传给延时机制。
- Trigger 的临时变量不修改 SkillGroup 配置或所有玩家共享定义。需要传给子技能时显式复制到该技能 meta；链数据不落入 IMeta/物品
  NBT/SQL。
- 子技能内部原有 meta 共享行为保留；从 Trigger Action 新建技能时默认从选定快照复制参数，不能意外共享别的 Handler 的可变参数
  Map。

## 6. TriggerManager、Profile 与 Handler

### 6.1 一个 Manager，两种容器

符合当前静态 Manager 风格，概念 API 为：

```text
TriggerManager.register(profile, typedKey, definition/handler) → TriggerRegistration
TriggerManager.fire(typedKey, matchingContext) → dispatch result
TriggerRegistration.close() → 幂等注销
TriggerManager.closeOwner(ownerLifetime) / shutdown()
```

- 一个全局 Profile。
- 每个实现 `ITriggerProfile` 的实体一个 Profile；首先由 `RPGPlayer`、`AbstractMonsterEntity` 持有。
- Player 是 Entity 的特化，不建立第二个玩家 Handler 树。
- Item、Enchantment、Buff、Script、Config 都是绑定来源，不各自维护分发器。
- 其他 Entity 可由 Java 运行时显式绑定 Profile/句柄；不得用永不清理的全局 Entity 强引用 Map 当兜底。

Profile 内按 type key 分桶；编译定义是不可变模板，绑定实例才拥有 owner、冷却、次数和脚本状态。相同怪物定义的一百个实体不共享冷却或
JS 状态。

全局 Handler 的冷却/次数默认也按 subject 生命周期隔离，不让第一个玩家消耗所有玩家的冷却。相应 gate 状态只保存身份、在 owner
close 时清理；全局汇总计数使用明确线程安全结构。首版不提供隐含的跨实体共享 tick 冷却；Java 模块若确需全局限流，显式声明自己的线程安全规则。

### 6.2 Handler 定义与执行

定义最少包含：稳定 id、key、priority、conditions、actions/Java/JS handler；可选 chance 和 cooldown_ticks。来源描述及运行时资格由绑定补齐。

执行顺序：

```text
owner/source 仍有效
  → 链深度/路径/预算检查
  → 冷却资格
  → Condition，短路
  → chance
  → 预留冷却与执行预算
  → 顺序执行 Action[] / Handler
```

- 冷却预留发生在第一个 Action 之前，防止 Action 重入时再次命中同一绑定。
- 按“尝试执行”消耗 Trigger 冷却，不等待子技能最终成功才消耗；否则资源不足或目标失效会产生高频重试。技能本身原有冷却/魔力检查独立。
- 失败 Condition 不执行概率抽取，不消耗冷却；异常不被 NOT 反转成条件成功。
- Action 失败默认停止当前 Handler 的剩余动作，继续其他合格 Handler；不撤销之前已经提交的外部副作用。
- JS/Java 异常在边界记录来源、类型、owner、operation/chain、函数/Action 索引；不吞异常，也不每次都打印无限长链。

### 6.3 优先级、稳定顺序与分发中修改

复用 `EventPriority` 的名字，但 Trigger 自己定义并验证 `LOWEST → LOW → NORMAL → HIGH → HIGHEST → MONITOR` 的顺序。MONITOR
只读，不允许修改领域值或执行世界 Action。

同优先级按单调注册序号排序；配置绑定按文件相对路径/条目顺序形成稳定注册顺序。全局桶和 subject 桶预先排序，fire
线性合并，不每击重新排序所有来源。

- fire 使用当前桶快照。
- 注销立即使句柄失效，尚未执行的快照项会跳过。
- 分发中新注册的 Handler 到 **下一次** fire 才可见；不得插入当前遍历。
- 不在 fire 中递归扫描所有在线玩家/全部怪物/Buff/库存。
- ThreadLocal 可用于同步桥接，但不是链传播、上下文存储或运行时注册表。

## 7. 多种来源与生命周期

### 7.1 Java 注册

Java 模块显式取得 owner Profile 或全局 Profile，注册 typed key 与 Handler/Condition/Action。返回句柄归调用者生命周期所有，不新增万能自动扫描注解注册器。

全局 Handler 也要在 subject 所属分发线程执行，不能同时访问所有实体。全局的可变业务状态须采用线程安全计数或显式 owner 隔离；静态
Manager 风格不意味着全局 Handler 是单线程。

### 7.2 Monster YAML：只添加可选节点

保留现有 `Skills`、AIGroup、Settings、Drops 及大小写。建议新增如下结构：

```yaml
Triggers:
  - id: thorns
    type: damage_taken
    priority: NORMAL
    chance: 1.0
    cooldown_ticks: 20
    conditions:
      all:
        - type: entity_alive
          subject: subject
        - type: health_percent
          subject: subject
          lt: 50
    actions:
      - type: cast_skill
        caster: subject
        target: actor
        skill: 荆棘反击
      - type: add_attribute_buff
        target: subject
        buff_id: trigger.enraged
        duration_ticks: 100
        max_stacks: 1
        refresh_duration: true
        attributes:
          - "物理伤害:10"
        persist: false
```

这意味着：怪物收到已提交的正向伤害，提交时仍存活且血量快照低于 50%，以自身为 caster、攻击者为目标尝试释放技能，再添加现有属性
Buff。若攻击者为空或投递时已经失效，cast_skill 返回失败；默认停止该 Handler 的后续动作。触发血量条件使用提交快照；真正执行世界动作前仍检查实时存活状态。

- 不用 `add_buff: enraged` 假定命名 Buff 模板存在。
- `duration_ticks: 100` 是 5 秒对应的 100 个游戏 tick，不把现有 Buff dur 改成毫秒。
- 缺省没有 Triggers 时行为不变；空/非法结构不能静默退成“没有触发器”。
- id 在同一怪物定义内唯一；缺省 id 可用稳定条目索引生成，但引用/调试建议显式填写。
- 解析阶段编译结构，初始化结束做技能/Buff 能力/类型的关联校验。任何条目不完整时拒绝注册该 MonsterConfig，而不是留一个只有半套触发行为的怪物。
- 构造实体时绑定新定义，进入实例才触发 spawn；重复 setInstance 不重复添加同一 Profile 绑定。

### 7.3 JS：推荐命名函数描述符，不先实现附魔链式 DSL

首版推荐与地牢脚本类似的声明式注释 + 命名函数（新语法，尚未实现）：

```javascript
//@Trigger("damage_taken", condition="shouldRetaliate")
function retaliate(ctx) {
    ctx.actions.castSkill({ skill: "荆棘反击", caster: "subject", target: "actor" });
}

function shouldRetaliate(ctx) {
    return ctx.subject.alive && ctx.subject.healthPercent < 50;
}
```

建议 contract：

1. 加载期保存 Source、注解描述、函数名、文件/定义版本；调用 `JavaScript.parse`，不执行顶层业务代码作校验。
2. owner/source 绑定时创建持久 Context，执行一次顶层初始化，验证函数存在，再统一发布绑定；失败关闭 Context，不部分注册。
3. Context 按 `(ownerLifetime, sourceBindingGeneration, scriptFile)` 隔离；不同玩家、两件同名物品、两个 Buff 实例不共享有状态
   JS 闭包。
4. 条件函数只读且返回 boolean。Handler 获得只读 payload 与受控 actions/前置编辑 facade；没有通用 live Event setter。
5. action facade 收集结构化请求，回调成功后按顺序在正确 owner 上执行；静态 skill_line 等应预编译，不把动态脚本字符串逐次
   eval 当 Action。
6. 所有该 Context 的调用、释放串行；不能一边 owner tick 回调，一边异步任务使用同一个 Context/Value。
7. 函数异常可沿用地牢运行时的“该 source runtime 禁用失败函数”策略，带上下文记录；不会让另一玩家同名函数一起失效。
8. 源码只读 Source 可共享，Value 只属于其持久 Context；句柄/owner 结束后不再调用 Value。

用户示例中的 `enchantment(...).on(type, closure)` 可作为将来的 **业务前端**：它只能创建通用定义并绑定到装备来源，不能在核心里发明附魔专属
Trigger。任意 closure 模式必须同时具备上述持久 Context 生命周期，不能用 executeInline 后保存闭包来实现。

附魔 YAML 的现有 `script`、levelMax 等字段不改。本次不规定附魔获取、等级存储、NBT 格式或界面；这些尚未实现，属于后续独立方案。未来由
Enchantment 提供者把 enchantmentId、level、slot/source 数据作为只读调用视图交给同一 JS 运行时。

**信任与耗时限制：** 复用当前 JavaScript HostAccess 不构成沙箱，Java.type 仍可绕过约定的 facade。因此首版只接受可信服务器脚本，明确禁止同步前置脚本做
IO、sleep、无限循环或直接跨实体写状态。耗时统计/限流不等于硬超时；若需要不可信脚本或可强制打断执行，需另批准 HostAccess
收紧/隔离与预算策略，不能伪称已经解决。

### 7.4 Buff / Runtime 注册

运行时注册必须绑定 **实际被 holder Map 持有的实例**：

```text
真正新增 Buff 实例
  → 保存实例 / 建立绑定
  → 原 onStart
叠层/刷新已有实例
  → 原堆叠/刷新行为
  → 不重复注册、不把被丢弃的新对象当 owner
自然到期 / stop / raw remove
  → 幂等撤销全部 Trigger 绑定、使排队请求失效
  → 按原语义决定是否调用 onEnd
```

自然到期的旧路径是在 onEnd 后删除 Map 项，必须在调用结束回调前撤销或标记 source retiring，避免结束回调又触发已过期
passive。Raw remove 不调用 onEnd 的语义保持不变，清理不能绑在 onEnd 一处。

Buff/临时状态持有一个注册句柄组即可，不新建 BuffTriggerManager。原公开 Buff Map 可被任意直接修改是现有风险；新 API
明确要求通过受支持的添加/移除边界。必要的轻量存活/实例代次校验可兜底跳过失效绑定，但不能声称任意 Map.clear 都已有及时回调。

持久化继续由现有 BuffDataModule 处理。禁止保存 Context/Value/链/句柄；当前属性 Buff 记录无法恢复任意新 Trigger 定义。将来需要“带
Trigger 的持久 Buff”，须另加稳定模板身份与恢复提供者，并审查数据兼容，不能在本任务暗改 Redis/SQL。

### 7.5 装备 / Item / Enchantment 绑定

来源身份建议是：

```text
玩家生命周期 + 自定义 slotId + bindingGeneration + 定义/附魔 id 与版本
```

不能仅用 itemId、ItemStack.equals 或共享配置对象做句柄身份。两件相同物品在两个槽位应各有独立来源；vanilla 展示映射不另绑定。

必须在 `AbstractSlotData.put/take` 的真实边界或等价的统一槽位提交扩展中：

- 旧来源先撤销；新来源在新 itemStack 已确定后绑定，使 onPut 的属性重算可见新被动贡献。
- 原 onPut/onTake、属性/外观刷新和 PlayerEquipEvent 构造器行为保持不变。
- 提交后产生新 equip/unequip；替换可以表现为旧来源移除 + 新来源加入，但只使用一次 operationId。
- 玩家数据恢复也重建来源，标记 RESTORE，默认不触发装备奖励/技能 Action，不能登录一次就白得一次 equip 效果。
- 快速换装、reload 版本替换、异步结果和排队请求均检查 generation，旧来源不能在卸下后再产生新的被动 Action。

首版 equip/unequip 通知面向稳定的 Player/global Profile，新 Item 可接收自身 equip。 **已注销物品自己的 unequip
回调不在首版承诺中**，不能一边要求其失效一边继续跑闭包。若确有需求，再设计只对该次卸下生效的终结快照调用；它不能复活旧被动绑定或排队无限动作。普通卸装备清理已经由句柄
close 完成，不依赖该回调。

### 7.6 Entity、实例迁移与关闭

- 实体生命周期不是实例生命周期。换世界不会自动丢失玩家装备/Buff/Profile。
- `RemoveEntityFromInstanceEvent` 也发生在 setInstance 转移路径，不能收到该事件就永久 close Profile（M03）。
- 真正永久 remove、玩家 disconnect、来源终止、整个 manager shutdown 时清理；复活/暂时 despawn 要按实际生命周期区分。
- 首批 RPGPlayer/AbstractMonsterEntity 的永久移除边界提供确定的 close 点；其他 Java 运行时 owner 由注册者负责句柄关闭。
- death 先通知，再按原实体清理流程关闭；死者的默认 cast_skill 因现有 SkillGroup 的存活检查而失败，不能自动改成忽略冷却/死亡的释放。
- 已接受的 SkillExecution 保留现有取消规则。注销 passive 阻止未来排队 Trigger 请求，不自动强制取消所有已经启动的普通技能；Buff
  自有任务仍遵循其既有停止流程。

## 8. Condition

### 8.1 分离与第一版范围

使用小接口 `ITriggerCondition<C>`；输入是类型化调用视图，输出至少区分成功、失败、执行错误。Java 内建条件、JS 命名条件、YAML
编译结果归同一执行入口。

首版建议支持：

- 简单实体身份/存活、玩家、Monster id、Buff 存在、来源类型/id。
- 血量百分比、伤害数值、skillId/参数值比较，明确各阶段读取 live 还是提交快照。
- `skill_condition` 适配已有 ConditionExpression，必须明确 role 与 SkillMetadata 视图。
- `all/any/not`；List 缺省为 all；空 all 为真、空 any 为假，not 必须恰好一个子节点。

不新增 hasTag/fireTag 或 isBoss 的虚构字段。若要检查“火系技能/Boss”，先确认对应标签/怪物元数据真的存在，否则通过现有
skillId、monsterId 或明确新增的业务字段表达。

### 8.2 复用技能条件而不是错误强转

现有技能条件要求 Entity/Pos + SkillMetadata，不能直接把 TriggerContext 传入。适配器应：

1. 显式选择 subject/actor/related。
2. 在前置、合法线程上用现有 metadata 或本次构建的只读参数视图。
3. 对后置快照条件使用原生 snapshot predicate；不能为了复用 HealthCondition 再偷偷跨线程读取 live Entity。
4. 严格检查每个叶子。当前旧 parser 可能警告并跳过未知项；新 Trigger 配置不能继承这种“漏条件仍注册”的容错。
5. 不改变旧技能条件解析行为；严格模式置于新编译边界。

HealthCondition 现有语义是 0–100 百分比；新 `health_percent` 保持同样量纲。最大生命快照非正或不可用时判条件错误/不满足并记录有限诊断，不产生
NaN 比较。

### 8.3 短路、性能与 JS

- all 遇 false 短路；any 遇 true 短路；not 不把 ERROR 变成 true。
- 条件不产生世界副作用、不启动技能或追加 Action。
- 配置加载时解析树、编译 Placeholder/EvalEx/静态 JS Source，运行期只代入数值。
- 不缓存动态血量/伤害/位置条件的判断结果跨事件使用。
- JS 复杂条件在 owner 串行运行时执行，直接 boolean 返回；默认不提供逐次新建 Context 的复杂条件路径。
- 重 IO 条件需异步业务先行计算成受控快照；不能让同步 Pre 等待 Future，并在行为已提交后声称还能取消它。

## 9. Action

### 9.1 小接口 + 现有领域 API

建议 `ITriggerAction<C>` 具有加载期校验、执行期能力要求和明确结果。工厂按 Action ID 构建，实际效果复用现有
API。结果可以是完成、已投递、无合法目标、领域拒绝、配置失效；“已投递”不是同步执行成功。

| Action ID                       | 复用入口                                                    | 约束 / 首版策略                                                                  |
|---------------------------------|-------------------------------------------------------------|----------------------------------------------------------------------------------|
| `cast_skill`                    | SkillManager 查组 + 完整 SkillMetadata + SkillGroup.execute | 保留技能冷却/魔力/目标条件；继承链；不只调用会丢 Context 的简化 overload         |
| `skill_line`                    | SkillLineParser + 现有机制/SkillExecution                   | 复用既有 DSL/selector/delay/repeat；不是完整命名技能门禁；按编译能力限制所处阶段 |
| `add_attribute_buff`            | BuffManager.addAttributeBuff                                | buffId、tick 时长、属性、层数；不假定命名模板库                                  |
| `stop_buff`                     | stopBuff / stopBuffEffect                                   | 执行原 onEnd 清理，推荐一般移除                                                  |
| `remove_buff`                   | removeBuff / removeBuffEffect                               | 明确是旧 raw remove，不执行 onEnd，但必须注销 Trigger                            |
| `modify_damage`                 | 当前计算 End 编辑端口                                       | 仅 End；有限、非负值；后置不能用                                                 |
| `modify_parameter`              | 本次 Metadata / CombatData 参数编辑端口                     | 不改 SkillGroup 全局定义、不改冷却字段单位、不混用对方上下文                     |
| `modify_attribute`              | IAttribute.add/removeAttribute 的来源贡献                   | 带唯一 sourceKey 与句柄清理；前置属性阶段暂存，不能递归 update                   |
| `set_variable`                  | 本次局部变量或明确的 IMeta 目标                             | 区分 invocation / skill / owner 范围；JSON-like 值；不引入第二套持久化           |
| `deal_damage`                   | 现有 damage 机制、CombatData 流程                           | 首版通过受约束 skill_line；独立原生别名可后续加，不能直接 setHealth              |
| `play_sound` / `spawn_particle` | 现有声音/粒子机制                                           | 首版使用 skill_line；需要时增加轻量别名，不复制效果实现                          |

未知 Action/字段、错误目标角色、缺失 skill/combat ID、非法时长、阶段不兼容必须在加载/绑定期失败；动态目标消失才是运行时正常拒绝。

### 9.2 Context 修改与阶段白名单

- Pre/calculate 阶段的首版 Action 白名单以本次参数/贡献/取消为主，不允许借它同步反伤、释放任意技能或启动长时间脚本工作。
- 后置阶段允许派生技能/Buff/效果，但不能改写已提交的伤害、取消事件或事后修改另一技能的配置。
- 原生 Java Handler 也遵循同一能力契约；核心确需特殊内部入口时显式隔离，不向 YAML/JS 暴露万能 bypass。
- skill_line 不能成为绕过能力检查的漏洞。机制工厂需提供最小能力分类；未知/复杂机制在同步可变阶段默认拒绝，后置沿用正常技能调度。
- 新系统不能在 snapshot 型后置 Context 中开放 CancelEventMechanic 对旧事件的写能力。

能力分类还要包含执行归属：caster、单个 target 或只读快照。 **运行现有 SkillExecution 不会自动修复机制的跨实体访问。** 首版
skill_line 仅开放已验证的机制，目标 Buff/属性等写入须有 target tick 适配；复杂机制尚未验证时拒绝新 Trigger
配置引用，而不是暗中放行。cast_skill 引用的技能组及其子技能/回调也需要相应验证，不能用一层命名技能掩盖未验证的内部机制。该限制针对新
Trigger 来源，不改旧技能配置的既有注册行为；“支持完整技能 DSL”与“全部机制已线程安全”必须分开描述。

旧伤害占位符目前依赖 End event 类型。新后置技能不能为了兼容占位符保留一个可写旧 End；实现时应增加只读快照解析分支或专用
trigger 命名空间，保留旧键的原解析行为，并明确新来源可用的键。PlaceholderManager 的预编译和 overlay 模式可复用，不能假设所有旧
event/aura 占位符在新 Context 中天然可用。

属性前置阶段需要额外明确提交点：modify_attribute 仅收集来源贡献请求，最终取消则不提交这些请求；通过后使用原属性 Add/Remove
API 应用贡献，再进入一次原 data.update/updateVanilla，不从 Handler 内再次调用
updateAttribute。各贡献仍尊重原属性事件的取消，不承诺跨贡献的原子事务。后置属性修改则在 target tick 走正常来源 API，并继承链守卫。

### 9.3 cast_skill 的角色与参数传递

默认 caster 为 subject/owner。目标必须显式选择：self、actor、related、已有 targets 等；缺失不擅自选择最近玩家或伪造 self
作为攻击者。

Action 构造 Metadata 时明确：caster、原技能 trigger 实体映射、targets/poss、originPos、参数复制、必要只读 Trigger 视图、typed
chain 字段。默认单目标 actor 同时成为新技能 trigger 和 targets 成员，但这只是 **Action 的新映射规则**，不改变旧
Projectile/Skill 的原 trigger 保留规则。

JS 调用同一 Action 门面，不直接把 live Entity 交回 executeInline。Action 不绕过领域 API、数据模块或属性来源机制。

### 9.4 顺序、异步与派生行为

Action 列表按配置顺序执行。同一 owner 的无阻塞动作可以当次完成；跨 owner 则投递。

首版明确不支持“跨 owner Action A 完成后，同步再决定 Action B”的通用事务/工作流。遇到跨 owner 投递，其结果是 queued；后续同
owner 动作只按提交请求顺序，不承诺不同实体的实际生效先后。确需完成依赖时，拆成现有技能延时/回调或后续 typed completion 事件。

所有派生领域行为继承 TriggerExecutionContext。Action 不能靠新建 Metadata、延迟一 tick、创建 Buff 或跳到异步线程自动洗掉因果链。

## 10. Trigger 链与递归保护

### 10.1 一个执行上下文，分支不可变、预算共享

用 `TriggerExecutionContext` 表达链，不另外建立两个内容重复的 TriggerChain / ExecutionContext。建议包含：

- root chainId、当前 operationId/dispatchId、父 frame、因果深度。
- 原始行为 origin 与当前 Action origin；注册来源仍在 TriggerSource。
- 只含标识的祖先路径：ownerLifetime、source logical key、handler definitionId、typeId。
- root 共享的线程安全计数/待处理预算，以及有界诊断轨迹。

分支 frame 不可变；多目标/重复机制产生兄弟分支，不把一个可变 currentSource 共享给所有回调。跨 owner 预算需原子预留，不能两个队列各自以为额度足够。

### 10.2 至少四层防护

1. **路径重入禁止**：同一 `(ownerLifetime, sourceLogicalKey, handlerDefinitionId, typeId)` 已在当前祖先路径时，默认跳过该
   Handler。使用 logical key 而非每次新 generation，防止重新生成同名 Buff/装备绕过递归检查。
2. **因果深度上限**：按 Action 派生行为计算，不是 Java 栈深度；纯 post 视图或遍历一个 Handler 数量不能无意义增加深度。
3. **root 总量与排队上限**：覆盖浅层大扇出，不只防深层递归。
4. **owner 每 tick 额度 + Handler 冷却**：限制独立新根、周期源和大量外部事件的累计开销；在执行 Action 前预留，防重入。

只用一个全局 visited Set 会误伤正常 AoE：同一被动对两个独立 sibling 命中应可各执行，只有祖先路径回到同一逻辑 Handler 才算重入。

供审核/压测的起始量级， **不是已存在配置或承诺的生产默认值**：

| 限制                             | 建议评估值 | 作用               |
|----------------------------------|------------|--------------------|
| 最大因果深度                     | 8          | 反伤/技能循环      |
| 单 root 最大 dispatch            | 128        | 跨事件扇出         |
| 单 root 最大 Handler/Action 尝试 | 各 256     | 条件/效果过量      |
| 单 root 待处理 Trigger 请求      | 64         | 延迟/跨 owner 堆积 |
| 单 owner 每 tick 新 Action       | 64         | 多 root 累积       |

超过额度只阻止 **新增通用/已接入链防护的触发扩展**；不回滚原始伤害，不把已经正常启动的普通技能全部取消。默认不向 YAML/JS
暴露无限递归豁免。确需受控重入的 Java 核心场景单独审批更窄额度。

### 10.3 典型反伤链

```text
玩家 A 伤害怪物 B
  → B.damage_taken / Handler thorns，预留冷却、压入逻辑路径
  → B cast_skill 荆棘反击，Metadata 继承该 frame
  → 伤害 A
  → A.damage_taken / Handler reflect，压入分支路径
  → 伤害 B
  → B.thorns 已存在祖先路径 → 跳过
```

若最后一步由 delay、Projectile onHit、Aura tick 或异步完成唤起，仍能看到同一因果祖先；不能因为 ThreadLocal 已清空就创建一个无关新根。

### 10.4 必须打通的传播点

- SkillMetadata 专用字段及复制构造器。
- SkillManager 的全部释放 overload、SkillSlot 与 SkillGroup 入口。
- SkillExecution 中已调度 delay/repeat；新建子执行/取消回调。
- SkillMechanic/RandomSkill、Projectile/Totem/Aura 的 Metadata 复制。
- CombatData 对 SkillExecution/typed cause 的引用；同步 event.call 桥接范围。
- 新 Trigger Action 创建的 Buff/临时来源，异步快照任务和 owner 队列。
- 旧 TriggerSkillData.execute/executeTick 的新 Metadata。

在同一同步调用栈中，可用 ThreadLocal 让未显式带参数的 Java overload 取得当前 cause；进入延时/任务/新对象时必须把 cause
显式捕获到专用字段，不以 ThreadLocal 或 meta key 当唯一方案。

### 10.5 旧技能触发器也需要防护，但不迁移时机

如果只保护新 Triggers，旧 `~onDamage → damage → ~onDamage` 仍可能在 End 阶段递归。因此获批实现时应给每条旧
TriggerSkillData 构造稳定的兼容 source/handler 身份， **在原 Listener 原时机调用链守卫，并继承 cause**。

这不是把旧配置注册成新的 damage_taken；原来的节点过滤、caster/trigger/targets/event、直接机制、interval 都保留。旧 onKill
的过滤差异也不在此顺手修正。不得既运行原 Listener，又把同一条配置注册到第二个新 Listener。

有意无限递归的旧配置会被终止，这是拟议安全约束带来的明确行为变化，必须随设计一起审核；正常无循环旧配置应回归等价。

### 10.6 周期、长期对象和资源回收

- 同一次技能已经调度的 delay/repeat/投射物回调是原链后继，不开新根。
- 服务器周期事件自身可开新根；若周期来源由 Trigger Action 创建，保留其创建的来源/祖先标识，不能把“下一 tick”作为重入豁免。
- 周期对象可以为每个独立 pulse 分配新预算，但保留有界的因果来源路径并受 owner 额度限制；不让整个长期 Buff
  永久耗用一个短链额度，也不丢掉创建它的循环来源。
- 根对象只保留计数和有界标识，不持有所有历史 Entity/Event/Value。挂起请求有硬上限，句柄取消与 owner close 释放引用。
- 第一版不设置会让合法长技能悄悄失效的通用链 TTL；先以有限队列/次数和显式生命周期约束内存。是否要最长异步存活时间，须结合真实技能时长另审。
- Source/owner/generation 失效后尚未执行的 Trigger 请求丢弃并释放预算；不能重新注册新来源后借旧回调继续执行。

## 11. 线程模型与现有风险

### 11.1 以实际 1.21.11 API 为准

依赖源码确认（M04）：

- `.acquirable()` 是该版本推荐入口；旧 getAcquirable 已标 deprecated。
- `sync` 在调用线程取得访问所有权/锁并执行，不等于调度到目标 tick 线程；该接口没有 `.async()`。
- `AcquirableCollection.acquireSync` 按线程分组访问，不是把多个实体的可变状态变成一个全局事务。
- 同 Instance 不代表同 tick thread。项目技能说明中的简化假设不能当作跨实体同步安全证明。

新 Trigger 世界 Action 优先在 subject/目标的 `entity.scheduler().scheduleNextTick` 执行；IO 使用项目现有异步
executor，完成后带快照切回 owner。不能用 `utils.scheduler.SchedulerManager` 的通用线程代替实体 tick。

### 11.2 同步前置与跨 owner 分发

- 技能可变阶段主体是 caster；伤害可变阶段主体是 defender。
- 同步 fire 必须已处在允许操作该主体的 tick 边界。不能异步排队后还返回“本次已取消”。
- 首版不在一个 fire 里同步读取双方 Profile、执行双方脚本/属性更新。攻击者的参数准备通过 caster 侧技能 Pre；攻击者 post 通过
  damage_dealt。
- Defender 的 Start 可以编辑 CombatData 中已经复制的 attacker 属性缓存，但不能借此访问另一个在线 Entity 的 live 状态。
- 全局同步 Java/JS Handler 同样只操作当前 payload/受控端口；要操作其他实体必须派生后置请求。
- 后置通知带冻结载荷投递到相关 owner。消费时再验证生命周期、instance 约束、binding generation、目标有效性。

### 11.3 必须专项批准的战斗入口方案

当前 DamageMechanic 在 caster 机制路径直接读取目标状态并调用 target.damage；尚未看到统一的目标线程封送。仅新增 Trigger
Listener 无法证明该路径安全。

**推荐方案：在 DamageMechanic 单次伤害边界加入最小的安全入口。**

1. 在 caster 侧解析技能参数并冻结攻击者属性/身份/chain；`CombatAttackerSnapshot` 的 entity 引用本身不代表跨线程安全。
2. 同 owner tick 时继续同步；不同 owner 时带请求投递 defender scheduler。
3. 在 defender tick 读取位置/属性并构造 CombatData，进入现有两个 damage override、公式与事件。
4. 后置只读 receipt 再投递攻击者侧；新 Trigger JS 不拿跨 owner live attacker。
5. 外部 Java 直接调用 damage 的契约仍要求合法主体线程；新实现不能通过偷偷阻塞锁住双方来掩盖错误调用。

**兼容成本必须承认：** 不同 owner 的伤害可能晚一个 tick，旧 End/death 与 Skill Post 的相对时间也可能变化；combat 脚本原
live host 参数继续保留时，其任意跨实体操作也不能被此入口自动证明安全。

因此不能在“保持全部既有行为不变”的承诺下悄悄上线该封送。请在审核项 Q2 明确选择：

- 批准上述最小入口，接受跨 owner 时序变化，并约束可信 combat 脚本；这是全量战斗 Trigger 推荐前提。
- 若严格不允许该变化，首批先不启用未经证明安全的战斗可变提供者，将其标为 unavailable 并拒绝相关配置；不能静默漏触发后仍称全量支持。

本稿不借机重构整个技能/战斗线程模型。凡声称“全战斗覆盖”的后续交付，必须提供上述所有权与跨分区验证。

### 11.4 玩家数据恢复边界

`DatabaseManager.loadAllData` 在异步 executor 调用模块 applyData，而 PlayerDataModule.applyData 直接修改
slot、背包、血量、属性（E20）。BuffDataModule 自己回 tick，不能据此推断所有模块都已回 tick。

装备 Trigger 不能在这个异步恢复路径上初始化 live Profile/JS 或执行 onPut 被动：

- 推荐将 PlayerDataModule 的 **应用阶段**封送到 player tick，并让数据加载 future 等待应用完成；SQL/Redis 读取仍异步。
- 或在获批前，装备绑定只在数据实际应用完成后的 owner 阶段静默重建，暂不宣称恢复过程中的属性 Pre/装备通知支持。
- DataLoadCompleteEvent 的调度必须晚于实际应用，不能只排一个任务就提前发布 complete。
- 该线程修复是单独可审核的必要边界，不扩展为数据库框架重构，不改 SQL/Redis 模型。

恢复应用的完成信号不能从目前返回 void 的 applyData 自动推导。需要等待应用的方案须增加兼容的内部 future 适配，并核对已有自行排队的模块；原
public applyData 签名保留，不将“已排队”当作“已完成”。具体扩展范围在 Q7 下审查，不借此升级或另建持久化框架。

### 11.5 JS 与异步工作

前置同步 JS 必须短小、无 IO。耗时动作只能使用快照异步计算，返回结构化请求，再由 owner 校验/应用；不保留 live 前置 Context
让异步函数回头修改已结束行为。

同一 Graal Context 不并发执行（M05）。不同 owner runtime 可并行，共享的只有 Engine/Source；owner 迁移 tick thread
后仍要保证串行使用，不要求永久绑定某个物理线程。关闭发生在不再接受新调用、当前调用已结束之后。

构造尚未进入实例的实体时可以附加纯定义/句柄，但不能据此执行依赖 live 游戏状态的 JS 初始化。进入可用 owner tick 后再激活
runtime。spawn/death 等 Event 的回调位置也要核对，不能把“发生在事件监听器里”当作已经处于 subject tick 的证明；只读通知按第
11.2 节封送。

## 12. 配置关联、初始化、reload 与性能

### 12.1 两阶段配置编译

1. Manager bootstrap 注册内建 key、Condition/Action 工厂与提供者。
2. 业务 IConfig 加载原 YAML，新增 Trigger 部分解析为不可变定义；不当场注册 live 实体 Handler。
3. 加载后关联 skillId、combat ID、支持的 Buff/机制能力、脚本描述符。
4. 任意错误带 file/module/id/field/index/reason 拒绝对应不完整定义；所有必要关联完成后才允许 server.start。
5. 实体/source 创建时绑定模板；释放时关闭句柄。

适合在 `Main` 加很小的 `TriggerManager.init` 与启动前 `finishInitialization/validateBindings` 阶段，而不是为了 skill
引用重排所有已有 Manager。名称可在实现时按实际接口缩减，不能新增一个与 ConfigManager 重复的全量配置中心。

`FileUtils.loadFiles` 只有 basename 信息。实现精确诊断时需小范围增加来源描述或在既有文件扫描工具旁提供保留物理路径的结果，不用脚本另建整套
YAML 加载流程。诊断示例：

```text
monster/默认怪物.yml | monster=默认怪物 | Triggers[0].actions[0].skill
引用了不存在的技能：荆棘反击
```

关闭顺序先停止接受新 Trigger 工作，再按原持久化生命周期完成保存、释放来源与脚本 Context，最后调用 JavaScript.shutdown 关闭共享
Engine。不得让卸绑定后的异步任务重新创建运行时，也不把清理副作用悄悄插入玩家持久化快照中。

### 12.2 reload 的真实承诺

- 第一版 Monster 绑定随实体创建，现有怪物继续使用旧定义；新怪物用 reload 后定义。
- `cast_skill` 按现有 Manager 查当前 ID；reload 移除目标技能时执行应明确拒绝并记录来源，不持有一个假装永远有效的旧技能指针。
- 预编译 skill_line/JS Source 随定义版本保持，与已存在实例的旧绑定一致。
- 不提供“reload 后所有装备/Buff/脚本立即热更新”的假能力。需要时逐 owner tick 关闭旧句柄、换代、重新绑定并验证任务取消策略。
- Trigger 编译器可保证一份定义完整后才返回，但现有 MonsterFileConfig 全表 reload 非原子；未获批改加载器前， **不能承诺整个
  reload 失败会保留旧全表**。
- 通用 JS runtime 结束时关闭 Context；若未来支持 runtime reload，先完整解析/验证新模板，再按 owner 换代，禁止残留旧 Value
  指向已关闭 Context。

### 12.3 性能与日志

- 分桶、预排序、无 Handler 快速返回；只有订阅需要的类型才构建较重快照。
- Condition/Action/Placeholder/静态脚本加载期编译；不每次 fire 解析 YAML、扫描装备、读文件或 eval 初始化。
- 冷却/次数/局部状态在绑定实例，owner tick 写入；跨 owner root 预算使用明确线程安全计数。
- 沿用 MSLogger；递归抑制、失效队列、函数异常采用 source+type 维度限频/聚合，不在粒子循环大量日志。
- 可沿用现有 PerformanceTester/监控方式，记录 fire 数、Handler 尝试、Action 量、队列峰值、抑制原因、JS 耗时；不新增监控框架。
- 首版不按每次触发写数据库/Redis；永久状态按既有 AbstractDataModule 单独设计。

## 13. 获批后实施顺序与验收

### 13.1 建议分期

**P0：审批与前置边界**

- 确认 Q1–Q7，不实施未被批准的兼容性时序变化。
- 确定战斗主体线程入口、玩家数据恢复应用阶段与死亡通知顺序。
- 固化 Context 角色、时间单位、类型别名与 source 身份。

**P1：通用最小核 + Java + Monster 配置**

- 补齐现有 Profile、typed key、Manager、句柄、Context、链守卫。
- 接入 SkillGroup；线程前置条件完成后接入 CombatData 和新提交通知；spawn/death 用唯一适配器。
- 旧 TriggerSkillData 仅增加链继承与守卫，保留旧时机。
- 内建条件、cast_skill / skill_line / add_attribute_buff 等现有 API 适配。
- Monster 可选 Triggers，加载/关联/错误拒绝。

**P2：JS / Runtime / 装备 / 属性扩展**

- owner 持久 Context 与命名函数描述符，不先完成整个附魔系统。
- Buff 全移除路径清理、叠层/刷新验证、临时来源注册。
- 自定义槽位绑定、恢复静默重建、generation 检查。
- 明确来源贡献式属性 Action；需要时加入 attribute_pre_update 的暂存提交。

**P3：按实际需求扩展**

- 统一 health_changed，独立 projectile_hit/attack_prepare，区域/地牢适配。
- 附魔业务前端、带 Trigger 的命名/持久 Buff、受控重入、热重绑定或受限脚本沙箱另审。

每期只改其必要的桥接点；不把现有所有 callback 全部迁移，也不为了通用系统批量改写所有技能配置。

### 13.2 预计受影响位置（仅清单，不是当前补丁）

- `Main`：最小初始化、关联完成与关闭顺序。
- `base/trigger`：复用雏形并增加小契约。
- `SkillMetadata` / `SkillGroup` / 释放入口与子回调：链和唯一阶段点。
- `DamageMechanic` / `CombatData` / 两个 RPG damage override：线程入口、链、提交记录。
- `TriggerSkillData/Listener`：原语义守卫，不注册重复旧触发器。
- `MonsterConfig` / 运行时实体：可选定义、绑定与永久移除。
- `IBuffEffect` / `AbstractBuffEffect`：生命周期撤销，不改变 raw remove 的 onEnd 行为。
- `AbstractSlotData` / 玩家应用阶段：真实槽位绑定与恢复静默处理。
- `IAttribute`：只有获批属性前置扩展时增加暂存贡献入口。
- 配置/脚本公共工具：仅需要的严格校验/来源追踪；禁止无关格式化或全局加载器重写。

### 13.3 验收矩阵

这些是 **未来实现的验收计划**，不是本次已经运行的功能测试。

| 场景                   | 必须验证                                                                           |
|------------------------|------------------------------------------------------------------------------------|
| 无新 Triggers 的旧配置 | 技能资源/冷却/目标、怪物 AI、旧后缀行为等价                                        |
| 技能入口覆盖           | SkillSlot、Manager、嵌套技能、投射物/图腾/Aura 都命中同一 Group 桥接且不双发       |
| Pre/Post               | Pre 取消不扣资源；Post 是已启动而非全效果结束；Post 无取消回滚                     |
| 伤害取消/数值          | Start/End 取消不发新成功后置；End 修改、0、overkill、非有限值有明确语义            |
| 死亡归因               | 同步旧事件时机保留；新通知按提交规则；手动 kill/陈旧 lastDamage 不伪造 killer      |
| 旧 onDamage            | 保留扣血前触发，与新 damage_taken 不混同、不双执行；循环受 guard 约束              |
| AoE / repeat           | sibling 可各触发，祖先重入被拒绝；浅层扇出预算也生效                               |
| 延时与回调             | delay、repeat、Projectile、Totem、Aura、异步完成都保留 cause                       |
| 跨 owner               | 同 Instance 不同分区线程、世界迁移、攻击者/防御者分别投递，不读写外部 live 状态    |
| Buff                   | 新增/叠层/刷新不重复绑定；自然到期/stop/raw remove 都撤销，onEnd 原语义不变        |
| 装备                   | 两件同名物品不同槽位、快速替换、展示映射不重复、Changed old/new 正确               |
| 数据恢复               | SQL 异步、应用 owner tick、完成事件不提前；静默重建不发奖励                        |
| JS                     | Value 不越过 Context 生命周期；同 runtime 无并发；错误隔离；卸来源后旧闭包不执行   |
| 生命周期               | remove/disconnect/shutdown 清理；跨实例移动不误 close；removed owner 不接新 Action |
| 非法配置               | 未知类型/条件/Action、错角色、技能 ID 缺失、单位非法、错误字段有来源并拒绝对象     |
| reload                 | 新实体/旧实体版本边界真实；不承诺原加载器没有的原子回退/全体热绑定                 |
| 高负载                 | fire/JS/队列/递归日志限频；预算抑制不取消原始正常伤害                              |

项目当前未查到已配置的测试框架与常规测试目录，不为本设计新增框架依赖。后续实现采用 IDEA
inspections/build、现有运行验证工具与针对性游戏场景；如新增自动化测试框架，单独申请。

## 14. 人工审核项

| 编号 | 建议决定                                                                                    | 不确认的影响                                             |
|------|---------------------------------------------------------------------------------------------|----------------------------------------------------------|
| Q1 | 扩展当前 TriggerType<T>，旧技能 enum 不改；明确批准雏形泛型收敛到 Context，或保留旧 Consumer API 的显式适配 | 未确认则不改变旧事件泛型/方法；不能默认兼容，更不建立第二套类型/分发器 |
| Q2   | 批准 DamageMechanic 最小目标 tick 入口及跨 owner 时序变化；新脚本只接收受控快照             | 不批准则不能宣称完整、安全的战斗可变 Trigger 覆盖        |
| Q3   | 旧 onDamage 保留 End 时机；旧来源加链防护；新提交通知使用独立缓冲                           | 若要求改旧时机，应另给迁移与怪物行为回归方案             |
| Q4   | 首版 JS 使用命名函数/描述符及 owner 持久 Context；仅可信脚本                                | 任意 closure/untrusted 脚本需额外 runtime/沙箱方案       |
| Q5   | Monster 加可选 Triggers；使用 add_attribute_buff，不假定命名 Buff 库                        | 若必须 `add_buff: enraged`，先单独设计 Buff 模板与持久化 |
| Q6   | 冷却按尝试预留；默认祖先路径禁止重入、共享预算、owner tick 额度                             | 受控重入或特殊冷却语义需逐项说明与压测                   |
| Q7   | 装备恢复静默绑定；应用阶段回 player tick；不首发已注销物品自己的 unequip 回调或自动热重绑定 | 若需要这些能力，补充终结调用/恢复/换代的明确契约         |

**在获得明确确认前，以上均不进入功能实现阶段。若仅确认部分项，只实现获批部分，不把其余兼容成本默认视为已授权。**

## 附录 A. 调查证据与导航

以下均为本次通过 IDEA MCP 检查的当前工作区事实。路径相对项目根；行号用于起点定位，后续源码修改可能使其变化。代码是第一依据，既有设计文档只作补充。外部
API 以项目依赖源码为准，不套用其他版本教程。

| 编号 | 定位                                                                                                                                                                                                                                                                                                                                  | 主要证据                                                                                |
|------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|-----------------------------------------------------------------------------------------|
| E01  | `src/main/java/org/qiuhua/server/Main.java:71`；`build.gradle.kts:19`                                                                                                                                                                                                                                                                 | Manager 顺序、共享 JS 关闭；Minestom/Graal 版本；build 依赖输出到服务器目录的 ShadowJar |
| E02  | `src/main/java/org/qiuhua/server/base/config/ConfigManager.java:1`；`src/main/java/org/qiuhua/server/base/config/ConfigMapper.java:1`                                                                                                                                                                                                 | 配置注册/reload 与字段映射能力                                                          |
| E03  | `src/main/java/org/qiuhua/server/utils/FileUtils.java:22`                                                                                                                                                                                                                                                                             | 运行时根目录、资源保留、YAML basename Map                                               |
| E04  | `src/main/java/org/qiuhua/server/base/trigger/TriggerType.java:3`；`src/main/java/org/qiuhua/server/base/trigger/TriggerProfile.java:1`；`src/main/java/org/qiuhua/server/base/trigger/ITriggerProfile.java:1`                                                                                                                        | 通用雏形；无已接入业务                                                                  |
| E05  | `src/main/java/org/qiuhua/server/module/skill/trigger/listener/TriggerSkillListener.java:31`；`src/main/java/org/qiuhua/server/module/skill/trigger/TriggerSkillData.java:65`；`src/main/java/org/qiuhua/server/base/skill/trigger/ITriggerSkill.java:10`                                                                             | 旧触发监听过滤、直接机制、未接入低血量                                                  |
| E06  | `src/main/java/org/qiuhua/server/module/skill/skills/SkillMetadata.java:23`；`src/main/java/org/qiuhua/server/module/skill/skills/SkillExecution.java:15`                                                                                                                                                                             | 实际上下文、meta 共享、任务/取消生命周期                                                |
| E07  | `src/main/java/org/qiuhua/server/module/skill/skills/SkillGroup.java:151`；`src/main/java/org/qiuhua/server/module/skill/SkillManager.java:35`；`src/main/java/org/qiuhua/server/module/skill/event/CastSkillEvent.java:1`                                                                                                            | 释放时序；IDEA Group/Manager 调用层级                                                   |
| E08  | `src/main/java/org/qiuhua/server/module/skill/mechanics/entity/DamageMechanic.java:83`；`src/main/java/org/qiuhua/server/module/combat/CombatData.java:88`；`src/main/java/org/qiuhua/server/module/combat/CombatAttackerSnapshot.java:1`                                                                                             | 本次伤害构造、属性快照、公式入口                                                        |
| E09  | `src/main/java/org/qiuhua/server/module/player/RPGPlayer.java:597`；`src/main/java/org/qiuhua/server/base/entity/monster/AbstractMonsterEntity.java:175`；`src/main/java/org/qiuhua/server/module/combat/event/CombatDamageCalculateEvent.java:47`                                                                                    | 自定义 damage、最终 End.damage、提交与归因风险                                          |
| E10  | `src/main/java/org/qiuhua/server/base/buff/IBuffEffect.java:16`；`src/main/java/org/qiuhua/server/base/buff/AbstractBuffEffect.java:1`；`src/main/java/org/qiuhua/server/module/buff/BuffManager.java:1`；`src/main/java/org/qiuhua/server/module/buff/database/BuffDataModule.java:1`                                                | 新增/叠层/终止/到期、持久化范围                                                         |
| E11  | `src/main/java/org/qiuhua/server/base/attribute/IAttribute.java:42`；`src/main/java/org/qiuhua/server/module/attribute/EntityAttributesData.java:1`；`src/main/java/org/qiuhua/server/module/player/RPGPlayer.java:515`                                                                                                               | 来源贡献、前置事件、装备属性重算                                                        |
| E12  | `src/main/java/org/qiuhua/server/module/monster/config/MonsterConfig.java:177`；`src/main/java/org/qiuhua/server/base/entity/monster/AbstractMonsterEntity.java:118`；`src/main/resources/monster/默认怪物.yml:34`                                                                                                                    | 旧 Skills 后缀、实体构造、原 YAML 风格                                                  |
| E13  | `src/main/java/org/qiuhua/server/module/player/RPGPlayer.java:243`；`src/main/java/org/qiuhua/server/base/player/slot/AbstractSlotData.java:45`；`src/main/java/org/qiuhua/server/module/player/event/PlayerEquipEvent.java:1`                                                                                                        | 真实 Slot 变更与 Changed.item 是旧物品                                                  |
| E14  | `src/main/java/org/qiuhua/server/module/player/database/PlayerDataModule.java:169`                                                                                                                                                                                                                                                    | 恢复直接调用 slot.put，并修改玩家状态                                                   |
| E15  | `src/main/java/org/qiuhua/server/module/itemlib/ItemData.java:1`；`src/main/java/org/qiuhua/server/module/itemlib/ItemDefinition.java:1`                                                                                                                                                                                              | 物品身份、定义版本与不存在统一物品 UUID                                                 |
| E16  | `src/main/java/org/qiuhua/server/utils/script/JavaScript.java:47`；`src/main/java/org/qiuhua/server/utils/script/JavaScript.java:164`；`src/main/java/org/qiuhua/server/utils/script/JavaScript.java:222`                                                                                                                             | Context 生命周期、parse、HostAccess、共享 Engine                                        |
| E17  | `src/main/java/org/qiuhua/server/module/dungeon/script/DungeonScriptLoader.java:1`；`src/main/java/org/qiuhua/server/module/dungeon/script/DungeonScriptRuntime.java:1`                                                                                                                                                               | Source/函数描述符与运行时 Context 模式                                                  |
| E18  | `src/main/java/org/qiuhua/server/module/world/region/RegionTriggerRouter.java:1`；`src/main/java/org/qiuhua/server/module/world/region/RegionData.java:1`；`src/main/java/org/qiuhua/server/module/world/instance/DungeonWorldInstance.java:1`                                                                                        | 空间触发与地牢业务边界；另检索 Quest/Conversation/Furniture 等脚本调用方                |
| E19  | `src/main/java/org/qiuhua/server/base/listener/EventListenerRegistry.java:68`                                                                                                                                                                                                                                                         | addChild 返回值导致节点优先级未按意图赋值                                               |
| E20  | `src/main/java/org/qiuhua/server/module/database/DatabaseManager.java:175`；`src/main/java/org/qiuhua/server/module/database/listener/DataBaseListener.java:43`                                                                                                                                                                       | 异步 applyData、owner complete 调度                                                     |
| E21  | `src/main/java/org/qiuhua/server/module/skill/config/ConditionExpression.java:13`；`src/main/java/org/qiuhua/server/module/skill/config/ConditionExpressionParser.java:13`；`src/main/java/org/qiuhua/server/module/skill/config/SkillLineParser.java:1`；`src/main/java/org/qiuhua/server/base/skill/AbstractSkillMechanic.java:175` | 条件 AST/短路、机制解析、既有调度                                                       |
| E22  | `src/main/java/org/qiuhua/server/module/enchantment/EnchantmentManager.java:1`；`src/main/resources/enchantment/enchantments.yml:1`；`src/main/resources/enchantment/script/示例附魔脚本.js:1`                                                                                                                                        | 附魔未实现与资源雏形                                                                    |
| E23  | `docs/skill/技能框架使用说明.md:72`；`docs/item/物品更新通知设计.md:1`                                                                                                                                                                                                                                                                | 现有说明/设计仅补充，不能据其推断未实现能力                                             |

补充 E24（收尾快照）：`src/main/java/org/qiuhua/server/base/trigger/TriggerType.java:15` 为泛型 class，`src/main/java/org/qiuhua/server/base/trigger/TriggerProfile.java:10` 为技能 Pre 通道；IDEA incoming calls 未发现 trigger(T) 的业务调用方。临时空 ITriggerContext 曾出现后又被移除。本次没有创建、修改或删除这些 Java 文件；第 1.2/3 节已按收尾快照更新。

依赖源码定位（IDEA 可读取 source jar，无须更换依赖）：

| 编号 | 依赖与符号                                                                                 | 校验事实                                                            |
|------|--------------------------------------------------------------------------------------------|---------------------------------------------------------------------|
| M01  | Minestom 1.21.11 `LivingEntity.setHealth` / `kill`                                         | setHealth 进入 kill；内部同步发 EntityDeathEvent；health 可暂为负值 |
| M02  | Minestom 1.21.11 `EventNode.addChild` / `EventNodeImpl`                                    | addChild 返回 parent；子节点排序依据节点实际 priority               |
| M03  | Minestom 1.21.11 `Entity.removeFromInstance` / `setInstance` / `remove(boolean)`           | 从实例移除既包含永久移除，也包含迁移；despawn 不必等于死亡          |
| M04  | Minestom 1.21.11 `Acquirable` / `AcquirableImpl.sync` / `AcquirableCollection.acquireSync` | sync 取锁非自动切 tick；无 async 方法；访问所有权与线程分组         |
| M05  | Graal 25.1.3 `org.graalvm.polyglot.Context` 文档与项目 JavaScript                          | Context 不并发使用；Value 生命周期受 Context 限制                   |

调查使用 IDEA 的目录/文件搜索、符号导航、依赖源码读取与调用层级工具；未通过外部 Shell 读写项目文件。本文是审核输入，不是实施授权或现有行为保证。
