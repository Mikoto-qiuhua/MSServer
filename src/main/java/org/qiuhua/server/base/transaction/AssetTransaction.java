package org.qiuhua.server.base.transaction;


import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minestom.server.MinecraftServer;
import net.minestom.server.inventory.PlayerInventory;
import net.minestom.server.inventory.TransactionOption;
import net.minestom.server.item.ItemStack;
import org.qiuhua.server.base.transaction.event.AssetTransactionCompletedEvent;
import org.qiuhua.server.module.itemlib.ItemManager;
import org.qiuhua.server.module.itemspace.ItemSpaceData;
import org.qiuhua.server.module.itemspace.ItemSpaceManager;
import org.qiuhua.server.module.player.PlayerState;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.player.currency.CurrencyData;
import org.qiuhua.server.module.player.database.AssetLogDataModule;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * 一次玩家资产发放或扣除事务。调用方先配置货币、物品和存放位置，再提交给玩家的会话队列。
 * 已入队的事务在玩家所属的 tick 执行。执行过程中可能部分完成，结果会保留已完成的操作明细。
 */
public class AssetTransaction {


    /** 事务对玩家资产的操作方向。 */
    public enum Type{
        /** 向玩家发放资产。 */
        GIVE,
        /** 从玩家扣除资产。 */
        TAKE
    }

    /**
     * 本次事务的操作方向。
     */
    private final Type type;


    /**
     * 资产所属玩家，也是事务队列的所属玩家。
     */
    private final RPGPlayer rpgPlayer;


    /**
     * 是否允许使用普通背包。发放时优先尝试放入背包，扣除时优先使用背包存量。
     */
    @Getter @Setter @Accessors(chain=true)
    private boolean backpack = true;

    /**
     * 是否允许使用物品空间。发放时尝试自动存入，扣除时用物品空间补足缺口。
     */
    @Getter @Setter @Accessors(chain=true)
    private boolean itemSpace = true;

    /**
     * 待操作的货币数量，按货币 ID 累加。
     */
    private final Map<String, Long> currencies = new HashMap<>();

    /**
     * 待操作的物品数量，按物品库 ID 累加并保留首次添加顺序。
     */
    private final Map<String, Integer> items = new LinkedHashMap<>();

    /**
     * 发放时根据物品库 ID 生成的物品堆，用于投放到背包或物品空间。
     */
    private final List<ItemStack> itemStacks = new ArrayList<>();

    /**
     * 发起本次事务的业务来源，用于货币操作和资产日志。
     */
    @Getter
    private final AssetOperation assetOperation;


    /**
     * 为指定玩家创建待配置的资产事务。背包和物品空间默认启用。
     *
     * @param rpgPlayer 资产所属玩家
     * @param assetOperation 操作来源
     * @param type 发放或扣除
     */
    public AssetTransaction(RPGPlayer rpgPlayer, AssetOperation assetOperation, AssetTransaction.Type type) {
        // 保存事务上下文，资产明细由调用方在提交前添加。
        this.rpgPlayer = rpgPlayer;
        this.assetOperation = assetOperation;
        this.type = type;
    }


    /**
     * 将货币数量加入本次事务，同一货币的数量累计。
     *
     * @param currencyId 货币 ID
     * @param amount 发放或扣除的数量，非正数会被忽略
     * @return 当前事务，便于链式调用
     * @throws ArithmeticException 累计数量超出 long 范围
     */
    public AssetTransaction addCurrency(String currencyId, long amount) {
        // 只合并正数请求，累加时检查溢出。
        if(amount > 0){
            currencies.merge(currencyId, amount, Math::addExact);
        }
        return this;
    }

    /**
     * 将物品数量加入本次事务，同一物品的数量累计。
     *
     * @param itemId 物品库 ID
     * @param amount 发放或扣除的数量，非正数会被忽略
     * @return 当前事务，便于链式调用
     * @throws ArithmeticException 累计数量超出 int 范围
     */
    public AssetTransaction addItem(String itemId, int amount) {
        // 累加相同物品的数量，其处理位置沿用首次添加顺序。
        if(amount > 0){
            items.merge(itemId, amount, Math::addExact);
        }
        return this;
    }


