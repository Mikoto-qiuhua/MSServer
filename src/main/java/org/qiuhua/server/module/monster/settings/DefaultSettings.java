package org.qiuhua.server.module.monster.settings;

import org.qiuhua.server.utils.logger.MSLogger;

public class DefaultSettings implements IMonsterSettings {


    @Override
    public DefaultSettings clone() {
        try {
            return  (DefaultSettings) super.clone();
        } catch (CloneNotSupportedException e) {
            MSLogger.error("克隆 DefaultSettings 配置对象失败", e);
        }
        return new DefaultSettings();
    }
}
