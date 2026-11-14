# EvalEx 计算统一迁移至占位符模块方案

本文评估“将所有直接调用 `EvalExUtil` 的计算改为占位符模块处理，并把 `EvalExUtil.evalEvalEx` 改为返回 `EvaluationValue`”的可行性与改造流程。结论基于当前仓库源码核对，不包含实际代码修改。

## 1. 结论摘要

**整体可行，但不能做机械替换。** 当前两条求值链路存在 5 个必须先对齐的差异，否则会在随机函数、缓存和错误语义上产生回归：

1. `EvalExUtil` 使用带 `RAND_INT` 的 `ExpressionConfiguration`，占位符内部却使用默认配置；
2. `EvalExUtil` 按公式字符串缓存 `Expression`，占位符每次重新 `new Expression`；
3. `EvalExUtil` 失败时固定返回 `0.0`，占位符数值封装返回各自默认值；
4. 占位符会先做 `<...>` 文本替换和 `{...}` 片段计算，再求值；
5. 占位符数值封装当前拒绝包含 `<` 或 `>` 的表达式，与 EvalEx 的比较运算能力冲突。

推荐采用“**先统一底层求值能力，再迁移业务调用，最后清理直接依赖**”的分阶段方案。实施原则是：**优先复用 `PlaceholderDouble` / `PlaceholderInt` 等现有能力，不新增求值 API；只有在现有方法确实无法完成时才新增最小签名。** 本次改动不要求兼容旧配置，因此不为旧公式保留双语法分支，也不提供 `double` 返回值兼容重载。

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

### 2.2 占位符模块内部的直接表达式构造

这两处虽然没有直接调用 `EvalExUtil.evalEvalEx`，但属于同一条数值求值链路，必须一起统一：

