package org.qiuhua.server.arcartx.core.entity.data;

/**
 * 替换模式枚举
 * 定义玩家模型替换的不同模式
 */
public enum SubstitutionMode {

    /** 完全替换 - 完全替换玩家模型 */
    FULL("FULL"),

    /** 传统替换 - 传统方式替换 */
    TRADITION("TRADITION"),

    /** 传统隐藏 - 传统方式隐藏 */
    TRADITION_HIDE("TRADITION_HIDE"),

    /** 传统单体 - 单体模型替换 */
    TRADITION_SINGLE("TRADITION_SINGLE"),

    /** 无替换 - 不进行替换 */
    NONE("NONE");

    /** 模式ID */
    private final String id;

    /**
     * 构造函数
     * @param id 模式ID
     */
    SubstitutionMode(String id) {
        this.id = id;
    }

    /**
     * 获取模式ID
     * @return 模式ID
     */
    public String getId() {
        return id;
    }

    /**
     * 根据ID获取对应的枚举
     * @param id 模式ID
     * @return 对应的枚举，如果未找到返回NONE
     */
    public static SubstitutionMode fromId(String id) {
        for (SubstitutionMode mode : values()) {
            if (mode.getId().equals(id)) {
                return mode;
            }
        }
        return NONE;
    }

    @Override
    public String toString() {
        return id;
    }
}
