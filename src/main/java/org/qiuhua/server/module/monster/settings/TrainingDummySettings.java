package org.qiuhua.server.module.monster.settings;

import lombok.Getter;
import lombok.Setter;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.utils.logger.MSLogger;

public class TrainingDummySettings implements IMonsterSettings {

    /**
     * 打桩模式的持续时间
     * 单位是秒
     */
    @ConfigField(defaultValue = "30")
    @Getter @Setter
    private int duration;

    /**
     * 开始的倒计时
     * 单位是秒
     */
    @ConfigField(defaultValue = "3")
    @Getter @Setter
    private int startCountdown;

    /**
     * 倒计时提示
     * 这个提示使用的原版title 用|分割的话 前面是大标题 后面是小标题
     */
    @ConfigField(defaultValue = "§f<time>|§6准备时间")
    @Getter @Setter
    private String countdownTitle;

    /**
     * 正式开始的标题
     */
    @ConfigField(defaultValue = "§6开始")
    @Getter @Setter
    private String startTitle;

    /**
     * 结束后的统计标题
     */
    @ConfigField(defaultValue = "§f累计伤害 <damage>|§6最高伤害 <damageMax>")
    @Getter @Setter
    private String statsTitle;

    @Override
    public TrainingDummySettings clone() {
        try {
            return  (TrainingDummySettings) super.clone();
        } catch (CloneNotSupportedException e) {
            MSLogger.error("克隆 TrainingDummySettings 配置对象失败", e);
        }
        return new TrainingDummySettings();
    }


}
