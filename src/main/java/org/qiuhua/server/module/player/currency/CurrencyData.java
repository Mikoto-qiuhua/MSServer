package org.qiuhua.server.module.player.currency;

import lombok.Getter;
import net.minestom.server.MinecraftServer;
import org.qiuhua.server.base.transaction.*;
import org.qiuhua.server.module.player.PlayerState;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.player.config.CurrencyConfig;
import org.qiuhua.server.module.player.database.AssetLogDataModule;
import org.qiuhua.server.module.player.event.PlayerCurrencyEvent;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 管理单个玩家的货币余额。
 */
public class CurrencyData {


    private final RPGPlayer rpgPlayer;



    /**
     * 已初始化或已读取的货币余额，键为货币 ID。
     */
    @Getter
    private final ConcurrentHashMap<String, Long> currencyMap = new ConcurrentHashMap<>();

    /**
     * 为玩家初始化货币余额。
     *
     * @param rpgPlayer 所属玩家
     */
    public CurrencyData(RPGPlayer rpgPlayer){
        this.rpgPlayer = rpgPlayer;
        // 为当前配置中的每种货币建立零余额条目。
        CurrencyConfig.definitions.forEach((id, definition) -> {
            currencyMap.put(id, 0L);
        });
    }


    /**
     * 查询指定货币的余额。
     *
     * @param currencyId 货币 ID
     * @return 当前余额。玩家未就绪、货币未配置或尚无余额条目时返回 0
     */
    public long getBalance(String currencyId){
        // 先确认玩家数据已就绪且货币仍在配置中。
        if(rpgPlayer.getPlayerState() != PlayerState.Ready) return 0;
        if(!hasCurrency(currencyId)) return 0;
        // 货币已配置但余额表尚无该条目时，补建零余额。
        return currencyMap.computeIfAbsent(currencyId, k -> 0L);
    }


    /**
     * 判断指定货币的余额是否达到所需数量。
     *
     * @param currencyId 货币 ID
     * @param amount 所需数量
     * @return 玩家已就绪、货币已配置且余额大于或等于所需数量时返回 true
     */
    public boolean hasBalance(String currencyId, long amount){
        // 玩家未就绪或货币未配置时直接返回，避免把查询返回的默认零余额用于判断。
        if(rpgPlayer.getPlayerState() != PlayerState.Ready) return false;
        if(!hasCurrency(currencyId)) return false;
        long balance = getBalance(currencyId);
        return balance >= amount;
    }

    /**
     * 查询当前配置是否定义了指定货币。
     *
     * @param currencyId 货币 ID
     * @return 当前配置中存在该货币时返回 true
     */
    private boolean hasCurrency(String currencyId){
        return CurrencyConfig.definitions.containsKey(currencyId);
    }


    /**
     * 发放货币并提交资产日志。日志记录实际到账数量和因余额上限未到账的数量。
     *
     * @param currencyId 货币 ID
     * @param amount 请求发放的数量，须大于 0
     * @param assetOperation 操作来源
     * @return 请求被受理时返回 true，包含部分到账和余额已满的情况
     */
    public boolean deposit(String currencyId, long amount, AssetOperation assetOperation){
        // 执行发放并获取明细。请求无效或事件取消时直接结束。
        if(rpgPlayer.getPlayerState() != PlayerState.Ready) return false;
        CurrencyResult result = depositWithResult(currencyId, amount, assetOperation);
        if (result == null) return false;
        // 实际到账才加入成功明细，超限部分随同一笔发放记入缺口。
        Operate.CurrencyOperate operate = result.operate().amount() > 0 ? result.operate() : null;
        record(AssetTransaction.Type.GIVE, assetOperation, operate, result.shortage());
        return true;
    }

