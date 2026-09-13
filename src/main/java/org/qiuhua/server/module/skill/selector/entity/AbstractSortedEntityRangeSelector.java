package org.qiuhua.server.module.skill.selector.entity;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.concurrent.ThreadLocalRandom;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.selector.IEntitySelector;
import org.qiuhua.server.module.placeholder.PlaceholderInt;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 为球体、圆环和扇形选择器提供公共的排序、数量限制和候选筛选流程。
 */
abstract class AbstractSortedEntityRangeSelector extends AbstractEntityRangeSelector implements IEntitySelector {

    @ConfigField(value = "n", defaultValue = "0")
    private String limit = "0";

    @ConfigField(value = "s", defaultValue = "NEAREST")
    private String sort = "NEAREST";

    private PlaceholderInt limitPlaceholder;

    /**
     * 初始化公共目标筛选配置。
     */
    @Override
    public void init() {
        super.init();
        limitPlaceholder = PlaceholderManager.intValue(limit, 0);
    }

    /**
     * 收集符合具体几何规则的实体并进行排序和数量限制。
     *
     * @param metadata 技能元数据
     * @param center 查询中心
     * @param queryRadius 候选查询半径
     * @return 最终实体目标列表
     */
    protected List<Entity> selectEntitiesInRange(SkillMetadata metadata, Pos center, double queryRadius) {
        Entity caster = metadata.getCaster();
        Collection<Entity> candidates = getNearbyEntities(metadata, center, queryRadius);
        List<Entity> result = new ArrayList<>();
        for (Entity entity : candidates) {
            if (isEntityEligible(caster, entity) && isInShape(entity, metadata, center)) {
                result.add(entity);
            }
        }
        return sortAndLimit(result, center, limitPlaceholder.get(metadata, null));
    }

    /**
     * 判断候选实体是否命中具体选择器的几何区域。
     *
     * @param entity 待判断实体
     * @param metadata 技能元数据
     * @param center 查询中心
     * @return 是否命中几何区域
     */
    protected abstract boolean isInShape(Entity entity, SkillMetadata metadata, Pos center);

    private List<Entity> sortAndLimit(List<Entity> entities, Pos center, int limitValue) {
        if (limitValue <= 0 || entities.size() <= limitValue) {
            List<Entity> result = new ArrayList<>(entities);
            sortResult(result, center);
            return result;
        }
        return switch (sort.toUpperCase()) {
            case "FURTHEST" -> selectFurthest(entities, center, limitValue);
            case "RANDOM" -> selectRandom(entities, limitValue);
            default -> selectNearest(entities, center, limitValue);
        };
    }

    private void sortResult(List<Entity> entities, Pos center) {
        switch (sort.toUpperCase()) {
            case "FURTHEST" -> entities.sort(Comparator.comparingDouble((Entity entity) -> distanceSquared(entity, center)).reversed());
            case "RANDOM" -> java.util.Collections.shuffle(entities);
            default -> entities.sort(Comparator.comparingDouble(entity -> distanceSquared(entity, center)));
        }
    }

    private List<Entity> selectNearest(List<Entity> entities, Pos center, int limitValue) {
        PriorityQueue<Entity> queue = new PriorityQueue<>(limitValue,
                Comparator.comparingDouble((Entity entity) -> distanceSquared(entity, center)).reversed());
        for (Entity entity : entities) {
            queue.offer(entity);
            if (queue.size() > limitValue) {
                queue.poll();
            }
        }
        List<Entity> result = new ArrayList<>(queue);
        result.sort(Comparator.comparingDouble(entity -> distanceSquared(entity, center)));
        return result;
    }

    private List<Entity> selectFurthest(List<Entity> entities, Pos center, int limitValue) {
        PriorityQueue<Entity> queue = new PriorityQueue<>(limitValue,
                Comparator.comparingDouble((Entity entity) -> distanceSquared(entity, center)));
        for (Entity entity : entities) {
            queue.offer(entity);
            if (queue.size() > limitValue) {
                queue.poll();
            }
        }
        List<Entity> result = new ArrayList<>(queue);
        result.sort(Comparator.comparingDouble((Entity entity) -> distanceSquared(entity, center)).reversed());
        return result;
    }

    private List<Entity> selectRandom(List<Entity> entities, int limitValue) {
        List<Entity> result = new ArrayList<>(limitValue);
        int seen = 0;
        for (Entity entity : entities) {
            seen++;
            if (result.size() < limitValue) {
                result.add(entity);
                continue;
            }
            int replacement = ThreadLocalRandom.current().nextInt(seen);
            if (replacement < limitValue) {
                result.set(replacement, entity);
            }
        }
        return result;
    }

    private double distanceSquared(Entity entity, Pos center) {
        return entity.getPosition().distanceSquared(center);
    }
}
