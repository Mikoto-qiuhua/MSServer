# EvalEx 计算统一迁移至占位符模块方案

本文评估“将所有直接调用 `EvalExUtil` 的计算改为占位符模块处理，并把 `EvalExUtil.evalEvalEx` 改为返回 `EvaluationValue`”的可行性与改造流程。

本轮采用最终确认的方案：**彻底移除 `EvalExContext`、按需新增占位符、同步修改公共方法签名**。结论基于当前仓库源码核对，不包含实际代码修改。

## 1. 结论摘要

**整体可行，且可以彻底移除 `EvalExContext`。** 但这不是机械替换，需要同时完成三件事：

1. **删除 `EvalExContext`**：调用链改为显式的 `Entity caster + Map<String, Object> variables`，不再保留任何上下文对象替代类。
2. **新增占位符**：`<caster.dungeon.depth>`、`<caster.dungeon.party-size>`、`<target.dungeon.depth>`、`<target.dungeon.party-size>`；无可用实体世界或实体尚未挂载的上下文（地牢生成组、怪物属性初始化、异步结算）保留 `<dungeon.depth>`、`<dungeon.party-size>`，从 `variables["dungeon"]` 读取。幸运值不新增占位符，直接使用属性 `<caster.attribute.寻魔率>`；其余能力复用现有 `<caster.level>`、`<caster.attribute.*>`、`<skill.var.aura-stacks>`。
3. **修改公共签名**：`AbstractLoot`、`LootTable`、`AttributeManager`、`AttributeConfig`、`DungeonSpawnGroup`、`DungeonDepthInfoTemplate` 中所有 `EvalExContext` 参数统一替换为 `Map<String, Object> variables`，需要实体的方法额外增加 `Entity caster`。

实施原则：

- 由实体能推导的数据（等级、属性、幸运值、所在地牢的世界和队伍）一律走 `<caster.*>` / `<target.*>`，不再写入变量表；
- 变量表只保留无法从实体推导的数据：`aura`、业务 `data`、itemlib 的 `level`；只有没有实体的地牢生成组才写入 `dungeon`；
- 本次改动不要求兼容旧配置，公式统一改写为占位符语法，不保留旧变量名分支；
- 不新增 `EvalExContext` 的替代类，也不新增通用求值入口，继续复用 `PlaceholderDouble` / `PlaceholderInt`。

## 2. 现状盘点

### 2.1 直接调用 `EvalExUtil` 的位置

