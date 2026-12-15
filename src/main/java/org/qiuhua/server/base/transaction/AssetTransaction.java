package org.qiuhua.server.base.transaction;


import lombok.Getter;
import net.minestom.server.inventory.PlayerInventory;
import net.minestom.server.item.ItemStack;
import org.qiuhua.server.module.itemlib.ItemManager;
import org.qiuhua.server.module.itemspace.ItemSpaceManager;
import org.qiuhua.server.module.player.PlayerState;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * 一次玩家资产扣除事务。可在任意业务位置创建并执行。
 */
public class AssetTransaction {

    /**
     * 持有的玩家对象
     */
    private final RPGPlayer rpgPlayer;


    /**
     * 是否在背包扣除
     */
    @Getter
    private boolean backpack = true;

    /**
     * 是否在物品空间中扣除
     */
    @Getter
    private boolean itemSpace = true;

    /**
     * 持有的货币扣除列表
     */
    private final Map<String, Long> currencies = new HashMap<>();

    /**
     * 持有的物品扣除列表
     */
    private final Map<String, Integer> items = new LinkedHashMap<>();

    /**
     * 提交后冻结费用和扣除来源，由当前实例的锁保护。
     */
    private boolean submitted;

    /**
     * 本次操作的来源
     */
    @Getter
    private AssetOperation assetOperation = AssetOperation.SYSTEM;

    /**
     * 构造一个资产事务
     * @param rpgPlayer 玩家对象
     */
    public AssetTransaction(RPGPlayer rpgPlayer) {
        this.rpgPlayer = rpgPlayer;
    }

    public AssetTransaction(RPGPlayer rpgPlayer, AssetOperation assetOperation) {
        this.rpgPlayer = rpgPlayer;
        this.assetOperation = assetOperation;
    }


    /**
     * 设置是否从普通背包扣除。
     */
    public AssetTransaction setBackpack(boolean backpack) {
        if(submitted) return this;
        this.backpack = backpack;
        return this;
    }

    /**
     * 设置是否从物品空间扣除。
     */
    public AssetTransaction setItemSpace(boolean itemSpace) {
        if(submitted) return this;
        this.itemSpace = itemSpace;
        return this;
    }

    /**
     * 添加一种货币费用
     * 同一种货币的累计费用必须在 long 范围内。
     * @param currencyId
     * @param amount
     * @return
     * @throws ArithmeticException 累计费用超过 long 上限
     */
    public AssetTransaction addCurrency(String currencyId, long amount) {
        if(amount <= 0 || submitted) return this;
        currencies.merge(currencyId, amount, Math::addExact);
        return this;
    }

    /**
     * 添加一种物品费用
     * 同一种物品的累计费用必须在 int 范围内。
     * @param itemId
     * @param amount
     * @return
      * @throws ArithmeticException 累计费用超过 int 上限
     * @throws IllegalStateException 事务已提交
     */
    public AssetTransaction addItem(String itemId, int amount) {
        if(amount <= 0 || submitted) return this;
        items.merge(itemId, amount, Math::addExact);
        return this;
    }


    /**
     * 在玩家所属 tick 检查是否满足扣除所需的资产
     * @return 返回检查结果
     */
    public Preview preview() {
        if(!rpgPlayer.isOnline() || rpgPlayer.getPlayerState() != PlayerState.Ready){
            return new Preview(false, List.of());
        }
        List<Shortage> shortages = checkCurrencies();
        shortages.addAll(checkItems());
        return new Preview(shortages.isEmpty(), shortages);
    }

    /**
     * 提交本次费用，使用始终通过的业务检查。
     *
     * @param callback 接收扣除结果
     */
    public void submit(Consumer<Result> callback) {
        submit(() -> true, callback);
    }

