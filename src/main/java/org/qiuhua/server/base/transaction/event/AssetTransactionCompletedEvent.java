package org.qiuhua.server.base.transaction.event;

import lombok.Getter;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.base.transaction.AssetOperation;
import org.qiuhua.server.base.transaction.AssetTransaction;
import org.qiuhua.server.base.transaction.Result;
import org.qiuhua.server.module.player.RPGPlayer;

import java.util.UUID;

/**
 * 资产事务完成后的只读通知事件。
 */
@Getter
public final class AssetTransactionCompletedEvent implements PlayerEvent {

    /** 资产事务涉及的玩家。 */
    private final RPGPlayer player;
    /** 与资产日志关联的事务唯一 ID。 */
    private final UUID transactionId;
    /** 资产事务的发放或扣除方向。 */
    private final AssetTransaction.Type type;
    /** 发起事务的业务来源。 */
    private final AssetOperation assetOperation;
    /** 事务执行结果，包含成功明细和缺口。 */
    private final Result result;


    /**
     * 创建一个独立的完成事件，并为事件生成事务 ID。
     *
     * @param player 资产事务涉及的玩家
     * @param type 资产事务的发放或扣除方向
     * @param assetOperation 业务来源
     * @param result 事务执行结果
     */
    public AssetTransactionCompletedEvent(RPGPlayer player, AssetTransaction.Type type, AssetOperation assetOperation, Result result) {
        this(player, UUID.randomUUID(), type, assetOperation, result);
    }

    /**
     * 创建与指定事务日志关联的完成事件。
     *
     * @param player 资产事务涉及的玩家
     * @param transactionId 事务唯一 ID
     * @param type 资产事务的发放或扣除方向
     * @param assetOperation 业务来源
     * @param result 事务执行结果
     */
    public AssetTransactionCompletedEvent(RPGPlayer player, UUID transactionId, AssetTransaction.Type type,
                                          AssetOperation assetOperation, Result result) {
        this.player = player;
        this.transactionId = transactionId;
        this.assetOperation = assetOperation;
        this.result = result;
        this.type = type;
    }

}
