# itemLib 使用手册

> 面向第一次使用物品库的配置作者。itemLib 是本项目基于 Minestom 的物品定义与渲染模块，不是 Bukkit、Paper 或 Spigot 插件 API。
>
> 节点语法与完整节点表见 [节点语法与完整节点表](节点语法与完整节点表.md)，更新、刷新与重骰见 [更新刷新和重骰](更新刷新和重骰.md)。

## 1. 快速开始

### 1.1 配置目录

服务器首次加载 itemLib 时会释放示例文件。运行期数据目录结构如下：

```text
<数据目录>/itemlib/
├── config.yml                 # 节点解析配置
├── items/                     # 物品定义，可放多个 YAML 文件
└── globalsections/            # 全局节点，可放多个 YAML 文件
```

资源中的参考文件是：

- `src/main/resources/itemlib/config.yml`
- `src/main/resources/itemlib/items/example.yml`
- `src/main/resources/itemlib/globalsections/example.yml`

`items` 和 `globalsections` 是目录扫描器：同一目录内可以拆分多个 YAML 文件。物品 ID 重复会跳过后续定义；全局节点可以在不同文件中同名，按文件导入时保留各自定义，按节点 ID 在全部文件中查找时使用最后加载的定义。配置文件名应唯一（包括子目录中的文件）。`global_sections` 中只有以 `.yml` 结尾的引用才按文件导入，不带 `.yml` 的引用一律按单个全局节点 ID 处理。

### 1.2 最小物品

```yaml
starter_paper:
  material: PAPER
  name: "§e新手凭证"
  lore:
    - "§7这是一个最小的 itemLib 物品"
  max_stack_size: 16
```

物品 ID 是 `starter_paper`。创建时使用该 ID，名称和 Lore 会写入 Minestom `ItemStack`。`ItemStack` 是不可变对象，业务代码必须接收 `with...` 或 `ItemManager` 返回的新对象。

### 1.3 创建物品

`give` 指令的物品 ID 不允许包含空白字符。中文 ID 必须用英文双引号包裹，例如 `/itemlib give "测试物品" 1`；物品 ID 补全会自动插入双引号，解析后引号不属于 ID。客户端无法解析裸中文字符串，会将其标红并影响后续参数提示。

项目内置指令为：

```text
/itemlib give <物品ID> [数量] [data]
/itemlib inspect
/itemlib refresh
/itemlib reroll
/itemlib serialize
/itemlib ui
```

`give` 的数量默认为 1；`inspect` 查看主手物品中的 itemLib 实例数据；`refresh` 刷新主手物品展示；`reroll` 重新生成随机节点；`serialize` 将主手物品 JSON 输出到日志；`ui` 打开物品列表界面。

## 2. itemLib 配置模型

每个物品是 `items/*.yml` 顶层的一个映射项：

```yaml
物品ID:
  material: PAPER
  name: "名称，可包含 <节点>"
  lore:
    - "第一行"
  sections: {}
```

### 2.1 顶层字段

| 字段                  | 类型    | 默认值/限制          | 说明                                                                                     |
| ------------------- | ----- | --------------- | -------------------------------------------------------------------------------------- |
| `material`          | 字符串   | 由 Minestom 材质解析 | 原版材质名称，例如 `PAPER`、`DIAMOND_SWORD`。                                                     |
| `name`              | 字符串   | 空字符串            | 物品名称模板，可引用节点。                                                                          |
| `lore`              | 字符串列表 | 空列表             | Lore 模板，每个列表项是一行。                                                                      |
| `ui_group`          | 字符串   | 由实现默认值决定        | 物品列表 UI 的分组标识。                                                                         |
| `deprecated`        | 字符串   | 空/未弃用           | 将旧 ID 重定向到另一个物品定义。目标必须存在，且不能形成循环。                                                      |
| `update`            | 字符串   | `PRESERVE_DATA` | 定义变更后的实例刷新模式，见 [更新刷新和重骰](更新刷新和重骰.md)。可写 `DISPLAY_ONLY`、`PRESERVE_DATA`、`RESET_EXTERNAL`、`REBUILD`、`NONE`，也支持对应枚举名大小写。旧值 `COSMETIC`、`REBUILD_PRESERVE_DATA`、`MANUAL` 已不支持，解析为 `PRESERVE_DATA` 并记录警告。 |
| `max_stack_size`    | 整数    | 由实现默认值决定        | 必须为 1–99。                                                                              |
| `record_created_at` | 布尔值   | `false`         | 是否记录实例创建时间。需要追踪创建时间时开启。                                                                |
| `hide_tooltip`      | 布尔值   | `false`         | 是否隐藏物品 Tooltip。                                                                        |
| `attribute`         | 映射    | 无               | 属性组件：`list` 为属性模板列表，`format` 为该物品的属性 Lore 格式，见 4.1 节。旧顶层 `attributes` 写法仍兼容。 |
| `nbt`               | 映射    | 空映射             | 自定义 NBT/原版组件输入，具体键由渲染链和 Minestom 编解码器处理。                                               |
| `furniture`         | 映射    | 无               | 家具组件，见第 4.3 节。                                                                         |
| `skill`             | 映射    | 无               | 技能组件，见 4.2 节。                                                                         |
| `sections`          | 映射    | 空映射             | 当前物品的私有节点定义。节点值也可以直接写成字符串。                                                             |
| `global_sections`   | 字符串列表 | 空列表             | `.yml` 结尾导入全局节点文件，其余按节点 ID 导入；同名节点以后面的导入为准。                    |