    /**
     * 按发放事件调整后的数量增加余额，返回明细供调用方记录资产日志。
     *
     * @param currencyId 货币 ID
     * @param amount 请求发放的数量，须大于 0
     * @param assetOperation 操作来源，用于调试日志
     * @return 实际到账和超限缺口。玩家未就绪、请求无效或事件取消时返回 null
     */
    public CurrencyResult depositWithResult(String currencyId, long amount, AssetOperation assetOperation) {
        // 校验玩家状态、货币配置和原始请求数量。
        if(rpgPlayer.getPlayerState() != PlayerState.Ready) return null;

        CurrencyDefinition definition = CurrencyConfig.definitions.get(currencyId);
        if(definition == null || amount <= 0) return null;

        // 先派发发放事件，按监听器调整后的数量继续处理。
        PlayerCurrencyEvent.Deposit playerCurrencyEvent = new PlayerCurrencyEvent.Deposit(rpgPlayer, currencyId, amount);
        MinecraftServer.getGlobalEventHandler().call(playerCurrencyEvent);
        if(playerCurrencyEvent.isCancelled()) return null;
        amount = playerCurrencyEvent.getAmount();

        long balanceMax = definition.getMax();

        // 事件处理后读取当前余额，缺少余额条目时按 0 计算。
        long current = currencyMap.getOrDefault(currencyId, 0L);

        // 先比较剩余可发放额度，再决定是否直接将余额设为上限。
        long remaining = balanceMax - current;

        long newBalance = (amount >= remaining) ? balanceMax : current + amount;

        currencyMap.put(currencyId, newBalance);

        // 用余额差计算实际到账，发放数量中未到账的部分记为缺口。
        long added = Math.max(0L, newBalance - current);
        MSLogger.debug(rpgPlayer, "货币 {} 余额增加 {},变动 {} -> {} ({})", currencyId, added, current, newBalance, assetOperation);
        Operate.CurrencyOperate operate = new Operate.CurrencyOperate(currencyId, added, current, "ADD");
        Shortage.CurrencyShortage shortage = added < amount ? new Shortage.CurrencyShortage(currencyId, 0, newBalance, amount - added) : null;
        return new CurrencyResult(operate, shortage);
    }
    

    /**
     * 设置货币余额并记录原余额和设定后的余额。目标值受货币上限限制。
     *
     * @param currencyId 货币 ID
     * @param amount 请求设置的余额，须大于 0
     * @param assetOperation 操作来源
     * @return 余额已写入时返回 true，玩家未就绪、请求无效或事件取消时返回 false
     */
    public boolean setBalance(String currencyId, long amount, AssetOperation assetOperation){
        // 校验玩家状态、货币配置和原始目标余额。
        if(rpgPlayer.getPlayerState() != PlayerState.Ready) return false;

        CurrencyDefinition definition = CurrencyConfig.definitions.get(currencyId);
        if(definition == null || amount <= 0) return false;

        // 先派发设置事件，再读取监听器调整后的目标余额。
        PlayerCurrencyEvent.Set playerCurrencyEvent = new PlayerCurrencyEvent.Set(rpgPlayer, currencyId, amount);
        MinecraftServer.getGlobalEventHandler().call(playerCurrencyEvent);
        if(playerCurrencyEvent.isCancelled()) return false;
        amount = playerCurrencyEvent.getAmount();

        // 将目标值限制在上限以内，保留写入前的余额供日志使用。
        long balanceMax = definition.getMax();
        amount = Math.min(amount, balanceMax);
        long oldCurrency = currencyMap.getOrDefault(currencyId, 0L);
        currencyMap.put(currencyId, amount);

        // SET 明细中的数量是写入后的余额。
        record(AssetTransaction.Type.GIVE, assetOperation, new Operate.CurrencyOperate(currencyId, amount, oldCurrency, "SET"), null);

        MSLogger.debug(rpgPlayer, "货币 {} 余额设置为 {},变动 {} -> {} ({})", currencyId, amount, oldCurrency, amount, assetOperation);
        return true;
    }