| 文件 | 位置 | 现状 |
|---|---|---|
| [PlaceholderParser.java](../src/main/java/org/qiuhua/server/module/placeholder/PlaceholderParser.java#L188-L207) | `evaluateExpression` | `new Expression(formula)`，默认配置，无缓存，仅返回数值文本 |
| [PlaceholderDouble.java](../src/main/java/org/qiuhua/server/module/placeholder/PlaceholderDouble.java#L53-L71) | `get` | 先 `PlaceholderManager.parse`，再 `new Expression(expression)`，默认配置，无缓存 |

另有 [NumericConditionValue.java](../src/main/java/org/qiuhua/server/module/skill/condition/NumericConditionValue.java#L190-L204) 用 `new Expression` 做语法校验，不属于“直接调用 `EvalExUtil`”范围，可作为后续可选统一项。

### 2.3 两条链路的行为差异

| 维度 | 直接 EvalEx | 占位符链路 | 迁移影响 |
|---|---|---|---|
| 表达式配置 | `EvalExUtil.CONFIGURATION`，含 `RAND_INT` | `ExpressionConfiguration.defaultConfiguration()` | 占位符链路使用 `RAND_INT(...)` 会失败，必须先统一 |
| 表达式缓存 | `ConcurrentHashMap<formula, Expression>` | 每次新建 | 性能差异；直接迁移到占位符可能增加解析开销 |
| 文本预处理 | 无，直接把变量表交给 EvalEx | 先替换 `<...>`，再计算 `{...}` | 公式中的 `<`/`>` 比较会被占位符扫描器误判 |
| 变量过滤 | `filterUsedValues` | `PlaceholderParser` 也使用该方法 | 链路一致，可复用 |
| 空公式 | 返回 `0.0` | `PlaceholderDouble` 会在创建阶段抛异常（`of(null)`） | 配置缺省字段可能从“返回 0”变成“加载失败” |
| 求值失败 | 记录错误并返回 `0.0` | 返回各自默认值 | 需逐处确认默认值，不能一律用 0 |
| 结果类型 | `double` | `Double` / `Integer` / `String` | 改为 `EvaluationValue` 后可保留非数值结果信息 |
| 未解析占位符 | 不适用 | 保留原文；数值封装检测到 `<`/`>` 后回退默认值 | 公式含比较运算时会被拒绝 |

## 3. 总体设计

### 3.1 分层职责

```text
业务调用（战利品/属性/地牢/物品节点）
        │  只依赖 PlaceholderDouble / PlaceholderInt / PlaceholderManager
        ▼
占位符模块（PlaceholderParser / PlaceholderDouble）
        │  负责 <...> 替换、{...} 片段、默认值与告警
        ├── 原始公式 ──► EvalExUtil.evalEvalEx（现有缓存）
        └── 动态文本 ──► new Expression(..., CONFIGURATION)（现有路径）
        ▼
EvalEx
```

原则：

- 业务模块不再直接 import `EvalExUtil`；
- `EvalExUtil` 继续负责通用表达式求值和缓存，不负责占位符文本替换；
- 占位符模块负责“文本 → 表达式文本 → `EvaluationValue` → 类型化结果”；
- 所有表达式统一使用 `EvalExUtil.CONFIGURATION`，保证 `RAND_INT` 等自定义函数一致可用；
- 不为求值新增方法：能复用 `PlaceholderDouble` / `PlaceholderInt` / `EvalExUtil.evalEvalEx` 的，一律复用。

### 3.2 `EvalExUtil` 改造

建议签名（只改返回值，不新增方法）：

```java
/**
 * 计算表达式并返回原始求值结果。
 * 公式为空、变量缺失或求值失败时返回 EvaluationValue.NULL_VALUE。
 */
public static EvaluationValue evalEvalEx(String formula, Map<String, Object> variables) {
    // 原有实现保持不变，只把 evaluate() 的结果直接返回
}

public static EvaluationValue evalEvalEx(String formula, EvalExContext context) {
    return evalEvalEx(formula, context.getVariables());
}
```

实现要点：

1. 公式为 `null` 或空串时返回 `EvaluationValue.NULL_VALUE`，不再返回 `0.0`，由上层决定默认值。
2. 捕获 `EvaluationException`、`ParseException` 和运行时异常，记录公式与异常后返回 `EvaluationValue.NULL_VALUE`。
3. 继续使用 `filterUsedValues`，并在求值前检查被引用变量是否存在 `null`；存在时返回 `NULL_VALUE`，与 `PlaceholderParser` 现有“保留花括号原文”的行为保持一致。
4. 表达式缓存保持现状，只服务无占位符的原始公式。占位符替换后的动态文本**不进入 `EvalExUtil` 缓存**，继续由 `PlaceholderDouble` / `PlaceholderParser` 现有的 `new Expression(...)` 路径直接求值，因此不需要新增动态求值方法，也不需要改缓存实现。
5. `EvaluationValue.NULL_VALUE` 与 `isNumberValue()` 的具体 API 以当前 `EvalEx 3.6.0` 依赖为准，落地时用 IDE 校验一次。

不再提供 `evalEvalExDouble` 兼容入口。仓库内调用点全部迁移后，数值默认值统一由 `PlaceholderDouble` 的 `defaultValue` 负责；外部若需要数值，可通过 `EvaluationValue.getNumberValue()` 自行取值。

### 3.3 不新增公共求值入口，复用 PlaceholderDouble / PlaceholderInt

不需要新增 `PlaceholderManager.evaluateNumber`。现有类型化占位符已经覆盖全部调用方式：

- **配置加载期可确定的公式**：预编译 `PlaceholderDouble` / `PlaceholderInt` 字段，执行时只调用 `get(...)`。这是 `MappingData`、技能机制、粒子机制已在使用的模式；
- **运行期临时出现的公式**（`CalculationNodeParser`）：用 `PlaceholderManager.doubleValue(formula, Double.NaN)` 求值，沿用该节点已有的 `Double.isFinite` 校验；
- **需要整数结果**：`PlaceholderInt` 内部已委托 `PlaceholderDouble`，并保持向零截断。

只有未来出现“业务需要直接获取布尔/字符串 `EvaluationValue`”的场景时，才值得新增返回 `EvaluationValue` 的公共入口；当前 10 个调用点都只需要数值或整数。

需要调整的是 `PlaceholderDouble` 的内部实现，而不是新增 API：

- 构造时保留静态值快速路径；
- 非静态且不含 `<`、`{` 的公式直接调用现有 `EvalExUtil.evalEvalEx`，沿用其表达式缓存；
- 含占位符或花括号的公式先 `PlaceholderManager.parse`，再沿用 `PlaceholderDouble` 现有的 `new Expression(expression, EvalExUtil.CONFIGURATION)` 直接求值，不进入缓存；
- `EvaluationValue` 不是数值时记录告警并返回 `defaultValue`；
- `PlaceholderDouble.of(null, default)` 直接返回默认值，避免当前 `Double.parseDouble(null)` 抛 `NullPointerException`。

`PlaceholderParser.evaluateExpression` 保留现有 `new Expression(...)` 写法，只把配置换成 `EvalExUtil.CONFIGURATION`，继续使用 `isNumberValue()` 判断并输出数值文本。这样两处占位符内部求值都复用现有代码路径，只是补齐了自定义函数和失败语义。

### 3.4 上下文适配

业务侧目前只持有 `EvalExContext`，没有施法者/目标实体。现有 `getVariables()` 只能拿到变量表，无法取得实体，因此这里属于“现有方法无法完成”的必要新增：给 `EvalExContext` 增加只读实体引用。

```java
@Getter
private Entity entity;

public EvalExContext addEntity(Entity entity) {
    this.entity = entity;
    // 原有变量写入逻辑不变
}
```

迁移后的调用统一传 `evalExContext.getEntity()` 作为 `caster`，`target` 为 `null`。这样 `<caster.level>`、`<caster.attribute.xxx>` 等占位符在战利品、属性、地牢公式中也能生效，公式仍可继续使用 `player_level`、`attribute_xxx` 等变量名。没有实体上下文的地牢生成组传 `null`，行为与只传变量表一致。

### 3.5 缓存策略

| 公式类型 | 示例 | 策略 |
|---|---|---|
| 静态数值 | `"5"` | 创建时直接保存，不求值 |
| 无占位符公式 | `"attribute_生命值 / 10"` | 调用现有 `EvalExUtil.evalEvalEx`，沿用表达式缓存 |
| 含 `<...>` 占位符 | `"<caster.level> * 2"` | 替换后用现有 `new Expression(...)` 直接求值，不进入缓存 |
| 含 `{...}` 片段 | `"{1 + 2} * 3"` | 同上 |

`EvalExUtil` 的缓存只接收原始公式，条目数量由配置数量决定；占位符替换后的动态文本不会进入缓存，因此现有缓存不需要改成 LRU，也不会随属性值、等级、随机数增长。

## 4. 逐文件修改方案

### 4.1 战利品

#### AbstractLoot

新增两个预编译字段，保留原有 `amount` / `weight` 字符串用于序列化：

```java
protected final PlaceholderDouble amountPlaceholder;
protected final PlaceholderDouble weightPlaceholder;

// 两个构造器末尾
amountPlaceholder = PlaceholderManager.doubleValue(amount, 0.0);
weightPlaceholder = PlaceholderManager.doubleValue(weight, 0.0);

public double getWeight(EvalExContext context) {
    return weightPlaceholder.get(context.getEntity(), null, context.getVariables());
}
```

注意：`weight` 失败默认值必须是 `0.0`（保持现状），不能使用 `1.0`，否则无效权重会参与抽取。

#### LootTable

构造器中创建 `amountPlaceholder`：

```java
private final PlaceholderDouble amountPlaceholder;
// 两个构造器末尾
amountPlaceholder = PlaceholderManager.doubleValue(amount, 0.0);

// getLootResult(...)
return getLootResult(rpgPlayer, lootList,
        (int) amountPlaceholder.get(rpgPlayer, null, evalExContext.getVariables()),
        repeat, evalExContext, data);
```

#### ExpLoot / ItemLoot

直接复用基类 `amountPlaceholder`：

```java
int amount = (int) amountPlaceholder.get(rpgPlayer, null, evalExContext.getVariables());
```

`ItemLoot` 的 `level` 单独预编译：

```java
private final PlaceholderDouble levelPlaceholder;
// 构造器
levelPlaceholder = PlaceholderManager.doubleValue(level, 0.0);

variables.put("level", String.valueOf(
        levelPlaceholder.get(rpgPlayer, null, evalExContext.getVariables())));
```

保持现状：`level` 失败得到 `0`，而不是 `1`。

### 4.2 属性

#### AttributeConfig.VanillaAttributeConfig

```java
private final PlaceholderDouble valuePlaceholder;

public VanillaAttributeConfig(ConfigurationSection config, String attributeId) {
    // 不为缺失字段保留旧行为，直接使用明确的缺省公式
    this.valuePlaceholder = PlaceholderManager.doubleValue(
            config.getString("value", "0"), 0.0);
    // 其余字段不变
}

public Double total(EvalExContext context) {
    return valuePlaceholder.get(context.getEntity(), null, context.getVariables());
}
```

不再需要“表达式为 null 时跳过”的兼容分支；缺失 `value` 时按 `0` 处理，配置语义更直接。

如需支持 `<caster.attribute.xxx>`，在 [IAttribute.updateVanilla](../src/main/java/org/qiuhua/server/base/attribute/IAttribute.java#L129-L133) 中把上下文改为：

```java
EvalExContext evalExContext = new EvalExContext().addEntity(getEntity()).addAttributes(this);
```

#### AttributeManager.getAttributeNBTData

保留“纯数字”和“公式”两个分支，但把公式判定扩展为包含 `{` 或 `<`：

```java
String valueText = parts[1];
if (valueText.indexOf('{') >= 0 || valueText.indexOf('<') >= 0) {
    amount = PlaceholderManager.doubleValue(valueText, 0.0)
            .get(evalExContext.getEntity(), null, evalExContext.getVariables());
} else {
    // 原有 Double.parseDouble，失败返回 null
}
```

不要直接把纯文本也交给 `PlaceholderDouble`，否则当前“非法数字返回 `null`、跳过该属性”的行为会变成“生成 0 值属性”。公式分支失败仍返回 `0.0`，与现状一致。

### 4.3 地牢

#### DungeonSpawnGroup

```java
private final PlaceholderDouble amountPlaceholder;
// 构造器
amountPlaceholder = PlaceholderManager.doubleValue(amount, 0.0);

// random
int spawnAmount = (int) amountPlaceholder.get(
        evalExContext.getEntity(), null, evalExContext.getVariables());
Object[] sampleArray = enumeratedDistribution.sample(spawnAmount);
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

public double getWeight(EvalExContext context) {
    return weightPlaceholder.get(context.getEntity(), null, context.getVariables());
}

public int getLevel(EvalExContext context) {
    return levelPlaceholder.get(context.getEntity(), null, context.getVariables());
}

public int getScore(EvalExContext context) {
    return scorePlaceholder.get(context.getEntity(), null, context.getVariables());
}
```

注意：`DungeonWorldInstance.triggerSpawnGroup` 只写入 `addInstance`，没有实体；此时 `context.getEntity()` 为 `null`，`<caster.*>` 不可用，但 `dungeon_depth`、`party_size` 变量公式不受影响。

### 4.4 物品节点

#### CalculationNodeParser

该节点的公式已经由 `NodeEngine.resolveText` 处理过 `<...>` 节点引用，剩余内容应是纯公式。迁移时建议同时修复“解析失败被当成 0”的隐患：

```java
double result = PlaceholderManager.doubleValue(formula, Double.NaN)
        .get(context.getPlayer(), null, new HashMap<>(context.getVariables()));
if (!Double.isFinite(result)) {
    throw new IllegalArgumentException("calculation 节点计算结果无效");
}
```

这里用 `Double.NaN` 作为“无法计算”的哨兵值，沿用节点原有的 `Double.isFinite` 校验，不需要新增返回 `EvaluationValue` 的公共方法。EvalEx 的有效数值结果都是有限值，因此 NaN 只会来自 `PlaceholderDouble` 的失败默认值。

行为变化：当前公式语法错误时 `EvalExUtil` 返回 `0.0`，`Double.isFinite(0.0)` 通过，最终静默输出 `0`。迁移后会抛出配置错误，属于**有意修复**，需要在变更说明中标注。

同时注意：`NodeEngine` 的 `<...>` 是节点语法，不是占位符语法。公式经过 `resolveText` 后通常已不含 `<`；若配置中保留了无法解析的节点引用，`PlaceholderDouble` 会返回默认值 `NaN`，最终抛错，而不是继续计算。

## 5. 实施步骤

### 阶段 0：基线与配置扫描

1. 记录当前所有公式配置，重点扫描 `amount`、`weight`、`level`、`score`、`value`、`calculation`。
2. 确认是否存在以下写法：
   - `RAND_INT(...)`；
   - `<` 或 `>` 比较运算；
   - 依赖非数值对象的变量；
   - 缺失 `value` 的属性配置。
3. 用固定测试主类记录迁移前结果，作为对照基线。

当前仓库资源中，本次迁移涉及的公式字段未发现 `RAND_INT`，也未发现 `<`/`>` 比较运算（`itemlib` 的 `condition: "value >= 15"` 属于条件节点，不经过本次迁移的数值公式链路）；`attribute/config.yml` 三个 `value` 均有值，但仍需覆盖运行目录中的用户配置。

### 阶段 1：改造 `EvalExUtil`

1. 将 `evalEvalEx` 返回值改为 `EvaluationValue`。
2. 统一空公式、空变量、异常和 `null` 变量的返回语义。
3. 保持现有表达式缓存实现不变；确认无占位符的原始公式仍走缓存。
4. 同步修改仓库内现有调用点，使其适配新的返回类型；不保留兼容重载。
5. 验收：仅编译。

### 阶段 2：统一占位符内部求值

1. `PlaceholderParser.evaluateExpression` 的 `new Expression(...)` 改用 `EvalExUtil.CONFIGURATION`。
2. `PlaceholderDouble` 内部复用 `EvalExUtil.evalEvalEx` 与现有 `new Expression(...)` 路径，不新增公共 API。
3. 修复 `PlaceholderDouble.of(null, default)`。
4. 验收：编译 + 手动验证 `<caster.level> * 2`、`{1 + 0.5}`、`RAND_INT(1, 3)`。

### 阶段 3：补齐上下文

1. 给 `EvalExContext` 增加 `getEntity()`，并在 `addEntity` 中保存实体。
2. 验收：编译，并用一条带 `<caster.level>` 的战利品权重公式验证。

### 阶段 4：迁移业务调用

按以下顺序逐组迁移，每组迁移后编译一次：

1. 战利品：`AbstractLoot` → `LootTable` → `ExpLoot` → `ItemLoot`；
2. 属性：`AttributeConfig` → `AttributeManager`；
3. 地牢：`DungeonSpawnGroup`；
4. 物品节点：`CalculationNodeParser`。

每完成一组，删除对应文件中的 `EvalExUtil` import，并用检索确认没有残留直接调用。

### 阶段 5：清理与文档

1. 全仓库检索 `EvalExUtil`，目标只剩：
   - `utils/script/evalex/EvalExUtil.java`；
   - `module/placeholder/PlaceholderParser.java`；
   - `module/placeholder/PlaceholderDouble.java`。
2. 更新 [占位符模块使用手册.md](./占位符模块使用手册.md)：
   - 1.3 返回规则：补充“无占位符的变量公式仍可直接求值”；
   - 6.3 Double 与 Integer：补充 `RAND_INT`、动态求值路径、失败默认值；
   - 9 源码与维护入口：补充 `EvalExUtil.evalEvalEx` 返回类型变化。
3. 验收：编译 + 检索结果核对。

### 阶段 6：行为验证

在 `test` 模块固定主类 `org.qiuhua.server.test.test` 中编写验证代码，通过 IDEA 运行配置执行。至少覆盖：

| 场景 | 输入 | 期望 |
|---|---|---|
| 无占位符公式 | `attribute_生命值 / 10`，变量 `attribute_生命值=100` | `10.0` |
| 尖括号公式 | `<caster.level> * 2`，玩家等级 10 | `20.0` |
| 花括号片段 | `{1 + 0.5}` | `1.5` |
| 随机函数 | `RAND_INT(1, 3)` | `1..3` |
| 战利品权重失败 | `bad + ` | 权重 `0`，候选项被过滤 |
| 属性公式失败 | `最大生命值:{bad + }` | 属性值 `0` |
| 纯数字属性 | `最大生命值:5`、`最大生命值:5%` | `5`、`0.05` |
| 地牢生成量 | `3 + dungeon_depth + party_size - 1` | 计算值 |
| 物品节点非法公式 | `2 +` | 抛出“计算结果无效” |
| 未解析占位符 | `<caster.hp>` 且施法者为空 | 数值封装返回默认值并告警 |

## 6. 风险与规避

| 风险 | 触发条件 | 影响 | 规避 |
|---|---|---|---|
| 配置缺省导致加载失败 | `AttributeConfig` 的 `value` 缺失 | 启动阶段异常 | 用 `config.getString("value", "0")` 给出明确缺省值；`PlaceholderDouble.of` 仍保留 `null` 防御 |
| `RAND_INT` 失效 | 占位符链路继续使用默认配置 | 公式求值失败并回退默认值 | 阶段 2 统一改用 `EvalExUtil.CONFIGURATION` |
| 表达式缓存膨胀 | 把替换后的动态文本写入 `expressionCache` | 内存持续增长 | 只有原始公式进入 `EvalExUtil` 缓存；动态文本沿用 `PlaceholderDouble` 现有直接求值路径 |
| 比较运算被误判 | 公式含 `<` 或 `>` | 占位符扫描失败或数值封装回退默认值 | 迁移前扫描；必要时把“含 `<`/`>` 即拒绝”改为“仅检测未解析 `<...>`” |
| 初始化顺序 | 在 `PlaceholderManager.init()` 之前执行公式 | `parser` 为 `null`，NPE | 保持 `Main` 现有顺序；测试代码显式初始化；必要时增加明确的状态检查 |
| 静默 0 值 | `CalculationNodeParser` 语法错误 | 物品属性错误但不报错 | 用 `Double.NaN` 默认值 + 原有 `Double.isFinite` 校验抛配置异常 |
| 非数值变量被字符串化 | 公式引用对象类型变量 | `String.valueOf` 后无法参与运算 | 约束公式只引用数值变量；保留 `filterUsedValues` |
| 性能回退 | 所有公式都走文本扫描 + 重新解析 | 高频属性/伤害路径变慢 | 预编译 `PlaceholderDouble`；无占位符公式走缓存 |
| API 破坏 | 外部脚本或插件调用 `evalEvalEx` 并期待 `double` | 编译或运行失败 | 不提供兼容重载；仓库内调用点一次性迁移，并在变更说明中标注 |
| 线程安全 | 异步线程求值时读取实体状态 | Minestom 状态异常 | 公式求值所需变量应使用快照；实体读取保持在 tick 线程 |

## 7. 兼容性与回滚

本次改动**不考虑旧配置兼容**，也不为旧调用方保留兼容 API：

- **配置**：公式统一按占位符模块规则解析，不再为旧写法保留额外分支；如运行目录中的用户配置需要调整，直接同步修改。
- **行为**：除 `CalculationNodeParser` 的“非法公式从静默 0 改为抛错”外，其余调用保持原有失败默认值。
- **API**：`evalEvalEx` 返回值改为 `EvaluationValue`，不提供 `double` 兼容重载；仓库内调用点全部迁移。
- **回滚粒度**：按阶段回滚。阶段 4 的业务迁移可逐文件回退；底层 `EvalExUtil` 与占位符统一建议保留，因为它们是迁移的前提。

## 8. 待确认事项

1. `EvaluationValue` 失败时统一返回 `NULL_VALUE`（推荐），还是返回 `null`？
2. `CalculationNodeParser` 非法公式是否确认改为抛错？
3. 是否允许公式中的比较运算？如果允许，需要把 `PlaceholderDouble` 的 `<`/`>` 检查改成更精确的“未解析占位符”判断。

## 9. 文件影响清单

| 文件 | 改动类型 |
|---|---|
| `utils/script/evalex/EvalExUtil.java` | 返回值、失败语义（缓存实现不变） |
| `utils/script/evalex/EvalExContext.java` | 新增只读 `getEntity()` |
| `module/placeholder/PlaceholderManager.java` | 无改动（不新增公共求值入口） |
| `module/placeholder/PlaceholderParser.java` | 使用 `EvalExUtil.CONFIGURATION` |
| `module/placeholder/PlaceholderDouble.java` | 统一配置、动态求值路径、`null` 处理 |
| `base/loot/AbstractLoot.java` | 预编译 `amount` / `weight` |
| `base/loot/LootTable.java` | 预编译 `amount` |
| `base/loot/loots/ExpLoot.java` | 使用基类占位符 |
| `base/loot/loots/ItemLoot.java` | 使用基类占位符 + `level` 占位符 |
| `module/attribute/config/AttributeConfig.java` | 预编译 `value` |
| `module/attribute/AttributeManager.java` | 公式分支改用 `PlaceholderDouble` |
| `module/attribute/IAttribute.java` | 上下文补充实体（配合 `getEntity()`） |
| `module/dungeon/template/DungeonSpawnGroup.java` | 预编译 `amount` / `weight` / `level` / `score` |
| `module/itemlib/node/parser/CalculationNodeParser.java` | 改用 `PlaceholderDouble` 并修正失败语义 |
| `docs/占位符模块使用手册.md` | 同步行为说明 |

## 10. 推荐落地顺序（一句话版）

先改 `EvalExUtil` 的返回值和缓存/错误语义，再让 `PlaceholderParser` 与 `PlaceholderDouble` 复用它，随后补 `EvalExContext.getEntity()`，最后按“战利品 → 属性 → 地牢 → 物品节点”逐组迁移为预编译 `PlaceholderDouble` / `PlaceholderInt` 并编译验收。