    /**
     * 按当前余额和已启用的物品来源预检扣除需求。预检不扣除资产，也不触发扣除事件。
     *
     * @return 预检是否通过及发现的缺口。玩家离线或未就绪时返回不可执行，缺口列表为空
     */
    public Preview deductPreview() {
        // 玩家离线或资产数据未就绪时跳过逐项检查。
        if(!rpgPlayer.isOnline() || rpgPlayer.getPlayerState() != PlayerState.Ready){
            return new Preview(false, List.of());
        }
        // 汇总货币和物品的缺口。没有缺口时通过预检。
        List<Shortage> shortages = checkCurrencies();
        shortages.addAll(checkItems());
        return new Preview(shortages.isEmpty(), shortages);
    }


    /**
     * 提交发放或扣除事务，使用始终通过的业务检查。
     *
     * @param callback 接收本次事务的结果，调用线程规则与带业务检查的重载相同
     */
    public void submit(Consumer<Result> callback) {
        // 通过同一队列处理执行、日志提交和结果回调。
        submit(() -> true, callback);

    }

    /**
     * 提交事务。正常出队时，业务检查、资产操作、日志提交和结果回调在同一玩家 tick 内执行。
     * 入队被拒绝或调度失败时，由提交线程回调。待执行事务被取消或随会话关闭时，
     * 由处理取消或关闭的线程回调。非玩家 tick 上的回调只能处理结果。
     *
     * @param preCheck 执行前的业务检查，返回 false 时结束本次事务
     * @param callback 接收本次事务的结果
     */
    public void submit(BooleanSupplier preCheck, Consumer<Result> callback) {
        AssetTransactionQueue queue = rpgPlayer.getAssetTransactionQueue();
        UUID transactionId = UUID.randomUUID();
        queue.submit(this, () -> {
            // 在实际执行后提交一条汇总日志，再将结果交给队列回调。
            Result result = execute(queue, preCheck);
            AssetLogDataModule.record(rpgPlayer, transactionId, type, assetOperation, result);
            MinecraftServer.getGlobalEventHandler().call(
                    new AssetTransactionCompletedEvent(rpgPlayer, transactionId, type, assetOperation, result));
            return result;
        }, callback);
    }

    /**
     * 取消已入队且尚未开始的事务。成功时在调用线程立即回调 CANCELLED，回调只处理取消结果。
     *
     * @return 成功从队列移除时返回 true
     */
    public boolean cancel() {
        // 由队列查找并移除尚未开始的任务，移除成功后由队列触发回调。
        return rpgPlayer.getAssetTransactionQueue().cancel(this);
    }

