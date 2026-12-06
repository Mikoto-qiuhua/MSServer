package org.qiuhua.server.module.transaction;

import net.minestom.server.item.ItemStack;
import org.qiuhua.server.module.currency.CurrencyDefinition;
import org.qiuhua.server.module.currency.config.CurrencyTypeConfig;
import org.qiuhua.server.module.itemlib.ItemManager;
import org.qiuhua.server.module.itemspace.ItemSpaceData;
import org.qiuhua.server.module.itemspace.ui.ItemSpaceMainUi;
import org.qiuhua.server.module.player.RPGPlayer;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 扣款规划器。预检与正式执行共用同一套只读规划逻辑。
 *
 * <p>货币按币种合并并检查溢出；物品在来源约束下使用最大流分配，避免同一堆物品
 * 被多个需求重复计算，也避免宽泛条件抢占严格条件唯一可用的物品。</p>
 */
final class AssetPlanner {

    private AssetPlanner() {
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
        if (currencyCosts == null) {
            return Plan.rejected(Status.INVALID_COST, List.of());
        }

        Map<UUID, ItemSpaceData> warehouses = validateItems(player, costs.items());
        if (warehouses == null) {
            return Plan.rejected(Status.INVALID_COST, List.of());
        }

        TransactionPlayerInventory inventory = player.getTransactionInventory();
        List<ItemRequirement> requirements = collectRequirements(player, inventory, costs.items(), warehouses);
        Allocation allocation = allocate(requirements);

        Map<String, Long> currencyAfter = new LinkedHashMap<>();
        List<Shortage> currencyShortages = checkCurrencies(player, currencyCosts, currencyAfter);
        if (!currencyShortages.isEmpty() || !allocation.shortages().isEmpty()) {
            List<Shortage> shortages = new ArrayList<>(currencyShortages);
            shortages.addAll(allocation.shortages());
            return Plan.rejected(Status.INSUFFICIENT, shortages);
        }

        return buildSuccessPlan(player, inventory, currencyCosts, currencyAfter,
                allocation, warehouses);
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
     * 校验物品费用的匹配条件、数量和仓库归属。
     *
     * @return 已校验的仓库数据，非法时返回 null
     */
    private static Map<UUID, ItemSpaceData> validateItems(RPGPlayer player, List<ItemCost> itemCosts) {
        Map<UUID, ItemSpaceData> warehouses = new LinkedHashMap<>();
        for (ItemCost cost : itemCosts) {
            if (cost == null || cost.matcher() == null || !cost.matcher().isValid()
                    || cost.amount() <= 0 || cost.sources().isEmpty()) {
                return null;
            }
            for (ItemSource source : cost.sources()) {
                if (source instanceof ItemSource.Warehouse warehouse) {
                    if (warehouse.spaceId() == null) {
                        return null;
                    }
                    ItemSpaceData space = player.getItemSpaceMap().get(warehouse.spaceId());
                    if (space == null) {
                        return null;
                    }
                    warehouses.put(warehouse.spaceId(), space);
                }
            }
        }
        return warehouses;
    }

    /**
     * 按费用与来源顺序枚举候选槽位，同一物理槽位只保留一个候选项。
     */
    private static List<ItemRequirement> collectRequirements(RPGPlayer player,
                                                             TransactionPlayerInventory inventory,
                                                             List<ItemCost> itemCosts,
                                                             Map<UUID, ItemSpaceData> warehouses) {
        Set<Integer> mappedSlots = player.getMappedInventorySlots();
        List<ItemRequirement> requirements = new ArrayList<>(itemCosts.size());
        for (ItemCost cost : itemCosts) {
            LinkedHashMap<SlotKey, Integer> candidates = new LinkedHashMap<>();
            LinkedHashSet<SlotKey> seen = new LinkedHashSet<>();
            for (ItemSource source : cost.sources()) {
                if (source instanceof ItemSource.Backpack) {
                    for (int slot = 0; slot < inventory.getInnerSize(); slot++) {
                        if (mappedSlots.contains(slot)) {
                            continue;
                        }
                        ItemStack itemStack = inventory.getItemStack(slot);
                        if (itemStack == null || itemStack.isAir() || !cost.matcher().matches(itemStack)) {
                            continue;
                        }
                        SlotKey key = new SlotKey(source, slot);
                        if (seen.add(key)) {
                            candidates.put(key, itemStack.amount());
                        }
                    }
                } else if (source instanceof ItemSource.Warehouse warehouse) {
                    ItemSpaceData space = warehouses.get(warehouse.spaceId());
                    List<Integer> slotIds = new ArrayList<>(space.getItemMap().keySet());
                    Collections.sort(slotIds);
                    for (int slot : slotIds) {
                        ItemSpaceData.SlotSnapshot snapshot = space.snapshotSlot(slot);
                        if (snapshot == null || !cost.matcher().matches(snapshot.itemStack())) {
                            continue;
                        }
                        SlotKey key = new SlotKey(source, slot);
                        if (seen.add(key)) {
                            candidates.put(key, snapshot.amount());
                        }
                    }
                }
            }
            requirements.add(new ItemRequirement(cost, candidates));
        }
        return requirements;
    }

    /**
     * 使用最大流在网络中分配物品。费用项和实际槽位分别作为中间节点，
     * 槽位到汇点的容量是实际可用数量，反向网络用于调整已有分配。
     */
    private static Allocation allocate(List<ItemRequirement> requirements) {
        List<SlotKey> slotKeys = new ArrayList<>();
        Map<SlotKey, Integer> slotCapacities = new LinkedHashMap<>();
        for (ItemRequirement requirement : requirements) {
            for (Map.Entry<SlotKey, Integer> entry : requirement.candidates().entrySet()) {
                if (!slotCapacities.containsKey(entry.getKey())) {
                    slotCapacities.put(entry.getKey(), entry.getValue());
                    slotKeys.add(entry.getKey());
                }
            }
        }

        int costCount = requirements.size();
        int slotStart = 2 + costCount;
        int source = 0;
        int sink = 1;
        FlowNetwork network = new FlowNetwork(2 + costCount + slotKeys.size());
        for (int index = 0; index < costCount; index++) {
            network.addEdge(source, 2 + index, requirements.get(index).cost().amount());
        }
        Map<SlotKey, Integer> slotNodes = new LinkedHashMap<>();
        for (int index = 0; index < slotKeys.size(); index++) {
            slotNodes.put(slotKeys.get(index), slotStart + index);
        }
        for (int index = 0; index < costCount; index++) {
            int costNode = 2 + index;
            for (Map.Entry<SlotKey, Integer> entry : requirements.get(index).candidates().entrySet()) {
                network.addEdge(costNode, slotNodes.get(entry.getKey()), entry.getValue());
            }
        }
        for (SlotKey slotKey : slotKeys) {
            network.addEdge(slotNodes.get(slotKey), sink, slotCapacities.get(slotKey));
        }
        network.maxFlow(source, sink);

        long[] allocated = new long[costCount];
        Map<SlotKey, Integer> usage = new LinkedHashMap<>();
        for (int index = 0; index < costCount; index++) {
            for (FlowNetwork.Edge edge : network.edgesFrom(2 + index)) {
                if (edge.to < slotStart) {
                    continue;
                }
                int used = edge.originalCapacity - edge.capacity;
                if (used <= 0) {
                    continue;
                }
                SlotKey key = slotKeys.get(edge.to - slotStart);
                allocated[index] += used;
                usage.merge(key, used, Integer::sum);
            }
        }

        List<Shortage> shortages = new ArrayList<>();
        for (int index = 0; index < costCount; index++) {
            ItemCost cost = requirements.get(index).cost();
            if (allocated[index] < cost.amount()) {
                shortages.add(new Shortage.ItemShortage(cost, cost.amount(), allocated[index],
                        cost.amount() - allocated[index]));
            }
        }
        return new Allocation(usage, List.copyOf(shortages));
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
    private static Plan buildSuccessPlan(RPGPlayer player, TransactionPlayerInventory inventory,
                                         CurrencyCosts currencyCosts, Map<String, Long> currencyAfter,
                                         Allocation allocation, Map<UUID, ItemSpaceData> warehouses) {
        List<AssetChange> changes = new ArrayList<>();
        List<Runnable> publications = new ArrayList<>();
        List<Deduction> deductions = new ArrayList<>();
        Map<String, Long> wallet = player.getCurrencyMap();

        for (Map.Entry<String, Long> entry : currencyCosts.amounts().entrySet()) {
            Long before = wallet.get(entry.getKey());
            long after = currencyAfter.get(entry.getKey());
            changes.add(AssetTransactionExecutor.balanceChange(wallet, entry.getKey(), before, after));
            deductions.add(new Deduction.CurrencyDeduction(entry.getKey(), entry.getValue()));
        }

        for (Map.Entry<SlotKey, Integer> entry : allocation.usage().entrySet()) {
            SlotKey key = entry.getKey();
            int used = entry.getValue();
            if (key.source() instanceof ItemSource.Backpack) {
                ItemStack before = inventory.getItemStack(key.slot());
                int remaining = before.amount() - used;
                if (remaining < 0) {
                    return Plan.rejected(Status.EXECUTION_ERROR, List.of());
                }
                ItemStack after = remaining == 0 ? ItemStack.AIR : before.withAmount(remaining);
                changes.add(inventory.planSlotChange(key.slot(), after));
                publications.add(() -> inventory.publishSlotChange(key.slot(), before, after));
                deductions.add(new Deduction.ItemDeduction(key.source(), key.slot(),
                        ItemManager.getItemId(before), before.material().name(), used));
            } else if (key.source() instanceof ItemSource.Warehouse warehouse) {
                ItemSpaceData space = warehouses.get(warehouse.spaceId());
                ItemSpaceData.SlotSnapshot before = space.snapshotSlot(key.slot());
                if (before == null || used > before.amount()) {
                    return Plan.rejected(Status.EXECUTION_ERROR, List.of());
                }
                int remaining = before.amount() - used;
                ItemStack after = remaining == 0 ? ItemStack.AIR : before.itemStack();
                changes.add(new AssetChange(
                        () -> space.setSlot(key.slot(), after, remaining),
                        () -> space.restoreSlot(key.slot(), before)));
                UUID spaceId = warehouse.spaceId();
                publications.add(() -> ItemSpaceMainUi.refreshSlot(player, spaceId, key.slot()));
                deductions.add(new Deduction.ItemDeduction(key.source(), key.slot(),
                        ItemManager.getItemId(before.itemStack()),
                        before.itemStack().material().name(), used));
            }
        }
        return Plan.success(changes, publications, deductions);
    }

    /**
     * 单个费用项及其候选槽位。候选槽位按来源优先级和槽位编号稳定排列。
     */
    private record ItemRequirement(ItemCost cost, LinkedHashMap<SlotKey, Integer> candidates) {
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

    /**
     * 一个物理槽位的唯一标识。
     */
    private record SlotKey(ItemSource source, int slot) {
    }

    /**
     * 最大流分配结果。
     *
     * @param usage 实际消耗的槽位与数量
     * @param shortages 未满足的费用项
     */
    private record Allocation(Map<SlotKey, Integer> usage, List<Shortage> shortages) {
    }

    /**
     * 带反向边的最大流网络。
     */
    private static final class FlowNetwork {

        private final List<List<Edge>> adjacency;

        private FlowNetwork(int size) {
            adjacency = new ArrayList<>(size);
            for (int index = 0; index < size; index++) {
                adjacency.add(new ArrayList<>());
            }
        }

        private void addEdge(int from, int to, int capacity) {
            Edge forward = new Edge(to, adjacency.get(to).size(), capacity);
            Edge reverse = new Edge(from, adjacency.get(from).size(), 0);
            adjacency.get(from).add(forward);
            adjacency.get(to).add(reverse);
        }

        private List<Edge> edgesFrom(int node) {
            return adjacency.get(node);
        }

        private long maxFlow(int source, int sink) {
            long flow = 0;
            int[] level = new int[adjacency.size()];
            int[] cursor = new int[adjacency.size()];
            while (buildLevels(source, sink, level)) {
                Arrays.fill(cursor, 0);
                int pushed;
                while ((pushed = push(source, sink, Integer.MAX_VALUE, level, cursor)) > 0) {
                    flow += pushed;
                }
            }
            return flow;
        }

        private boolean buildLevels(int source, int sink, int[] level) {
            Arrays.fill(level, -1);
            ArrayDeque<Integer> queue = new ArrayDeque<>();
            level[source] = 0;
            queue.add(source);
            while (!queue.isEmpty()) {
                int node = queue.poll();
                for (Edge edge : adjacency.get(node)) {
                    if (edge.capacity > 0 && level[edge.to] < 0) {
                        level[edge.to] = level[node] + 1;
                        queue.add(edge.to);
                    }
                }
            }
            return level[sink] >= 0;
        }

        private int push(int node, int sink, int limit, int[] level, int[] cursor) {
            if (node == sink) {
                return limit;
            }
            List<Edge> edges = adjacency.get(node);
            for (; cursor[node] < edges.size(); cursor[node]++) {
                Edge edge = edges.get(cursor[node]);
                if (edge.capacity <= 0 || level[edge.to] != level[node] + 1) {
                    continue;
                }
                int pushed = push(edge.to, sink, Math.min(limit, edge.capacity), level, cursor);
                if (pushed > 0) {
                    edge.capacity -= pushed;
                    adjacency.get(edge.to).get(edge.reverseIndex).capacity += pushed;
                    return pushed;
                }
            }
            return 0;
        }

        /**
         * 一条网络边，capacity 为剩余容量。
         */
        private static final class Edge {
            private final int to;
            private final int reverseIndex;
            private final int originalCapacity;
            private int capacity;

            private Edge(int to, int reverseIndex, int capacity) {
                this.to = to;
                this.reverseIndex = reverseIndex;
                this.originalCapacity = capacity;
                this.capacity = capacity;
            }
        }
    }
}
