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
import java.util.Random;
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

    private static final Random random = ThreadLocalRandom.current();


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
     * 应用随机速度（球形随机分布）
     */
    private void applyRandomVelocity() {
        // 方法1: 球形随机分布（更自然）
        double theta = random.nextDouble() * 2 * Math.PI; // 0-360度
        double phi = random.nextDouble() * Math.PI / 4; // 限制垂直角度（0-45度）
        // 随机速度大小（0.15-0.35）
        double speed = 1 + ThreadLocalRandom.current().nextDouble() * 1.8;
        // 计算XYZ分量
        double x = speed * Math.sin(phi) * Math.cos(theta);
        double y = speed * Math.cos(phi) + 1;
        double z = speed * Math.sin(phi) * Math.sin(theta);
        setVelocity(new Vec(x, y, z));
    }
}