渲染顺序包含名称/Lore、原版组件与 NBT、家具、技能和属性。节点会在需要时解析；`sections` 中的 `attributes`、`skill` 和任何 `skill.*` 是保留节点，不能自行定义。

### 2.2 字符串与节点引用

普通节点引用格式为 `<节点ID>`：

```yaml
name: "§6<rarity> §f测试剑"
lore:
  - "§7伤害：§c<damage>"
```

嵌套引用也可以使用，例如 `<<rarity_key>_attribute>`：先解析内层节点，再查找拼出的节点 ID。需要输出字面量尖括号时，在 `<` 前加反斜杠：`\\<not_a_node\\>`。即时节点参数中的下划线是分隔符；需要字面量下划线时写 `\\_`。

## 3. 全局节点

`globalsections/*.yml` 的顶层键是全局节点 ID。物品通过 `global_sections` 按顺序导入：以 `.yml` 结尾的条目按配置文件名导入其中全部有效节点，其余条目按节点 ID 在所有已加载文件中查找。文件名和节点 ID 均区分大小写，文件导入使用文件名，不带子目录路径。

```yaml
# globalsections/common.yml
global_title:
  type: strings
  values:
    - "§6稀有装备"
    - "§b活动奖励"

# items/reward.yml
reward:
  material: CHEST
  global_sections:
    - global_title
  name: "<global_title>"
```

两种写法可以混用，例如：

```yaml
global_sections:
  - 通用节点.yml
  - global_title
```

同名节点保留列表中最后一次导入的定义，并移到最后一次导入的位置；文件内部按 YAML 顶层节点顺序展开。先合并全部导入，再进行节点解析，因此前面的节点引用也会读取最终保留的定义。物品私有 `sections` 中的同名节点仍优先于全局节点。

跨文件同名节点按文件导入时可相互覆盖；单独按节点 ID 导入时使用全部文件索引中的最后加载定义，不依赖当前物品之前导入的文件。文件扫描顺序不是物品导入顺序，不应依赖扫描顺序选择同名节点，存在重名时建议用文件名显式指定来源。

全局节点不能使用保留 ID `attributes`、`skill` 或 `skill.*`，保留节点和编译失败的节点不会进入文件导入。找不到文件时记录物品 ID、字段和文件名并跳过该条目；未知节点 ID 继续按现有未知节点策略处理。简单标量也可直接定义：

```yaml
global_suffix: "§7来自全局节点"
```

节点类型、嵌套引用、结构化值、派生节点与实例缓存规则保持一致。整文件导入等价于按展开后的顺序逐个导入相同定义；额外导入随机节点或调整解析顺序可能影响后续随机抽取，普通刷新仍保留已有实例缓存，重骰才重新生成。

### 3.1 itemLib 总配置

`itemlib/config.yml`：

```yaml
Node:
  max_recursion_depth: 32       # 节点循环/递归上限
  unknown_node_policy: KEEP_AND_WARN  # KEEP_AND_WARN 或 EMPTY_AND_WARN
  instant_node_cache: false     # 是否缓存可缓存即时节点
```

`KEEP_AND_WARN` 会保留未知节点原文并记录警告；`EMPTY_AND_WARN` 会替换为空字符串并记录警告。节点循环引用、递归超过上限、节点配置非法都会记录警告或编译错误。

## 4. 组件配置

### 4.1 属性组件

属性写在 `attribute.list` 列表中，每项是属性模板；`attribute.format` 定义该物品的属性 Lore 格式（单个字符串），`attribute.fixed` 定义数值保留的小数位数，默认是 `2`：

```yaml
attribute:
  list:
    - "物理伤害:<damage>"
    - "暴击率:<critical_chance>%"
  format: "{name}: {value}"
  fixed: 2
```

