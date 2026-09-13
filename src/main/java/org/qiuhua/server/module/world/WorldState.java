package org.qiuhua.server.module.world;

public enum WorldState {
    /** 正在创建/加载中 */
    CREATING,
    /** 活跃状态，接收玩家 */
    ACTIVE,
    /** 已超时，还未卸载 */
    EXPIRE,
    /** 正在卸载区块和实体 */
    UNLOADING,
    /** 已移除，等待GC */
    REMOVED
}
