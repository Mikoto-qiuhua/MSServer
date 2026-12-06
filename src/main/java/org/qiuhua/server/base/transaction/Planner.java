package org.qiuhua.server.base.transaction;

import net.minestom.server.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.module.currency.CurrencyDefinition;
import org.qiuhua.server.module.currency.config.CurrencyTypeConfig;
import org.qiuhua.server.module.itemlib.ItemManager;
import org.qiuhua.server.module.itemspace.ItemSpaceData;
import org.qiuhua.server.module.itemspace.ui.ItemSpaceMainUi;
import org.qiuhua.server.module.player.RPGPlayer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 扣款规划器。预检与正式执行共用同一套只读规划逻辑。
 *
 * <p>物品只按物品库 ID 匹配。每个物品费用按“背包优先、仓库其次”的顺序分配，
 * 多个费用共用同一槽位时通过统一的已用量记录避免重复扣除。</p>
 */
final class Planner {

    private Planner() {
    }

    /**
     * 按玩家当前的内存资产生成一份扣除计划。
     *
     * @param player 资产所属玩家
     * @param costs 费用快照
     * @return 拒绝计划或可提交计划
     */
    static Plan build(RPGPlayer player, Costs costs) {
        if (costs.currencies().isEmpty() && costs.items().isEmpty()) {
            return Plan.rejected(Status.INVALID_COST, List.of());
        }

        CurrencyCosts currencyCosts = mergeCurrencies(costs);
        if (currencyCosts == null || !validateItemCosts(player, costs.items())) {
            return Plan.rejected(Status.INVALID_COST, List.of());
        }

        Map<SlotKey, Integer> usage = new LinkedHashMap<>();
        List<Shortage> itemShortages = allocateItems(player, costs.items(), usage);

        Map<String, Long> currencyAfter = new LinkedHashMap<>();
        List<Shortage> currencyShortages = checkCurrencies(player, currencyCosts, currencyAfter);
        if (!currencyShortages.isEmpty() || !itemShortages.isEmpty()) {
            List<Shortage> shortages = new ArrayList<>(currencyShortages);
            shortages.addAll(itemShortages);
            return Plan.rejected(Status.INSUFFICIENT, shortages);
        }

        return buildSuccessPlan(player, currencyCosts, currencyAfter, usage);
    }

    /**
     * 校验并合并货币费用，同时固化本次规划使用的币种定义。
     *
     * @return 按首次出现顺序合并的币种费用，非法时返回 null
     */
    private static CurrencyCosts mergeCurrencies(Costs costs) {
        Map<String, Long> merged = new LinkedHashMap<>();
        Map<String, CurrencyDefinition> definitions = new LinkedHashMap<>();
        for (CurrencyCost cost : costs.currencies()) {
            if (cost == null || cost.currencyId() == null || cost.amount() <= 0) {
                return null;
            }
            CurrencyDefinition definition = CurrencyTypeConfig.definitions.get(cost.currencyId());
            if (definition == null) {
                return null;
            }
            definitions.put(cost.currencyId(), definition);
            try {
                merged.merge(cost.currencyId(), cost.amount(), Math::addExact);
            } catch (ArithmeticException overflow) {
                return null;
            }
        }
        return new CurrencyCosts(merged, definitions);
    }

    /**
     * 校验物品费用的物品 ID、数量和来源配置。
     */
    private static boolean validateItemCosts(RPGPlayer player, List<ItemCost> itemCosts) {
        for (ItemCost cost : itemCosts) {
            if (cost == null || cost.itemId() == null || cost.itemId().isBlank()
                    || cost.amount() <= 0 || (!cost.backpack() && !cost.warehouse())) {
                return false;
            }
            if (cost.warehouse() && cost.warehouseId() != null
                    && !player.getItemSpaceMap().containsKey(cost.warehouseId())) {
                return false;
            }
        }
        return true;
    }