    /**
     * 扣除货币并提交资产日志。余额不足时保留原余额，记录所需数量、可用余额和缺口。
     *
     * @param currencyId 货币 ID
     * @param amount 请求扣除的数量，须大于 0
     * @param assetOperation 操作来源
     * @return 扣除成功时返回 true
     */
    public boolean withdraw(String currencyId, long amount, AssetOperation assetOperation){
        // 执行扣除并获取明细。请求无效或事件取消时直接结束。
        CurrencyResult result = withdrawWithResult(currencyId, amount, assetOperation);
        if (result == null) return false;
        // 提交扣除明细或余额缺口，扣除成功时才有操作明细。
        record(AssetTransaction.Type.TAKE, assetOperation, result.operate(), result.shortage());
        return result.operate() != null;
    }


    /**
     * 扣除货币，返回明细供调用方记录资产日志。
     *
     * @param currencyId 货币 ID
     * @param amount 请求扣除的数量，须大于 0
     * @param assetOperation 操作来源，用于调试日志
     * @return 按事件调整后的数量生成的扣除明细或余额缺口。玩家未就绪、请求无效或事件取消时返回 null
     */
    public CurrencyResult withdrawWithResult(String currencyId, long amount, AssetOperation assetOperation) {
        // 校验玩家状态、货币配置和原始请求数量。
        if(rpgPlayer.getPlayerState() != PlayerState.Ready) return null;

        CurrencyDefinition definition = CurrencyConfig.definitions.get(currencyId);
        if(definition == null || amount <= 0) return null;

        // 先派发扣除事件，再用监听器调整后的数量检查余额。
        PlayerCurrencyEvent.Withdraw playerCurrencyEvent = new PlayerCurrencyEvent.Withdraw(rpgPlayer, currencyId, amount);
        MinecraftServer.getGlobalEventHandler().call(playerCurrencyEvent);
        if(playerCurrencyEvent.isCancelled()) return null;
        amount = playerCurrencyEvent.getAmount();

        // 事件处理后读取当前余额，缺少余额条目时按 0 计算。
        long current = currencyMap.getOrDefault(currencyId, 0L);

        // 余额不足时只返回缺口，不写入余额。
        if (current < amount) {
            long available = Math.max(0L, current);
            long missing = Math.max(0L, amount - available);
            return new CurrencyResult(null, new Shortage.CurrencyShortage(currencyId, amount, available, missing));
        }

        // 余额检查通过后写入新余额，并返回本次扣除明细。
        long newBalance = current - amount;

        currencyMap.put(currencyId, newBalance);

        MSLogger.debug(rpgPlayer, "货币 {} 余额扣除 {},变动 {} -> {} ({})", currencyId, amount, current, newBalance, assetOperation);
        return new CurrencyResult(new Operate.CurrencyOperate(currencyId, amount, current, "TAKE"), null);
    }

    /**
     * 单次货币发放或扣除的结果。
     *
     * @param operate 实际到账或扣除明细。发放可能到账 0，余额不足导致扣除失败时为 null
     * @param shortage 发放超限或扣除时余额不足的明细，未产生缺口时为 null
     */
    public record CurrencyResult(Operate.CurrencyOperate operate, Shortage.CurrencyShortage shortage) {
    }

    /**
     * 将一次直接货币操作的结果提交给资产日志模块。
     *
     * @param type 资产操作的外层类型
     * @param assetOperation 操作来源
     * @param operate 成功明细，无明细时为 null
     * @param shortage 缺口明细，无缺口时为 null
     */
    private void record(AssetTransaction.Type type, AssetOperation assetOperation, Operate.CurrencyOperate operate,
                        Shortage.CurrencyShortage shortage) {
        // 将单项明细转换为日志使用的列表，再根据是否有缺口设置状态。
        List<Operate> operates = operate == null ? List.of() : List.of(operate);
        List<Shortage> shortages = shortage == null ? List.of() : List.of(shortage);
        Status status = shortages.isEmpty() ? Status.SUCCESS : Status.INSUFFICIENT;
        AssetLogDataModule.record(rpgPlayer, type, assetOperation, new Result(status, shortages, operates));
    }

}
