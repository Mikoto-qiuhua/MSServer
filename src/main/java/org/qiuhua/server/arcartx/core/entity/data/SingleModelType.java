package org.qiuhua.server.arcartx.core.entity.data;

/**
 * 单体模型类型枚举
 * 定义玩家身体各部分的模型类型
 */
public enum SingleModelType {

    /** 头部模型 */
    HEAD("HEAD"),

    /** 上半身模型 */
    UPPER_BODY("UPPER_BODY"),

    /** 下半身模型 */
    LOWER_BODY("LOWER_BODY"),

    /** 脚部模型 */
    FOOT("FOOT"),

    /** 头部隐藏 */
    HEAD_HIDE("HEAD_HIDE"),

    /** 上半身隐藏 */
    UPPER_BODY_HIDE("UPPER_BODY_HIDE"),

    /** 下半身隐藏 */
    LOWER_BODY_HIDE("LOWER_BODY_HIDE"),

    /** 脚部隐藏 */
    FOOT_HIDE("FOOT_HIDE"),

    /** 其他类型 */
    OTHER("OTHER");

    /** 类型ID */
    private final String id;

    /**
     * 构造函数
     * @param id 类型ID
     */
    SingleModelType(String id) {
        this.id = id;
    }

    /**
     * 获取类型ID
     * @return 类型ID
     */
    public String getId() {
        return id;
    }

    /**
     * 获取不兼容的类型
     * @return 不兼容的单体模型类型
     */
    public SingleModelType incompatible() {
        switch (this) {
            case HEAD:
                return HEAD_HIDE;
            case HEAD_HIDE:
                return HEAD;
            case UPPER_BODY:
                return UPPER_BODY_HIDE;
            case UPPER_BODY_HIDE:
                return UPPER_BODY;
            case LOWER_BODY:
                return LOWER_BODY_HIDE;
            case LOWER_BODY_HIDE:
                return LOWER_BODY;
            case FOOT:
                return FOOT_HIDE;
            case FOOT_HIDE:
                return FOOT;
            default:
                return OTHER;
        }
    }

    /**
     * 根据ID获取对应的枚举
     * @param id 类型ID
     * @return 对应的枚举，如果未找到返回OTHER
     */
    public static SingleModelType fromId(String id) {
        for (SingleModelType type : values()) {
            if (type.getId().equals(id)) {
                return type;
            }
        }
        return OTHER;
    }

    @Override
    public String toString() {
        return id;
    }
}
