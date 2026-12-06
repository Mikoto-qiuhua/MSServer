package org.qiuhua.server.module.currency;

import org.qiuhua.server.base.config.ConfigManager;
import org.qiuhua.server.module.currency.config.CurrencyTypeConfig;
import org.qiuhua.server.module.player.RPGPlayer;

import java.util.Currency;
import java.util.Map;

public class CurrencyManager {

    public static void init(){
        ConfigManager.loadConfig("currency", "type", new CurrencyTypeConfig());
    }


    /**
     * 获取玩家指定货币的余额
     * 没有货币的情况下返回0
     * @param rpgPlayer
     * @param currencyId
     * @return
     */
    public static long getBalance(RPGPlayer rpgPlayer, String currencyId){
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
     * 有效请求即使实际增加量为零也按成功受理处理
     * @param currencyId
     * @param amount
     * @return
     */
    public static boolean deposit(RPGPlayer rpgPlayer ,String currencyId, long amount){
        if(!rpgPlayer.isOnline() || !rpgPlayer.isDataLoadingComplete() || amount <= 0) return false;
        CurrencyDefinition definition = CurrencyTypeConfig.definitions.get(currencyId);
        if(definition == null) return false;

        Map<String, Long> currencyMap = rpgPlayer.getCurrencyMap();
        //当前余额不存在视为 0
        long current = currencyMap.getOrDefault(currencyId, 0L);
        long balanceMax = definition.getMax();
        //已达到或高于最大值时实际增加量为零
        if(current >= balanceMax) return true;

        long newBalance;
        try {
            newBalance = Math.min(Math.addExact(current, amount), balanceMax);
        } catch (ArithmeticException overflow) {
            //发放金额为正，溢出说明数学结果大于可表示的最大余额
            newBalance = balanceMax;
        }
        currencyMap.put(currencyId, newBalance);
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
        if(!hasCurrency(currencyId) || amount <= 0) return false;
        long balanceMax = CurrencyTypeConfig.definitions.get(currencyId).getMax();
        amount = Math.min(amount, balanceMax);
        rpgPlayer.getCurrencyMap().put(currencyId, amount);
        return true;
    }

    /**
     * 扣除货币
     * 扣除的数值不允许小于或等于0
     * 扣除后的结果不会超出设定的最小值
     * 只有余额够的情况下才能扣除
     * @param rpgPlayer
     * @param currencyId
     * @param amount
     * @return
     */
    public static boolean withdraw(RPGPlayer rpgPlayer ,String currencyId, long amount){
        if(!hasCurrency(currencyId) || amount <= 0) return false;
        long balanceMin = CurrencyTypeConfig.definitions.get(currencyId).getMin();
        Map<String, Long> currencyMap = rpgPlayer.getCurrencyMap();

        //当前余额不存在视为 0
        long current = currencyMap.getOrDefault(currencyId, 0L);

        //余额不够直接失败先比较 避免下面的减法溢出
        if (current < amount) return false;

        //安全相减：current >= amount 结果落在 [0, current] 不会下溢
        long newBalance = current - amount;

        //扣除后低于最小值 同样视为不够
        if(newBalance < balanceMin) return false;
        currencyMap.put(currencyId, newBalance);
        return true;
    }



}