    /**
     * 按费用顺序分配物品，背包优先于仓库。
     *
     * @return 未能满足的物品费用缺口
     */
    private static List<Shortage> allocateItems(RPGPlayer player, List<ItemCost> itemCosts,
                                                Map<SlotKey, Integer> usage) {
        List<Shortage> shortages = new ArrayList<>();
        for (ItemCost cost : itemCosts) {
            int remaining = cost.amount();
            if (cost.backpack()) {
                remaining = allocateBackpack(player, cost, remaining, usage);
            }
            if (remaining > 0 && cost.warehouse()) {
                remaining = allocateWarehouses(player, cost, remaining, usage);
            }
            if (remaining > 0) {
                shortages.add(new Shortage.ItemShortage(cost, cost.amount(),
                        cost.amount() - remaining, remaining));
            }
        }
        return shortages;
    }

    /**
     * 从普通背包槽位扣除，排除映射槽、装备槽、副手和光标。
     *
     * @return 仍未满足的数量
     */
    private static int allocateBackpack(RPGPlayer player, ItemCost cost, int remaining,
                                        Map<SlotKey, Integer> usage) {
        TransactionPlayerInventory inventory = player.getTransactionInventory();
        Set<Integer> mappedSlots = player.getMappedInventorySlots();
        for (int slot = 0; slot < inventory.getInnerSize() && remaining > 0; slot++) {
            if (mappedSlots.contains(slot)) {
                continue;
            }
            ItemStack itemStack = inventory.getItemStack(slot);
            if (itemStack == null || itemStack.isAir() || !cost.itemId().equals(ItemManager.getItemId(itemStack))) {
                continue;
            }
            SlotKey key = new SlotKey(null, slot);
            int available = itemStack.amount() - usage.getOrDefault(key, 0);
            if (available <= 0) {
                continue;
            }
            int take = Math.min(remaining, available);
            usage.put(key, usage.getOrDefault(key, 0) + take);
            remaining -= take;
        }
        return remaining;
    }

    /**
     * 从仓库槽位扣除。未指定仓库时按玩家仓库顺序查找全部仓库。
     *
     * @return 仍未满足的数量
     */
    private static int allocateWarehouses(RPGPlayer player, ItemCost cost, int remaining,
                                          Map<SlotKey, Integer> usage) {
        for (ItemSpaceData space : resolveWarehouses(player, cost.warehouseId())) {
            if (remaining <= 0) {
                break;
            }
            List<Integer> slotIds = new ArrayList<>(space.getItemMap().keySet());
            Collections.sort(slotIds);
            for (int slot : slotIds) {
                if (remaining <= 0) {
                    break;
                }
                ItemSpaceData.SlotSnapshot snapshot = space.snapshotSlot(slot);
                if (snapshot == null || !cost.itemId().equals(ItemManager.getItemId(snapshot.itemStack()))) {
                    continue;
                }
                SlotKey key = new SlotKey(space.getSpaceUUID(), slot);
                int available = snapshot.amount() - usage.getOrDefault(key, 0);
                if (available <= 0) {
                    continue;
                }
                int take = Math.min(remaining, available);
                usage.put(key, usage.getOrDefault(key, 0) + take);
                remaining -= take;
            }
        }
        return remaining;
    }

    /**
     * 解析本次费用允许使用的仓库范围。
     */
    private static Iterable<ItemSpaceData> resolveWarehouses(RPGPlayer player, @Nullable UUID warehouseId) {
        if (warehouseId != null) {
            ItemSpaceData space = player.getItemSpaceMap().get(warehouseId);
            return space == null ? List.of() : List.of(space);
        }
        return player.getItemSpaceMap().values();
    }

    /**
     * 检查货币余额是否满足全部费用以及币种最小值。
     */
    private static List<Shortage> checkCurrencies(RPGPlayer player, CurrencyCosts currencyCosts,
                                                  Map<String, Long> currencyAfter) {
        List<Shortage> shortages = new ArrayList<>();
        Map<String, Long> wallet = player.getCurrencyMap();
        for (Map.Entry<String, Long> entry : currencyCosts.amounts().entrySet()) {
            CurrencyDefinition definition = currencyCosts.definitions().get(entry.getKey());
            long current = wallet.getOrDefault(entry.getKey(), 0L);
            long amount = entry.getValue();
            long spendable = spendable(current, definition.getMin());
            if (amount > spendable) {
                shortages.add(new Shortage.CurrencyShortage(entry.getKey(), amount, spendable,
                        amount - spendable));
                continue;
            }
            try {
                currencyAfter.put(entry.getKey(), Math.subtractExact(current, amount));
            } catch (ArithmeticException underflow) {
                // 减法向下溢出时按资产不足处理
                shortages.add(new Shortage.CurrencyShortage(entry.getKey(), amount, 0, amount));
            }
        }
        return shortages;
    }

