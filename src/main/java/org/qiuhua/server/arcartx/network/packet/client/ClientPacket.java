package org.qiuhua.server.arcartx.network.packet.client;

import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.scheduler.SchedulerManager;

public interface ClientPacket {


    /**
     * 处理数据包的核心业务逻辑，由子类实现
     *
     * @param rpgPlayer 发送数据包的玩家
     */
    void handle(RPGPlayer rpgPlayer);

    /**
     * 是否异步执行数据包处理
     * 默认返回 true（异步），子类可重写以强制同步执行
     *
     * @return true 表示异步执行，false 表示同步执行
     */
    default boolean isAsync() {
        return true;
    }


    /**
     * 数据包执行入口（由网络管理器调用）
     * 根据 {@link #isAsync()} 决定在当前线程或异步线程中执行 {@link #handle(RPGPlayer)}
     *
     * @param rpgPlayer 玩家对象
     */
    default void run(RPGPlayer rpgPlayer) {
        if(isAsync()){
            SchedulerManager.submitAsync(()->{
                this.handle(rpgPlayer);
            });
        }else{
            handle(rpgPlayer);
        }
    }

}