    /**
     * 在玩家 tick 内校验并执行本次发放或扣除，汇总实际操作和缺口。
     *
     * @param queue 玩家当前会话的事务队列
     * @param preCheck 执行前的业务检查
     * @return 本次执行的状态、缺口及成功明细
     */
    private Result execute(AssetTransactionQueue queue, BooleanSupplier preCheck) {
        // 出队后复核玩家会话和资产数据状态。
        if(queue.isOffline()){
            return Result.failed(Status.PLAYER_OFFLINE);
        }
        if(rpgPlayer.getPlayerState() != PlayerState.Ready){
            return Result.failed(Status.PLAYER_NOT_READY);
        }

        try{
            // 先检查业务条件，扣除事务再按当前存量执行资产预检。
            if(!preCheck.getAsBoolean()) return Result.failed(Status.PRECHECK_FAILED);

            if(this.type == AssetTransaction.Type.TAKE){
                Preview preview = deductPreview();
                // 预检期间会话若已关闭，按离线处理。预检未通过时结束扣除。
                if (queue.isOffline()) return Result.failed(Status.PLAYER_OFFLINE);
                if(!preview.executable()){
                    return new Result(Status.INSUFFICIENT, preview.shortages(), new ArrayList<>());
                }
            }

        }catch(Exception e){
            MSLogger.error(rpgPlayer, "资产事务前置检查失败", e);
            return Result.failed(Status.EXECUTION_ERROR);
        }

        // 分别累积已完成的操作和缺口，供结果回调和资产日志使用。
        List<Operate> operates = new ArrayList<>();
        List<Shortage> shortages = new ArrayList<>();
        CurrencyData currencyData = rpgPlayer.getCurrencyData();
        try {
            if(this.type == AssetTransaction.Type.TAKE){
                // 先逐种扣除货币。首项失败时结束事务并保留已经完成的扣除。
                for(Map.Entry<String, Long> entry : currencies.entrySet()){
                    String currencyId = entry.getKey();
                    long amount = entry.getValue();
                    CurrencyData.CurrencyResult withdraw = currencyData.withdrawWithResult(currencyId, amount, assetOperation);
                    if (withdraw == null || withdraw.shortage() != null) {
                        // 有扣除结果时沿用货币模块的缺口，否则按原请求和当前余额构造明细。
                        if (withdraw == null) {
                            long balance = currencyData.getBalance(currencyId);
                            shortages.add(new Shortage.CurrencyShortage(currencyId, amount, balance, Math.max(0L, amount - balance)));
                        } else {
                            shortages.add(withdraw.shortage());
                        }
                        MSLogger.warn(rpgPlayer, "扣除资产时出现资产不足,货币 {},数量 {}", currencyId, amount);
                        return new Result(Status.INSUFFICIENT, shortages, operates);
                    }
                    operates.add(withdraw.operate());
                }

                // 货币扣除完成后，按物品首次添加的顺序扣除。出现缺口时立即返回。
                for(Map.Entry<String, Integer> entry : items.entrySet()){
                    String itemId = entry.getKey();
                    int required = entry.getValue();
                    Shortage.ItemShortage shortage = deductItem(itemId, required);
                    if (shortage != null) {
                        shortages.add(shortage);
                        MSLogger.warn(rpgPlayer, "扣除资产时出现资产不足,物品 {},数量 {}", itemId, required);
                        return new Result(Status.INSUFFICIENT, shortages, operates);
                    }
                    operates.add(new Operate.ItemOperate(itemId, required));
                }
            }else{
                // 逐种发放货币。单种货币发放失败时记录缺口，并继续处理其余资产。
                for(Map.Entry<String, Long> entry : currencies.entrySet()){
                    String currencyId = entry.getKey();
                    long amount = entry.getValue();
                    CurrencyData.CurrencyResult deposit = currencyData.depositWithResult(currencyId, amount, assetOperation);
                    if (deposit == null) {
                        shortages.add(new Shortage.CurrencyShortage(currencyId, 0, currencyData.getBalance(currencyId), amount));
                        MSLogger.warn(rpgPlayer, "添加资产时失败,货币 {},数量 {}", currencyId, amount);
                        continue;
                    }

                    // 正数到账量计入成功明细，超上限部分沿用货币模块提供的缺口。
                    if (deposit.operate().amount() > 0) {
                        operates.add(deposit.operate());
                    }
                    if (deposit.shortage() != null) {
                        shortages.add(deposit.shortage());
                    }
                }

                // 根据物品库 ID 生成物品堆，无法生成时记录该物品的缺口。
                items.forEach((itemId, amount) -> {

                    List<ItemStack> items = ItemManager.create(itemId, amount, rpgPlayer);
                    if(items == null || items.isEmpty() || items.getFirst() == ItemStack.AIR){
                        shortages.add(new Shortage.ItemShortage(itemId, amount, 0, amount));
                    }else {
                        itemStacks.addAll(items);
                    }
                });


                // 默认将生成的物品堆全部列为待存入物品空间的余量。
                List<ItemStack> remainingItems = new ArrayList<>(itemStacks);
                if(isBackpack()){
                    // 优先尝试放入背包，用返回的余量计算实际入包数量。
                    List<ItemStack> leftovers = rpgPlayer.getInventory().addItemStacks(itemStacks, TransactionOption.ALL);
                    remainingItems.clear();
                    for (int index = 0; index < itemStacks.size(); index++) {
                        ItemStack itemStack = itemStacks.get(index);
                        ItemStack leftover = leftovers.get(index);
                        int added = itemStack.amount();
                        if (!leftover.isAir()) {
                            remainingItems.add(leftover);
                            added -= leftover.amount();
                        }
                        if (added <= 0 || itemStack.isAir()) continue;

                        // 具有物品库 ID 的入包物品才计入成功明细。
                        String itemId = ItemManager.getItemId(itemStack);
                        if (itemId != null) {
                            operates.add(new Operate.ItemOperate(itemId, added));
                        }
                    }
                }


                // 将剩余物品尝试存入开启自动拾取的物品空间，未存入时记录缺口。
                for(ItemStack itemStack : remainingItems){
                    if (itemStack.isAir()) continue;

                    String itemId = ItemManager.getItemId(itemStack);
                    int amount = itemStack.amount();

                    if(isItemSpace()){
                        Map.Entry<ItemSpaceData, Integer> result = ItemSpaceManager.autoAddItem(rpgPlayer, itemStack);
                        if(result != null){
                            operates.add(new Operate.ItemOperate(itemId, amount));
                        }else {
                            shortages.add(new Shortage.ItemShortage(itemId, amount, 0, amount));
                        }
                    }else {
                        shortages.add(new Shortage.ItemShortage(itemId, amount, 0, amount));
                    }
                }
            }

        } catch (RuntimeException ex) {
            // 执行异常时将已经收集的成功明细和缺口随错误状态返回。
            MSLogger.error(rpgPlayer, "操作资产时发生异常", ex);
            return new Result(Status.EXECUTION_ERROR, shortages, operates);
        }

        // 发放可能同时有成功和缺口明细。有任何缺口时整体状态为资产不足。
        return new Result(shortages.isEmpty() ? Status.SUCCESS : Status.INSUFFICIENT, shortages, operates);
    }

