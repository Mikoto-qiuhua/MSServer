package org.qiuhua.server.arcartx.network.message;


public enum DecodeType {
    /**
     * 普通解码方式
     * ID: 1
     */
    NORMAL(1),

    /**
     * AES加密方式
     * ID: 3
     */
    AES(3);

    private final int id;

    /**
     * 私有构造函数
     *
     * @param id 枚举对应的ID值
     */
    DecodeType(int id) {
        this.id = id;
    }

    /**
     * 获取枚举的ID值
     *
     * @return 枚举ID
     */
    public int getId() {
        return this.id;
    }
}