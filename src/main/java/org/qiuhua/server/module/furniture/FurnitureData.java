package org.qiuhua.server.module.furniture;

import lombok.Getter;

/**
 * 家具物品组件数据。
 */
public class FurnitureData {

    /** 家具数据结构版本。 */
    @Getter
    private final int schemaVersion;

    /** 家具标识。 */
    @Getter
    private final String furnitureId;

    /**
     * 创建家具物品组件数据。
     *
     * @param schemaVersion 数据结构版本
     * @param furnitureId 家具标识
     */
    public FurnitureData(int schemaVersion, String furnitureId) {
        this.schemaVersion = schemaVersion;
        this.furnitureId = furnitureId;
    }
}
