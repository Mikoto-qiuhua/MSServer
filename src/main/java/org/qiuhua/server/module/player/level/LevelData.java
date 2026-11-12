package org.qiuhua.server.module.player.level;

import lombok.Getter;
import net.minestom.server.MinecraftServer;
import org.qiuhua.server.module.player.config.PlayerMessageConfig;
import org.qiuhua.server.module.player.event.PlayerAddExpEvent;
import org.qiuhua.server.module.player.event.PlayerLevelUpEvent;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.Map;

public class LevelData {

    /**
     * 引用的等级信息
     */
    @Getter
    private final LevelDefinition definition;

    /**
     * 等级ID
     */
    @Getter
    private final String levelId;
    /**
     * 当前等级
     */
    @Getter
    private int level;

    /**
     * 当前经验值
     */
    @Getter
    private int exp;

    /**
     * 创建玩家等级状态。
     * @param definition 共享等级规则
     * @param levelId 等级ID
     */
    public LevelData(LevelDefinition definition, String levelId) {
        this.definition = definition;
        this.levelId = levelId;
        this.level = definition.getBaseLevel();
    }

    /**
     * 获取当前等级升级所需经验。
     * @return 升级所需经验
     */
    public int getExpMax() {
        LevelExpData data = definition.getLevelExpData(level);
        return data == null ? 0 : data.getExp();
    }

    /**
     * 应用持久化等级状态。
     * @param level 等级
     * @param exp 经验
     */
    public void setState(int level, int exp) {
        this.level = Math.max(definition.getBaseLevel(), level);
        this.exp = Math.max(0, exp);
    }

    /**
     * 添加经验值并处理升级逻辑 会检查经验追踪
     * @param amount 要添加的经验值
     * @return 是否升级成功
     */
    public boolean addExp(RPGPlayer rpgPlayer, int amount){
        if(amount <= 0) return false;

        PlayerAddExpEvent playerAddExpEvent = new PlayerAddExpEvent(rpgPlayer, levelId, amount);
        MinecraftServer.getGlobalEventHandler().call(playerAddExpEvent);
        if(playerAddExpEvent.isCancelled()) return false;
        amount = playerAddExpEvent.getExp();

        //防止整数溢出
        long newExp = (long)this.exp + amount;
        if(newExp > Integer.MAX_VALUE) {
            this.exp = Integer.MAX_VALUE;
        } else {
            this.exp = (int)newExp;
        }
        MSLogger.debug(rpgPlayer,"等级 {} 增加经验 {} 当前经验值: {}/{} | 当前等级 {}", levelId, amount, exp, getExpMax(), level);
        return checkLevelUp(rpgPlayer);
    }

    /**
     * 检查并执行升级
     */
    private boolean checkLevelUp(RPGPlayer rpgPlayer) {
        boolean leveledUp = false;
        while(canLevelUp(rpgPlayer)) {
            if(!performLevelUp(rpgPlayer)) break;
            leveledUp = true;
        }
        return leveledUp;
    }

    /**
     * 检查是否可以升级
     */
    private boolean canLevelUp(RPGPlayer rpgPlayer) {
        LevelExpData currentData = definition.getLevelExpData(level);
        if(currentData == null) return false;

        return definition.getLevelExpData(level + 1) != null
                && exp >= currentData.getExp()
                && currentData.checkCondition(rpgPlayer);
    }

    /**
     * 执行升级逻辑
     */
    private boolean performLevelUp(RPGPlayer rpgPlayer) {
        LevelExpData currentData = definition.getLevelExpData(level);
        if (currentData == null || exp < currentData.getExp()) {
            return false;
        }

        //保存旧等级用于事件
        int oldLevel = this.level;
        int newLevel = this.level + 1;

        //触发事件
        PlayerLevelUpEvent playerLevelUpEvent = new PlayerLevelUpEvent(rpgPlayer, levelId, oldLevel, newLevel);
        MinecraftServer.getGlobalEventHandler().call(playerLevelUpEvent);
        //如果事件被取消 那就不升级了
        if(playerLevelUpEvent.isCancelled()) return false;

        // 扣除经验并升级
        this.exp -= currentData.getExp();
        this.level++;

        // 检查是否达到最高等级
        LevelExpData nextData = definition.getLevelExpData(level + 1);
        if(nextData == null) {
            this.exp = 0;
            MSLogger.debug(rpgPlayer,"等级 {} 达到最高等级", levelId);
        }
        currentData.runActions(rpgPlayer);
        PlayerMessageConfig.instance.sendMessage("SlotLocked", rpgPlayer, rpgPlayer, Map.of("levelId", levelId, "exp", exp, "level", level, "expMax", getExpMax()));
        MSLogger.debug(rpgPlayer,"等级配置 {} 升级成功 经验值: {}/{} | 当前等级 {}", levelId, exp, getExpMax(), level);
        return true;
    }

}
