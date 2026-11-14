package org.qiuhua.server.module.attribute;

import lombok.Getter;
import net.kyori.adventure.nbt.BinaryTag;
import net.kyori.adventure.nbt.BinaryTagTypes;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import net.kyori.adventure.nbt.ListBinaryTag;
import net.minestom.server.entity.Entity;
import net.minestom.server.item.ItemStack;
import net.minestom.server.tag.Tag;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.entity.AbstractAiEntity;
import org.qiuhua.server.base.config.ConfigManager;
import org.qiuhua.server.module.attribute.config.AttributeConfig;
import org.qiuhua.server.module.attribute.config.AttributeInfoConfig;
import org.qiuhua.server.module.attribute.command.AttributeCommand;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AttributeManager {

    /**
     * 属性存储 NBT 标签。
     */
    public static final Tag<BinaryTag> ATTRIBUTE_DATA = Tag.NBT("attribute_data");


    public static void init(){
        ConfigManager.loadConfig("attribute", "attributes", new AttributeInfoConfig());
        ConfigManager.loadConfig("attribute", "config", new AttributeConfig());
        new AttributeCommand();
    }

    /**
     * 记录全部属性的配置
     */
    @Getter
    private final static Map<String, AttributeDataConfig> attributesDataConfigMap = new HashMap<>();

    /**
     * 配置级映射顺序缓存，避免实体刷新时重复排序和输出循环警告。
     */
    private static AttributeMappingPlan mappingPlan;


    /**
     * 注册一个属性
     * @param key 属性key
     * @param attributeConfig 属性配置
     */
    public static void register(String key, AttributeDataConfig attributeConfig){
        attributesDataConfigMap.put(key, attributeConfig);
        mappingPlan = null;
    }

    /**
     * 根据已注册的属性重建映射顺序，并警告和跳过循环映射。
     */
    public static void refreshMappingPlan(){
        mappingPlan = AttributeMappingPlan.create(attributesDataConfigMap);
    }

    static AttributeMappingPlan getMappingPlan(){
        AttributeMappingPlan current = mappingPlan;
        if(current == null){
            synchronized (AttributeManager.class){
                current = mappingPlan;
                if(current == null){
                    current = AttributeMappingPlan.create(attributesDataConfigMap);
                    mappingPlan = current;
                }
            }
        }
        return current;
    }

    /**
     * 获取对应的属性配置
     * 可以是属性key
     * 也可以是属性name
     * @param attribute 属性名称或者属性key
     * @return
     */
    @Nullable
    public static AttributeDataConfig getAttributeDataConfig(String attribute){
        for (AttributeDataConfig attributeDataConfig : attributesDataConfigMap.values()){
            if(attributeDataConfig.getNames().contains(attribute)) {
                return attributeDataConfig;
            }
        }
        return attributesDataConfigMap.get(attribute);
    }


    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\{([^}]*)}");

    /**
     * 解析字符串上的属性信息
     * "最大生命值:{5 + (11 * level}"
     * "最大生命值:5%"
     * @param attributeString 属性字符串
     * @param caster 占位符施法者
     * @param variables 占位符变量
     * @return
     */
    @Nullable
    public static AttributeNBTData getAttributeNBTData(String attributeString, Entity caster, Map<String, Object> variables){
        ReadPattern readPattern = ReadPattern.DEFAULT;
        if(attributeString.endsWith("%")){
            readPattern = ReadPattern.PERCENT;
            attributeString = attributeString.substring(0, attributeString.length() - 1);
        }
        String[] parts = attributeString.split(":");
        if(parts.length == 2){
            String attributeName = parts[0];

            AttributeDataConfig attributeDataConfig = AttributeManager.getAttributeDataConfig(attributeName);
            if(attributeDataConfig == null) {
                MSLogger.warn("属性 {} 未找到配置", attributeName);
                return null;
            }

            double amount;

            //尝试使用公式解析
            Matcher matcher = PLACEHOLDER_PATTERN.matcher(parts[1]);
            if(matcher.find() || parts[1].indexOf('<') >= 0) {
                amount = PlaceholderManager.doubleValue(parts[1], 0.0).get(caster, null, variables);
            }else {
                try {
                    amount = Double.parseDouble(parts[1]);
                } catch (NumberFormatException e) {
                    MSLogger.warn("属性 {} 解析失败", attributeString);
                    return null;
                }
            }
            if(readPattern == ReadPattern.PERCENT){
                amount = amount / 100;
            }
            return new AttributeNBTData(attributeDataConfig.getAttributeKey(), attributeName, readPattern, amount);
        }
        MSLogger.warn("属性 {} 解析失败", attributeString);
        return null;
    }


    /**
     * 从字符列表中获取属性组
     * @param attributes 字符串属性列表
     * @param caster 占位符施法者
     * @param variables 占位符变量
     * @return
     */
    public static AttributeCompileGroup getStringAttributeGroup(List<String> attributes, Entity caster, Map<String, Object> variables){
        List<AttributeNBTData> attributeNBTDataList = new ArrayList<>();
        attributes.forEach(string -> {
            attributeNBTDataList.add(getAttributeNBTData(string, caster, variables));
        });
        return new AttributeCompileGroup(attributeNBTDataList);
    }

    /**
     * 从字符列表中获取属性
     * @param attributes 字符串属性列表
     * @param caster 占位符施法者
     * @param variables 占位符变量
     * @return
     */
    public static List<AttributeNBTData> getListAttributeNBTData(List<String> attributes, Entity caster, Map<String, Object> variables){
        List<AttributeNBTData> attributeNBTDataList = new ArrayList<>();
        attributes.forEach(s -> {
            AttributeNBTData attributeNBTData = AttributeManager.getAttributeNBTData(s, caster, variables);
            if(attributeNBTData != null){
                attributeNBTDataList.add(attributeNBTData);
            }
        });
        return attributeNBTDataList;
    }



    /**
     * 获取物品上的属性
     * 物品包含多个属性 所以他的结果应该是属性组
     * @param itemStack
     * @return
     */
    public static AttributeCompileGroup getItemAttributeGroup(ItemStack itemStack){
        List<AttributeNBTData> attributeNBTDataList = getItemAttributeNBTData(itemStack);
        return new AttributeCompileGroup(attributeNBTDataList);
    }

    /**
     * 获取物品上的属性
     * 物品包含多个属性 所以他的结果应该是属性组
     * @param itemStackList
     * @return
     */
    public static AttributeCompileGroup getItemAttributeGroup(List<ItemStack> itemStackList){
        List<AttributeNBTData> attributeNBTDataList = new ArrayList<>();
        itemStackList.forEach(itemStack -> {
            attributeNBTDataList.addAll(getItemAttributeNBTData(itemStack));
        });
        return new AttributeCompileGroup(attributeNBTDataList);
    }

    /**
     * 从物品上面重新获取属性合集
     * @param itemStack
     * @return
     */
    public static List<AttributeNBTData> getItemAttributeNBTData(ItemStack itemStack){
        List<AttributeNBTData> attributeNBTDataList = new ArrayList<>();
        //获取物品的 NBT 标签
        BinaryTag binaryTag = itemStack == null ? null : itemStack.getTag(ATTRIBUTE_DATA);
        if(binaryTag instanceof ListBinaryTag listTag){
            //列表顺序即属性顺序
            for(BinaryTag element : listTag){
                if(element instanceof CompoundBinaryTag compoundTag){
                    AttributeNBTData attributeData = parseAttributeTag(compoundTag);
                    if(attributeData != null){
                        attributeNBTDataList.add(attributeData);
                    }
                }
            }
        }
        return attributeNBTDataList;
    }


    /**
     * 解析单个自定义属性标签
     * @param attributeTag 属性复合标签
     * @return AttributeNBTData 对象,如果解析失败则返回 null
     */
    @Nullable
    private static AttributeNBTData parseAttributeTag(CompoundBinaryTag attributeTag) {
        // 根据你的自定义结构读取字段
        String attributeKey = attributeTag.getString("attribute_key", "");
        String attributeName = attributeTag.getString("attribute_name", "");
        String readPattern = attributeTag.getString("read_pattern", "");
        double amount = attributeTag.getDouble("amount", 0.0);
        Integer enchantmentCount = attributeTag.getInt("enchantment_count", 0);
        String uuid = attributeTag.getString("uuid", UUID.randomUUID().toString());
        if(attributeKey.isEmpty() || attributeName.isEmpty() || readPattern.isEmpty()) return null;
        return new AttributeNBTData(attributeKey, attributeName, ReadPattern.valueOf(readPattern.toUpperCase()), amount, enchantmentCount, uuid);
    }


    /**
     * 将AttributeCompileGroup数据转换成 字符串 map格式
     * @param attributeCompileGroup
     * @return
     */
    public static Map<String, String> attributeCompileGroupToMap(AttributeCompileGroup attributeCompileGroup){
        Map<String, String> map = new HashMap<>();
        attributeCompileGroup.getCompileDataMap().values().forEach(compileData -> {
            String string;
            if(compileData.getReadPattern() == ReadPattern.DEFAULT){
                string = compileData.total().toString();
            }else {
                string = compileData.total() * 100 + "%";
            }
            map.put(compileData.getAttributeKey(), string);
        });
        return map;
    }


    /**
     * 添加一个属性源
     * @param attributeCompileGroup
     * @param source
     */
    public static void addAttribute(Entity entity, AttributeCompileGroup attributeCompileGroup, String source){
        if(entity instanceof AbstractAiEntity abstractAiEntity){
            abstractAiEntity.addAttribute(attributeCompileGroup, source);
        }else if (entity instanceof RPGPlayer rpgPlayer){
            rpgPlayer.addAttribute(attributeCompileGroup, source);
        }
    }

    /**
     * 移除一个属性
     * @param source
     */
    public static void removeAttribute(Entity entity, String source){
        if(entity instanceof AbstractAiEntity abstractAiEntity){
            abstractAiEntity.removeAttribute(source);
        }else if (entity instanceof RPGPlayer rpgPlayer){
            rpgPlayer.removeAttribute(source);
        }
    }

    /**
     * 获取指定属性的实际结果
     * @param attributeKey
     * @return
     */
    public static Double getAttributeTotal(Entity entity, String attributeKey){
        Double total = 0.0;
        if(entity instanceof AbstractAiEntity abstractAiEntity){
            total = abstractAiEntity.getAttributeTotal(attributeKey);
        }else if (entity instanceof RPGPlayer rpgPlayer){
            total = rpgPlayer.getAttributeTotal(attributeKey);
        }
        return total;
    }

    /**
     * 获取指定属性的实际加算合计
     * @param attributeKey
     * @return
     */
    public static Double getAttributeAmount(Entity entity, String attributeKey){
        Double amount = 0.0;
        if(entity instanceof AbstractAiEntity abstractAiEntity){
            amount = abstractAiEntity.getAttributeAmount(attributeKey);
        }else if (entity instanceof RPGPlayer rpgPlayer){
            amount = rpgPlayer.getAttributeAmount(attributeKey);
        }
        return amount;
    }

    /**
     * 获取指定属性的实际乘算合计
     * @param attributeKey
     * @return
     */
    public static Double getAttributePercent(Entity entity, String attributeKey){
        Double percent = 0.0;
        if(entity instanceof AbstractAiEntity abstractAiEntity){
            percent = abstractAiEntity.getAttributePercent(attributeKey);
        }else if (entity instanceof RPGPlayer rpgPlayer){
            percent = rpgPlayer.getAttributePercent(attributeKey);
        }
        return percent;
    }

    /**
     * 获取这个属性的最大值 如果是null则代表没有
     * @param attributeKey
     * @return
     */
    @Nullable
    public static Double getAttributeMax(Entity entity, String attributeKey){
        Double max = 0.0;
        if(entity instanceof AbstractAiEntity abstractAiEntity){
            max = abstractAiEntity.getAttributePercent(attributeKey);
        }else if (entity instanceof RPGPlayer rpgPlayer){
            max = rpgPlayer.getAttributePercent(attributeKey);
        }
        return max;
    }

    /**
     * 获取这个属性的最小值 如果是null则代表没有
     * @param attributeKey
     * @return
     */
    @Nullable
    public static Double getAttributeMin(Entity entity, String attributeKey){
        Double min = 0.0;
        if(entity instanceof AbstractAiEntity abstractAiEntity){
            min = abstractAiEntity.getAttributePercent(attributeKey);
        }else if (entity instanceof RPGPlayer rpgPlayer){
            min = rpgPlayer.getAttributePercent(attributeKey);
        }
        return min;
    }


    /**
     * 更新实体身上的属性
     */
    public static void updateAttribute(Entity entity){
        if(entity instanceof AbstractAiEntity abstractAiEntity){
            abstractAiEntity.updateAttribute();
        }else if (entity instanceof RPGPlayer rpgPlayer){
            rpgPlayer.updateAttribute();
        }
    }

    /**
     * 处理实体的原版属性更新
     */
    public static void updateVanilla(Entity entity){
        if(entity instanceof AbstractAiEntity abstractAiEntity){
            abstractAiEntity.updateVanilla();
        }else if (entity instanceof RPGPlayer rpgPlayer){
            rpgPlayer.updateVanilla();
        }
    }

    /**
     * 读取物品上的属性 UUID 列表（保持写入顺序）。
     *
     * @param itemStack 物品
     * @return 属性 UUID 列表，无属性时返回空列表
     */
    public static List<String> getAttributeUuids(ItemStack itemStack) {
        if (itemStack == null) {
            return List.of();
        }
        List<AttributeNBTData> attributes = getItemAttributeNBTData(itemStack);
        List<String> uuids = new ArrayList<>(attributes.size());
        for (AttributeNBTData attributeData : attributes) {
            if (attributeData.getUuid() != null) {
                uuids.add(attributeData.getUuid());
            }
        }
        return uuids;
    }

    /**
     * 在物品属性数据上追加一条属性并返回新物品。
     *
     * @param itemStack 物品
     * @param attributeData 属性数据
     * @return 追加后的新物品
     */
    public static ItemStack addAttributeToItem(ItemStack itemStack, AttributeNBTData attributeData) {
        if (itemStack == null || attributeData == null) {
            return itemStack;
        }
        List<AttributeNBTData> attributes = getItemAttributeNBTData(itemStack);
        attributes.add(attributeData);
        return writeAttributeData(itemStack, attributes);
    }

    /**
     * 修改物品上指定 UUID 的属性并返回新物品。
     *
     * <p>UUID 已存在时替换对应属性，不存在时追加为新属性。</p>
     *
     * @param itemStack 物品
     * @param uuid 属性 UUID
     * @param attributeData 新的属性数据
     * @return 修改后的新物品
     */
    public static ItemStack modifyAttributeOnItem(ItemStack itemStack, String uuid, AttributeNBTData attributeData) {
        if (itemStack == null || uuid == null || attributeData == null) {
            return itemStack;
        }
        List<AttributeNBTData> attributes = getItemAttributeNBTData(itemStack);
        AttributeNBTData replacement = new AttributeNBTData(attributeData.getAttributeKey(),
                attributeData.getAttributeName(), attributeData.getReadPattern(),
                attributeData.getAmount(), attributeData.getEnchantmentCount(), uuid);
        boolean replaced = false;
        for (int index = 0; index < attributes.size(); index++) {
            if (uuid.equals(attributes.get(index).getUuid())) {
                attributes.set(index, replacement);
                replaced = true;
                break;
            }
        }
        if (!replaced) {
            attributes.add(replacement);
        }
        return writeAttributeData(itemStack, attributes);
    }

    /**
     * 删除物品上指定 UUID 的属性并返回新物品。
     *
     * @param itemStack 物品
     * @param uuid 属性 UUID
     * @return 删除后的新物品
     */
    public static ItemStack removeAttributeFromItem(ItemStack itemStack, String uuid) {
        if (itemStack == null || uuid == null) {
            return itemStack;
        }
        List<AttributeNBTData> attributes = getItemAttributeNBTData(itemStack);
        attributes.removeIf(attributeData -> uuid.equals(attributeData.getUuid()));
        return writeAttributeData(itemStack, attributes);
    }

    /**
     * 按列表顺序批量写回物品属性数据并返回新物品。
     *
     * <p>列表为空时删除 attribute_data 标签。</p>
     *
     * @param itemStack 物品
     * @param attributes 属性数据列表（保持顺序）
     * @return 写回后的新物品
     */
    public static ItemStack writeAttributeData(ItemStack itemStack, List<AttributeNBTData> attributes) {
        if (itemStack == null) {
            return null;
        }
        if (attributes == null || attributes.isEmpty()) {
            return itemStack.withTag(ATTRIBUTE_DATA, null);
        }

        List<BinaryTag> tags = new ArrayList<>(attributes.size());
        for (AttributeNBTData attributeData : attributes) {
            tags.add(encodeAttribute(attributeData));
        }

        return itemStack.withTag(ATTRIBUTE_DATA, ListBinaryTag.listBinaryTag(BinaryTagTypes.COMPOUND, tags));
    }

    /**
     * 将属性数据写入物品构建器。
     *
     * <p>列表为空时不写入任何标签。UUID 取自 {@link AttributeNBTData#getUuid()}，
     * 为空时随机生成并写回，写入结果与 {@code item_data.attribute_default_values} 中的记录保持一致，
     * 避免刷新时被误判为外部属性。</p>
     *
     * @param builder 物品构建器
     * @param attributes 属性数据列表
     */
    public static void writeAttributeData(ItemStack.Builder builder, List<AttributeNBTData> attributes) {
        if (builder == null || attributes == null || attributes.isEmpty()) {
            return;
        }
        List<BinaryTag> tags = new ArrayList<>(attributes.size());
        for (AttributeNBTData attributeData : attributes) {
            tags.add(encodeAttribute(attributeData));
        }
        builder.setTag(ATTRIBUTE_DATA, ListBinaryTag.listBinaryTag(BinaryTagTypes.COMPOUND, tags));
    }



    /**
     * 编码单条属性为复合标签。
     *
     * <p>uuid 为 null 时使用随机 UUID 编码，避免写入无效身份。</p>
     *
     * @param attributeData 属性数据
     * @return 属性复合标签
     */
    private static CompoundBinaryTag encodeAttribute(AttributeNBTData attributeData) {
        return CompoundBinaryTag.builder()
                .putString("uuid", attributeData.getUuid())
                .putString("attribute_key", attributeData.getAttributeKey())
                .putString("attribute_name", attributeData.getAttributeName())
                .putString("read_pattern", attributeData.getReadPattern().toString())
                .putDouble("amount", attributeData.getAmount())
                .putInt("enchantment_count", attributeData.getEnchantmentCount())
                .build();
    }
}