    /**
     * 冻结当前事务的费用和扣除来源后入队。在线时，业务检查、扣除和结果回调在同一玩家 tick 内执行。
     * 会话关闭时，尚未开始的事务在取消线程收到 PLAYER_OFFLINE。此时回调只能处理结果。
     *
     * @param preCheck 扣费前校验业务目标，返回 false 时结束本次事务
     * @param callback 接收本次事务的结果
     */
    public void submit(BooleanSupplier preCheck, Consumer<Result> callback) {
        Objects.requireNonNull(preCheck, "preCheck");
        Objects.requireNonNull(callback, "callback");
        synchronized (this) {
            if(submitted) return;
            submitted = true;
        }
        AssetTransactionQueue queue = rpgPlayer.getAssetTransactionQueue();
        queue.submit(this, () -> execute(queue, preCheck), callback);
    }

    /**
     * 取消已入队且尚未开始的事务。成功时在调用线程立即回调 CANCELLED，回调只处理取消结果。
     *
     * @return 成功从队列移除时返回 true
     */
    public boolean cancel() {
        return rpgPlayer.getAssetTransactionQueue().cancel(this);
    }

    private Result execute(AssetTransactionQueue queue, BooleanSupplier preCheck) {
        //玩家不在线
        if(queue.isOffline()){
            return Result.failed(Status.PLAYER_OFFLINE);
        }
        if (rpgPlayer.getPlayerState() != PlayerState.Ready) {
            return Result.failed(Status.PLAYER_NOT_READY);
        }

        try {
            boolean passed = preCheck.getAsBoolean();
            // 业务检查可能触发断线，扣除前再次确认会话。
            if (queue.isOffline()) return Result.failed(Status.PLAYER_OFFLINE);
            if (!passed) return Result.failed(Status.PRECHECK_FAILED);
            //检查是否满足扣除资产
            Preview preview = preview();
            if (queue.isOffline()) return Result.failed(Status.PLAYER_OFFLINE);
            //资产不足则返回结果
            if(!preview.executable()){
                return new Result(Status.INSUFFICIENT, preview.shortages(), new ArrayList<>());
            }
        } catch (Exception e) {
            MSLogger.error(rpgPlayer, "资产事务前置检查失败", e);
            return Result.failed(Status.EXECUTION_ERROR);
        }

        List<Deduction> deductions = new ArrayList<>();

        try {
            //尝试扣除货币。
            for (Map.Entry<String, Long> entry : currencies.entrySet()) {
                String currencyId = entry.getKey();
                long amount = entry.getValue();
                if (!rpgPlayer.getCurrencyData().withdraw(currencyId, amount, assetOperation)) {
                    long balance = rpgPlayer.getCurrencyData().getBalance(currencyId);
                    Shortage shortage = new Shortage.CurrencyShortage(currencyId, amount, balance, amount - balance);
                    MSLogger.warn(rpgPlayer, "扣除资产时出现资产不足,货币 {},数量 {}", currencyId, amount);
                    return new Result(Status.INSUFFICIENT, List.of(shortage), deductions);
                }
                deductions.add(new Deduction.CurrencyDeduction(currencyId, amount, rpgPlayer.getCurrencyData().getBalance(currencyId)));
            }

            //按添加顺序扣除物品，首次失败时立即返回已完成的扣除明细。
            for(Map.Entry<String, Integer> entry : items.entrySet()){
                String itemId = entry.getKey();
                int required = entry.getValue();
                Shortage.ItemShortage shortage = deductItem(itemId, required);
                if (shortage != null) {
                    MSLogger.warn(rpgPlayer, "扣除资产时出现资产不足,物品 {},数量 {}", itemId, required);
                    return new Result(Status.INSUFFICIENT, List.of(shortage), deductions);
                }
                deductions.add(new Deduction.ItemDeduction(itemId, required));
            }
        } catch (RuntimeException ex) {
            MSLogger.error(rpgPlayer, "扣除资产时发生异常", ex);
            return new Result(Status.EXECUTION_ERROR, List.of(), deductions);
        }


        return new Result(Status.SUCCESS, List.of(), deductions);
    }

