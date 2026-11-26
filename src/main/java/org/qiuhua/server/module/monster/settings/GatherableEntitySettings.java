package org.qiuhua.server.module.monster.settings;

import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.List;

public class GatherableEntitySettings implements IMonsterSettings {

    /**
     * 是否启用四向旋转锁定
     */
    @ConfigField(defaultValue = "true")
    @Getter @Setter
    private boolean rotary_lock;


    /**
     * 伤害来源的战斗机制id
     * 为空则允许所有伤害来源
     */
    @ConfigField(defaultValue = "[]")
    @Getter @Setter @Nullable
    private List<String> source_types;

    /**
     * 实际伤害转换为采集进度的基础倍率
     */
    @ConfigField(defaultValue = "1.0")
    @Getter @Setter
    private float progress_multiplier;

    /**
     * 单次受到的最小伤害值
     */
    @ConfigField(defaultValue = "1.0")
    @Getter @Setter
    private float min_damage;

    /**
     * 单次受到的最大伤害值
     */
    @ConfigField(defaultValue = "20.0")
    @Getter @Setter
    private float max_damage;



    @Override
    public GatherableEntitySettings clone() {
        try {
            return  (GatherableEntitySettings) super.clone();
        } catch (CloneNotSupportedException e) {
            MSLogger.error("克隆 GatherableEntitySettings 配置对象失败", e);
        }
        return new GatherableEntitySettings();
    }
}
