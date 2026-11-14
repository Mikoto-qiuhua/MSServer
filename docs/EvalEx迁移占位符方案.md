# EvalEx 计算统一迁移至占位符模块方案

本文评估“将所有直接调用 `EvalExUtil` 的计算改为占位符模块处理，并把 `EvalExUtil.evalEvalEx` 改为返回 `EvaluationValue`”的可行性与改造流程。结论基于当前仓库源码核对，不包含实际代码修改。

## 1. 结论摘要

**整体可行，但不能做机械替换。** 当前两条求值链路存在 5 个必须先对齐的差异，否则会在随机函数、缓存、错误语义和配置兼容性上产生回归：

1. `EvalExUtil` 使用带 `RAND_INT` 的 `ExpressionConfiguration`，占位符内部却使用默认配置；
2. `EvalExUtil` 按公式字符串缓存 `Expression`，占位符每次重新 `new Expression`；
3. `EvalExUtil` 失败时固定返回 `0.0`，占位符数值封装返回各自默认值；
4. 占位符会先做 `<...>` 文本替换和 `{...}` 片段计算，再求值；
5. 占位符数值封装当前拒绝包含 `<` 或 `>` 的表达式，与 EvalEx 的比较运算能力冲突。

推荐采用“**先统一底层求值能力，再迁移业务调用，最后清理直接依赖**”的分阶段方案。现有 YAML 公式（如 `attribute_生命值 / 10`、`3 + dungeon_depth + party_size - 1`）可以**不改写**继续生效，因为占位符解析后仍是原始表达式，EvalEx 仍按变量名求值。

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
        ▼
EvalExUtil（唯一表达式入口）
        │  负责 ExpressionConfiguration、缓存、变量过滤、EvaluationValue
        ▼
EvalEx
```

原则：

- 业务模块不再直接 import `EvalExUtil`；
- `EvalExUtil` 只做“表达式 → `EvaluationValue`”，不负责占位符文本替换；
- 占位符模块负责“文本 → 表达式文本 → `EvaluationValue` → 类型化结果”；
- 所有公式统一使用 `EvalExUtil.CONFIGURATION`，保证 `RAND_INT` 等自定义函数一致可用。

### 3.2 `EvalExUtil` 改造

建议签名：

```java
/**
 * 计算表达式并返回原始求值结果。
 * 公式为空、变量缺失或求值失败时返回 EvaluationValue.NULL_VALUE。
 */
public static EvaluationValue evalEvalEx(String formula, Map<String, Object> variables) {
    return evalEvalEx(formula, variables, true);
}

/**
 * 计算已经过占位符替换的动态表达式，不写入表达式缓存。
 */
public static EvaluationValue evalEvalExDynamic(String formula, Map<String, Object> variables) {
    return evalEvalEx(formula, variables, false);
}

/**
 * 兼容旧调用方的数值入口；失败时返回 0。
 */
public static double evalEvalExDouble(String formula, Map<String, Object> variables) {
    EvaluationValue value = evalEvalEx(formula, variables);
    return value != null && value.isNumberValue()
            ? value.getNumberValue().doubleValue()
            : 0.0;
}

public static EvaluationValue evalEvalEx(String formula, EvalExContext context) {
    return evalEvalEx(formula, context.getVariables());
}
```

实现要点：

1. 公式为 `null` 或空串时返回 `EvaluationValue.NULL_VALUE`，不再返回 `0.0`，由上层决定默认值。
2. 捕获 `EvaluationException`、`ParseException` 和运行时异常，记录公式与异常后返回 `EvaluationValue.NULL_VALUE`。
3. 继续使用 `filterUsedValues`，并在求值前检查被引用变量是否存在 `null`；存在时返回 `NULL_VALUE`，与 `PlaceholderParser` 现有“保留花括号原文”的行为保持一致。
4. `evalEvalEx(formula, variables)` 使用缓存；`evalEvalExDynamic` 不写入缓存，避免占位符替换后的无限 key 增长。
5. `EvaluationValue.NULL_VALUE` 与 `isNumberValue()` 的具体 API 以当前 `EvalEx 3.6.0` 依赖为准，落地时用 IDE 校验一次。

不建议保留同名的 `double evalEvalEx(...)`：Java 不能只靠返回值重载。若外部脚本或插件仍需要数值结果，统一使用新增的 `evalEvalExDouble` 或直接读取 `EvaluationValue`。

### 3.3 占位符侧统一求值入口

在 `PlaceholderManager` 增加一个“文本 + 上下文 → `EvaluationValue`”的入口，供 `PlaceholderDouble` 和少数需要区分失败状态的调用方使用：

```java
/**
 * 解析占位符后求值，仅返回数值结果；无法解析或结果不是数值时返回 NULL_VALUE。
 */
