package org.qiuhua.server.arcartx.util;

import org.qiuhua.server.utils.yaml.ConfigurationSection;

public class AxBaseAnimationData {

    /**
     * 动画的名称
     */
    private final String id;

    /**
     * 播放的速度
     */
    private final String speed;

    /**
     * 过渡的时间
     */
    private final int transitionTime;

    /**
     * 保持的时间
     */
    private final long keepTime;

    public AxBaseAnimationData(ConfigurationSection config){
        id = config.getString("id", "");
        speed = config.getString("speed", "1");
        transitionTime = config.getInt("transitionTime", 100);
        keepTime = config.getLong("keepTime", -1);
    }





}
