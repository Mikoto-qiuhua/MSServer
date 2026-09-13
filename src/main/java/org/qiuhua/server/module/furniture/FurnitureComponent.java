package org.qiuhua.server.module.furniture;

import java.util.*;
import java.util.stream.Collectors;

import lombok.Getter;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import org.qiuhua.server.arcartx.util.AxBaseModelData;
import org.qiuhua.server.utils.script.JavaScript;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

/**
 * 物品定义中的已编译家具组件。
 */
public class FurnitureComponent {

    /** 家具标识。 */
    @Getter
    private final String id;

    /** 家具模型数据。 */
    @Getter
    private final AxBaseModelData modelData;

    /** 占用方块相对坐标。 */
    @Getter
    private final List<Point> occupiedBlocks = new ArrayList<>();

    /** 子碰撞实体缩放。 */
    @Getter
    private final double collisionSize;

    /** 是否锁定为四向旋转。 */
    @Getter
    private final boolean rotaryLock;

    /** 破坏所需连续攻击次数。 */
    @Getter
    private final int hitTimes;

    /** 攻击连击窗口。 */
    @Getter
    private final long hitInterval;

    /** 玩家交互冷却。 */
    @Getter
    private final long interactInterval;

    /** 已预编译的家具动作脚本。 */
    @Getter
    private final Map<String, String> actions = new HashMap<>();

    /**
     * 编译家具组件配置。
     * @param id 物品id
     * @param config 家具组件配置
     */
    public FurnitureComponent(String id, ConfigurationSection config) {
        this.id = id;
        ConfigurationSection model = config.getConfigurationSection("model");
        String modelId = model.getString("id");
        double scale = model.getDouble("scale", 1.0D);
        double displayBoxWidth = model.getDouble("display_box_width", 1.0D);
        double displayBoxHeight = model.getDouble("display_box_height", 1.0D);
        this.modelData = new AxBaseModelData(modelId, scale, displayBoxWidth, displayBoxHeight);
        this.collisionSize = config.getDouble("collision_size", 1.0D);
        this.rotaryLock = config.getBoolean("rotary_lock", true);
        this.hitTimes = config.getInt("hit_times", 3);
        this.hitInterval = config.getLong("hit_interval", 200L);
        this.interactInterval = config.getLong("interact_interval", 200L);


        this.actions.putAll(config.sectionToMap("action").entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey, entry -> String.valueOf(entry.getValue())
                )));

        //预编译所有JS脚本
        this.actions.values().forEach(JavaScript::precompile);

        List<String> occupiedBlocks = config.getStringList("occupied_blocks");
        occupiedBlocks.forEach(string -> {
            string = string.replaceAll(" ", "");
            String[] split = string.split(",");
            if(split.length == 3){
                int x = Integer.parseInt(split[0]);
                int y = Integer.parseInt(split[1]);
                int z = Integer.parseInt(split[2]);
                Point point = new Pos(x, y, z);
                this.occupiedBlocks.add(point);
            }
        });

    }


}