    /**
     * 按已启用的来源扣除一种物品。优先使用普通背包存量，再由物品空间补足。
     *
     * @param itemId 物品库 ID
     * @param required 需要扣除的数量
     * @return 足额扣除时返回 null，否则返回该物品的缺口
     */
    private Shortage.ItemShortage deductItem(String itemId, int required) {
        // 缺少物品库 ID 时无法匹配库存，整笔需求记为缺口。
        if (itemId == null) return new Shortage.ItemShortage(null, required, 0, required);

        PlayerInventory inventory = rpgPlayer.getInventory();
        List<BackpackSlotUpdate> updates = new ArrayList<>();
        int remaining = required;
        if (backpack) {
            // 扫描普通背包并暂存扣减后的槽位内容。
            Set<Integer> mappedSlots = rpgPlayer.getMappedInventorySlots();
            for (int slot = 0; slot < inventory.getInnerSize() && remaining > 0; slot++) {
                ItemStack stack = getBackpackItem(inventory, slot, mappedSlots);
                if (stack.isAir() || !itemId.equals(ItemManager.getItemId(stack))) continue;

                int removed = Math.min(remaining, stack.amount());
                ItemStack updated = removed == stack.amount() ? ItemStack.AIR : stack.withAmount(stack.amount() - removed);
                updates.add(new BackpackSlotUpdate(slot, updated));
                remaining -= removed;
            }
        }

        // 背包不足时尝试从物品空间扣除差额，失败时用可用数量计算缺口。
        if (remaining > 0 && (!itemSpace || !ItemSpaceManager.deductItem(rpgPlayer, itemId, remaining))) {
            long available = required - remaining;
            if (itemSpace) {
                available += ItemSpaceManager.findItemAmounts(rpgPlayer, itemId).totalAmount();
            }
            return new Shortage.ItemShortage(itemId, required, available, Math.max(0, required - available));
        }

        // 背包可足额扣除或物品空间已补足时，才写入暂存的槽位变更。
        for (BackpackSlotUpdate update : updates) {
            inventory.setItemStack(update.slot(), update.stack());
        }
        return null;
    }

