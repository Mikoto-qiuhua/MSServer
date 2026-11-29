package org.qiuhua.server.base.entity;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.minestom.server.component.DataComponents;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;
import org.qiuhua.server.arcartx.core.entity.IArcartXEntity;
import org.qiuhua.server.arcartx.core.entity.data.ArcartXEntity;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.TimeUtils;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 装饰用的实体
 */
public abstract class AbstractNoAiEntity extends Entity implements IArcartXEntity {

    @Getter
    protected final ArcartXEntity arcartXEntity = new ArcartXEntity(this);

    /**
     * 每个玩家独立的交互冷却
     */
    private final ConcurrentHashMap<RPGPlayer, Long> interactCdMap = new ConcurrentHashMap<>();

    /**
     * 上次受到攻击的时间
     */
    @Getter @Setter
    private long lastTimeHit = 0;

    /**
     * 这个实体的持续时间
     * null为永久持续
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    private Integer removeDuration = null;

    /**
     * 生成实体的位置
     */
    @Getter
    protected Pos originPos = null;

    public AbstractNoAiEntity(EntityType entityType) {
        super(entityType);
        setBoundingBox(0,0,0);
    }

    public AbstractNoAiEntity(EntityType entityType, UUID uuid) {
        super(entityType, uuid);
        setBoundingBox(0,0,0);
    }


    @Override
    public @NotNull CompletableFuture<Void> setInstance(@NotNull Instance instance, @NotNull Pos spawnPosition) {
        originPos = spawnPosition;
        return super.setInstance(instance, spawnPosition).thenRun(()->{
            arcartXEntity.playAnimation("spawn", 1, -1, -1);
        });
    }


    /**
     * 设置交互cd
     * @param cd 单位是毫秒
     */
    public void setInteractCd(RPGPlayer rpgPlayer, Long cd){
        Long nowTime = TimeUtils.systemTimestamp();
        interactCdMap.put(rpgPlayer, nowTime + cd);
    }

    /**
     * 现在是否可以交互
     * @param rpgPlayer
     * @return
     */
    public boolean isInteract(RPGPlayer rpgPlayer){
        Long endTime = interactCdMap.get(rpgPlayer);
        if(endTime == null) return true;
        long nowTime = TimeUtils.systemTimestamp();
        return endTime >= nowTime;
    }

    /**
     * 设置实体的展示名称
     * @param name
     */
    public void setDisplayName(String name){
        set(DataComponents.CUSTOM_NAME, Component.text(name));
    }


    /**
     * 这里重写了更新实体
     * 实现倒计时移除 当duration=0时将实体移除
     * @param time
     */
    @Override
    public void update(long time){
        if(removeDuration != null){
            if(removeDuration <= 0){
                remove();
                //MSLogger.debug("实体 {} 因已达到存活时间而卸载", getDisplayNameOrUuid());
            }else {
                removeDuration--;
            }
        }
    }

    @Override
    public void remove() {
        super.remove();
    }


    /**
     * 获取实体名称 如果没有 则返回EntityType
     * @return
     */
    public String getEntityName() {
        Component customName = get(DataComponents.CUSTOM_NAME);
        return customName == null
                ? getEntityType().name()
                : PlainTextComponentSerializer.plainText().serialize(customName);
    }

}