    /**
     * 优先使用普通背包存量。先扣仓库需要补足的部分，成功后才写入背包槽位。
     */
    private Shortage.ItemShortage deductItem(String itemId, int required) {
        if (itemId == null) return new Shortage.ItemShortage(null, required, 0, required);

        PlayerInventory inventory = rpgPlayer.getInventory();
        List<BackpackSlotUpdate> updates = new ArrayList<>();
        int remaining = required;
        if (backpack) {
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

        if (remaining > 0 && (!itemSpace || !ItemSpaceManager.deductItem(rpgPlayer, itemId, remaining))) {
            long available = required - remaining;
            if (itemSpace) {
                available += ItemSpaceManager.findItemAmounts(rpgPlayer, itemId).totalAmount();
            }
            return new Shortage.ItemShortage(itemId, required, available, Math.max(0, required - available));
        }

        for (BackpackSlotUpdate update : updates) {
            inventory.setItemStack(update.slot(), update.stack());
        }
        return null;
    }

    /** 普通背包扣除成功后需要写入的槽位和扣减后的物品。 */
    private record BackpackSlotUpdate(int slot, ItemStack stack) {
    }




    /**
     * 检查货币是否满足扣除需求
     * @return 返回全部不符合的明细
     */
    private List<Shortage> checkCurrencies(){
        List<Shortage> shortages = new ArrayList<>();
        currencies.forEach((key, value) -> {
            //获取余额
            long balance = rpgPlayer.getCurrencyData().getBalance(key);
            //如果余额不足则添加明细
            if(balance < value){
                Shortage shortage = new Shortage.CurrencyShortage(key, value, balance, value - balance);
                shortages.add(shortage);
            }
        });
        return shortages;
    }

    /**
     * 预检本次事务的物品费用，按来源开关先查普通背包，再按需查仓库。
     * 由 {@link #preview()} 在玩家所属 tick 调用，只读取物品数量。
     *
     * @return 所有物品缺口明细，每条包含物品 ID、所需数量、可用数量和缺少数量
     */
    private List<Shortage> checkItems() {
        //没有物品费用时直接返回，省去背包和仓库查询。
        if(items.isEmpty()) return List.of();
        List<Shortage> shortages = new ArrayList<>();
        //启用背包时扫描一次普通背包 为本次事务所需的物品汇总数量。
        Map<String, Long> backpackAmounts = backpack ? findPlayerItemAmounts() : Map.of();
        for(Map.Entry<String, Integer> entry : items.entrySet()){
            String itemId = entry.getKey();
            int required = entry.getValue();
            //禁用背包或背包里没有匹配物品时 可用数量从 0 算起。
            long available = itemId == null ? 0L : backpackAmounts.getOrDefault(itemId, 0L);
            //背包数量不足且允许使用仓库时，将该物品在玩家所有仓库中的总量计入可用数量。
            if (available < required && itemSpace) {
                available += ItemSpaceManager.findItemAmounts(rpgPlayer, itemId).totalAmount();
            }
            //启用来源的合计仍不足时 用所需数量减去可用数量得到缺口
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
        //普通背包的槽位范围包含快捷栏和主背包。跳过映射了自定义物品槽的槽位。
        for(int slot = 0; slot < inventory.getInnerSize(); slot++){
            ItemStack itemStack = getBackpackItem(inventory, slot, mappedSlots);
            if (itemStack.isAir()) continue;

            //使用与仓库一致的物品库 ID 匹配方式，累加同一物品在各槽位的堆叠数量。
            String itemId = ItemManager.getItemId(itemStack);
            if(itemId != null && items.containsKey(itemId)) {
                amounts.merge(itemId, (long) itemStack.amount(), Long::sum);
            }
        }
        return amounts;
    }

    private static ItemStack getBackpackItem(PlayerInventory inventory, int slot, Set<Integer> mappedSlots) {
        return mappedSlots.contains(slot) ? ItemStack.AIR : inventory.getItemStack(slot);
    }
}
