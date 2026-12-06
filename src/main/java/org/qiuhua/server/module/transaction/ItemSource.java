package org.qiuhua.server.module.transaction;

import java.util.UUID;

/**
 * 物品来源。每个背包槽和每个仓库槽都能用位置唯一标识。
 */
public sealed interface ItemSource permits ItemSource.Backpack, ItemSource.Warehouse {

    /**
     * 玩家普通背包。槽位范围和映射槽排除规则由规划器负责。
     */
    record Backpack() implements ItemSource {
    }

    /**
     * 玩家个人仓库。
     *
     * @param spaceId 玩家个人仓库的 UUID
     */
    record Warehouse(UUID spaceId) implements ItemSource {
    }
}
