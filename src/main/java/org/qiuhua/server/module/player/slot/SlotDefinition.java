package org.qiuhua.server.module.player.slot;

import lombok.Getter;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.arcartx.core.keybind.ArcartXKeyBindRegistry;
import org.qiuhua.server.arcartx.util.collections.KeyCallBack;
import org.qiuhua.server.base.meta.IMeta;
import org.qiuhua.server.module.player.PlayerState;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.script.JavaScript;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

import java.util.*;

public class SlotDefinition implements IMeta {


    /**
     * 有序map
     */
    public static final LinkedHashMap<String, SlotDefinition> slotDefinitionMap = new LinkedHashMap<>();

    /**
     * 槽位的内部id
     */
    @Getter
    private final String slotId;

    /**
     * 槽位类型
     */
    @Getter
    private final SlotType slotType;

    /**
     * js条件
     */
    @Getter
    private final String condition;

    /**
     * 默认生成的物品id
     */
    @Getter
    private final String defaultItemId;

    /**
     * 默认检查冲突的槽位类型
     */
    @Getter @Nullable
    private final SlotType duplicateScope;

    /**
     * 这个槽位映射到的原版背包位置。
     */
    @Getter
    private final List<Integer> mappingSlot = new ArrayList<>();

    /**
     * 当前槽位物品命中后锁定其他自定义槽位的规则。
     */
    @Getter @Nullable
    private final LockRule lockRule;

    /**
     * 需要存在物品才能放入本槽位的其他自定义槽位 ID 列表。
     */
    @Getter
    private final List<String> requiredSlots = new ArrayList<>();

    protected final Map<String, Object> options = new HashMap<>();

    public SlotDefinition(SlotType slotType, String slotId, ConfigurationSection config){
        this.slotType = slotType;
        this.slotId = slotId;
        condition = config.getString("condition", "");
        defaultItemId = config.getString("defaultItemId", "");
        duplicateScope = SlotType.parse(config.getString("duplicateScope", null));
        ConfigurationSection optionsSection = config.getConfigurationSection("options");
        if(optionsSection != null){
            options.putAll(optionsSection.toMap());
        }
        //进行js条件预编译
        JavaScript.precompile(condition);

        //添加映射槽位
        if(slotType == SlotType.EQUIP && options.containsKey("mappingSlots")){
            for(Object slot : optionsSection.getList("mappingSlots")){
                if(slot instanceof Number number) mappingSlot.add(number.intValue());
            }
        }

        ConfigurationSection lockRuleSection = optionsSection == null ? null : optionsSection.getConfigurationSection("lockRules");
        if(lockRuleSection == null){
            lockRule = null;
        }else {
            String path = lockRuleSection.getString("path", "");
            List<?> values = lockRuleSection.getList("value");
            List<String> equipSlots = lockRuleSection.getStringList("slots");
            lockRule = path.isEmpty() || values == null || values.isEmpty() || equipSlots.isEmpty()
                    ? null
                    : new LockRule(path, new ArrayList<>(values), equipSlots);
        }

        //解析前置需求槽位
        if(options.containsKey("requiredSlots")){
            for(Object slot : optionsSection.getList("requiredSlots")){
                if(slot instanceof String id && !id.isEmpty() && !requiredSlots.contains(id)){
                    requiredSlots.add(id);
                }
            }
        }

        //注册按键
        if(slotType == SlotType.SKILL && options.containsKey("skillKey")){
            ArcartXKeyBindRegistry.registerClientKeyBind(slotId, "服务器技能按键", getMetaString("skillKey"), new KeyCallBack() {
                @Override
                public void onPress(RPGPlayer rpgPlayer) {
                    if(rpgPlayer.getPlayerState() != PlayerState.Ready){
                        return;
                    };
                    if(rpgPlayer.getSlotDataMap().get(slotId) instanceof SkillSlot skillSlot){
                        skillSlot.castSkill();
                    }
                }

                @Override
                public void onRelease(RPGPlayer rpgPlayer) {

                }
            });
        }

    }

    /**
     * 获取原始数据存储的 Map。
     * <p>
     * 该 Map 中的值必须符合接口注释中定义的类型规则（基础类型、嵌套 Map、嵌套 List）。
     * 实现类应尽量返回不可修改的视图，以保证数据不被意外改变。
     * </p>
     *
     * @return 存储键值对的 Map
     */
    @Override
    public Map<String, Object> getMeta() {
        return options;
    }

    /**
     * 描述物品 NBT 命中后需要锁定的自定义槽位。
     * @param path 用于读取物品 NBT 的路径
     * @param values 可触发锁定的 NBT 值
     * @param slots 命中后锁定的槽位 ID
     */
    public record LockRule(String path, List<Object> values, List<String> slots) {
    }
}