public static EvaluationValue evaluateNumber(@Nullable Entity caster,
                                             @Nullable Entity target,
                                             Map<String, Object> variables,
                                             String raw) {
    if (raw == null || raw.isBlank()) {
        return EvaluationValue.NULL_VALUE;
    }
    boolean dynamic = raw.indexOf('<') >= 0 || raw.indexOf('{') >= 0;
    String expression = dynamic ? parse(caster, target, variables, raw) : raw;
    if (expression == null) {
        return EvaluationValue.NULL_VALUE;
    }
    EvaluationValue value = dynamic
            ? EvalExUtil.evalEvalExDynamic(expression, variables)
            : EvalExUtil.evalEvalEx(expression, variables);
    return value.isNumberValue() ? value : EvaluationValue.NULL_VALUE;
}
```

配套调整 `PlaceholderDouble`：

- 构造时保留静态值快速路径；
- 非静态且不含 `<`、`{` 的公式直接走 `EvalExUtil.evalEvalEx` 缓存；
- 含占位符或花括号的公式先 `PlaceholderManager.parse`，再走 `evalEvalExDynamic`；
- `EvaluationValue` 不是数值时记录告警并返回 `defaultValue`；
- `PlaceholderDouble.of(null, default)` 直接返回默认值，避免当前 `Double.parseDouble(null)` 抛 `NullPointerException`。

`PlaceholderParser.evaluateExpression` 改为调用 `EvalExUtil.evalEvalExDynamic(formula, variables)`，保留现有“只输出数值、其余保留花括号原文”的规则。这样三处数值求值共用同一份配置、变量过滤和异常处理。

### 3.4 上下文适配

业务侧目前只持有 `EvalExContext`，没有施法者/目标实体。两种选择：

**方案 A（推荐，改动最小）**：给 `EvalExContext` 增加只读的实体引用：

```java
@Getter
private Entity entity;

public EvalExContext addEntity(Entity entity) {
    this.entity = entity;
    // 原有变量写入逻辑不变
}
```

迁移后的调用统一传 `evalExContext.getEntity()` 作为 `caster`，`target` 为 `null`。这样 `<caster.level>`、`<caster.attribute.xxx>` 等占位符在战利品、属性、地牢公式中也能生效，且不改变现有变量名。

**方案 B**：不扩展 `EvalExContext`，所有调用传 `null` 施法者，只使用变量表。改动更小，但 `<caster.*>` 不会生效，公式只能依赖 `player_level`、`attribute_xxx` 等变量。

建议采用 A；如果要求严格最小改动，可先按 B 上线，再单独补 A。

### 3.5 缓存策略

| 公式类型 | 示例 | 策略 |
|---|---|---|
| 静态数值 | `"5"` | 创建时直接保存，不求值 |
| 无占位符公式 | `"attribute_生命值 / 10"` | `EvalExUtil` 按原公式缓存 `Expression`，与现状一致 |
| 含 `<...>` 占位符 | `"<caster.level> * 2"` | 每次替换后表达式不同，**不缓存** |
| 含 `{...}` 片段 | `"{1 + 2} * 3"` | 同上，按替换后文本求值，不缓存 |

`EvalExUtil` 现有缓存没有容量上限。若把所有替换后的文本都送入缓存，会随属性值、等级、随机数持续增长，形成内存泄漏。因此必须保留“动态表达式不入缓存”的分支，而不是简单把占位符结果交给现有 `evalEvalEx`。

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
    String expression = config.getString("value");
    this.valuePlaceholder = expression == null
            ? null
            : PlaceholderManager.doubleValue(expression, 0.0);
    // 其余字段不变
}

public Double total(EvalExContext context) {
    return valuePlaceholder == null
            ? 0.0
            : valuePlaceholder.get(context.getEntity(), null, context.getVariables());
}
```

这里必须显式处理 `value` 缺失。当前 `EvalExUtil` 对 `null` 公式返回 `0.0`；如果直接 `PlaceholderDouble.of(null, 0.0)`，会在配置加载阶段抛异常，属于回归。

如需支持 `<caster.attribute.xxx>`，在 [IAttribute.updateVanilla](../src/main/java/org/qiuhua/server/base/attribute/IAttribute.java#L129-L133) 中把上下文改为：

```java
EvalExContext evalExContext = new EvalExContext().addEntity(getEntity()).addAttributes(this);
```

#### AttributeManager.getAttributeNBTData

保留“纯数字”和“公式”两个分支，但把公式判定扩展为包含 `{` 或 `<`：

```java
String valueText = parts[1];
if (valueText.indexOf('{') >= 0 || valueText.indexOf('<') >= 0) {
    EvaluationValue value = PlaceholderManager.evaluateNumber(
            evalExContext.getEntity(), null, evalExContext.getVariables(), valueText);
    if (!value.isNumberValue()) {
        MSLogger.warn("属性 {} 公式解析失败", attributeString);
        amount = 0.0; // 保持现有公式失败返回 0 的行为
    } else {
        amount = value.getNumberValue().doubleValue();
    }
} else {
    // 原有 Double.parseDouble，失败返回 null
}
```

不要直接把纯文本也交给占位符数值入口，否则当前“非法数字返回 `null`、跳过该属性”的行为会变成“生成 0 值属性”。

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
EvaluationValue value = PlaceholderManager.evaluateNumber(
        context.getPlayer(), null,
        new HashMap<>(context.getVariables()),
        formula);
if (!value.isNumberValue()) {
    throw new IllegalArgumentException("calculation 节点计算结果无效");
}
double result = value.getNumberValue().doubleValue();
```

行为变化：当前公式语法错误时 `EvalExUtil` 返回 `0.0`，`Double.isFinite(0.0)` 通过，最终静默输出 `0`。迁移后会抛出配置错误，属于**有意修复**，需要在变更说明中标注。

同时注意：`NodeEngine` 的 `<...>` 是节点语法，不是占位符语法。公式经过 `resolveText` 后通常已不含 `<`；若配置中保留了无法解析的节点引用，`PlaceholderManager.evaluateNumber` 会返回 `NULL_VALUE`，最终抛错，而不是继续计算。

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
2. 增加 `evalEvalExDynamic` 和 `evalEvalExDouble`。
3. 统一空公式、空变量、异常和 `null` 变量的返回语义。
4. 在本阶段临时保留旧业务调用所需的数值转换，确保编译通过。
5. 验收：仅编译。

### 阶段 2：统一占位符内部求值

1. `PlaceholderParser.evaluateExpression` 改用 `EvalExUtil`。
2. `PlaceholderDouble` 改用 `PlaceholderManager.evaluateNumber` / `EvalExUtil`。
3. 修复 `PlaceholderDouble.of(null, default)`。
4. 验收：编译 + 手动验证 `<caster.level> * 2`、`{1 + 0.5}`、`RAND_INT(1, 3)`。

### 阶段 3：补齐上下文与公共入口

1. 增加 `PlaceholderManager.evaluateNumber`。
2. 按方案 A 给 `EvalExContext` 增加 `getEntity()`。
3. 验收：编译，并用一条带 `<caster.level>` 的战利品权重公式验证。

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
   - `module/placeholder/PlaceholderDouble.java`（如仍直接引用）；
   - `module/placeholder/PlaceholderManager.java`。
2. 更新 [占位符模块使用手册.md](./占位符模块使用手册.md)：
   - 1.3 返回规则：补充“无占位符的变量公式仍可直接求值”；
   - 6.3 Double 与 Integer：补充缓存、`RAND_INT`、失败默认值；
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
| 配置缺省导致加载失败 | `AttributeConfig` 的 `value` 缺失，直接调用 `PlaceholderDouble.of(null, ...)` | 启动阶段 NPE | 在 `of` 中处理 `null`；属性配置显式判空 |
| `RAND_INT` 失效 | 占位符链路继续使用默认配置 | 公式求值失败并回退默认值 | 阶段 2 统一改用 `EvalExUtil.CONFIGURATION` |
| 表达式缓存膨胀 | 把替换后的动态文本写入 `expressionCache` | 内存持续增长 | 动态表达式走 `evalEvalExDynamic`，不入缓存 |
| 比较运算被误判 | 公式含 `<` 或 `>` | 占位符扫描失败或数值封装回退默认值 | 迁移前扫描；必要时把“含 `<`/`>` 即拒绝”改为“仅检测未解析 `<...>`” |
| 初始化顺序 | 在 `PlaceholderManager.init()` 之前执行公式 | `parser` 为 `null`，NPE | 保持 `Main` 现有顺序；测试代码显式初始化；必要时增加明确的状态检查 |
| 静默 0 值 | `CalculationNodeParser` 语法错误 | 物品属性错误但不报错 | 改为 `EvaluationValue` 判定后抛配置异常 |
| 非数值变量被字符串化 | 公式引用对象类型变量 | `String.valueOf` 后无法参与运算 | 约束公式只引用数值变量；保留 `filterUsedValues` |
| 性能回退 | 所有公式都走文本扫描 + 重新解析 | 高频属性/伤害路径变慢 | 预编译 `PlaceholderDouble`；无占位符公式走缓存 |
| API 破坏 | 外部脚本或插件调用 `evalEvalEx` 并期待 `double` | 编译或运行失败 | 提供 `evalEvalExDouble`；发布说明标注返回值变化 |
| 线程安全 | 异步线程求值时读取实体状态 | Minestom 状态异常 | 公式求值所需变量应使用快照；实体读取保持在 tick 线程 |

## 7. 兼容性与回滚

- **配置兼容**：现有 YAML 不需要改写。无 `<...>`、`{...}` 的公式在占位符解析阶段原样返回，仍由 EvalEx 按变量名求值。
- **行为兼容**：除 `CalculationNodeParser` 的“非法公式从静默 0 改为抛错”外，其余调用保持原有失败默认值。
- **API 兼容**：`evalEvalEx` 返回值变化属于源码级不兼容；通过 `evalEvalExDouble` 提供数值兼容入口。
- **回滚粒度**：按阶段回滚。阶段 4 的业务迁移可逐文件回退；底层 `EvalExUtil` 与占位符统一建议保留，因为它们是迁移的前提。

## 8. 待确认事项

1. `EvaluationValue` 失败时统一返回 `NULL_VALUE`，还是保留一个“返回 0”的重载？
2. 是否需要保留 `evalEvalExDouble` 作为长期兼容 API，还是仅在迁移期保留？
3. `CalculationNodeParser` 非法公式是否确认改为抛错？
4. `EvalExContext` 是否增加实体引用，以支持 `<caster.*>`（方案 A），还是先按方案 B 仅使用变量？
5. 是否允许公式中的比较运算？如果允许，需要把 `PlaceholderDouble` 的 `<`/`>` 检查改成更精确的“未解析占位符”判断。
6. 动态表达式的缓存是否需要引入有界 LRU，还是直接不缓存？

## 9. 文件影响清单

| 文件 | 改动类型 |
|---|---|
| `utils/script/evalex/EvalExUtil.java` | 返回值、动态求值入口、失败语义 |
| `utils/script/evalex/EvalExContext.java` | 可选：保存实体引用 |
| `module/placeholder/PlaceholderManager.java` | 新增 `evaluateNumber` |
| `module/placeholder/PlaceholderParser.java` | 统一使用 `EvalExUtil` |
| `module/placeholder/PlaceholderDouble.java` | 统一配置、缓存策略、`null` 处理 |
| `base/loot/AbstractLoot.java` | 预编译 `amount` / `weight` |
| `base/loot/LootTable.java` | 预编译 `amount` |
| `base/loot/loots/ExpLoot.java` | 使用基类占位符 |
| `base/loot/loots/ItemLoot.java` | 使用基类占位符 + `level` 占位符 |
| `module/attribute/config/AttributeConfig.java` | 预编译 `value` |
| `module/attribute/AttributeManager.java` | 公式分支改用占位符数值入口 |
| `module/attribute/IAttribute.java` | 可选：上下文补充实体 |
| `module/dungeon/template/DungeonSpawnGroup.java` | 预编译 `amount` / `weight` / `level` / `score` |
| `module/itemlib/node/parser/CalculationNodeParser.java` | 改用占位符数值入口并修正失败语义 |
| `docs/占位符模块使用手册.md` | 同步行为说明 |

## 10. 推荐落地顺序（一句话版）

先改 `EvalExUtil` 的返回值和缓存/错误语义，再让 `PlaceholderParser` 与 `PlaceholderDouble` 复用它，随后补 `PlaceholderManager.evaluateNumber` 和上下文实体，最后按“战利品 → 属性 → 地牢 → 物品节点”逐组迁移并编译验收。
