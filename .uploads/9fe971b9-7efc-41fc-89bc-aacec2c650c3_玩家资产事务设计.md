# 玩家资产事务设计

状态为设计待确认。

## 目标与边界

一次事务可以同时扣除同一名在线玩家的多种虚拟货币、背包物品和个人仓库物品。全部费用满足时一次提交。任何一项不足、校验失败或写入失败时，整笔事务零扣除。

扣除在玩家所属 tick 处理，事务读写限于内存。背包和仓库继续由现有流程定时、下线和关服保存。当前货币余额也在内存中。原子性覆盖在线会话内的事务操作，存档时机、跨模块落盘一致性和重启后的数据恢复取决于现有保存机制。 [玩家货币余额](../src/main/java/org/qiuhua/server/module/player/RPGPlayer.java#L168) · [定时及批量保存](../src/main/java/org/qiuhua/server/module/database/DatabaseManager.java#L214) · [下线保存](../src/main/java/org/qiuhua/server/module/database/listener/DataBaseListener.java#L22)

## 费用规则

| 资产 | 请求内容 | 扣除规则 |
| --- | --- | --- |
| 虚拟货币 | 货币 ID、正整数金额 | 合并同一币种的费用，检查金额溢出。扣除后的余额必须满足货币配置中的 `min`。 |
| 背包物品 | 匹配条件、正整数数量 | 默认从普通可携带槽位扣除，排除映射槽、装备槽、副手和光标。 |
| 仓库物品 | 匹配条件、正整数数量、允许使用的仓库 UUID | 校验仓库归属，按仓库槽中的实际堆叠数量扣除。 |

- 自定义物品按物品库 ID 匹配，业务可额外约束绑定状态或指定属性。原版物品按材质匹配，仅计入原版物品。 [物品库识别入口](../src/main/java/org/qiuhua/server/module/itemlib/ItemManager.java#L336)
- 对每项物品费用，业务可以指定仅背包、仅指定仓库，或按顺序使用多个来源。跨来源扣除时优先满足全部费用，再按来源顺序和槽位编号稳定选择。若多项费用的候选槽位重叠，统一分配数量，避免把同一堆物品计入多个需求，也避免宽泛条件抢占更严格条件唯一可用的物品。
- 未知货币、归属不符或不存在的仓库、空费用列表、非正数和溢出的数量视为无效费用。价格、来源和匹配条件由服务端业务生成。

## 业务接口

| 接口 | 行为 |
| --- | --- |
| `preview(player, costs)` | 只读预检，返回各项需求、可用数量和缺口。预检结果只对当时的状态有效。 |
| `submit(player, costs, callback)` | 将扣除请求加入玩家队尾。事务执行完成后调用 `callback` 一次，传入结果及实际扣除明细。 |

每名玩家有一个先进先出（FIFO）的扣款队列。系统任务和玩家操作统一通过 `submit` 入队。多个线程同时提交时，以实际入队顺序为准。不同玩家的队列独立推进。

回调结果可区分成功、资产不足、费用无效、玩家未就绪、玩家已下线和执行异常。成功明细记录币种与金额，以及扣除物品的来源、槽位、物品标识和数量。资产不足时返回正式检查发现的缺口。

## 排队、提交与回滚

```mermaid
flowchart TD
    A[收到扣除请求] --> B[加入对应玩家的队尾]
    B --> C[在玩家所属 tick 处理队首]
    C --> D{按最新状态检查全部费用}
    D -->|校验失败| E[确定拒绝结果]
    D -->|校验通过| F[保留原值并应用扣除计划]
    F --> G{全部写入成功}
    G -->|否| H[恢复原值并确定失败结果]
    G -->|是| I[确定成功结果并刷新界面]
    E --> J[回调结果并清理当前记录]
    H --> J
    I --> J
    J --> K{队列还有请求}
    K -->|是| C
    K -->|否| L[结束本轮处理]
```

1. **入队**。提交入口以线程安全的方式保存费用快照和回调，每个玩家同时只推进一笔。异步提交者只传入请求数据，实际资产操作交给玩家所属 tick。回调内提交的新请求也加入队尾。
2. **生成计划**。请求到达队首后，核对会话与数据就绪状态，按最新资产重新检查全部费用。一份计划包含受影响的币种、仓库和槽位，以及每处的原值和扣除后的精确值。普通背包和仓库搬运产生的冲突写入按同一玩家串行处理。 [玩家数据就绪流程](../src/main/java/org/qiuhua/server/module/database/listener/DataBaseListener.java#L44)
3. **提交或回滚**。在同一次执行中应用计划，写入中途失败时恢复所有已写入项的原值。先完成边界检查和新值构造，提交及恢复阶段只应用已验证的值。背包批量写入需要延后通知，Minestom 的 `setItemStack(..., false)` 仍会触发物品变更事件，手持槽变更还涉及装备同步。仓库按计划直接更新物品和数量。现有 `takeItem` 允许事件改写槽位和数量，单次取出也受物品堆叠上限约束。 [仓库取出入口](../src/main/java/org/qiuhua/server/module/itemspace/ItemSpaceManager.java#L110) · [仓库堆叠数量](../src/main/java/org/qiuhua/server/module/itemspace/ItemSpaceData.java#L158)
4. **回调并推进下一笔**。确定事务结果后同步界面，在玩家所属 tick 执行结果回调。等同步回调返回，再清理当前记录并处理下一笔。回调抛出异常时记录错误，按同一流程清理并继续推进。耗时操作由回调派发到异步执行，回调内再次提交时应直接返回，以便新请求轮到执行。
5. **结束会话**。玩家下线时，等待中的事务按队列顺序以失败结果完成回调并清理。调度失败时也要完成受影响请求的失败回调并释放队列。此类终止回调可能运行在下线或调度失败的处理线程，调用方在这里处理结果即可。重新登录会创建新的队列。

## 独立加币实现流程

任务奖励等独立的单币种发放复用 `CurrencyManager.deposit(RPGPlayer, String, long)`，在玩家所属 tick 一次写入该币种余额。 [现有加币入口](../src/main/java/org/qiuhua/server/module/currency/CurrencyManager.java#L53)

1. **进入玩家所属 tick**。同步业务可以直接调用 `deposit`，异步业务先将操作调度到玩家所属 tick，再使用调用结果。执行时核对玩家在线会话和数据就绪状态。
2. **校验并计算余额**。读取币种定义及其 `max`，校验货币 ID 和正整数金额。余额缺失时按 `0` 处理。沿用超额封顶策略。当当前余额低于 `max` 时，使用带溢出检查的加法，新余额取计算值和 `max` 中的较小值，正向溢出时取 `max`。当前余额已达到或高于 `max` 时，实际增加量为零。 [货币配置字段](../src/main/java/org/qiuhua/server/module/currency/CurrencyDefinition.java#L8)
3. **写入并返回**。余额需要变更时写入内存一次，再返回 `deposit` 的布尔结果。有效请求即使实际增加量为零也返回 `true`，玩家状态、币种或金额校验失败时返回 `false`。

独立加币按玩家线程实际执行的时点生效。如果扣款正在队列中等待，加币可能先到账，扣款随后用更新后的余额校验。业务要求加币和扣款严格按提交顺序时，相关变更应在同一个玩家队列中执行。兑换一类需要扣材料和发金币同时成功的操作，应在同一份资产变更计划中应用和回滚。

## Java 实现草案

以下代码片段对应待实现的接口和关键路径。事务编排拟放在 `module/transaction`，余额写入继续由 `CurrencyManager` 管理。每个 `RPGPlayer` 实例持有当前会话的队列，背包和仓库各自提供规划读取、精确写入和提交后通知的能力。

### 请求、结果与预检

```java
/**
 * 一笔事务的完整费用，允许只包含部分资产类型。
 *
 * @param currencies 货币扣除项
 * @param items 物品扣除项
 */
record Costs(List<CurrencyCost> currencies, List<ItemCost> items) {
    /** 固化调用方传入的列表，供跨线程入队和后续预检使用。 */
    Costs {
        currencies = List.copyOf(currencies);
        items = List.copyOf(items);
    }
}

/**
 * 单项货币费用。
 *
 * @param currencyId 已配置的币种 ID
 * @param amount 需要扣除的正整数金额
 */
record CurrencyCost(String currencyId, long amount) {}

/**
 * 单项物品费用。
 *
 * @param matcher 由物品库 ID、原版材质或所需属性构成的不可变匹配条件
 * @param amount 需要扣除的正整数数量
 * @param sources 允许使用的来源，按业务指定的优先级排列
 */
record ItemCost(ItemMatcher matcher, int amount, List<ItemSource> sources) {
    /** 固化来源顺序，队列等待期间沿用提交时的费用条件。 */
    ItemCost {
        sources = List.copyOf(sources);
    }
}

/**
 * 物品来源。每个背包槽和每个仓库槽都能用位置唯一标识。
 */
sealed interface ItemSource {
    /** 玩家普通背包。槽位范围和映射槽排除规则由规划器负责。 */
    record Backpack() implements ItemSource {}

    /** @param spaceId 玩家个人仓库的 UUID */
    record Warehouse(UUID spaceId) implements ItemSource {}
}

/**
 * 一笔扣除的完成结果。
 *
 * @param status 完成状态
 * @param shortages 资产不足时的缺口明细
 * @param deductions 成功时实际扣除的币种及物品明细
 */
record Result(Status status, List<Shortage> shortages, List<Deduction> deductions) {
    /** 固化结果明细，支持将结果交给其他线程处理。 */
    Result {
        shortages = List.copyOf(shortages);
        deductions = List.copyOf(deductions);
    }

    /**
     * 构造没有扣除明细的结束结果，供会话关闭和未预期的执行异常使用。
     *
     * @param status 终止原因
     * @return 对应的失败结果
     */
    static Result failed(Status status) {
        return new Result(status, List.of(), List.of());
    }
}

/** 事务结果状态，按检查或执行的结果确定。 */
enum Status {
    /** 全部资产已扣除。 */ SUCCESS,
    /** 至少一项资产不足。 */ INSUFFICIENT,
    /** 费用不合法或来源不属于该玩家。 */ INVALID_COST,
    /** 玩家资产尚未加载完毕。 */ PLAYER_NOT_READY,
    /** 玩家会话已结束。 */ PLAYER_OFFLINE,
    /** 调度失败或运行中发生异常。 */ EXECUTION_ERROR
}

/** 事务编排入口，提供预检和正式提交。 */
interface AssetTransactions {
    /**
     * 在玩家所属 tick 只读检查费用。
     *
     * @param player 费用所属玩家
     * @param costs 待检查的费用快照
     * @return 可执行标记和缺口明细
     */
    Preview preview(RPGPlayer player, Costs costs);

    /**
     * 将请求添加到玩家会话的队尾，支持从多个线程调用。
     *
     * @param player 费用所属玩家
     * @param costs 本次扣除的费用快照
     * @param callback 完成回调，收到整笔事务结果
     */
    void submit(RPGPlayer player, Costs costs, Consumer<Result> callback);
}
```

`Preview` 保存校验是否通过和缺口。`Shortage` 保存费用项、所需值、实际可分配值和差额，物品条目保留来源约束。`Deduction` 保存币种与实际扣款，或物品的位置、标识和实际扣除数量。`ItemMatcher` 用现有物品库 ID 和物品数据识别自定义物品，原版材质匹配同时校验该物品未注册为自定义物品。 [现有物品库查询](../src/main/java/org/qiuhua/server/module/itemlib/ItemManager.java#L336)

### FIFO 队列与会话关闭

```java
/** 玩家本次在线会话的扣除队列。所有队列状态统一受 monitor 保护。 */
final class PlayerAssetQueue {
    /** 所属在线会话。新登录的 RPGPlayer 拥有自己的队列。 */
    private final RPGPlayer player;

    /** 保护等待队列、执行状态和关闭原因。 */
    private final Object monitor = new Object();

    /** 已入队且尚未开始执行的请求，队首最早入队。 */
    private final Deque<Request> waiting = new ArrayDeque<>();

    /** 已经向玩家调度器提交了一个取队首任务。 */
    private boolean scheduled;

    /** 当前事务已取出，仍处于执行或回调阶段。 */
    private boolean running;

    /** 队列的终止状态。null 表示当前会话仍可受理请求。 */
    private Status closedWith;

    /**
     * 创建玩家会话队列。
     *
     * @param player 该队列服务的玩家实例
     */
    PlayerAssetQueue(RPGPlayer player) {
        this.player = player;
    }

    /**
     * 从任意线程受理请求。进入同步区写入队尾的顺序即执行顺序。
     *
     * @param costs 已固化的费用
     * @param callback 事务结束后接收结果的回调
     */
    void submit(Costs costs, Consumer<Result> callback) {
        Request request = new Request(costs, callback);
        Status closed;
        boolean schedule;
        synchronized (monitor) {
            closed = closedWith;
            if (closed == null) {
                waiting.addLast(request);
            }
            schedule = markScheduled();
        }
        if (closed != null) {
            deliver(request, Result.failed(closed));
        } else if (schedule) {
            scheduleNextTick();
        }
    }

    /**
     * 在持有 monitor 时决定是否调度。running 覆盖回调执行时段。
     *
     * @return 是否由当前调用者提交调度任务
     */
    private boolean markScheduled() {
        if (closedWith != null || scheduled || running || waiting.isEmpty()) {
            return false;
        }
        scheduled = true;
        return true;
    }

    /** 交给玩家调度器在所属 tick 取下一笔。调度异常时终止等待请求。 */
    private void scheduleNextTick() {
        try {
            player.scheduler().scheduleNextTick(this::runNext);
        } catch (RuntimeException failure) {
            MSLogger.error(player, "扣除事务调度失败", failure);
            close(Status.EXECUTION_ERROR);
        }
    }

    /** 推进一笔事务。回调返回或抛出异常后才释放执行状态。 */
    private void runNext() {
        Request request;
        synchronized (monitor) {
            scheduled = false;
            if (closedWith != null || running || waiting.isEmpty()) {
                return;
            }
            request = waiting.removeFirst();
            running = true;
        }
        try {
            Result result;
            try {
                result = AssetTransactionExecutor.execute(player, request.costs());
            } catch (RuntimeException failure) {
                MSLogger.error(player, "扣除事务执行失败", failure);
                result = Result.failed(Status.EXECUTION_ERROR);
            }
            deliver(request, result);
        } finally {
            afterRun();
        }
    }

    /**
     * 关闭会话队列。当前事务及其回调结束后，按 FIFO 通知等待请求。
     *
     * @param reason 玩家离线或调度失败
     */
    void close(Status reason) {
        List<Request> cancelled;
        synchronized (monitor) {
            if (closedWith != null) {
                return;
            }
            closedWith = reason;
            scheduled = false;
            cancelled = running ? List.of() : drainWaiting();
        }
        deliverCancelled(cancelled, reason);
    }

    /** 结束当前事务后启动下一次调度，或通知关闭时剩余的请求。 */
    private void afterRun() {
        Status closed;
        List<Request> cancelled;
        boolean schedule;
        synchronized (monitor) {
            running = false;
            closed = closedWith;
            cancelled = closed == null ? List.of() : drainWaiting();
            schedule = markScheduled();
        }
        if (closed != null) {
            deliverCancelled(cancelled, closed);
        } else if (schedule) {
            scheduleNextTick();
        }
    }

    /**
     * 在持有 monitor 时依入队顺序取走等待请求。
     *
     * @return 由当前调用者负责结束的请求
     */
    private List<Request> drainWaiting() {
        List<Request> cancelled = List.copyOf(waiting);
        waiting.clear();
        return cancelled;
    }

    /**
     * 在队列锁外通知等待请求的统一结束原因。
     *
     * @param requests 按入队顺序排列的待通知请求
     * @param reason 关闭原因
     */
    private void deliverCancelled(List<Request> requests, Status reason) {
        Result result = Result.failed(reason);
        for (Request request : requests) {
            deliver(request, result);
        }
    }

    /**
     * 执行一次结果回调，记录业务回调抛出的异常。
     *
     * @param request 已完成或已取消的请求
     * @param result 事务结果
     */
    private void deliver(Request request, Result result) {
        try {
            request.callback().accept(result);
        } catch (RuntimeException failure) {
            MSLogger.error(player, "扣除事务结果回调失败", failure);
        }
    }

    /**
     * 队列内部保存的一项请求。
     *
     * @param costs 不可变费用
     * @param callback 本次请求的完成回调
     */
    private record Request(Costs costs, Consumer<Result> callback) {}
}
```

`RPGPlayer` 在会话初始化时创建队列，业务入口将请求委托给该会话的队列。现有下线监听入口调用 `close(PLAYER_OFFLINE)`。执行一笔后再通过所属 tick 调度下一笔，回调内发起的新扣除也进入队尾。在线执行回调运行在玩家所属 tick，终止回调按会话关闭路径交付。 [玩家构造入口](../src/main/java/org/qiuhua/server/module/player/RPGPlayer.java#L220) · [现有下线监听入口](../src/main/java/org/qiuhua/server/module/database/listener/DataBaseListener.java#L22)

### 规划、应用和回滚

`preview` 与正式执行共用规划器。正式执行先确认玩家在线、已登录且资产已加载，再从当前余额和物品槽位重新生成计划。

1. 按币种合并费用，使用 `Math.addExact` 检测总金额溢出。读取余额时使用 `getOrDefault` 保持预检只读。减法采用精确运算，结果必须达到该币种的 `min`。如果减法向下溢出，按资产不足处理。
2. 依费用的来源顺序枚举候选槽。同一位置只生成一个候选项，仓库用实际堆叠数量作为容量。当候选槽集合互相重叠时，将费用项和槽位建成流网络。源点到费用项的容量是所需数量，费用项到符合条件的槽位建立可分配边，槽位到汇点的容量是实际可用数量。通过剩余网络的反向边调整已有分配，以总流量判断是否全部满足。选取方案时按来源优先级与槽位编号排序，同一条件下以费用列表顺序决定。未满足需求的费用项用剩余容量生成缺口。
3. 合并同一个实际槽位上的扣除量。生成每处改动的原值、精确新值及通知明细，提前完成数量、槽位和仓库归属校验。空背包槽写入 `ItemStack.AIR`，空仓库槽保留原槽位编号。

```java
/**
 * 一处已经完成校验的内存变更。
 *
 * @param apply 写入预先构造的新值
 * @param restore 写回原值，能覆盖写入中途发生的异常
 */
record AssetChange(Runnable apply, Runnable restore) {}

/**
 * 在玩家所属 tick 应用已校验的内存变更。
 * 写入和恢复操作只更新资产值，通知在成功返回后统一发布。
 *
 * @param changes 每个币种或实际槽位对应的唯一变更
 * @throws RuntimeException 写入失败时完成反向恢复后重新抛出原异常
 */
static void applyChanges(List<AssetChange> changes) {
    int attempted = 0;
    try {
        while (attempted < changes.size()) {
            AssetChange change = changes.get(attempted++);
            change.apply().run();
        }
    } catch (RuntimeException failure) {
        // 包含最后一次尝试，写入动作可能在完成部分赋值后抛出异常。
        for (int index = attempted - 1; index >= 0; index--) {
            changes.get(index).restore().run();
        }
        throw failure;
    }
}

/**
 * 为一个货币余额创建精确写入和恢复操作。
 *
 * @param wallet 当前玩家的内存余额表
 * @param currencyId 已校验的币种 ID
 * @param before 原值，null 表示原来没有余额条目
 * @param after 扣除后的余额值
 * @return 只包含当前币种写入和恢复的变更
 */
static AssetChange balanceChange(Map<String, Long> wallet, String currencyId,
                                 Long before, long after) {
    return new AssetChange(
            () -> wallet.put(currencyId, after),
            () -> {
                if (before == null) {
                    wallet.remove(currencyId);
                } else {
                    wallet.put(currencyId, before);
                }
            });
}
```

背包可以在 `RPGPlayer` 中接入继承 `PlayerInventory` 的实现，构造后由 Minestom 的初始化流程添加查看者。事务方法使用受控的槽位写入入口。采用现有数组的直接写入能力时，提交后补发槽位刷新和 `InventoryItemChangeEvent`。若涉及当前手持槽，应用前完成装备变更对应的校验，提交后用最终手持物品刷新装备属性和外观。仓库方法在 `ItemSpaceData` 内为指定槽位预先构造新堆叠，应用和恢复只替换同一槽位的堆叠值。普通仓库 UI 继续使用现有存取方法。 [现有背包同步代码](../src/main/java/org/qiuhua/server/module/player/RPGPlayer.java#L335) · [仓库槽位数据](../src/main/java/org/qiuhua/server/module/itemspace/ItemSpaceData.java#L264)

```java
/**
 * 在玩家所属 tick 对同一份内存资产执行正式扣除。
 *
 * @param player 资产所属玩家会话
 * @param costs 入队时固化的费用
 * @return 本次扣除的实际结果
 */
static Result execute(RPGPlayer player, Costs costs) {
    if (!player.isOnline()) {
        return Result.failed(Status.PLAYER_OFFLINE);
    }
    if (!player.getLoginData().isLoginSuccessful() || !player.isDataLoadingComplete()) {
        return Result.failed(Status.PLAYER_NOT_READY);
    }

    Plan plan = AssetPlanner.build(player, costs);
    if (!plan.ready()) {
        return plan.result();
    }
    applyChanges(plan.changes());
    try {
        plan.publishChanges();
    } catch (RuntimeException failure) {
        MSLogger.error(player, "扣除后同步资产失败", failure);
    }
    return plan.result();
}
```

`Plan` 的 `ready()` 表示校验与分配是否都通过。`result()` 返回拒绝结果或与计划对应的成功明细。`changes()` 保存待提交的内存变更。`publishChanges()` 在提交后用计划中的槽位和资产明细通知客户端及监听器。若规划拒绝，变更列表为空。预检在同样的会话校验后读取规划结果，直接返回费用可用情况和缺口。

背包和仓库内部可以按下列方式生成单槽变更。这里的两个方法由规划器在玩家所属 tick 使用。

```java
/** 在 RPGPlayer 初始化时装入的背包实现。普通槽位操作沿用父类。 */
final class TransactionPlayerInventory extends PlayerInventory {
    /**
     * 生成已校验背包槽位的内存变更，供整笔事务应用和恢复。
     *
     * @param slot 已校验的普通背包槽位
     * @param after 扣除后的不可变物品栈，扣空时使用 ItemStack.AIR
     * @return 槽位变更，提交后通知所需的前后值另存入 Plan
     */
    AssetChange planSlotChange(int slot, ItemStack after) {
        ItemStack before = getItemStack(slot);
        return new AssetChange(
                () -> writeSlot(slot, after),
                () -> writeSlot(slot, before));
    }

    /**
     * 在玩家所属 tick 只更新槽位内存。成功后由 Plan 统一同步。
     *
     * @param slot 规划时校验过的槽位
     * @param stack 已准备好的物品栈
     */
    private synchronized void writeSlot(int slot, ItemStack stack) {
        itemStacks[slot] = stack;
    }
}
```

```java
/**
 * 在 ItemSpaceData 内部生成已校验仓库槽位的变更。
 *
 * @param slot 规划时确认存在且含有物品的槽位
 * @param remaining 扣除后的数量，零表示清空该槽
 * @return 使用预先构造的堆叠替换槽位的变更
 */
AssetChange planSlotChange(int slot, int remaining) {
    ItemPile before = itemMap.get(slot);
    ItemPile after = remaining == 0 ? new ItemPile() : new ItemPile(before.itemStack, remaining);
    return new AssetChange(
            () -> itemMap.put(slot, after),
            () -> itemMap.put(slot, before));
}
```

### 独立加币的代码示例

```java
/**
 * 在玩家所属 tick 为已就绪的在线玩家增加指定币种。
 * 合法金额按配置上限封顶，已达上限的请求按成功受理处理。
 *
 * @param player 领取货币的玩家
 * @param currencyId 货币配置中的币种 ID
 * @param amount 正整数发放金额
 * @return 请求是否有效并已处理
 */
public static boolean deposit(RPGPlayer player, String currencyId, long amount) {
    if (!player.isOnline() || !player.isDataLoadingComplete() || amount <= 0) {
        return false;
    }
    CurrencyDefinition definition = CurrencyTypeConfig.definitions.get(currencyId);
    if (definition == null) {
        return false;
    }

    Map<String, Long> wallet = player.getCurrencyMap();
    long current = wallet.getOrDefault(currencyId, 0L);
    long max = definition.getMax();
    if (current >= max) {
        return true;
    }

    long updated;
    try {
        updated = Math.min(Math.addExact(current, amount), max);
    } catch (ArithmeticException overflow) {
        // 发放金额为正，溢出说明数学结果大于可表示的最大余额。
        updated = max;
    }
    wallet.put(currencyId, updated);
    return true;
}
```

扣款规划及加币计算各自以同一次读取的完整币种配置为准。配置可重载时，由加载器构建完整定义后统一发布。扣款排队与加币使用同一个玩家所属 tick 更新余额。 [现有货币定义加载](../src/main/java/org/qiuhua/server/module/currency/config/CurrencyTypeConfig.java#L25)

## 示例

副本入场需要 300 金币、背包里的 1 张门票和某个仓库里的 5 个魔力结晶。如果预检时仓库恰有 5 个结晶，玩家随后移走 2 个，正式提交会返回还缺 2 个结晶，这笔事务的实际扣除为零。资产齐备时，三个来源在同一次提交中扣除，副本按成功结果放行。

## 后续实现验收

| 场景 | 预期 |
| --- | --- |
| 多种货币、背包和仓库均充足 | 一次提交成功，扣除明细与各来源的实际变化一致。 |
| 金币、背包或任一仓库不足 | 返回对应缺口，所有来源的实际扣除为零。 |
| 预检后发生背包或仓库转移 | 正式提交按最新状态检查和分配。 |
| 两项费用可使用同一堆物品 | 单个物品只分配一次，有可行分配时事务可成功。 |
| 同一玩家从多个线程提交扣款 | 按实际入队顺序执行，每笔进入队首时重新检查资产。 |
| 玩家操作和系统任务先后提交 | 两笔进入同一队列，按入队顺序执行。 |
| 前一笔回调提交新事务 | 新事务加入队尾，已入队的请求先执行。 |
| 前一笔回调抛出异常 | 记录异常并清理当前记录，下一笔继续执行。 |
| 写入首个资产后注入故障 | 恢复原币种余额和物品槽位，回调失败后再执行下一笔。 |
| 队列等待期间玩家下线或调度失败 | 等待中的请求收到失败回调，队列释放。 |
| 异步业务发放单币种奖励 | 调度到玩家所属 tick 后更新余额并返回结果。 |
| 加币金额超过 `max` 或会导致 `long` 溢出 | 余额封顶。当前余额已达到或高于 `max` 时，实际增加量为零。 |
| 独立加币在等待中的扣款之前执行 | 扣款轮到时按加币后的余额重新校验。 |

行为验证在实现后通过项目 `test` 模块的 IDEA 固定运行入口执行。
