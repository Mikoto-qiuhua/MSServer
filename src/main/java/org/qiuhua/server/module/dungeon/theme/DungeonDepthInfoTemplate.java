package org.qiuhua.server.module.dungeon.theme;

import lombok.Getter;
import org.apache.commons.math3.distribution.EnumeratedDistribution;
import org.apache.commons.math3.util.Pair;
import net.minestom.server.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.loot.LootTable;
import org.qiuhua.server.base.loot.loots.ILootResult;
import org.qiuhua.server.module.itemlib.ItemManager;
import org.qiuhua.server.module.itemlib.ItemSerializer;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.script.evalex.EvalExContext;
import org.qiuhua.server.utils.yaml.ConfigurationSection;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DungeonDepthInfoTemplate {


    /**
     * 信息描述
     */
    @Getter
    private final List<String> description;

    /**
     * 展示的奖励列表
     * 这里提前编译好物品并转换成json
     */
    @Getter
    private final List<String> displayRewards = new ArrayList<>();


    /**
     * 根据模板权重复用的随机分布。
     */
    @Nullable
    private final EnumeratedDistribution<String> templateDistribution;

    /**
     * 通关奖励的战利品表
     */
    @Nullable
    private LootTable completionReward = null;


    private Map<String, Object> customPacket = new HashMap<>();

    /**
     * 从配置节点读取深度信息和模板权重，并预先创建可复用的随机分布。
     * @param section 深度信息配置节点
     */
    public DungeonDepthInfoTemplate(ConfigurationSection section){
        this.description = section.getStringList("description");
        this.templateDistribution = templateDistribution(section.getStringList("templates"));

        //处理自定义数据包
        ConfigurationSection packetSection = section.getConfigurationSection("customPacket");
        if(packetSection != null) {
            customPacket.putAll(packetSection.toMap());
        }

        //提前解析好展示的物品列表
        section.getStringList("displayRewards").forEach(str -> {
            List<ItemStack> itemStacks = ItemManager.create(str);
            if(itemStacks != null && !itemStacks.isEmpty()){
                ItemStack itemStack = itemStacks.getFirst();
                if(itemStack != null && !itemStack.isAir()) displayRewards.add(ItemSerializer.serialize(itemStack));
            }
        });
        //处理通关战利品表
        ConfigurationSection completionRewardSection = section.getConfigurationSection("completionReward");
        if(completionRewardSection != null){
            completionReward = new LootTable(completionRewardSection);
        }
    }


    /**
     * 从配置文件中读取信息
     * 与ConfigurationSection不同的是配置文件中读取的名称为大写开头
     * @param config
     */
    public DungeonDepthInfoTemplate(YamlConfiguration config){
        this.description = config.getStringList("Description");
        this.templateDistribution = templateDistribution(config.getStringList("Templates"));

        //处理自定义数据包
        ConfigurationSection packetSection = config.getConfigurationSection("CustomPacket");
        if(packetSection != null) {
            customPacket.putAll(packetSection.toMap());
        }

        //提前解析好展示的物品列表
        config.getStringList("DisplayRewards").forEach(str -> {
            List<ItemStack> itemStacks = ItemManager.create(str);
            if(itemStacks != null && !itemStacks.isEmpty()){
                ItemStack itemStack = itemStacks.getFirst();
                if(itemStack != null && !itemStack.isAir()) displayRewards.add(ItemSerializer.serialize(itemStack));
            }
        });

        //处理通关战利品表
        ConfigurationSection completionRewardSection = config.getConfigurationSection("CompletionReward");
        if(completionRewardSection != null){
            completionReward = new LootTable(completionRewardSection);
        }
    }


    public Map<String, Object> getCustomPacket(){
        return Map.copyOf(customPacket);
    }


    /**
     * 按配置权重随机选择一个模板ID。分布对象在构造时创建，可被重复调用复用。
     *
     * @return 随机选中的模板ID
     */
    @Nullable
    public String randomTemplate(){
        if(this.templateDistribution == null) return null;
        return templateDistribution.sample();
    }

    /**
     * 获取通关奖励战利品
     * @param rpgPlayer 玩家对象
     * @param evalExContext 计算的上下文
     * @param data 条件和物品生成的上下文
     * @return
     */
    public List<ILootResult> getCompletionReward(RPGPlayer rpgPlayer, EvalExContext evalExContext, Map<String, Object> data){
        List<ILootResult> results = new ArrayList<>();
        if(completionReward == null) return results;
        return completionReward.getLootResult(rpgPlayer, evalExContext, data);
    }




    @Nullable
    private EnumeratedDistribution<String> templateDistribution(List<String> templates){
        if(templates.isEmpty()) return null;
        List<Pair<String, Double>> weightedTemplates = new ArrayList<>();
        for(String template : templates){
            String[] values = template.split("::", -1);
            if(values.length != 2) {
                MSLogger.warn("地牢模板 {} 格式必须为 模版ID::权重值", template);
                continue;
            }
            String templateId = values[0].trim();
            double weight;
            try{
                weight = Double.parseDouble(values[1].trim());
            }catch(NumberFormatException exception){
                MSLogger.warn("模板 {} 权重必须是数字", template);
                continue;
            }
            if(weight <= 0){
                MSLogger.warn("模板 {} 权重必须大于0", template);
                continue;
            }
            weightedTemplates.add(new Pair<>(templateId, weight));
        }
        if(weightedTemplates.isEmpty()) return null;
        return new EnumeratedDistribution<>(weightedTemplates);
    }
}
