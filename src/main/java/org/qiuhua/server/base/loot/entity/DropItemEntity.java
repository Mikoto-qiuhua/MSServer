package org.qiuhua.server.base.loot.entity;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.ItemEntity;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.ItemStack;
import net.minestom.server.utils.time.TimeUnit;
import org.jetbrains.annotations.NotNull;
import org.qiuhua.server.base.loot.loots.ILootResult;
import org.qiuhua.server.module.player.RPGPlayer;

import java.time.Duration;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;

public class DropItemEntity extends ItemEntity {


    /**
     * 物品的可见玩家
     */
    @Getter
    private final Set<RPGPlayer> viewerPlayers;

    /**
     * 生成的掉落物是否随机弹出
     */
    @Setter
    @Getter
    @Accessors(chain = true)
    private boolean isSputtering = false;

    /**
     * 这个掉落物绑定的奖励对象
     */
    @Setter
    @Getter
    @Accessors(chain = true)
    private ILootResult lootResult;

    /**
     * 弹出时的水平初速度（格/秒），仅方向随机；在 setInstance 前设置，0 表示不水平移动。
     */
    @Setter
    @Getter
    @Accessors(chain = true)
    private double horizontalSpeed = 3.0;

    /**
     * 弹出时的垂直初速度（格/秒）；在 setInstance 前设置，正值向上，负值向下。
     */
    @Setter
    @Getter
    @Accessors(chain = true)
    private double verticalSpeed = 5.0;


    public DropItemEntity(ItemStack itemStack, Set<RPGPlayer> viewerPlayers) {
        super(itemStack);
        this.viewerPlayers = viewerPlayers;
        setPickupDelay(Duration.of(20, TimeUnit.SERVER_TICK));
        setAutoViewable(false);
    }

    public DropItemEntity(ItemStack itemStack) {
        super(itemStack);
        this.viewerPlayers = Set.of();
        setPickupDelay(Duration.of(20, TimeUnit.SERVER_TICK));
    }


    @Override
    public @NotNull CompletableFuture<Void> setInstance(@NotNull Instance instance, @NotNull Pos spawnPosition){
        return super.setInstance(instance, spawnPosition).thenRun(()->{
            viewerPlayers.forEach(this::addViewer);
            applyRandomVelocity();
        });
    }


    /**
     * 在水平面随机选择方向，分别应用水平和垂直初速度。
     */
    private void applyRandomVelocity() {
        double angle = ThreadLocalRandom.current().nextDouble() * 2 * Math.PI;
        double velocityX = horizontalSpeed * Math.cos(angle);
        double velocityZ = horizontalSpeed * Math.sin(angle);
        setVelocity(new Vec(velocityX, verticalSpeed, velocityZ));
    }
}