    /**
     * 计算扣除后仍满足币种最小值的最大可扣金额。
     */
    private static long spendable(long current, long min) {
        long spendable;
        try {
            spendable = Math.subtractExact(current, min);
        } catch (ArithmeticException overflow) {
            spendable = Long.MAX_VALUE;
        }
        return Math.max(spendable, 0L);
    }

    /**
     * 生成币种与每个实际槽位的唯一变更，并准备提交后的通知动作。
     */
    private static Plan buildSuccessPlan(RPGPlayer player, CurrencyCosts currencyCosts,
                                         Map<String, Long> currencyAfter,
                                         Map<SlotKey, Integer> usage) {
        List<AssetChange> changes = new ArrayList<>();
        List<Runnable> publications = new ArrayList<>();
        List<Deduction> deductions = new ArrayList<>();
        Map<String, Long> wallet = player.getCurrencyMap();
        TransactionPlayerInventory inventory = player.getTransactionInventory();

        for (Map.Entry<String, Long> entry : currencyCosts.amounts().entrySet()) {
            Long before = wallet.get(entry.getKey());
            long after = currencyAfter.get(entry.getKey());
            changes.add(TransactionExecutor.balanceChange(wallet, entry.getKey(), before, after));
            deductions.add(new Deduction.CurrencyDeduction(entry.getKey(), entry.getValue()));
        }

        for (Map.Entry<SlotKey, Integer> entry : usage.entrySet()) {
            SlotKey key = entry.getKey();
            int used = entry.getValue();
            if (key.warehouseId() == null) {
                ItemStack before = inventory.getItemStack(key.slot());
                int remaining = before.amount() - used;
                if (remaining < 0) {
                    return Plan.rejected(Status.EXECUTION_ERROR, List.of());
                }
                ItemStack after = remaining == 0 ? ItemStack.AIR : before.withAmount(remaining);
                changes.add(inventory.planSlotChange(key.slot(), after));
                publications.add(() -> inventory.publishSlotChange(key.slot(), before, after));
                deductions.add(new Deduction.ItemDeduction(null, key.slot(),
                        ItemManager.getItemId(before), used));
            } else {
                ItemSpaceData space = player.getItemSpaceMap().get(key.warehouseId());
                ItemSpaceData.SlotSnapshot before = space == null ? null : space.snapshotSlot(key.slot());
                if (before == null || used > before.amount()) {
                    return Plan.rejected(Status.EXECUTION_ERROR, List.of());
                }
                int remaining = before.amount() - used;
                ItemStack after = remaining == 0 ? ItemStack.AIR : before.itemStack();
                changes.add(new AssetChange(
                        () -> space.setSlot(key.slot(), after, remaining),
                        () -> space.restoreSlot(key.slot(), before)));
                UUID spaceId = key.warehouseId();
                publications.add(() -> ItemSpaceMainUi.refreshSlot(player, spaceId, key.slot()));
                deductions.add(new Deduction.ItemDeduction(spaceId, key.slot(),
                        ItemManager.getItemId(before.itemStack()), used));
            }
        }
        return Plan.success(changes, publications, deductions);
    }

    /**
     * 一个物理槽位的唯一标识。{@code warehouseId} 为 null 表示普通背包。
     */
    private record SlotKey(@Nullable UUID warehouseId, int slot) {
    }

    /**
     * 本次规划使用的币种费用与定义快照。
     *
     * @param amounts 按首次出现顺序合并的币种费用
     * @param definitions 校验时读取到的币种定义
     */
    private record CurrencyCosts(Map<String, Long> amounts,
                                 Map<String, CurrencyDefinition> definitions) {
    }
}
