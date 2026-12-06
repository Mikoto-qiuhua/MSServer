package org.qiuhua.server.module.currency;

import net.minestom.server.MinecraftServer;
import org.qiuhua.server.base.config.ConfigManager;
import org.qiuhua.server.module.currency.command.CurrencyCommand;
import org.qiuhua.server.module.currency.config.CurrencyTypeConfig;
import org.qiuhua.server.module.currency.event.PlayerCurrencyEvent;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;


import java.util.Map;

public class CurrencyManager {

    public static void init(){
        ConfigManager.loadConfig("currency", "type", new CurrencyTypeConfig());
        new CurrencyCommand();
    }


    /**
     * 获取玩家指定货币的余额
     * 没有货币的情况下返回0
     * @param rpgPlayer
     * @param currencyId
     * @return
     */
    public static long getBalance(RPGPlayer rpgPlayer, String currencyId){
        //玩家登入且数据加载完成后才能执行
        if(!rpgPlayer.getLoginData().isLoginSuccessful() || !rpgPlayer.isDataLoadingComplete()) return 0;

        if(!hasCurrency(currencyId)) return 0;
        return rpgPlayer.getCurrencyMap().computeIfAbsent(currencyId, k -> 0L);
    }

    /**
     * 判断余额是否足够
     * @param rpgPlayer
     * @param currencyId
     * @param amount
     * @return
     */
    public static boolean hasBalance(RPGPlayer rpgPlayer,String currencyId, long amount){
        //玩家登入且数据加载完成后才能执行
        if(!rpgPlayer.getLoginData().isLoginSuccessful() || !rpgPlayer.isDataLoadingComplete()) return false;

        if(!hasCurrency(currencyId)) return false;
        long balance = getBalance(rpgPlayer, currencyId);
        return balance >= amount;
    }


    /**
     * 判断货币类型是否存在
     *
     * @param currencyId
     * @return
     */
    public static boolean hasCurrency(String currencyId){
        return CurrencyTypeConfig.definitions.containsKey(currencyId);
    }

    /**
     * 增加货币
     * 增加的数值不允许小于或等于0
     * 增加后的结果不会超出设定的最大值
     * @param currencyId
     * @param amount
     * @return
     */
    public static boolean deposit(RPGPlayer rpgPlayer ,String currencyId, long amount){
        //玩家登入且数据加载完成后才能执行
        if(!rpgPlayer.getLoginData().isLoginSuccessful() || !rpgPlayer.isDataLoadingComplete()) return false;

        CurrencyDefinition definition = CurrencyTypeConfig.definitions.get(currencyId);
        if(definition == null || amount <= 0) return false;

        PlayerCurrencyEvent.Deposit playerCurrencyEvent = new PlayerCurrencyEvent.Deposit(rpgPlayer, currencyId, amount);
        MinecraftServer.getGlobalEventHandler().call(playerCurrencyEvent);
        if(playerCurrencyEvent.isCancelled()) return false;
        amount = playerCurrencyEvent.getAmount();

        long balanceMax = definition.getMax();
        Map<String, Long> currencyMap = rpgPlayer.getCurrencyMap();

        //当前余额不存在视为 0
        long current = currencyMap.getOrDefault(currencyId, 0L);

        //剩余可增加额度（current >= balanceMax 时 <= 0，表示已满）
        long remaining = balanceMax - current;

        //amount >= remaining 时封顶 否则 current + amount 不会超过 balanceMax 也不会溢出
        long newBalance = (amount >= remaining) ? balanceMax : current + amount;

        currencyMap.put(currencyId, newBalance);
        MSLogger.debug(rpgPlayer, "货币 {} 余额增加 {},当前 {} -> {}", currencyId, amount, current, newBalance);
        return true;
    }

    /**
     * 设置货币余额
     * @param rpgPlayer
     * @param currencyId
     * @param amount
     * @return
     */
    public static boolean setBalance(RPGPlayer rpgPlayer ,String currencyId, long amount){
        //玩家登入且数据加载完成后才能执行
        if(!rpgPlayer.getLoginData().isLoginSuccessful() || !rpgPlayer.isDataLoadingComplete()) return false;

        CurrencyDefinition definition = CurrencyTypeConfig.definitions.get(currencyId);
        if(definition == null || amount <= 0) return false;

        PlayerCurrencyEvent.Set playerCurrencyEvent = new PlayerCurrencyEvent.Set(rpgPlayer, currencyId, amount);
        MinecraftServer.getGlobalEventHandler().call(playerCurrencyEvent);
        if(playerCurrencyEvent.isCancelled()) return false;
        amount = playerCurrencyEvent.getAmount();

        long balanceMax = definition.getMax();
        amount = Math.min(amount, balanceMax);
        rpgPlayer.getCurrencyMap().put(currencyId, amount);
        MSLogger.debug(rpgPlayer, "货币 {} 余额设置为 {}", currencyId, amount);
        return true;
    }

    /**
     * 扣除货币
     * 扣除的数值不允许小于或等于0
     * 只有余额够的情况下才能扣除
     * @param rpgPlayer
     * @param currencyId
     * @param amount
     * @return
     */
    public static boolean withdraw(RPGPlayer rpgPlayer ,String currencyId, long amount){
        //玩家登入且数据加载完成后才能执行
        if(!rpgPlayer.getLoginData().isLoginSuccessful() || !rpgPlayer.isDataLoadingComplete()) return false;

        CurrencyDefinition definition = CurrencyTypeConfig.definitions.get(currencyId);
        if(definition == null || amount <= 0) return false;

        PlayerCurrencyEvent.Withdraw playerCurrencyEvent = new PlayerCurrencyEvent.Withdraw(rpgPlayer, currencyId, amount);
        MinecraftServer.getGlobalEventHandler().call(playerCurrencyEvent);
        if(playerCurrencyEvent.isCancelled()) return false;
        amount = playerCurrencyEvent.getAmount();

        Map<String, Long> currencyMap = rpgPlayer.getCurrencyMap();

        //当前余额不存在视为 0
        long current = currencyMap.getOrDefault(currencyId, 0L);

        //余额不够直接失败先比较 避免下面的减法溢出
        if (current < amount) return false;

        //安全相减：current >= amount 结果落在 [0, current] 不会下溢
        long newBalance = current - amount;

        currencyMap.put(currencyId, newBalance);
        MSLogger.debug(rpgPlayer, "货币 {} 余额扣除 {}", currencyId, amount, current, newBalance);
        return true;
    }



}