`attribute.format` 支持占位符 `{icon}`（属性配置中的图标文本）、`{name}`（属性显示名）、`{key}`（属性键）、`{value}`（属性数值，百分比属性自动乘 100 并加 `%`）。`attribute.fixed` 取值范围为 `0` 至 `12`，只控制展示时的数值舍入，不修改实际属性值。属性图标在 `attribute/attributes.yml` 对应属性下通过 `icon` 配置；未配置时替换为空文本。未配置 `format` 时使用默认 `"{name}: {value}"`，未配置 `fixed` 时默认保留 2 位小数（会保留末尾零）。

属性值会参与属性修饰符渲染。普通刷新时，已有实例属性修饰符会被识别并保留，避免刷新展示时丢失实例属性。旧的顶层 `attributes` 写法仍被兼容读取。

### 4.2 附魔组件

附魔写在 `enchantment` 字符串列表中，每项格式为 `附魔ID::等级`。附魔 ID 必须已在 `enchantment/enchantments.yml` 注册，等级必须是正整数；列表顺序和重复 ID 会被保留。附魔 ID 或等级模板可以引用物品库节点。

`weightjoin` 和 `weightdeclare` 的 `amount` 支持节点模板，`allow_repeat` 控制是否放回抽取（默认 `false`）。`weightdeclare` 可通过 `.0`、`.1` 等索引分别提供附魔 ID；越界索引直接返回空字符串且不产生警告，附魔渲染器不会自动跳过空索引；动态抽取数量不能直接通过多写索引实现可变条数附魔。拼接成列表外观的字符串也不会自动展开为 `enchantment` 列表。

```yaml
enchantment:
  - "示例附魔::1"
  - "示例附魔::3"
```

`PRESERVE_DATA` 刷新会更新配置默认附魔并保留外部追加或修改的附魔；`RESET_EXTERNAL` 会恢复配置默认值，`REBUILD` 会按当前配置重新构建。`DISPLAY_ONLY` 不修改附魔数据。

### 4.3 技能组件

字段如下：

| 字段            | 类型    | 说明                                      |
| ------------- | ----- | --------------------------------------- |
| `skillId`     | 字符串   | 必填，不能为空；技能系统使用的技能 ID。                   |
| `meta`        | 映射    | 技能元数据模板，值可引用节点。                         |
| `description` | 字符串列表 | 技能描述模板列表；`<skill.description>` 会读取渲染结果。 |

示例：

```yaml
skill:
  skillId: "示例技能"
  meta:
    技能倍率: "<skill_multiplier>"
    技能消息: "释放物品技能"
  description:
    - "§b主动技能：示例技能"
    - "§7倍率：<技能倍率>"
sections:
  skill_multiplier:
    type: number
    min: 10
    max: 21
    fixed: 0
```

### 4.4 家具组件

家具字段由 `FurnitureComponent` 编译：

| 字段                         | 类型    |    默认值 | 说明                   |
| -------------------------- | ----- | -----: | -------------------- |
| `model.id`                 | 字符串   |     必填 | 模型 ID。               |
| `model.scale`              | 小数    |  `1.0` | 模型缩放。                |
| `model.display_box_width`  | 小数    |  `1.0` | 展示盒宽度。               |
| `model.display_box_height` | 小数    |  `1.0` | 展示盒高度。               |
| `collision_size`           | 小数    |  `1.0` | 碰撞子实体缩放。             |
| `rotary_lock`              | 布尔值   | `true` | 是否锁定为四向旋转。           |
| `hit_times`                | 整数    |    `3` | 破坏所需连续攻击次数。          |
| `hit_interval`             | 长整数   |  `200` | 攻击连击窗口。              |
| `interact_interval`        | 长整数   |  `200` | 玩家交互冷却。              |
| `occupied_blocks`          | 字符串列表 |      空 | 占用方块相对坐标，格式 `x,y,z`。 |
| `action`                   | 映射    |      空 | 家具动作脚本；脚本会在加载时预编译。   |

示例：

```yaml
furniture:
  model:
    id: "decor:magic_lamp"
    scale: 1.0
    display_box_width: 1.0
    display_box_height: 1.0
  collision_size: 1.0
  rotary_lock: true
  hit_times: 3
  hit_interval: 200
  interact_interval: 200
  occupied_blocks:
    - "0,0,0"
    - "0,1,0"
  action:
    interact: "Message.chat('灯已点亮')"
```

动作脚本具体可用 API 由项目脚本环境决定；配置错误或脚本编译失败会导致该物品编译失败，应查看 `MSLogger` 日志。

### 4.5 NBT 与实例数据

```yaml
nbt:
  itemlib_example: "all_features"
  itemlib_enabled: true
```

`nbt` 是定义提供给渲染链的自定义数据。itemLib 自己的实例数据（物品 ID、定义哈希、更新策略、随机节点默认值、当前覆盖值和可选创建时间）由 `ItemManager` 写入并由 `inspect` 读取；不要把这些实例字段手工复制到 YAML 的 `nbt` 中。

