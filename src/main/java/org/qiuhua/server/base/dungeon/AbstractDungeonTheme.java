package org.qiuhua.server.base.dungeon;

import lombok.Getter;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.module.dungeon.entry.DungeonEntryLimit;
import org.qiuhua.server.module.dungeon.entry.DungeonEntryLimitType;
import org.qiuhua.server.module.dungeon.theme.DungeonThemeType;
import org.qiuhua.server.module.dungeon.theme.DungeonDepthInfoTemplate;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.ConfigurationSection;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.util.HashMap;
import java.util.Map;
import java.time.LocalDate;
import java.time.temporal.WeekFields;

public abstract class AbstractDungeonTheme {

    /**
     * 主题类型
     */
    @Getter
    protected final DungeonThemeType themeType;

    /**
     * 主题ID
     */
    @Getter
    protected final String themeId;

    /**
     * 限制进入的派对大小
     */
    @Getter
    protected final int partySize;

    /**
     * 地牢深度模版
     */
    protected final Map<Integer, DungeonDepthInfoTemplate> depthInfoTemplates = new HashMap<>();

    /**
     * 地牢的基础信息
     */
    protected final DungeonDepthInfoTemplate dungeonInfo;

    /**
     * 默认深度
     */
    @Getter
    protected final int defaultDepth;

    /**
     * 最大深度
     */
    @Getter
    protected final int maxDepth;

    /**
     * 地牢的奖励发放周期
     */
    @Getter
    protected final DungeonEntryLimit dungeonEntryLimit;


    public AbstractDungeonTheme(String themeId, YamlConfiguration config, DungeonThemeType themeType){
        this.themeId = themeId;
        this.themeType = themeType;
        partySize = config.getInt("PartySize", 4);
        defaultDepth = config.getInt("DefaultDepth", 1);
        maxDepth = config.getInt("MaxDepth", 9999);
        ConfigurationSection dungeonEntryLimitSection = config.getConfigurationSection("DungeonEntryLimit");
        dungeonEntryLimit = new DungeonEntryLimit(dungeonEntryLimitSection);

        dungeonInfo = new DungeonDepthInfoTemplate(config);

        //处理其他深度信息
        ConfigurationSection dungeonDepthInfoSection = config.getConfigurationSection("DepthInfoTemplates");
        if(dungeonDepthInfoSection != null){
            for (String key : dungeonDepthInfoSection.getKeys(false)) {
                DungeonDepthInfoTemplate template = new DungeonDepthInfoTemplate(dungeonDepthInfoSection.getConfigurationSection(key));
                depthInfoTemplates.put(Integer.valueOf(key), template);
            }
        }

        MSLogger.debug("地牢主题 {} 加载完成,主题类型 {},派对大小 {},奖励领取限制 {}:{},自定义深度信息 {} 个", themeId, themeType, partySize, dungeonEntryLimit.getType(), dungeonEntryLimit.getTotal(), depthInfoTemplates.size());
    }




    /**
     * 获取指定深度的覆盖信息。
     *
     * @param depth 地牢深度
     * @return 已配置的覆盖信息，未配置时返回 默认的基础信息
     */
    public DungeonDepthInfoTemplate getDepthInfo(@Nullable Integer depth){
        DungeonDepthInfoTemplate template = depthInfoTemplates.get(depth);
        if(template == null){
            template = dungeonInfo;
        }
        return template;
    }

}