| 序号 | 文件与方法 | 公式来源 | 运行上下文 | 失败时现状 | 典型场景 |
|---|---|---|---|---|---|
| 1 | [AbstractLoot.java](../src/main/java/org/qiuhua/server/base/loot/AbstractLoot.java#L106-L108) `getWeight` | 配置 `weight` | `EvalExContext` | `0.0`，随后权重过滤丢弃 | 战利品权重 |
| 2 | [LootTable.java](../src/main/java/org/qiuhua/server/base/loot/LootTable.java#L217-L219) `getLootResult` | 配置 `amount` | `EvalExContext` | `0.0`，直接返回空结果 | 抽取次数 |
| 3 | [ExpLoot.java](../src/main/java/org/qiuhua/server/base/loot/loots/ExpLoot.java#L36) `result` | 继承的 `amount` | `EvalExContext` | `0` 经验 | 经验数量 |
| 4 | [ItemLoot.java](../src/main/java/org/qiuhua/server/base/loot/loots/ItemLoot.java#L54) `result` | 继承的 `amount` | `EvalExContext` | `0` 物品 | 物品数量 |
| 5 | [ItemLoot.java](../src/main/java/org/qiuhua/server/base/loot/loots/ItemLoot.java#L77) `createVariables` | 配置 `level` | `EvalExContext` | `0` 等级 | 物品生成等级 |
| 6 | [AttributeConfig.java](../src/main/java/org/qiuhua/server/module/attribute/config/AttributeConfig.java#L72-L74) `total` | `attribute/config.yml` 的 `value` | 仅属性变量 | `0.0` | 原版属性覆盖 |
| 7 | [AttributeManager.java](../src/main/java/org/qiuhua/server/module/attribute/AttributeManager.java#L130-L141) `getAttributeNBTData` | 属性字符串中的 `{...}` | `EvalExContext` | `0.0`，生成 0 值属性 | 装备/自身属性 |
| 8 | [CalculationNodeParser.java](../src/main/java/org/qiuhua/server/module/itemlib/node/parser/CalculationNodeParser.java#L40) `parse` | 物品 `calculation` 节点 | `NodeResolutionContext.variables`（String） | `0.0`，**当前会被当成合法结果** | 物品公式节点 |
| 9 | [DungeonSpawnGroup.java](../src/main/java/org/qiuhua/server/module/dungeon/template/DungeonSpawnGroup.java#L86) `random` | 生成组 `amount` | `EvalExContext` | `0` 怪物 | 地牢刷怪总量 |
| 10 | [DungeonSpawnGroup.java](../src/main/java/org/qiuhua/server/module/dungeon/template/DungeonSpawnGroup.java#L234-L244) `Entry` | `weight` / `level` / `score` | `EvalExContext` | `0` | 地牢怪物权重/等级/积分 |

### 2.2 `EvalExContext` 的 12 处构造点

删除类之前必须先替换这些构造点。它们决定了迁移后每个调用点需要传入哪些 `variables`：

| 位置 | 当前构造 | 当前提供的数据 | 迁移后数据来源 |
|---|---|---|---|
| [LootTable.java](../src/main/java/org/qiuhua/server/base/loot/LootTable.java#L238-L240) `distribute(RPGPlayer, ...)` | `data` + `addEntity` + `addInstance` + `addAttributes` | 业务数据、等级、属性、地牢深度/人数 | `variables = new HashMap<>(data)`；地牢深度从 `caster.getInstance()` 读取，队伍人数从 `caster` 自身 `PartyData` 读取 |
| [LootTable.java](../src/main/java/org/qiuhua/server/base/loot/LootTable.java#L277-L279) `distribute(Instance, ...)` | 同上 | 同上 | 同上；玩家来自该实例，`caster.getInstance()` 可取得地牢深度 |
| [AbstractMonsterEntity.java](../src/main/java/org/qiuhua/server/base/entity/monster/AbstractMonsterEntity.java#L155-L156) 属性初始化 | `addEntity` + `addInstance` | 怪物等级、地牢深度 | `caster = this`；`variables` 写入 `dungeon`（此时尚未 `super.setInstance` 挂载，`getInstance()` 不可用） |
| [IAttribute.java](../src/main/java/org/qiuhua/server/base/attribute/IAttribute.java#L133) `updateVanilla` | `addAttributes` | 自定义属性快照 | `caster = getEntity()`；`variables` 为空 |
| [AttributeBuffEffect.java](../src/main/java/org/qiuhua/server/module/buff/AttributeBuffEffect.java#L61-L64) `onStart` | `addBuffEffect` + `addEntity` + `addAttributes` | buff 层数、实体等级/属性 | `caster = source`；`variables = Map.of("aura", this)` |
| [AttributeBuffEffect.java](../src/main/java/org/qiuhua/server/module/buff/AttributeBuffEffect.java#L91-L94) `onStacksChanged` | 同上 | 同上 | 同上 |
| [ItemAttributeRenderer.java](../src/main/java/org/qiuhua/server/module/itemlib/render/ItemAttributeRenderer.java#L134-L139) 属性解析 | `addEntity` + `addAttributes` + `putAll` | 玩家等级/属性、itemlib 变量 | `caster = context.getPlayer()`；`variables = createVariables(context)` |
| [RPGPlayer.java](../src/main/java/org/qiuhua/server/module/player/RPGPlayer.java#L536-L547) `updateAttribute` | `addEntity` + `addAttributes` | 玩家等级/属性 | `caster = this`；`variables` 为空 |
| [DungeonWorldInstance.java](../src/main/java/org/qiuhua/server/module/world/instance/DungeonWorldInstance.java#L184-L185) `triggerSpawnGroup(id, pos)` | `addInstance` | 地牢深度/人数 | `variables = Map.of("dungeon", this)` |
| [DungeonWorldInstance.java](../src/main/java/org/qiuhua/server/module/world/instance/DungeonWorldInstance.java#L196-L197) `triggerSpawnGroup(id)` | `addInstance` | 同上 | 同上 |
| [DungeonWorldInstance.java](../src/main/java/org/qiuhua/server/module/world/instance/DungeonWorldInstance.java#L212-L215) `startPreparing` | `addInstance` | 同上 | 同上 |
| [DungeonSettlement.java](../src/main/java/org/qiuhua/server/module/dungeon/DungeonSettlement.java#L46-L49) 通关奖励 | `addInstance` + `addEntity` + `addAttributes` | 地牢深度/人数、玩家等级/属性 | `caster = rpgPlayer`；异步结算继续写入 `variables["dungeon"]`，公式使用 `<dungeon.*>` |

### 2.3 两条链路的行为差异

| 维度 | 直接 EvalEx | 占位符链路 | 迁移影响 |
|---|---|---|---|
| 表达式配置 | `EvalExUtil.CONFIGURATION`（默认配置） | `ExpressionConfiguration.defaultConfiguration()` | 两处都使用默认配置；随机数统一走 `<random.*>` 占位符 |
| 表达式缓存 | `ConcurrentHashMap<formula, Expression>` | 每次新建 | 无占位符公式继续走缓存；动态文本不进入缓存 |
| 文本预处理 | 无，直接把变量表交给 EvalEx | 先替换 `<...>`，再计算 `{...}` | 公式中的 `<`/`>` 比较会被占位符扫描器误判 |
| 变量过滤 | `filterUsedValues` | `PlaceholderParser` 也使用该方法 | 链路一致，可复用 |
| 空公式 | 返回 `0.0` | `PlaceholderDouble` 会在创建阶段抛异常（`of(null)`） | 需要修复 `of(null)` |
| 求值失败 | 记录错误并返回 `0.0` | 返回各自默认值 | 需逐处确认默认值，不能一律用 0 |
| 结果类型 | `double` | `Double` / `Integer` / `String` | 改为 `EvaluationValue` 后可保留非数值结果信息 |
| 未解析占位符 | 不适用 | 保留原文；数值封装检测到 `<`/`>` 后回退默认值 | 公式含比较运算时会被拒绝 |

## 3. 目标架构

### 3.1 不再有上下文对象

删除 `EvalExContext` 后，调用链上只保留两个显式参数：

```text
业务调用
  ├── caster: Entity（已有参数：RPGPlayer / LivingEntity / this）
  └── variables: Map<String, Object>（只保留无法从实体推导的数据）
        │
        ▼
PlaceholderManager.parse / PlaceholderDouble
  ├── <caster.*> / <target.*>        从 caster / target 读取
  ├── <caster.dungeon.depth> / <target.dungeon.depth>
  │                                   从 caster/target 的 getInstance() 读取地牢深度
  ├── <caster.dungeon.party-size> / <target.dungeon.party-size>
  │                                   从 caster/target 实体自身的 PartyData 读取队伍人数
  ├── <dungeon.*>                    无实体或实体尚未挂载时从 variables["dungeon"] 读取
  ├── <skill.var.*>                  从 variables 读取
  └── {a + b} 裸变量公式             从 variables 读取
        │
        ▼
EvalExUtil.evalEvalEx / new Expression(..., EvalExUtil.CONFIGURATION)
```

原则：

- 不再新增 `EvalExContext` 的替代类；需要实体就传 `caster`，需要额外数据就传 `variables`；
- 由实体能推导的数据不再写入变量表：等级、属性、幸运值走 `<caster.*>`，地牢深度走 `<caster.dungeon.depth>`，队伍人数直接走 `<caster.dungeon.party-size>`；
- 只有没有实体或实体尚未挂载的上下文（地牢生成组、怪物属性初始化、异步结算）才通过 `variables["dungeon"]` 使用 `<dungeon.*>`；
- 所有表达式统一使用 `EvalExUtil.CONFIGURATION`，保证两处使用同一套默认表达式规则；随机数统一走 `<random.*>` 占位符。

### 3.2 `variables` 约定

| 键 | 值类型 | 写入位置 | 对应占位符/用法 |
|---|---|---|---|
| `dungeon` | `Instance`（实际为 `DungeonWorldInstance`） | 地牢生成组、怪物属性初始化、异步结算等无可用实体世界的上下文 | `<dungeon.depth>`、`<dungeon.party-size>` |
| `aura` | `AbstractBuffEffect` | `AttributeBuffEffect` | `<skill.var.aura-stacks>` |
| 业务 `data` 中的键 | 任意 | 战利品、物品生成 | 继续作为 EvalEx 裸变量或 `<key>` 回退 |
| `level` | 数值 | `ItemLoot.createVariables` | itemlib 节点变量，不改成占位符 |

有实体的上下文不需要写入 `dungeon`：地牢深度通过 `caster.getInstance()` / `target.getInstance()` 取得 `DungeonWorldInstance` 后读取；队伍人数直接通过 `caster` / `target` 自身的 `PartyData` 读取。

## 4. 变量与占位符映射

旧公式中的裸变量统一改写为占位符：

| 旧变量 | 新写法 | 说明 |
|---|---|---|
| `player_level` | `<caster.level>` | `RPGPlayer` 与非玩家实体都支持 |
| `monster_level` | `<caster.level>` | `AbstractMonsterEntity` 也实现等级读取 |
| `player_luck` | `<caster.attribute.寻魔率>` | 复用属性占位符，不新增幸运值占位符 |
| `attribute_xxx` | `<caster.attribute.xxx>` | 复用现有动态前缀，要求 `caster instanceof IAttribute` |
| `dungeon_depth` | `<caster.dungeon.depth>` | **新增**，从施法者所在世界读取；无实体时用 `<dungeon.depth>` |
| `party_size` | `<caster.dungeon.party-size>` | **新增**，直接从施法者自身的 `PartyData` 读取；无实体时用 `<dungeon.party-size>` |
| `buff_stacks` | `<skill.var.aura-stacks>` | 复用现有光环占位符，`variables` 需包含 `aura` |
| 业务 `data` 键 | 保持变量名 | 条件脚本、物品生成仍使用变量表 |

说明：

- 有实体参与时，地牢深度使用 `<caster.dungeon.depth>`；队伍人数使用 `<caster.dungeon.party-size>`，直接从实体自身的 `PartyData` 读取，与实体当前所在世界无关。
- 需要读取目标所在地牢深度/队伍人数时使用 `<target.dungeon.depth>` / `<target.dungeon.party-size>`。
- 地牢生成组没有实体，继续使用 `<dungeon.depth>` / `<dungeon.party-size>`，并由 `DungeonWorldInstance` 把自身写入 `variables["dungeon"]`。
- 怪物属性初始化发生在挂载之前，地牢深度同样使用 `<dungeon.depth>`；队伍人数对怪物无意义，不适用。
- `PlaceholderParser` 已有“变量键回退”逻辑：未注册的 `<key>` 会尝试从 `variables` 中取值。因此旧变量名可以通过 `<player_level>` 这种写法继续工作，但新配置应优先使用第 4 节列出的语义化占位符。
- `world_luck` 在 [示例主题.yml](../src/main/resources/dungeon/theme/示例主题.yml#L48) 中出现，但仓库内没有任何写入点，属于无效变量。本次迁移直接移除。

## 5. 新增占位符

### 5.1 不新增幸运值占位符

原计划新增的 `caster.luck` 不再实现。幸运值统一通过属性占位符获取：

```yaml
weight: "25 + <caster.attribute.寻魔率>"
```

说明：

- `寻魔率` 是 [attributes.yml](../src/main/resources/attribute/attributes.yml#L129-L135) 中注册的属性 key；
- `<caster.attribute.*>` 已存在，要求 `caster instanceof IAttribute`，`RPGPlayer` / `AbstractMonsterEntity` 都满足；
- 不再读取原版 `Attribute.LUCK`，避免同一语义出现两套来源。

### 5.2 `caster.dungeon.*` / `target.dungeon.*` / `dungeon.*`

新增 `createDungeonPlaceholder()`，并在 `init()` 中调用。地牢深度从实体当前所在世界读取，队伍人数直接从实体自身的 `PartyData` 读取；没有实体或实体尚未挂载时从 `variables["dungeon"]` 读取：

```java
private static void createDungeonPlaceholder() {
    // 地牢深度：从施法者/目标当前所在世界读取
    registerExact("caster.dungeon.depth",
            (caster, target, variables, placeholder) -> resolveDungeonDepth(caster));
    registerExact("target.dungeon.depth",
            (caster, target, variables, placeholder) -> resolveDungeonDepth(target));

    // 队伍人数：直接从实体自身的 PartyData 读取，不依赖实体所在世界
    registerExact("caster.dungeon.party-size",
            (caster, target, variables, placeholder) -> resolvePartySize(caster));
    registerExact("target.dungeon.party-size",
            (caster, target, variables, placeholder) -> resolvePartySize(target));

    // 无实体或实体尚未挂载的上下文（地牢生成组、怪物属性初始化、异步结算）从 variables["dungeon"] 读取
    registerExact("dungeon.depth",
            (caster, target, variables, placeholder) -> resolveDungeonDepthFromVariables(variables));
    registerExact("dungeon.party-size",
            (caster, target, variables, placeholder) -> resolveDungeonPartySizeFromVariables(variables));
}

/**
 * 从实体当前所在世界读取地牢深度。
 */
private static PlaceholderResult resolveDungeonDepth(@Nullable Entity entity) {
    if (entity != null && entity.getInstance() instanceof DungeonWorldInstance dungeon) {
        return PlaceholderResult.resolved(String.valueOf(dungeon.getDepth()));
    }
    return PlaceholderResult.unresolved();
}

/**
 * 直接从实体自身的 PartyData 读取队伍人数；无队伍时按单人 1 处理。
 */
private static PlaceholderResult resolvePartySize(@Nullable Entity entity) {
    if (entity instanceof RPGPlayer player) {
        PartyData party = player.getPartyData();
        return PlaceholderResult.resolved(String.valueOf(party == null ? 1 : party.getSize()));
    }
    return PlaceholderResult.unresolved();
}

private static PlaceholderResult resolveDungeonDepthFromVariables(Map<String, Object> variables) {
    if (variables.get("dungeon") instanceof DungeonWorldInstance dungeon) {
        return PlaceholderResult.resolved(String.valueOf(dungeon.getDepth()));
    }
    return PlaceholderResult.unresolved();
}

private static PlaceholderResult resolveDungeonPartySizeFromVariables(Map<String, Object> variables) {
    if (variables.get("dungeon") instanceof DungeonWorldInstance dungeon
            && dungeon.getPartyData() != null) {
        return PlaceholderResult.resolved(String.valueOf(dungeon.getPartyData().getSize()));
    }
    return PlaceholderResult.unresolved();
}
```

要点：

- `caster.dungeon.depth` / `target.dungeon.depth` 从实体当前所在世界读取，`getInstance()` 为空或不是 `DungeonWorldInstance` 时返回 `unresolved`；
- `caster.dungeon.party-size` / `target.dungeon.party-size` 直接读取 `RPGPlayer.getPartyData()`，不经过实体所在世界；无队伍时按 `1` 处理，非玩家实体返回 `unresolved`；
- `dungeon.depth` / `dungeon.party-size` 只服务地牢生成组、怪物属性初始化和异步结算这类没有可用实体世界的场景。

需要在 [PlaceholderManager.java](../src/main/java/org/qiuhua/server/module/placeholder/PlaceholderManager.java) 中新增 `DungeonWorldInstance` 和 `PartyData` 的 import。这与原 `EvalExContext.addInstance` 的依赖方向一致，只是把依赖从 `utils` 移到占位符模块。

### 5.3 不新增的部分

| 能力 | 复用方式 |
|---|---|
| 施法者/目标等级 | 现有 `<caster.level>`、`<target.level>` |
| 自定义属性 | 现有 `<caster.attribute.*>`、`<target.attribute.*>` |
| 幸运值 | 现有属性占位符 `<caster.attribute.寻魔率>` |
| buff 层数 | 现有 `<skill.var.aura-stacks>`，`variables` 放入 `aura` |
| 随机数 | 现有 `<random.*>`、`<random.float.*>` |
| 业务变量 | 现有变量键回退 `<key>` 或 `{key + 1}` |

## 6. 签名改造清单

替换规则是：**`EvalExContext` 参数 1:1 替换为 `Map<String, Object> variables`；需要实体参与占位符解析的方法额外增加 `Entity caster`；原有 `data` 参数保留。**

| 文件/方法 | 改造前 | 改造后 |
|---|---|---|
| `AbstractLoot.result` | `(RPGPlayer, EvalExContext, Map)` | `(RPGPlayer, Map<String,Object> variables, Map<String,Object> data)` |
| `AbstractLoot.getWeight` | `(EvalExContext)` | `(RPGPlayer rpgPlayer, Map<String,Object> variables)` |
| `LootTable.getLootResult`（静态） | `(RPGPlayer, List, int, boolean, EvalExContext, Map)` | `(RPGPlayer, List, int, boolean, Map<String,Object> variables, Map<String,Object> data)` |
| `LootTable.getLootResult`（实例） | `(RPGPlayer, EvalExContext, Map)` | `(RPGPlayer, Map<String,Object> variables, Map<String,Object> data)` |
| `LootTable.createDistribution` | `(List, EvalExContext)` | `(List, RPGPlayer, Map<String,Object>)` |
| `LootTable.calculateWeights` | `(List, EvalExContext)` | `(List, RPGPlayer, Map<String,Object>)` |
| `ExpLoot.result` | `(RPGPlayer, EvalExContext, Map)` | `(RPGPlayer, Map<String,Object>, Map<String,Object>)` |
| `ItemLoot.result` | `(RPGPlayer, EvalExContext, Map)` | `(RPGPlayer, Map<String,Object>, Map<String,Object>)` |
| `ItemLoot.createVariables` | `(EvalExContext, Map)` | `(RPGPlayer, Map<String,Object>, Map<String,Object>)` |
| `AttributeConfig.VanillaAttributeConfig.total` | `(EvalExContext)` | `(Entity caster, Map<String,Object> variables)` |
| `AttributeManager.getAttributeNBTData` | `(String, EvalExContext)` | `(String, Entity caster, Map<String,Object> variables)` |
| `AttributeManager.getStringAttributeGroup` | `(List, EvalExContext)` | `(List, Entity caster, Map<String,Object> variables)` |
| `AttributeManager.getListAttributeNBTData` | `(List, EvalExContext)` | `(List, Entity caster, Map<String,Object> variables)` |
| `DungeonSpawnGroup.random` | `(EvalExContext)` | `(Map<String,Object> variables)` |
| `DungeonSpawnGroup.spawn`（带位置） | `(EvalExContext, Instance, Pos)` | `(Instance, Pos, Map<String,Object> variables)` |
| `DungeonSpawnGroup.spawn`（默认位置） | `(EvalExContext, Instance)` | `(Instance, Map<String,Object> variables)` |
| `DungeonSpawnGroup.Entry.getWeight/getLevel/getScore/getMonsterEntity` | `(EvalExContext)` | `(Map<String,Object> variables)` |
| `DungeonDepthInfoTemplate.getCompletionReward` | `(RPGPlayer, EvalExContext, Map)` | `(RPGPlayer, Map<String,Object> variables, Map<String,Object> data)` |

`CalculationNodeParser` 不涉及 `EvalExContext`，签名不变，只替换内部求值方式。

## 7. 逐文件修改方案

### 7.1 `EvalExUtil`

只改返回值和失败语义，不新增 `EvalExContext` 重载：

```java
/**
 * 计算表达式并返回原始求值结果。
 * 公式为空、变量缺失或求值失败时返回 EvaluationValue.NULL_VALUE。
 */
public static EvaluationValue evalEvalEx(String formula, Map<String, Object> variables) {
    if (formula == null || formula.isEmpty()) {
        return EvaluationValue.NULL_VALUE;
    }
    Expression expr = expressionCache.computeIfAbsent(
            formula, f -> new Expression(f, CONFIGURATION));
    try {
        Map<String, Object> values = filterUsedValues(expr, variables);
        if (values.containsValue(null)) {
            return EvaluationValue.NULL_VALUE;
        }
        return expr.copy().withValues(values).evaluate();
    } catch (EvaluationException | ParseException | RuntimeException e) {
        MSLogger.error("计算错误 {}: {}", e, formula);
        return EvaluationValue.NULL_VALUE;
    }
}
```

要点：

1. 删除 `evalEvalEx(String, EvalExContext)` 重载；
2. 表达式缓存保持现状，只服务无占位符的原始公式；
3. `EvaluationValue.NULL_VALUE` 与 `isNumberValue()` 的具体 API 以当前 `EvalEx 3.6.0` 为准，落地时用 IDE 校验一次；
4. 不提供 `double` 兼容重载。

### 7.2 `PlaceholderParser` / `PlaceholderDouble`

`PlaceholderParser.evaluateExpression` 只把 `new Expression(formula)` 改为 `new Expression(formula, EvalExUtil.CONFIGURATION)`，其余不变。

`PlaceholderDouble` 调整为：

```java
public static PlaceholderDouble of(String raw, double defaultValue) {
    if (raw == null || raw.isBlank()) {
        return new PlaceholderDouble("", defaultValue, null);
    }
    try {
        return new PlaceholderDouble(raw, defaultValue, Double.parseDouble(raw));
    } catch (NumberFormatException e) {
        return new PlaceholderDouble(raw, defaultValue, null);
    }
}

@Override
public Double get(@Nullable Entity caster, @Nullable Entity target, Map<String, Object> variables) {
    if (staticValue != null) {
        return staticValue;
    }
    Map<String, Object> values = variables == null ? Collections.emptyMap() : variables;
    try {
        // 无占位符、无花括号的原始公式沿用 EvalExUtil 的表达式缓存
        if (raw.indexOf('<') < 0 && raw.indexOf('{') < 0) {
            EvaluationValue value = EvalExUtil.evalEvalEx(raw, values);
            return value.isNumberValue() ? value.getNumberValue().doubleValue() : defaultValue;
        }
        // 含占位符或花括号时先做文本解析，再直接求值，不进入缓存
        String expression = PlaceholderManager.parse(caster, target, values, raw);
        if (expression.contains("<") || expression.contains(">")) {
            MSLogger.warn("占位符表达式未完全解析: {}", raw);
            return defaultValue;
        }
        Expression evaluator = new Expression(expression, EvalExUtil.CONFIGURATION);
        EvaluationValue value = evaluator
                .withValues(EvalExUtil.filterUsedValues(evaluator, values))
                .evaluate();
        return value.isNumberValue() ? value.getNumberValue().doubleValue() : defaultValue;
    } catch (EvaluationException | ParseException | RuntimeException e) {
        MSLogger.error("占位符数值表达式无效: {}", e, raw);
        return defaultValue;
    }
}
```

### 7.3 战利品

#### AbstractLoot

```java
protected final PlaceholderDouble amountPlaceholder;
protected final PlaceholderDouble weightPlaceholder;

// 两个构造器末尾
amountPlaceholder = PlaceholderManager.doubleValue(amount, 0.0);
weightPlaceholder = PlaceholderManager.doubleValue(weight, 0.0);

public abstract ILootResult result(RPGPlayer rpgPlayer,
                                   Map<String, Object> variables,
                                   Map<String, Object> data);

public double getWeight(RPGPlayer rpgPlayer, Map<String, Object> variables) {
    return weightPlaceholder.get(rpgPlayer, null, variables);
}
```

`weight` 失败默认值保持 `0.0`，不能改为 `1.0`，否则无效权重会参与抽取。

#### LootTable

```java
private final PlaceholderDouble amountPlaceholder;

// 构造器末尾
amountPlaceholder = PlaceholderManager.doubleValue(amount, 0.0);

public List<ILootResult> getLootResult(RPGPlayer rpgPlayer,
                                       Map<String, Object> variables,
                                       Map<String, Object> data) {
    return getLootResult(rpgPlayer, lootList,
            (int) (double) amountPlaceholder.get(rpgPlayer, null, variables),
            repeat, variables, data);
}
```

`distribute` 中删除 `EvalExContext`，有实体时直接依赖 `<caster.dungeon.*>`，不再写入 `dungeon`：

```java
Map<String, Object> variables = new HashMap<>(data);
List<ILootResult> lootResults = getLootResult(rpgPlayer, variables, new HashMap<>());
```

`distribute(RPGPlayer, ...)` 与 `distribute(Instance, ...)` 都通过每个 `rpgPlayer` 作为 `caster` 解析地牢信息；如果某条公式确实需要显式实例，再按需写入 `variables.put("dungeon", ...)` 并使用 `<dungeon.*>`。

#### ExpLoot / ItemLoot

```java
int amount = (int) (double) amountPlaceholder.get(rpgPlayer, null, variables);
```

`ItemLoot` 的 `level` 单独预编译：

```java
private final PlaceholderDouble levelPlaceholder;
// 构造器
levelPlaceholder = PlaceholderManager.doubleValue(level, 0.0);

variables.put("level", String.valueOf(
        levelPlaceholder.get(rpgPlayer, null, variables)));
```

`level` 失败仍得到 `0`，保持现状。

### 7.4 属性

#### AttributeConfig.VanillaAttributeConfig

```java
private final PlaceholderDouble valuePlaceholder;

public VanillaAttributeConfig(ConfigurationSection config, String attributeId) {
    this.valuePlaceholder = PlaceholderManager.doubleValue(
            config.getString("value", "0"), 0.0);
    // 其余字段不变
}

public Double total(Entity caster, Map<String, Object> variables) {
    return valuePlaceholder.get(caster, null, variables);
}
```

不再保留“表达式为 null 时跳过”的兼容分支；缺失 `value` 时按 `0` 处理。

#### AttributeManager.getAttributeNBTData

```java
String valueText = parts[1];
if (valueText.indexOf('{') >= 0 || valueText.indexOf('<') >= 0) {
    amount = PlaceholderManager.doubleValue(valueText, 0.0)
            .get(caster, null, variables);
} else {
    // 原有 Double.parseDouble，失败返回 null
}
```

不要直接把纯文本交给 `PlaceholderDouble`，否则“非法数字返回 `null`、跳过该属性”会变成“生成 0 值属性”。

`getStringAttributeGroup` / `getListAttributeNBTData` 同步增加 `Entity caster` 和 `Map<String, Object> variables` 参数。

#### IAttribute.updateVanilla

```java
Double result = value.total(getEntity(), Map.of());
```

`getEntity()` 是实体本身，且 `RPGPlayer` / `AbstractMonsterEntity` 都实现了 `IAttribute`，因此配置中的 `attribute_xxx` 改写为 `<caster.attribute.xxx>` 后可正常解析。

#### RPGPlayer.updateAttribute

```java
base_attributeNBTDataList.add(
        AttributeManager.getAttributeNBTData(
                attributesData.getStringResult(level), this, Map.of()));
```

#### AbstractMonsterEntity

```java
Map<String, Object> variables = instance == null
        ? Map.of()
        : Map.of("dungeon", instance);
AttributeCompileGroup attributeCompileGroup =
        AttributeManager.getStringAttributeGroup(
                monsterConfig.getAttributes(), this, variables);
```

`instance` 不是 `DungeonWorldInstance` 时，`<dungeon.*>` 自然解析失败，不影响其他占位符。

注意：属性初始化发生在 `super.setInstance` 之前，`this.getInstance()` 尚未指向目标世界，因此这里必须把 `instance` 写入 `variables`，使用 `<dungeon.*>`，不能依赖 `<caster.dungeon.*>`。等级、属性等仍可通过 `caster = this` 使用 `<caster.*>`。

#### AttributeBuffEffect

```java
AttributeCompileGroup attributeCompileGroup =
        AttributeManager.getStringAttributeGroup(
                attributes, source, Map.of("aura", this));
```

属性公式中的 `buff_stacks` 改写为 `<skill.var.aura-stacks>`。

#### ItemAttributeRenderer

```java
return AttributeManager.getListAttributeNBTData(
        attributes, context.getPlayer(), createVariables(context));
```

`createVariables` 的返回值建议从 `Map<String, Number>` 改为 `Map<String, Object>`，避免泛型不匹配。

### 7.5 地牢

#### DungeonSpawnGroup

```java
private final PlaceholderDouble amountPlaceholder;

// 构造器
amountPlaceholder = PlaceholderManager.doubleValue(amount, 0.0);

public List<AbstractMonsterEntity<?>> random(Map<String, Object> variables) {
    List<Pair<Entry, Double>> weightedEntries = new ArrayList<>();
    for (Entry entry : entries) {
        weightedEntries.add(new Pair<>(entry, entry.getWeight(variables)));
    }
    EnumeratedDistribution<Entry> distribution =
            new EnumeratedDistribution<>(weightedEntries);
    Object[] sampleArray = distribution.sample(
            (int) (double) amountPlaceholder.get(null, null, variables));
    // 其余不变
}

public CompletableFuture<List<AbstractMonsterEntity<?>>> spawn(
        Instance instance, Pos spawnPos, Map<String, Object> variables) {
    List<AbstractMonsterEntity<?>> monsterEntities = random(variables);
    // 其余不变
}

public CompletableFuture<List<AbstractMonsterEntity<?>>> spawn(
        Instance instance, Map<String, Object> variables) {
    return spawn(instance, spawnPoint, variables);
}
```

`Entry` 中预编译三个字段：

```java
private final PlaceholderDouble weightPlaceholder;
private final PlaceholderInt levelPlaceholder;
private final PlaceholderInt scorePlaceholder;

private Entry(Map<String, Object> config) {
    // 原有字段读取
    weightPlaceholder = PlaceholderManager.doubleValue(weight, 0.0);
    levelPlaceholder = PlaceholderManager.intValue(level, 0);
    scorePlaceholder = PlaceholderManager.intValue(score, 0);
}

public double getWeight(Map<String, Object> variables) {
    return weightPlaceholder.get(null, null, variables);
}

public int getLevel(Map<String, Object> variables) {
    return levelPlaceholder.get(null, null, variables);
}

public int getScore(Map<String, Object> variables) {
    return scorePlaceholder.get(null, null, variables);
}
```

注意：地牢生成组没有施法者，`caster` 固定为 `null`，因此只能使用 `<dungeon.*>` 和 `<random.*>`，不能使用 `<caster.*>`。

#### DungeonWorldInstance

```java
public CompletableFuture<List<AbstractMonsterEntity<?>>> triggerSpawnGroup(
        String spawnGroupId, Pos pos) {
    // 前置校验不变
    return dungeonSpawnGroup.spawn(this, pos, Map.of("dungeon", this));
}

public CompletableFuture<List<AbstractMonsterEntity<?>>> triggerSpawnGroup(
        String spawnGroupId) {
    // 前置校验不变
    return dungeonSpawnGroup.spawn(this, Map.of("dungeon", this));
}
```

`startPreparing` 中同样改为：

```java
Map<String, Object> variables = Map.of("dungeon", this);
List<CompletableFuture<List<AbstractMonsterEntity<?>>>> futures = ...
        .map(group -> group.spawn(this, variables))
        .toList();
```

#### DungeonSettlement

`DungeonSettlement` 在 `CompletableFuture.supplyAsync` 中构造，结算时玩家仍在副本内，但为避免异步线程读取玩家实例，`variables` 继续显式写入 `dungeon`，结算奖励公式使用 `<dungeon.*>`：

```java
Map<String, Object> variables = new HashMap<>();
variables.put("dungeon", dungeonWorldInstance);
Map<String, Object> data = new HashMap<>(variables);
results.addAll(dungeonWorldInstance.getDungeonInfo()
        .getCompletionReward(rpgPlayer, variables, data));
```

如果后续确认结算流程已回到 tick 线程，也可以改用 `caster = rpgPlayer` + `<caster.dungeon.*>`，此时 `variables` 只需保留业务数据。

#### DungeonDepthInfoTemplate

```java
public List<ILootResult> getCompletionReward(RPGPlayer rpgPlayer,
                                             Map<String, Object> variables,
                                             Map<String, Object> data) {
    if (completionReward == null) return new ArrayList<>();
    return completionReward.getLootResult(rpgPlayer, variables, data);
}
```

### 7.6 物品节点

#### CalculationNodeParser

```java
double result = PlaceholderManager.doubleValue(formula, Double.NaN)
        .get(context.getPlayer(), null, new HashMap<>(context.getVariables()));
if (!Double.isFinite(result)) {
    throw new IllegalArgumentException("calculation 节点计算结果无效");
}
```

行为变化：当前公式语法错误时 `EvalExUtil` 返回 `0.0`，`Double.isFinite(0.0)` 通过，最终静默输出 `0`。迁移后会抛出配置错误，属于**有意修复**，需要在变更说明中标注。

### 7.7 删除 `EvalExContext`

1. 删除 [EvalExContext.java](../src/main/java/org/qiuhua/server/utils/script/evalex/EvalExContext.java)；
2. 全仓库检索 `EvalExContext`，确保只剩文档和历史说明；
3. 删除所有相关 import；
4. `EvalExUtil` 所在包继续保留 `EvalExUtil`，`RandIntFunction` 已删除。

## 8. 资源文件同步

本次不兼容旧配置，示例配置需要同步改写：

### 8.1 `attribute/config.yml`

```yaml
max_health:
  value: "<caster.attribute.生命值>"
movement_speed:
  value: "<caster.attribute.移动速度> / 10"
knockback_resistance:
  value: "<caster.attribute.稳定性>"
```

### 8.2 `dungeon/templates/示例地牢模版/spawn_groups.yml`

```yaml
amount: "3 + <dungeon.depth> + <dungeon.party-size> - 1"
entries:
  - level: "1 + <dungeon.depth>"
  - level: "<dungeon.depth> * 2"
  - score: "10 + <dungeon.depth>"
```

### 8.3 `dungeon/theme/示例主题.yml`

```yaml
weight: "25 + <caster.attribute.寻魔率>"
weight: "5 + <caster.attribute.寻魔率> * 0.5"
```

原 `world_luck` 没有任何写入点，直接移除；如果后续需要世界幸运值，应先在战利品分发的 `variables` 中写入真实数据，再补对应占位符。

### 8.4 其他资源

检索结果中其余 `party_size` 出现在 [main.yml](../src/main/resources/dungeon/ui/main.yml#L52-L54)，属于 JavaScript HUD 数据，不经过本次 EvalEx 链路，不做修改。

## 9. 实施步骤

### 阶段 0：基线与配置扫描

1. 记录当前所有公式配置，重点扫描 `amount`、`weight`、`level`、`score`、`value`、`calculation`。
2. 检索旧变量名：`player_level`、`player_luck`、`monster_level`、`dungeon_depth`、`party_size`、`buff_stacks`、`attribute_`。
3. 用固定测试主类记录迁移前结果，作为对照基线。

### 阶段 1：改造 `EvalExUtil`

1. `evalEvalEx` 返回值改为 `EvaluationValue`；
2. 删除 `EvalExContext` 重载；
3. 保持表达式缓存实现不变；
4. 验收：仅编译。

### 阶段 2：统一占位符内部求值

1. `PlaceholderParser.evaluateExpression` 改用 `EvalExUtil.CONFIGURATION`；
2. `PlaceholderDouble` 复用 `EvalExUtil.evalEvalEx` 与现有 `new Expression(...)` 路径；
3. 修复 `PlaceholderDouble.of(null, default)`；
4. 验收：编译 + 手动验证 `<caster.level> * 2`、`{1 + 0.5}`、`<random.1to3>`。

### 阶段 3：新增占位符

1. `caster.dungeon.depth` / `target.dungeon.depth`，从实体当前世界读取；
2. `caster.dungeon.party-size` / `target.dungeon.party-size`，直接从实体自身 `PartyData` 读取；
3. `dungeon.depth` / `dungeon.party-size`，从 `variables["dungeon"]` 读取，服务无实体上下文；
4. 不新增 `caster.luck`，幸运值使用 `<caster.attribute.寻魔率>`；
5. 验收：编译 + 用一条带 `<caster.dungeon.depth>` 和一条带 `<dungeon.depth>` 的地牢公式验证。

### 阶段 4：迁移战利品与属性

按顺序逐组迁移，每组迁移后编译一次：

1. 战利品：`AbstractLoot` → `LootTable` → `ExpLoot` → `ItemLoot`；
2. 属性：`AttributeConfig` → `AttributeManager` → `IAttribute` → `RPGPlayer` → `AbstractMonsterEntity` → `AttributeBuffEffect` → `ItemAttributeRenderer`。

### 阶段 5：迁移地牢与物品节点

1. `DungeonSpawnGroup` → `DungeonWorldInstance` → `DungeonSettlement` → `DungeonDepthInfoTemplate`；
2. `CalculationNodeParser`；
3. 验收：编译。

### 阶段 6：删除 `EvalExContext` 并同步资源

1. 删除 `EvalExContext.java` 与全部 import；
2. 改写 `attribute/config.yml`、`spawn_groups.yml`、`示例主题.yml`；
3. 全仓库检索 `EvalExContext`、`dungeon_depth`、`party_size`、`player_luck`、`buff_stacks`、`attribute_`；
4. 验收：编译 + 检索结果核对。

### 阶段 7：文档与行为验证

1. 更新 [占位符模块使用手册.md](./占位符模块使用手册.md)：
   - 施法者占位符清单增加 `caster.dungeon.depth`、`caster.dungeon.party-size`；
   - 目标占位符清单增加 `target.dungeon.depth`、`target.dungeon.party-size`；
   - 无实体上下文占位符清单增加 `dungeon.depth`、`dungeon.party-size`；
   - 补充“实体世界由 `getInstance()` 推导，地牢/光环上下文通过 variables 传入”的说明；
   - 源码入口补充 `EvalExUtil.evalEvalEx` 返回类型变化。
2. 在 `test` 模块固定主类 `org.qiuhua.server.test.test` 中编写验证代码，通过 IDEA 运行配置执行。

## 10. 行为验证

至少覆盖以下场景：

| 场景 | 输入 | 期望 |
|---|---|---|
| 施法者等级 | `<caster.level> * 2`，玩家等级 10 | `20.0` |
| 幸运属性 | `<caster.attribute.寻魔率>`，寻魔率 5 | `5.0` |
| 施法者属性 | `<caster.attribute.生命值> / 10`，生命值 100 | `10.0` |
| 施法者地牢深度 | `3 + <caster.dungeon.depth>`，玩家在深度 2 的地牢 | `5.0` |
| 施法者队伍人数 | `<caster.dungeon.party-size>`，直接从玩家 `PartyData` 读取，队伍 4 人 | `4.0` |
| 施法者无队伍 | `<caster.dungeon.party-size>`，玩家 `PartyData` 为 null | `1.0` |
| 目标地牢深度 | `<target.dungeon.depth>`，目标在深度 3 的地牢 | `3.0` |
| 无实体地牢深度 | `3 + <dungeon.depth>`，`variables["dungeon"]` 深度 2 | `5.0` |
| 无实体队伍人数 | `<dungeon.party-size>`，`variables["dungeon"]` 队伍 4 人 | `4.0` |
| 光环层数 | `<skill.var.aura-stacks> * 10`，层数 3 | `30.0` |
| 花括号片段 | `{1 + 0.5}` | `1.5` |
| 随机占位符 | `<random.1to3>` | `1..3` |
| 战利品权重失败 | `bad + ` | 权重 `0`，候选项被过滤 |
| 属性公式失败 | `最大生命值:{bad + }` | 属性值 `0` |
| 纯数字属性 | `最大生命值:5`、`最大生命值:5%` | `5`、`0.05` |
| 物品节点非法公式 | `2 +` | 抛出“计算结果无效” |
| 未解析占位符 | `<caster.hp>` 且施法者为空 | 数值封装返回默认值并告警 |

## 11. 风险与规避

| 风险 | 触发条件 | 影响 | 规避 |
|---|---|---|---|
| 属性快照与实时读取差异 | 删除 `addAttributes` 后改为 `<caster.attribute.*>` | 属性更新过程中读取到中间值 | 属性计算保持单线程顺序；必要时在调用前显式快照到 `variables` |
| `caster` 未实现 `IAttribute` | `<caster.attribute.*>` 遇到非 `IAttribute` 实体 | 占位符 unresolved，公式回退默认值 | 只对 `RPGPlayer` / `AbstractMonsterEntity` 使用；必要时显式传 `IAttribute` 对象 |
| `dungeon` 键缺失 | 无实体上下文忘记写入 `variables.put("dungeon", instance)` | `<dungeon.*>` 全部失效 | 地牢生成组、怪物属性初始化、异步结算统一显式写入 |
| 实体不在副本内 | 使用 `<caster.dungeon.depth>` 但实体所在世界不是 `DungeonWorldInstance` | 深度占位符 unresolved，公式回退默认值 | 仅在地牢内实体上使用；跨副本场景改用 `<dungeon.depth>`；`party-size` 不受影响 |
| 非玩家实体读取队伍 | 对怪物使用 `<caster.dungeon.party-size>` | 占位符 unresolved | 队伍人数只用于玩家上下文；怪物属性公式不要引用 |
| 旧配置未同步 | 仍使用 `player_level`、`attribute_*` 等裸变量 | 公式解析失败并回退默认值 | 本次不兼容旧配置；上线前全量检索并改写示例与运行目录配置 |
| 旧公式仍使用 `RAND_INT` | 配置未迁移 | 公式求值失败并回退默认值 | 本次不兼容旧配置，随机数统一改为 `<random.*>` |
| 表达式缓存膨胀 | 把替换后的动态文本写入 `expressionCache` | 内存持续增长 | 只有原始公式进入 `EvalExUtil` 缓存；动态文本直接求值 |
| 比较运算被误判 | 公式含 `<` 或 `>` | 占位符扫描失败或数值封装回退默认值 | 迁移前扫描；必要时把“含 `<`/`>` 即拒绝”改为“仅检测未解析 `<...>`” |
| 初始化顺序 | 在 `PlaceholderManager.init()` 之前执行公式 | `parser` 为 `null`，NPE | 保持 `Main` 现有顺序；测试代码显式初始化 |
| 静默 0 值 | `CalculationNodeParser` 语法错误 | 物品属性错误但不报错 | 用 `Double.NaN` 默认值 + 原有 `Double.isFinite` 校验抛配置异常 |
| 性能回退 | 所有公式都走文本扫描 + 重新解析 | 高频属性/伤害路径变慢 | 预编译 `PlaceholderDouble`；无占位符公式走缓存 |
| API 破坏 | 外部脚本或插件调用 `evalEvalEx` 并期待 `double` | 编译或运行失败 | 不提供兼容重载；仓库内调用点一次性迁移，并在变更说明中标注 |
| 线程安全 | 异步线程求值时读取实体状态 | Minestom 状态异常 | 公式求值所需变量应使用快照；实体读取保持在 tick 线程 |

## 12. 文件影响清单

| 文件 | 改动类型 |
|---|---|
| `utils/script/evalex/EvalExUtil.java` | 返回值、失败语义、删除 `EvalExContext` 重载 |
| `utils/script/evalex/EvalExContext.java` | **删除** |
| `module/placeholder/PlaceholderManager.java` | 新增 `caster.dungeon.*`、`target.dungeon.*`、无实体 `dungeon.*` |
| `module/placeholder/PlaceholderParser.java` | 使用 `EvalExUtil.CONFIGURATION` |
| `module/placeholder/PlaceholderDouble.java` | 统一配置、动态求值路径、`null` 处理 |
| `base/loot/AbstractLoot.java` | 预编译 `amount` / `weight`，删除上下文参数 |
| `base/loot/LootTable.java` | 预编译 `amount`，删除上下文参数，`distribute` 构造 `variables` |
| `base/loot/loots/ExpLoot.java` | 使用基类占位符 |
| `base/loot/loots/ItemLoot.java` | 使用基类占位符 + `level` 占位符 |
| `module/attribute/config/AttributeConfig.java` | 预编译 `value`，增加 `caster` / `variables` |
| `module/attribute/AttributeManager.java` | 公式分支改用 `PlaceholderDouble`，增加 `caster` / `variables` |
| `base/attribute/IAttribute.java` | `updateVanilla` 传入 `getEntity()` |
| `module/player/RPGPlayer.java` | `updateAttribute` 传入 `this` |
| `base/entity/monster/AbstractMonsterEntity.java` | 属性初始化传入 `this` + `dungeon` |
| `module/buff/AttributeBuffEffect.java` | 传入 `source` + `aura` |
| `module/itemlib/render/ItemAttributeRenderer.java` | 传入玩家 + itemlib 变量 |
| `module/dungeon/template/DungeonSpawnGroup.java` | 预编译 `amount` / `weight` / `level` / `score`，删除上下文参数 |
| `module/world/instance/DungeonWorldInstance.java` | 传入 `dungeon` 变量 |
| `module/dungeon/DungeonSettlement.java` | 传入 `dungeon` 变量 |
| `module/dungeon/theme/DungeonDepthInfoTemplate.java` | 删除上下文参数 |
| `module/itemlib/node/parser/CalculationNodeParser.java` | 改用 `PlaceholderDouble` 并修正失败语义 |
| `resources/attribute/config.yml` | 公式改为 `<caster.attribute.*>` |
| `resources/dungeon/templates/示例地牢模版/spawn_groups.yml` | 公式改为 `<dungeon.*>` |
| `resources/dungeon/theme/示例主题.yml` | `player_luck` 改为 `<caster.attribute.寻魔率>`，移除 `world_luck` |
| `docs/占位符模块使用手册.md` | 同步新增占位符与上下文说明 |

## 13. 已确认事项

1. `EvaluationValue` 失败统一返回 `NULL_VALUE`。
2. `CalculationNodeParser` 非法公式抛出错误，不再静默输出 `0`。
3. `world_luck` 直接移除。
4. 地牢生成组继续使用 `<dungeon.*>`，不引入队伍队长作为 `caster`。
5. 不新增幸运值占位符，`player_luck` 统一改为 `<caster.attribute.寻魔率>`。
6. 有实体时队伍人数直接读取 `RPGPlayer.getPartyData()`，不经过实体所在世界。
7. 移除 `RAND_INT` 自定义函数，随机数统一使用占位符 `<random.*>`。

## 14. 推荐落地顺序（一句话版）

先改 `EvalExUtil` 返回值并删除 `EvalExContext` 重载，再统一 `PlaceholderParser` / `PlaceholderDouble` 的求值配置，随后新增 `caster.dungeon.*`、`target.dungeon.*` 与无实体 `dungeon.*` 占位符（幸运值复用属性占位符），按“战利品 → 属性 → 地牢 → 物品节点”逐组把 `EvalExContext` 参数替换为 `caster + variables`，最后删除 `EvalExContext.java`、同步示例配置并做行为验证。

## 15. 实际修改的类

### 15.1 核心求值

| 类/文件 | 修改内容 |
|---|---|
| `utils/script/evalex/EvalExUtil.java` | `evalEvalEx` 返回 `EvaluationValue`；空公式、空变量、异常统一返回 `NULL_VALUE`；删除 `EvalExContext` 重载；配置改为默认 `ExpressionConfiguration` |
| `utils/script/evalex/function/RandIntFunction.java` | **删除**，随机数统一使用 `<random.*>` 占位符 |
| `utils/script/evalex/EvalExContext.java` | **删除** |
| `module/placeholder/PlaceholderParser.java` | 花括号表达式统一使用 `EvalExUtil.CONFIGURATION`（默认配置） |
| `module/placeholder/PlaceholderDouble.java` | 修复 `null`/空白配置；无占位符公式复用 `EvalExUtil.evalEvalEx`；动态公式使用 `CONFIGURATION` 并处理 `EvaluationValue` |
| `module/placeholder/PlaceholderManager.java` | 新增 `caster.dungeon.depth`、`caster.dungeon.party-size`、`target.dungeon.depth`、`target.dungeon.party-size`、`dungeon.depth`、`dungeon.party-size` |

### 15.2 战利品

| 类/文件 | 修改内容 |
|---|---|
| `base/loot/AbstractLoot.java` | 预编译 `amountPlaceholder` / `weightPlaceholder`；删除上下文参数，`getWeight` 改为 `RPGPlayer + variables` |
| `base/loot/LootTable.java` | 预编译 `amountPlaceholder`；删除上下文参数；`distribute` 直接构造变量表 |
| `base/loot/loots/ExpLoot.java` | 使用基类 `amountPlaceholder` |
| `base/loot/loots/ItemLoot.java` | 使用基类 `amountPlaceholder`；新增 `levelPlaceholder` |

### 15.3 属性

| 类/文件 | 修改内容 |
|---|---|
| `module/attribute/config/AttributeConfig.java` | `VanillaAttributeConfig` 预编译 `valuePlaceholder`；`total` 改为 `Entity + variables` |
| `module/attribute/AttributeManager.java` | `getAttributeNBTData`、`getStringAttributeGroup`、`getListAttributeNBTData` 改为 `Entity + variables`；公式分支改用 `PlaceholderManager.doubleValue` |
| `base/attribute/IAttribute.java` | `updateVanilla` 传入 `getEntity()` + 空变量表 |
| `module/player/RPGPlayer.java` | `updateAttribute` 传入 `this` + 空变量表 |
| `base/entity/monster/AbstractMonsterEntity.java` | 属性初始化传入 `this` + `dungeon` 变量 |
| `module/buff/AttributeBuffEffect.java` | 属性解析传入 `source` + `aura` 变量 |
| `module/itemlib/render/ItemAttributeRenderer.java` | 属性解析传入玩家 + itemlib 变量；`createVariables` 改为 `Map<String, Object>` |

### 15.4 地牢

| 类/文件 | 修改内容 |
|---|---|
| `module/dungeon/template/DungeonSpawnGroup.java` | 预编译 `amount` / `weight` / `level` / `score`；`random`、`spawn`、`Entry` 改为接收 `variables` |
| `module/world/instance/DungeonWorldInstance.java` | 生成组调用传入 `Map.of("dungeon", this)` |
| `module/dungeon/DungeonSettlement.java` | 通关奖励传入 `dungeon` 变量表 |
| `module/dungeon/theme/DungeonDepthInfoTemplate.java` | `getCompletionReward` 改为 `variables + data` |

### 15.5 物品节点

| 类/文件 | 修改内容 |
|---|---|
| `module/itemlib/node/parser/CalculationNodeParser.java` | 改用 `PlaceholderManager.doubleValue(formula, NaN)`；非法结果抛出配置错误 |

### 15.6 资源

| 文件 | 修改内容 |
|---|---|
| `resources/attribute/config.yml` | `attribute_*` 改为 `<caster.attribute.*>` |
| `resources/dungeon/templates/示例地牢模版/spawn_groups.yml` | `dungeon_depth` / `party_size` 改为 `<dungeon.depth>` / `<dungeon.party-size>` |
| `resources/dungeon/theme/示例主题.yml` | `player_luck` 改为 `<caster.attribute.寻魔率>`；移除 `world_luck` |
| `resources/enchantment/script/示例附魔脚本.js` | 移除 `EvalExContext`，改用 `HashMap` 变量并调用新的 `getStringAttributeGroup(attributes, entity, variables)` |

### 15.7 测试与文档

| 文件 | 修改内容 |
|---|---|
| `test/build.gradle.kts` | 新建常驻测试模块构建文件，依赖根项目并复用依赖 |
| `test/src/main/java/org/qiuhua/server/test/test.java` | 固定验证主类，覆盖 `EvalExUtil`、`PlaceholderDouble`、`PlaceholderParser`、`PlaceholderManager`、`AttributeManager` |
| `docs/占位符模块使用手册.md` | 补充 `caster.dungeon.*`、`target.dungeon.*`、`dungeon.*` 与队伍人数来源说明 |
| `docs/EvalEx迁移占位符方案.md` | 本方案与实际修改记录 |

## 16. 验证结果

### 16.1 编译验证

- 根项目 `:compileJava` 通过。
- `test` 模块 `:test:compileJava` 通过。
- 当前沙箱环境未提供 IDEA MCP，按 AGENTS.md 回退到 Gradle 编译验证，并记录回退原因。
- 沙箱中 `net.minestom:minestom:1.21.11` 仓库不可用，编译时使用临时 init script 将 Minestom 替换为 Maven Central 的 `2026.04.13-1.21.11`；**未修改项目构建文件**，该替换只用于本机编译验证。

### 16.2 行为测试

已在 `test` 模块固定主类中编写验证代码，覆盖：

- `EvalExUtil` 数值、空公式、非法公式、空变量返回 `NULL_VALUE`；
- `PlaceholderDouble` 静态值、`null`/空白配置、花括号表达式、随机占位符、已移除的 `RAND_INT`、未解析占位符、占位符与表达式组合；
- `PlaceholderParser` 变量键回退、花括号内随机占位符、未解析占位符保留；
- `PlaceholderInt` 向零截断；
- `AttributeManager` 花括号公式、占位符公式、百分比、非法数字返回 `null`。

**执行状态：已执行（沙箱回退）。** 当前环境没有 IDEA MCP 的 `get_run_configurations` / `execute_run_configuration`；为完成本次验证，使用 Gradle 任务 `:test:runVerification -PverificationMain=org.qiuhua.server.test.test` 运行固定主类，结果为 **passed=22, failed=0**。正式环境仍建议通过 IDEA 运行配置执行。

说明：测试输出中的 `EvalExUtil` 错误日志和 `ParseException` 堆栈来自“非法公式返回 `NULL_VALUE`”与“`RAND_INT` 已移除”用例；其中 `Undefined function 'RAND_INT'` 是预期结果，不影响断言。

### 16.3 未覆盖的运行时场景

以下场景依赖完整服务端运行时，当前验证主类未覆盖，需要在正式服务端或 IDEA 运行环境中补充冒烟测试：

- `<caster.dungeon.depth>` / `<caster.dungeon.party-size>` 需要真实玩家、队伍和 `DungeonWorldInstance`；
- `<target.dungeon.*>` 需要真实目标实体；
- 战利品抽取、地牢生成组刷怪、物品 `calculation` 节点需要完整配置和实体管理流程。

### 16.4 静态检查

- `src/main/java` 中已无 `EvalExContext` 引用；
- 资源中已无 `EvalExContext` 引用，修改后的 `示例附魔脚本.js` 通过 `node --check` 语法检查；
- `EvalExUtil` 仅被占位符模块引用；
- 资源文件中已无 `player_luck`、`dungeon_depth`、`monster_level`、`buff_stacks`、`world_luck`、`attribute_*` 旧写法；
- `dungeon/ui/main.yml` 中的 `party_size` 属于 JavaScript HUD 数据，未改动。
