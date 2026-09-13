package org.qiuhua.server.module.buff.data;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 玩家常规Buff持久化数据，作为模块数据类型封装待持久化的Buff记录列表。
 */
@Data
public class PlayerBuffData {

    /**
     * 待持久化的Buff记录列表
     */
    private List<BuffRecord> buffs = new ArrayList<>();

    /**
     * 常规Buff持久化记录，用于Redis/数据库存储与重登重挂。
     */
    @Data
    public static class BuffRecord {

        /**
         * buff标识
         */
        private String buffId;

        /**
         * 初始持续tick数
         */
        private int duration;

        /**
         * 保存时的剩余tick数
         */
        private int remainingTicks;

        /**
         * 保存时的层数
         */
        private int stacks;

        /**
         * 刷新间隔tick数
         */
        private int interval;

        /**
         * 最大层数
         */
        private int maxStacks;

        /**
         * 叠加后是否刷新时长
         */
        private boolean refreshDuration;

        /**
         * 属性表字符串集
         */
        private List<String> attributes;
    }
}