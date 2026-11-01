package org.qiuhua.server.module.furniture;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.module.furniture.entity.FurnitureModelEntity;
import org.qiuhua.server.module.furniture.listener.FurnitureListener;
import org.qiuhua.server.module.itemlib.ItemDefinition;
import org.qiuhua.server.module.itemlib.ItemManager;
import org.qiuhua.server.utils.logger.MSLogger;

public class FurnitureManager {

    public static void init() {
        new FurnitureListener();
    }

    /**
     * 获取一个家具物品
     * @param furnitureId
     * @return
     */
    public static ItemStack getFurnitureItem(String furnitureId) {
        ItemDefinition definition = getFurnitureDefinition(furnitureId);
        if (definition != null) {
            return ItemManager.create(definition.getId()).stream().findFirst().orElse(ItemStack.AIR);
        }
        MSLogger.warn("尝试获取一个不存在的家具ID {}", furnitureId);
        return ItemStack.AIR;
    }

    /**
     * 获取家具物品编译数据
     * @param furnitureId
     * @return
     */
    @Nullable
    public static FurnitureComponent getFurniture(String furnitureId) {
        ItemDefinition definition = getFurnitureDefinition(furnitureId);
        if (definition != null) {
            return definition.getFurniture();
        }
        MSLogger.warn("尝试获取一个不存在的家具ID {}", furnitureId);
        return null;
    }

    /**
     * 获取这个家具的id
     * @param itemStack
     * @return
     */
    @Nullable
    public static String getFurnitureId(ItemStack itemStack) {
        FurnitureData furnitureData = FurnitureDataCodec.read(itemStack);
        return furnitureData == null ? null : furnitureData.getFurnitureId();
    }

    /**
     * 获取家具物品编译数据
     * @param itemStack
     * @return
     */
    @Nullable
    public static FurnitureComponent getFurniture(ItemStack itemStack) {
        String furnitureId = getFurnitureId(itemStack);
        if (furnitureId == null) {
            return null;
        }
        ItemDefinition definition = ItemManager.getDefinition(ItemManager.getItemId(itemStack));
        if (definition == null || definition.getFurniture() == null) {
            MSLogger.warn("物品库中不存在家具物品 {}", furnitureId);
            return null;
        }
        FurnitureComponent furniture = definition.getFurniture();
        if (!furnitureId.equals(furniture.getId())) {
            MSLogger.warn("家具物品 {} 的组件数据与物品定义不一致", furnitureId);
            return null;
        }
        return furniture;
    }



    /**
     * 放置一个家具
     * @param furnitureId
     * @param instance
     * @param pos
     */
    public static void spawnFurniture(String furnitureId, Instance instance, Pos pos) {
        FurnitureComponent furniture = getFurniture(furnitureId);
        if (furniture == null) {
            return;
        }
        spawnFurniture(furniture, instance, pos);
    }

    /**
     * 放置一个家具
     * @param furniture
     * @param instance
     * @param pos
     */
    public static void spawnFurniture(FurnitureComponent furniture, Instance instance, Pos pos) {
        FurnitureModelEntity furnitureModelEntity = new FurnitureModelEntity(furniture);
        furnitureModelEntity.setInstance(instance, pos);
        MSLogger.debug("在世界 {} 生成了家具 {} 位置 {}", instance.getDimensionName(), furniture.getId(), pos);
    }


    /**
     * 获取家具实体
     * @param entity
     * @return
     */
    @Nullable
    public static FurnitureModelEntity getFurnitureModelEntity(Entity entity) {
        if (entity instanceof FurnitureModelEntity furnitureModelEntity) {
            return furnitureModelEntity;
        } else if (entity instanceof FurnitureModelEntity.ChildEntity childEntity) {
            return childEntity.getParent();
        }
        return null;
    }

    @Nullable
    private static ItemDefinition getFurnitureDefinition(String furnitureId) {
        if (furnitureId == null) {
            return null;
        }
        return ItemManager.items.values().stream()
                .filter(definition -> definition.getFurniture() != null)
                .filter(definition -> furnitureId.equals(definition.getFurniture().getId()))
                .findFirst()
                .orElse(null);
    }

}

