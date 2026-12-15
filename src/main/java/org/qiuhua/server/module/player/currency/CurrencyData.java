package org.qiuhua.server.module.player.currency;

import lombok.Getter;
import net.minestom.server.MinecraftServer;
import org.qiuhua.server.base.transaction.AssetOperation;
import org.qiuhua.server.module.player.PlayerState;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.player.config.CurrencyConfig;
import org.qiuhua.server.module.player.event.PlayerCurrencyEvent;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.concurrent.ConcurrentHashMap;

public class CurrencyData {


    private final RPGPlayer rpgPlayer;



    /**
     * 玩家当前持有的货币
     */
    @Getter
    private final ConcurrentHashMap<String, Long> currencyMap = new ConcurrentHashMap<>();

    public CurrencyData(RPGPlayer rpgPlayer){
        this.rpgPlayer = rpgPlayer;
        //初始化货币信息
        CurrencyConfig.definitions.forEach((id, definition) -> {
            currencyMap.put(id, 0L);
        });
    }


    /**
     * 获取玩家指定货币的余额
     * 没有货币的情况下返回0
     * @param currencyId
     * @return
     */
    public long getBalance(String currencyId){
        if(rpgPlayer.getPlayerState() != PlayerState.Ready) return 0;

        if(!hasCurrency(currencyId)) return 0;
        return currencyMap.computeIfAbsent(currencyId, k -> 0L);
    }


    /**
     * 判断余额是否足够
     * @param currencyId
     * @param amount
     * @return
     */
    public boolean hasBalance(String currencyId, long amount){
        if(rpgPlayer.getPlayerState() != PlayerState.Ready) return false;
        if(!hasCurrency(currencyId)) return false;
        long balance = getBalance(currencyId);
        return balance >= amount;
    }

    /**
     * 判断货币类型是否存在
     *
     * @param currencyId
     * @return
     */
    private boolean hasCurrency(String currencyId){
        return CurrencyConfig.definitions.containsKey(currencyId);
    }


    /**
     * 增加货币
     * 增加的数值不允许小于或等于0
     * 增加后的结果不会超出设定的最大值
     * @param currencyId
     * @param amount
     * @param assetOperation 本次操作的来源
     * @return
     */
    public boolean deposit(String currencyId, long amount, AssetOperation assetOperation){
        if(rpgPlayer.getPlayerState() != PlayerState.Ready) return false;

        CurrencyDefinition definition = CurrencyConfig.definitions.get(currencyId);
        if(definition == null || amount <= 0) return false;

        PlayerCurrencyEvent.Deposit playerCurrencyEvent = new PlayerCurrencyEvent.Deposit(rpgPlayer, currencyId, amount);
        MinecraftServer.getGlobalEventHandler().call(playerCurrencyEvent);
        if(playerCurrencyEvent.isCancelled()) return false;
        amount = playerCurrencyEvent.getAmount();

        long balanceMax = definition.getMax();

        //当前余额不存在视为 0
        long current = currencyMap.getOrDefault(currencyId, 0L);

        //剩余可增加额度（current >= balanceMax 时 <= 0，表示已满）
        long remaining = balanceMax - current;

        //amount >= remaining 时封顶 否则 current + amount 不会超过 balanceMax 也不会溢出
        long newBalance = (amount >= remaining) ? balanceMax : current + amount;

        currencyMap.put(currencyId, newBalance);
        MSLogger.debug(rpgPlayer, "货币 {} 余额增加 {},变动 {} -> {} ({})", currencyId, amount, current, newBalance, assetOperation);
        return true;
    }

    /**
     * 设置货币余额
     * @param currencyId
     * @param amount
     * @param assetOperation 本次操作的来源
     * @return
     */
    public boolean setBalance(String currencyId, long amount, AssetOperation assetOperation){
        if(rpgPlayer.getPlayerState() != PlayerState.Ready) return false;

        CurrencyDefinition definition = CurrencyConfig.definitions.get(currencyId);
        if(definition == null || amount <= 0) return false;

        PlayerCurrencyEvent.Set playerCurrencyEvent = new PlayerCurrencyEvent.Set(rpgPlayer, currencyId, amount);
        MinecraftServer.getGlobalEventHandler().call(playerCurrencyEvent);
        if(playerCurrencyEvent.isCancelled()) return false;
        amount = playerCurrencyEvent.getAmount();

        long balanceMax = definition.getMax();
        amount = Math.min(amount, balanceMax);
        long nowCurrency = currencyMap.getOrDefault(currencyId, 0L);
        currencyMap.put(currencyId, amount);
        MSLogger.debug(rpgPlayer, "货币 {} 余额设置为 {},变动 {} -> {} ({})", currencyId, amount, nowCurrency, amount, assetOperation);
        return true;
    }

    /**
     * 扣除货币
     * 扣除的数值不允许小于或等于0
     * 只有余额够的情况下才能扣除
     * @param currencyId
     * @param amount
     * @param assetOperation 本次操作的来源
     * @return
     */
    public boolean withdraw(String currencyId, long amount, AssetOperation assetOperation){
        if(rpgPlayer.getPlayerState() != PlayerState.Ready) return false;

        CurrencyDefinition definition = CurrencyConfig.definitions.get(currencyId);
        if(definition == null || amount <= 0) return false;

        PlayerCurrencyEvent.Withdraw playerCurrencyEvent = new PlayerCurrencyEvent.Withdraw(rpgPlayer, currencyId, amount);
        MinecraftServer.getGlobalEventHandler().call(playerCurrencyEvent);
        if(playerCurrencyEvent.isCancelled()) return false;
        amount = playerCurrencyEvent.getAmount();

        //当前余额不存在视为 0
        long current = currencyMap.getOrDefault(currencyId, 0L);

        //余额不够直接失败先比较 避免下面的减法溢出
        if (current < amount) return false;

        //安全相减：current >= amount 结果落在 [0, current] 不会下溢
        long newBalance = current - amount;

        currencyMap.put(currencyId, newBalance);
        MSLogger.debug(rpgPlayer, "货币 {} 余额扣除 {},变动 {} -> {} ({})", currencyId, amount, current, newBalance, assetOperation);
        return true;
    }


}
