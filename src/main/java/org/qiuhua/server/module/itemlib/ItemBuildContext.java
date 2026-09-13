package org.qiuhua.server.module.itemlib;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.random.RandomGenerator;

import lombok.Getter;
import org.qiuhua.server.module.itemlib.node.NodeResolutionContext;
import org.qiuhua.server.module.player.RPGPlayer;

/**
 * 创建物品时的运行时上下文。
 */
public class ItemBuildContext {

    /** 物品 ID。 */
    @Getter
    private final String itemId;

    /** 物品数量。 */
    @Getter
    private final int amount;

    /** 可选角色玩家。 */
    @Getter
    private final RPGPlayer player;

    /** 临时变量。 */
    @Getter
    private final Map<String, String> variables;

    /** 本次创建随机源。 */
    @Getter
    private final RandomGenerator random;

    /** 初始物品实例数据。 */
    @Getter
    private final ItemData itemData;

    /** 节点解析模式。 */
    @Getter
    private final NodeResolutionContext.ParseMode parseMode;

    /** 刷新模式（仅 REFRESH 解析时有意义）。 */
    @Getter
    private final ItemUpdatePolicy refreshMode;

    /**
     * 创建物品构建上下文。
     *
     * @param itemId 物品 ID
     * @param amount 物品数量
     * @param player 角色玩家
     * @param variables 临时变量
     * @param random 本次创建随机源
     * @param itemData 初始物品实例数据
     * @param parseMode 节点解析模式
     * @param refreshMode 刷新模式
     */
    public ItemBuildContext(String itemId, int amount, RPGPlayer player, Map<String, String> variables,
                            RandomGenerator random, ItemData itemData, NodeResolutionContext.ParseMode parseMode,
                            ItemUpdatePolicy refreshMode) {
        this.itemId = itemId;
        this.amount = amount;
        this.player = player;
        this.variables = new LinkedHashMap<>(variables == null ? Map.of() : variables);
        this.random = random == null ? RandomGenerator.getDefault() : random;
        this.itemData = itemData;
        this.parseMode = parseMode == null ? NodeResolutionContext.ParseMode.CREATE : parseMode;
        this.refreshMode = refreshMode == null ? ItemUpdatePolicy.PRESERVE_DATA : refreshMode;
    }

    /**
     * 创建物品构建上下文（不指定刷新模式，默认保留数据）。
     *
     * @param itemId 物品 ID
     * @param amount 物品数量
     * @param player 角色玩家
     * @param variables 临时变量
     * @param random 本次创建随机源
     * @param itemData 初始物品实例数据
     * @param parseMode 节点解析模式
     */
    public ItemBuildContext(String itemId, int amount, RPGPlayer player, Map<String, String> variables,
                            RandomGenerator random, ItemData itemData, NodeResolutionContext.ParseMode parseMode) {
        this(itemId, amount, player, variables, random, itemData, parseMode, ItemUpdatePolicy.PRESERVE_DATA);
    }
}
