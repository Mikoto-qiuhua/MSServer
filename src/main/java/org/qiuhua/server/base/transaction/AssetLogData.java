package org.qiuhua.server.base.transaction;

import lombok.Getter;
import lombok.Setter;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.TimeUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 一条资产操作日志，保存创建时的玩家身份、操作结果及明细。
 * 调用方在提交异步写入前填充成功明细和缺口，同一条日志可以同时包含两类明细。
 */
@Getter
public class AssetLogData {

    /**
     * 日志对象的创建时间，按 JVM 默认时区格式化为 {@code yyyy-MM-dd HH:mm:ss}，精确到秒。
     */
    private final String createdAt = TimeUtils.format(TimeUtils.ofTimestamp(System.currentTimeMillis()));

    /**
     * 本次资产操作的唯一 ID，用于关联资产日志、完成事件和后续补发记录。
     */
    private final UUID transactionId;

    /**
     * 操作对象的玩家 UUID。
     */
    private final UUID uuid;

    /**
     * 创建日志时的玩家用户名。
     */
    private final String name;


    /**
     * 本次资产操作的结果状态。部分操作完成时，状态仍可为 {@link Status#INSUFFICIENT}。
     */
    @Setter
    private Status status;

    /**
     * 本次资产操作的外层类型，例如发放或扣除。各项操作的具体动作见明细。
     */
    private final AssetTransaction.Type type;

    /**
     * 发起本次操作的业务来源，例如管理命令、任务或系统。
     */
    private final AssetOperation assetOperation;

    /**
     * 实际完成的资产操作明细，由调用方在提交日志前填充。
     */
    private final List<Operate> operate = new ArrayList<>();

    /**
     * 未完成部分的缺口明细，包括余额不足和发放超限等情况。
     */
    private final List<Shortage> shortages = new ArrayList<>();


    /**
     * 创建日志对象并保存玩家身份和操作结果概要。成功明细和缺口列表初始为空。
     *
     * @param rpgPlayer 资产操作涉及的玩家
     * @param type 资产操作的外层类型
     * @param status 资产操作的结果状态
     * @param assetOperation 操作来源
     */
    public AssetLogData(RPGPlayer rpgPlayer, AssetTransaction.Type type, Status status, AssetOperation assetOperation) {
        this(rpgPlayer, UUID.randomUUID(), type, status, assetOperation);
    }

    /**
     * 创建带指定事务 ID 的日志对象。
     *
     * @param rpgPlayer 资产操作涉及的玩家
     * @param transactionId 本次资产操作的唯一 ID
     * @param type 资产操作的外层类型
     * @param status 资产操作的结果状态
     * @param assetOperation 操作来源
     */
    public AssetLogData(RPGPlayer rpgPlayer, UUID transactionId, AssetTransaction.Type type, Status status,
                        AssetOperation assetOperation) {
        this.status = status;
        this.assetOperation = assetOperation;
        this.transactionId = transactionId;
        // 复制玩家身份字段，异步写入时可直接从日志对象读取。
        this.uuid = rpgPlayer.getUuid();
        this.name = rpgPlayer.getUsername();
        this.type = type;
    }
}