    /** 扣除物品时暂存的普通背包槽位及扣减后的内容。 */
    private record BackpackSlotUpdate(int slot, ItemStack stack) {
    }




    /**
     * 按当前余额检查所有待扣除的货币。
     *
     * @return 所有余额不足的货币缺口
     */
    private List<Shortage> checkCurrencies(){
        List<Shortage> shortages = new ArrayList<>();
        // 按原始请求数量比较余额，逐项收集不足部分。
        currencies.forEach((key, value) -> {
            long balance = rpgPlayer.getCurrencyData().getBalance(key);
            if(balance < value){
                Shortage shortage = new Shortage.CurrencyShortage(key, value, balance, value - balance);
                shortages.add(shortage);
            }
        });
        return shortages;
    }

    /**
     * 为 {@link #deductPreview()} 预检物品库存，按来源开关先查普通背包，再按需查物品空间。
     *
     * @return 所有物品缺口明细，每条包含物品 ID、所需数量、可用数量和缺少数量
     */
    private List<Shortage> checkItems() {
        // 没有物品需求时直接返回，省去库存查询。
        if(items.isEmpty()) return List.of();
        List<Shortage> shortages = new ArrayList<>();
        // 启用背包时只扫描一次，汇总本次事务所需的各类物品数量。
        Map<String, Long> backpackAmounts = backpack ? findPlayerItemAmounts() : Map.of();
        for(Map.Entry<String, Integer> entry : items.entrySet()){
            String itemId = entry.getKey();
            int required = entry.getValue();
            // 缺少物品 ID、禁用背包或背包无匹配物品时，背包可用量为 0。
            long available = itemId == null ? 0L : backpackAmounts.getOrDefault(itemId, 0L);
            // 背包存量不足且允许使用物品空间时，再加上物品空间的可用量。
            if (available < required && itemSpace) {
                available += ItemSpaceManager.findItemAmounts(rpgPlayer, itemId).totalAmount();
            }
            // 所需数量减去可用量，得到该物品的缺口。
            if(available < required){
                shortages.add(new Shortage.ItemShortage(itemId, required, available, required - available));
            }
        }
        return shortages;
    }

    /**
     * 按物品库 ID 汇总本次事务所需物品在普通背包中的实际堆叠数量。
     *
     * @return 物品库 ID 到背包可用数量的映射，只包含找到的所需物品
     */
    private Map<String, Long> findPlayerItemAmounts() {
        Map<String, Long> amounts = new HashMap<>();
        PlayerInventory inventory = rpgPlayer.getInventory();
        Set<Integer> mappedSlots = rpgPlayer.getMappedInventorySlots();
        // 遍历快捷栏和主背包，将映射为自定义物品槽的位置按空槽处理。
        for(int slot = 0; slot < inventory.getInnerSize(); slot++){
            ItemStack itemStack = getBackpackItem(inventory, slot, mappedSlots);
            if (itemStack.isAir()) continue;

            // 按物品库 ID 匹配本次需求，并累加不同槽位中的堆叠数量。
            String itemId = ItemManager.getItemId(itemStack);
            if(itemId != null && items.containsKey(itemId)) {
                amounts.merge(itemId, (long) itemStack.amount(), Long::sum);
            }
        }
        return amounts;
    }

    /**
     * 读取可计入普通背包存量的物品。同一规则供预检和实际扣除使用。
     *
     * @param inventory 玩家背包
     * @param slot 要读取的槽位
     * @param mappedSlots 已映射为自定义物品槽的槽位集合
     * @return 普通背包槽位的内容，已映射的槽位按空槽返回
     */
    private static ItemStack getBackpackItem(PlayerInventory inventory, int slot, Set<Integer> mappedSlots) {
        // 将自定义槽排除在普通背包的预检和扣除范围之外。
        return mappedSlots.contains(slot) ? ItemStack.AIR : inventory.getItemStack(slot);
    }
}