## 5. 完整可复制示例

下面的定义同时演示随机数、加权选择、计算、条件、拼接、渐变、属性、NBT、全局节点和保留节点：

```yaml
# items/demo.yml
demo_relic:
  material: DIAMOND_SWORD
  name: "<gradient_title> §f<rarity>"
  lore:
    - "§7伤害：§c<damage>"
    - "§7最终伤害：§c<final_damage>"
    - "§7评级：<damage_grade>"
    - "§7词条：<traits>"
    - "§7来源：<global_suffix>"
    - "<attributes>"
  max_stack_size: 1
  update: REBUILD_PRESERVE_DATA
  record_created_at: true
  hide_tooltip: false
  global_sections:
    - global_suffix
  attribute:
    list:
      - "物理伤害:<final_damage>"
    format: "§7{name}: §c{value}"
  nbt:
    itemlib_example: "demo_relic"
    itemlib_enabled: true
  sections:
    damage:
      type: number
      min: 10
      max: 21
      fixed: 0
    rarity:
      type: weight
      values:
        - "70::§f普通"
        - "25::§9稀有"
        - "5::§6传说"
    final_damage:
      type: calculation
      value: "<damage>*1.5"
    damage_grade:
      type: when
      value: "<damage>"
      condition: "value >= 15"
      true: "§d卓越"
      false: "§a合格"
    traits:
      type: weightjoin
      values:
        - "40::§a坚韧"
        - "35::§b迅捷"
        - "25::§d狂暴"
      amount: 2
      separator: "§8 + "
    gradient_title:
      type: gradient
      value: "性能遗物"
      colors:
        - "#FF5555"
        - "#AA00FF"
        - "#55FFFF"
```

```yaml
# globalsections/common.yml
global_suffix: "§7itemLib 全局节点"
```

## 6. 创建上下文与线程注意事项

`ItemManager.createAsync` 适合不依赖玩家状态的纯内存生成，例如解析配置、计算随机值和构造 `ItemStack`。背包、实体、实例、玩家状态以及网络操作必须回到对应的 Minestom tick 线程执行。

刷新、重骰、更新检查类方法（`refresh`、`reroll`、`updateIfNeeded`）需要传入玩家对象作为求值上下文，属性模板公式可读取玩家变量；涉及玩家状态时应在该玩家所属的 tick 线程调用。

推荐模式是：

1. 异步创建或更新纯物品对象；
2. 在玩家所属 tick 线程中把返回的 `ItemStack` 放入背包或设置到实体；
3. 不要在异步线程直接读写玩家背包、实体或世界。

## 7. 排错清单

### 7.1 物品 ID 找不到

- 确认文件位于运行期数据目录的 `itemlib/items/`，而不是只修改了源码资源。
- 确认顶层缩进正确，物品 ID 下方是 YAML 映射。
- 检查日志中的"物品加载"数量、重复 ID 或"配置节点无效"警告。

### 7.2 节点原样显示

- 节点 ID 是否拼写正确。
- 私有节点是否写在对应物品的 `sections` 下。
- 全局节点是否同时存在于 `globalsections/` 并列入 `global_sections`。
- 未知节点策略为 `KEEP_AND_WARN` 时，未知引用会保留原文；改为 `EMPTY_AND_WARN` 可输出空字符串。
- 检查是否错误定义了保留节点，或存在循环引用/递归超限。

### 7.3 随机结果没有变化

这是通常的预期行为：实例会缓存随机节点默认值。使用 `/itemlib reroll` 或调用 `ItemManager.reroll` 才会重新抽取；普通 `/itemlib refresh` 只刷新展示并保留数据。

### 7.4 修改配置后旧物品不变

- 确认物品的 `update` 不是 `NONE`。
- 确认持久化读取、序列化或业务更新流程实际调用了 `updateIfNeeded`，因为序列化 API 默认不检查更新。
- 检查旧物品是否没有 itemLib 实例数据；没有实例数据的普通物品不会被识别为可更新物品。

### 7.5 节点编译失败

常见原因：

- `number` 的 `min > max` 或 `fixed` 超出 0–12；
- `weight` 的格式不是 `权重::结果`，或总权重为 0；
- `gradient` 少于两种颜色或颜色不是十六进制格式；
- `repeat` 超过 256；
- `when`/`check` 条件不是 `value` 左值比较式；
- `skill.skillId` 缺失；
- `furniture.model.id` 缺失或 `occupied_blocks` 不是 `x,y,z`。

修改后重新加载配置，并以 `MSLogger` 的错误和警告为准。不要用 Bukkit/Paper 的 `ItemMeta`、`PersistentDataContainer` 或可变物品写法替代 itemLib 的 Minestom 实现。
