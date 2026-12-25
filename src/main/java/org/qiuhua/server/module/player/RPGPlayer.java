package org.qiuhua.server.module.player;

import lombok.Getter;
import lombok.Setter;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.title.TitlePart;
import net.kyori.adventure.util.Ticks;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.LivingEntity;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.damage.Damage;
import net.minestom.server.item.ItemStack;
import net.minestom.server.network.packet.server.play.DamageEventPacket;
import net.minestom.server.network.packet.server.play.SoundEffectPacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.arcartx.core.entity.IArcartXEntity;
import org.qiuhua.server.arcartx.core.entity.data.ArcartXPlayer;
import org.qiuhua.server.arcartx.core.ui.adapter.ArcartXUI;
import org.qiuhua.server.arcartx.core.ui.adapter.BasePacket;
import org.qiuhua.server.base.attribute.IAttribute;
import org.qiuhua.server.base.buff.AbstractBuffEffect;
import org.qiuhua.server.base.buff.IBuffEffect;
import org.qiuhua.server.base.enchantment.IEnchantment;
import org.qiuhua.server.base.trigger.ITriggerProfile;
import org.qiuhua.server.base.trigger.TriggerProfile;
import org.qiuhua.server.module.combat.event.RestoreHealthCalculateEvent;
import org.qiuhua.server.module.dungeon.DungeonManager;
import org.qiuhua.server.module.enchantment.EnchantmentManager;
import org.qiuhua.server.module.enchantment.EnchantmentNBTData;
import org.qiuhua.server.module.permission.PermissionManager;
import org.qiuhua.server.module.permission.model.Node;
import org.qiuhua.server.module.permission.model.PermissionUser;
import org.qiuhua.server.module.player.currency.CurrencyData;
import org.qiuhua.server.module.player.config.PlayerMessageConfig;
import org.qiuhua.server.module.player.data.PlayerPersistentData;
import org.qiuhua.server.module.player.event.PlayerMagicEvent;
import org.qiuhua.server.module.player.level.LevelData;
import org.qiuhua.server.module.player.config.LevelConfig;
import org.qiuhua.server.base.meta.IMeta;
import org.qiuhua.server.base.transaction.AssetTransactionQueue;
import org.qiuhua.server.base.config.ServerConfig;
import org.qiuhua.server.base.player.slot.AbstractSlotData;
import org.qiuhua.server.module.combat.CombatData;
import org.qiuhua.server.module.combat.event.CombatDamageCalculateEvent;
import org.qiuhua.server.module.player.slot.*;
import org.qiuhua.server.module.player.ui.PlayerMainHUD;
import org.qiuhua.server.module.quest.Quest;
import org.qiuhua.server.module.quest.QuestRecord;
import org.qiuhua.server.module.attribute.AttributeCompileGroup;
import org.qiuhua.server.module.attribute.AttributeManager;
import org.qiuhua.server.module.attribute.AttributeNBTData;
import org.qiuhua.server.module.conversation.ConversationSession;
import org.qiuhua.server.module.dungeon.data.DungeonThemePlayerData;
import org.qiuhua.server.module.party.PartyData;
import org.qiuhua.server.module.itemspace.ItemSpaceData;
import org.qiuhua.server.module.login.data.LoginData;
import org.qiuhua.server.module.login.config.LoginConfig;
import org.qiuhua.server.module.player.config.PlayerConfig;
import org.qiuhua.server.module.player.event.PlayerEquipEvent;
import org.qiuhua.server.module.attribute.EntityAttributesData;
import org.qiuhua.server.utils.TimeUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class RPGPlayer extends Player implements IAttribute, IMeta, IArcartXEntity, IBuffEffect, ITriggerProfile, IEnchantment {

    @Getter
    private final ArcartXPlayer arcartXEntity = new ArcartXPlayer(this);

    /**
     * 玩家当前攻击使用的基础技能
     */
    @Getter @Setter
    private String normalAttackSkillId = "";

    /**
     * 属性数据 临时性的无需缓存
     */
    @Getter
    private final EntityAttributesData entityAttributesData = new EntityAttributesData(this);

    /**
     * 玩家的登入数据
     */
    @Getter
    private final LoginData loginData = new LoginData();


    /**
     * 玩家状态 默认情况下是未拥有登入数据
     */
    @Setter @Getter
    private volatile PlayerState playerState = PlayerState.Unauthenticated;

    /**
     * 玩家所持有的物品空间
     */
    @Getter
    private final LinkedHashMap<UUID, ItemSpaceData> itemSpaceMap = new LinkedHashMap<>();

    /**
     * 玩家当前的对话主题会话
     */
    @Getter @Setter
    private ConversationSession conversationSession = null;


    /**
     * 记录了玩家的全部等级
     */
    @Getter
    private final Map<String, LevelData> levelDataMap = new HashMap<>();


    /**
     * 存储了当前自身提供的属性数据
     */
    private final Map<String, AttributesData> attributesDataMap = new HashMap<>();


    /**
     * 玩家正在进行的任务
     */
    @Getter
    private final ConcurrentHashMap<String, Quest> questMap = new ConcurrentHashMap<>();

    /**
     * 玩家拥有的任务数据
     */
    @Getter
    private final ConcurrentHashMap<String, QuestRecord> questRecordMap = new ConcurrentHashMap<>();

    /**
     * 玩家自身槽位数据
     */
    @Getter
    private final LinkedHashMap<String, AbstractSlotData> slotDataMap = new LinkedHashMap<>();

    /**
     * 玩家按地牢主题划分的挑战进度。
     */
    @Getter
    private final Map<String, DungeonThemePlayerData> dungeonThemeDataMap = new HashMap<>();

    /**
     * 玩家当前持有的全部buff，键为buff标识。
     */
    @Getter
    private final ConcurrentHashMap<String, AbstractBuffEffect> buffEffects = new ConcurrentHashMap<>();

    /**
     * 玩家当前有效的附魔列表
     */
    @Getter
    private final ConcurrentHashMap<String, Integer> enchantmentMap = new ConcurrentHashMap<>();

    /**
     * 玩家当前持有的货币
     */
    @Getter
    private final CurrencyData currencyData = new CurrencyData(this);

    /** 当前玩家会话的资产事务队列。 */
    @Getter
    private final AssetTransactionQueue assetTransactionQueue = new AssetTransactionQueue(this);

    /**
     * 玩家当前的队伍
     */
    @Getter @Setter
    @Nullable
    private PartyData partyData = null;

    /**
     * 玩家当前查看的界面
     */
    @Getter @Setter @Nullable
    private ArcartXUI arcartXUI = null;

    /**
     * 玩家权限数据，登录后由权限模块填充。
     */
    @Getter
    private final PermissionUser permissionUser = new PermissionUser();

    /**
     * 最大魔力值
     */
    @Getter
    private double maxMagic = 0;

    /**
     * 每秒恢复的量
     */
    @Getter
    private double restoreMagic = 0;

    /**
     * 当前魔力值
     */
    @Getter
    private double magic = 0;

    /**
     * 魔力恢复计时器，单位为 tick。
     */
    private long magicRestoreTick = 0;

    /**
     * 是否已安排下一 tick 的魔力 HUD 更新。
     */
    private boolean magicHudUpdateScheduled = false;

    /**
     * 是否已完成魔力值初始化。
     */
    private boolean magicInitialized = false;

    public RPGPlayer(PlayerConnection playerConnection, GameProfile gameProfile) {
        super(playerConnection, gameProfile);
        //加载等级数据
        LevelConfig.definitions.forEach((id, definition) -> {
            levelDataMap.put(id, new LevelData(definition, id));
        });
        //加载属性
        ConfigurationSection attributesSection = PlayerConfig.config.getConfigurationSection("Attributes");
        if(attributesSection != null){
            for(String key : attributesSection.getKeys(false)){
                AttributesData attributesData = new AttributesData(key, attributesSection.getConfigurationSection(key));
                attributesDataMap.put(key, attributesData);
            }
        }

        //加载自身槽位数据
        SlotDefinition.slotDefinitionMap.forEach((key, equipSlotDefinition) -> {
            AbstractSlotData slotData = null;
            switch (equipSlotDefinition.getSlotType()){
                case EQUIP -> slotData = new EquipSlot(equipSlotDefinition, this);
                case SKILL -> slotData = new SkillSlot(equipSlotDefinition, this);
            }
            if(slotData != null){
                slotDataMap.put(key, slotData);
            }
        });

        //初始化地牢主题数据
        DungeonManager.themeMap.forEach((key, dungeonTheme) -> {
            dungeonThemeDataMap.put(key, new DungeonThemePlayerData(dungeonTheme));
        });

        //玩家数据初始化时 进入游客组
        permissionUser.data().add(Node.builder("group.guest").build());
        permissionUser.recalculate(PermissionManager.groupSource());
    }


    /**
     * 往槽位添加物品
     * @param slotId
     * @param itemStack
     * @return 返回旧物品
     */
    @Nullable
    public ItemStack putEquipSlotItem(String slotId, ItemStack itemStack){
        if(playerState != PlayerState.Ready) return null;
        AbstractSlotData slotData = slotDataMap.get(slotId);
        if(slotData == null) return null;
        //检查槽位是否满足放入条件
        if(!slotData.checkCondition(itemStack)) return null;

        PlayerEquipEvent.Put playerEquipEvent = new PlayerEquipEvent.Put(this, slotData, itemStack);
        MinecraftServer.getGlobalEventHandler().call(playerEquipEvent);
        if(playerEquipEvent.isCancelled()) return null;

        ItemStack oldItem = slotData.put(playerEquipEvent.getItemStack());
        refreshSlotLocks();

        PlayerEquipEvent.Changed playerEquipChangedEvent = new PlayerEquipEvent.Changed(this, slotData, oldItem);
        MinecraftServer.getGlobalEventHandler().call(playerEquipChangedEvent);

        MSLogger.debug(this,"添加了槽位 {} 物品", slotId);
        return oldItem;
    }

    /**
     * 拿取指定槽位的物品
     * @param slotId
     * @return 返回拿取的物品
     */
    @Nullable
    public ItemStack takeEquipSlotItem(String slotId){
        if(playerState != PlayerState.Ready) return null;
        AbstractSlotData slotData = slotDataMap.get(slotId);
        if(slotData == null) return null;

        //检查槽位是否被锁定
        if(slotData.isLocked()){
            PlayerMessageConfig.instance.sendMessage("SlotLocked", this);
            return null;
        }

        PlayerEquipEvent.Take playerEquipEvent = new PlayerEquipEvent.Take(this, slotData, slotData.getItemStack());
        MinecraftServer.getGlobalEventHandler().call(playerEquipEvent);
        if(playerEquipEvent.isCancelled()) return null;

        slotData.take();
        refreshSlotLocks();
        PlayerEquipEvent.Changed playerEquipChangedEvent = new PlayerEquipEvent.Changed(this, slotData, playerEquipEvent.getItemStack());
        MinecraftServer.getGlobalEventHandler().call(playerEquipChangedEvent);

        MSLogger.debug(this,"拿取了槽位 {} 物品", slotId);
        return playerEquipEvent.getItemStack();
    }

    /**
     * 按当前装备物品重新计算所有自定义槽位的锁定状态。
     */
    public void refreshSlotLocks(){
        slotDataMap.values().forEach(slotData -> slotData.setLocked(false));
        slotDataMap.forEach((slotId, slotData) -> {
            SlotDefinition.LockRule lockRule = slotData.getMatchedLockRule(slotId, slotData.getItemStack());
            if(lockRule == null) return;
            for(String targetSlotId : lockRule.slots()){
                AbstractSlotData targetSlot = slotDataMap.get(targetSlotId);
                if(targetSlot != null) targetSlot.setLocked(true);
            }
        });
    }

    /**
     * 获取当前配置为物品映射目标的原版背包槽位。
     * @return 原版背包槽位索引集合
     */
    public Set<Integer> getMappedInventorySlots(){
        Set<Integer> slots = new HashSet<>();
        slotDataMap.values().forEach(slotData -> slots.addAll(slotData.getSlotDefinition().getMappingSlot()));
        return slots;
    }

    /**
     * 将自定义装备槽同步到原版背包映射位置。
     * 创造模式下清除映射展示物，其他模式下写入装备展示物或填充物。
     */
    public void refreshMappedInventorySlots(){
        slotDataMap.values().forEach(slotData -> {
            if(slotData instanceof EquipSlot equipSlot){
                if(getGameMode() == GameMode.CREATIVE){
                    equipSlot.clearMapping();
                }else {
                    equipSlot.refreshMapping();
                }
            }
        });
    }


    /**
     * 添加经验
     * 如果是需要同步的等级则同步到经验条上
     * @param levelId
     * @param amount
     */
    public void addExp(String levelId ,int amount){
        if(playerState != PlayerState.Ready) return;
        if(amount <= 0) {
            MSLogger.warn(this, "添加的经验必须大于0");
            return;
        };
        LevelData levelData = levelDataMap.get(levelId);
        if(levelData == null){
            MSLogger.warn(this, "未知的等级 {} 配置", levelId);
            return;
        }
        if(levelData.addExp(this, amount)){
            updateAttribute();
        }
        if(PlayerConfig.mainLevel.equals(levelId)){
            refreshLevelDisplay();
        }
    }

    /**
     * 刷新显示的等级
     */
    public void refreshLevelDisplay() {
        LevelData levelData = levelDataMap.get(PlayerConfig.mainLevel);
        if(levelData == null) return;
        int maxExp = levelData.getExpMax();
        setExp(maxExp > 0 ? Math.min(levelData.getExp() / (float) maxExp, 1.0f) : 0f);
        setLevel(levelData.getLevel());
    }


    /**
     * 给玩家发送顶部标题消息
     * 如果玩家打开了界面 则向当前打开的界面发送
     * @param second 持续的秒数
     * @param message 消息内容
     */
    public void sendTopMessage(int second, String message){
        if(arcartXUI == null){
            PlayerMainHUD.sendTopMessagePacket(this, second, message);
        }else {
            Map<String, Object> packet = new HashMap<>();
            packet.put("second", second);
            packet.put("message", message);
            BasePacket basePacket = new BasePacket(200, "TopMessagePacket", packet);
            arcartXUI.sendPacket(this, basePacket);
        }
    }

    /**
     * 给玩家发送一个动作栏消息
     * @param second 持续的秒数
     * @param message 消息内容
     */
    public void sendActionBarMessage(int second, String message){
        PlayerMainHUD.sendActionBarMessagePacket(this, second, message);
    };


    /**
     * 设置当前魔力值，并将结果限制在 0 到最大魔力值之间。
     * @param magic 当前魔力值
     */
    public void setMagic(double magic){
        this.magic = Math.max(0, Math.min(magic, maxMagic));
    }

    public void addMagic(double magic) {
        if(magic <= 0) return;

        if(this.magic > maxMagic){
            this.magic = maxMagic;
        }

        if(this.magic >= maxMagic) return;

        PlayerMagicEvent.Add playerMagicEvent = new PlayerMagicEvent.Add(this, magic);
        MinecraftServer.getGlobalEventHandler().call(playerMagicEvent);
        if(playerMagicEvent.isCancelled()) return;

        double finalMagic = playerMagicEvent.getMagic();
        if(finalMagic <= 0) return;

        //旧值
        double oldMagic = this.magic;
        this.magic = Math.min(this.magic + finalMagic, maxMagic);

        if(this.magic != oldMagic){
            PlayerMagicEvent.Changed changedEvent = new PlayerMagicEvent.Changed(this, this.magic, oldMagic);
            MinecraftServer.getGlobalEventHandler().call(changedEvent);
        }
    }

    /**
     * 减少魔力值
     * @param magic
     * @return
     */
    public boolean reduceMagic(double magic) {
        if(magic <= 0){
            return true;
        }

        PlayerMagicEvent.Reduce reduceEvent = new PlayerMagicEvent.Reduce(this, magic);
        MinecraftServer.getGlobalEventHandler().call(reduceEvent);

        if(reduceEvent.isCancelled()){
            return false;
        }

        double actualCost = reduceEvent.getMagic();
        if(actualCost <= 0){
            return true;
        }

        if(this.magic < actualCost){
            return false;
        }

        double oldMagic = this.magic;

        this.magic -= actualCost;

        PlayerMagicEvent.Changed changedEvent = new PlayerMagicEvent.Changed(this, this.magic, oldMagic);
        MinecraftServer.getGlobalEventHandler().call(changedEvent);

        return true;
    }

    /**
     * 请求在下一 tick 合并发送一次魔力 HUD 快照。
     */
    public void requestMagicHudUpdate(){
        if(magicHudUpdateScheduled || !magicInitialized) return;
        magicHudUpdateScheduled = true;
        scheduler().scheduleNextTick(() -> {
            magicHudUpdateScheduled = false;
            PlayerMainHUD.sendMagicPacket(this);
        });
    }




    /**
     * 向玩家发送一个title
     * @param title 主标题
     * @param subtitle 副标题
     * @param fadeInTicks 淡入tick
     * @param stayTicks 持续tick
     * @param fadeOutTicks 淡出tick
     */
    public void showTitle(Component title, Component subtitle,
                                 int fadeInTicks, int stayTicks, int fadeOutTicks) {
        if(title != null){
            sendTitlePart(TitlePart.TITLE, title);
        }
        if(subtitle != null){
            sendTitlePart(TitlePart.SUBTITLE, subtitle);
        }
        //设置显示时间
        Title.Times times = Title.Times.times(
                Ticks.duration(fadeInTicks),
                Ticks.duration(stayTicks),
                Ticks.duration(fadeOutTicks)
        );
        sendTitlePart(TitlePart.TIMES, times);
    }


    /**
     * 刷新属性 这里会额外刷新一些其他的属性值
     */
    @Override
    public void updateAttribute(){
        //移除自身属性
        removeAttribute("基础属性");
        //移除装备属性
        removeAttribute("装备属性");
        //自身属性的nbt
        List<AttributeNBTData> base_attributeNBTDataList = new ArrayList<>();
        //装备属性的nbt
        List<AttributeNBTData> equip_attributeNBTDataList = new ArrayList<>();

        LevelData levelData = levelDataMap.get(PlayerConfig.mainLevel);
        int level;
        if(levelData != null) {
            level = levelData.getLevel();
        } else {
            level = 1;
        }

        //先获取自身的属性
        attributesDataMap.values().forEach(attributesData -> {
            base_attributeNBTDataList.add(AttributeManager.getAttributeNBTData(attributesData.getStringResult(level), this, Map.of()));
        });

        //获取物品的
        slotDataMap.values().forEach(slotData -> {
            ItemStack itemStack = slotData.getItemStack();
            if(itemStack != ItemStack.AIR){
                equip_attributeNBTDataList.addAll(AttributeManager.getItemAttributeNBTData(itemStack));
            }
        });
        //添加自身属性
        addAttribute(new AttributeCompileGroup(base_attributeNBTDataList), "基础属性");
        //添加装备属性
        addAttribute(new AttributeCompileGroup(equip_attributeNBTDataList), "装备属性");
        IAttribute.super.updateAttribute();

        //刷新最大魔力值和魔力恢复值
        double oldMaxMagic = maxMagic;
        double oldRestoreMagic = restoreMagic;
        maxMagic = Math.max(0, getAttributeTotal(PlayerConfig.magicAttributeKey));
        restoreMagic = Math.max(0, getAttributeTotal(PlayerConfig.magicRestoreAttributeKey));
        if(!magicInitialized){
            magic = maxMagic;
            magicInitialized = true;
        }

        if(magic > maxMagic){
            double oldMagic = magic;
            magic = maxMagic;
            MinecraftServer.getGlobalEventHandler().call(new PlayerMagicEvent.Changed(this, magic, oldMagic));
        }
        if(maxMagic != oldMaxMagic || restoreMagic != oldRestoreMagic) requestMagicHudUpdate();

    }



    /**
     * 这里用来检测登入超时
     * @param time
     */
    @Override
    public void tick(long time){
        super.tick(time);
        if((playerState == PlayerState.Unauthenticated || playerState == PlayerState.Authenticating) && getAliveTicks() > LoginConfig.timeout_login_timeout){
            kick("登入超时");
        }
        if(playerState == PlayerState.Ready) {
            tickBuffEffects();
            //每秒恢复一次魔力值
            if(++magicRestoreTick >= 20){
                magicRestoreTick = 0;
                addMagic(restoreMagic);
            }
        }
    }


    /**
     * 上次受到攻击的时间
     */
    @Getter @Setter
    protected long lastTimeHit = 0;

    /**
     * 重写伤害机制
     * @param damage
     * @return
     */
    @Override
    public boolean damage(Damage damage){
        if(playerState != PlayerState.Ready) return false;
        if(damage instanceof CombatData combatData){
            long nowTime = TimeUtils.systemTimestamp();
            //这里是攻击间隔必须大于100ms
            if((nowTime - lastTimeHit) < 100) return false;

            if(this.isDead()) {
                return false;
            }
            CombatDamageCalculateEvent.Start combatDamageCalculateEventStart = new CombatDamageCalculateEvent.Start(this, combatData);
            MinecraftServer.getGlobalEventHandler().call(combatDamageCalculateEventStart);
            if(combatDamageCalculateEventStart.isCancelled()) return false;

            this.lastDamage = combatDamageCalculateEventStart.getCombatData();

            //获取计算的结果
            float result = combatData.calculateDamage();
            if(result <= 0) return false;

            CombatDamageCalculateEvent.End combatDamageCalculateEventEnd = new CombatDamageCalculateEvent.End(this, combatData, result);
            MinecraftServer.getGlobalEventHandler().call(combatDamageCalculateEventEnd);
            if(combatDamageCalculateEventEnd.isCancelled()) return false;
            result = combatDamageCalculateEventEnd.getDamage();

            this.sendPacketToViewersAndSelf(new DamageEventPacket(this.getEntityId(), damage.getTypeId(), damage.getAttacker() == null ? 0 : damage.getAttacker().getEntityId() + 1, damage.getSource() == null ? 0 : damage.getSource().getEntityId() + 1, damage.getSourcePosition()));

            SoundEvent sound = damage.getSound(this);
            if(sound != null){
                this.sendPacketToViewersAndSelf(new SoundEffectPacket(sound, Sound.Source.HOSTILE, this.getPosition(), 1.0F, 1.0F, 0L));
            }
            this.setHealth(this.getHealth() - result);
            //发送ax的全息消息
            combatData.spawnHDMessage();
            lastTimeHit = nowTime;

            return true;
        }
        return false;

    }

    /**
     * 使用战斗数据的计算进行恢复生命值
     * 事件
     * @param combatData
     */
    public void restoreHealth(CombatData combatData){
        if(playerState != PlayerState.Ready) return;
        RestoreHealthCalculateEvent.Start restoreHealthCalculateStartEvent = new RestoreHealthCalculateEvent.Start(this, combatData);
        MinecraftServer.getGlobalEventHandler().call(restoreHealthCalculateStartEvent);
        if(restoreHealthCalculateStartEvent.isCancelled()) return;
        //获取计算的结果
        float result = combatData.calculateDamage();
        if(result <= 0) return;
        RestoreHealthCalculateEvent.End restoreHealthCalculateEndEvent = new RestoreHealthCalculateEvent.End(this, combatData, result);
        MinecraftServer.getGlobalEventHandler().call(restoreHealthCalculateEndEvent);
        if(restoreHealthCalculateEndEvent.isCancelled()) return;
        result = restoreHealthCalculateEndEvent.getDamage();
        setHealth(this.getHealth() + result);
        //发送ax的全息消息
        combatData.spawnHDMessage();
    }



    @Override
    public LivingEntity getEntity() {
        return this;
    }

    @Getter
    private final Map<String, Object> meta = new HashMap<>();

    /** 玩家自定义持久化数据的内存容器 */
    @Getter
    private final PlayerPersistentData persistentData = new PlayerPersistentData();


    private final TriggerProfile triggerProfile = new TriggerProfile();
    @Override
    public TriggerProfile getTriggerProfile() {
        return triggerProfile;
    }


    /**
     * 玩家的附魔要重新再装备上获取信息
     */
    @Override
    public void updateEnchantment(){
        List<EnchantmentNBTData> enchantments = new ArrayList<>();
        //获取物品的附魔信息
        slotDataMap.values().forEach(slotData -> {
            ItemStack itemStack = slotData.getItemStack();
            if(itemStack != ItemStack.AIR){
                enchantments.addAll(EnchantmentManager.getItemEnchantmentNBTData(itemStack));
            }
        });

        // 候选等级独立合并，生效 Map 只由统一激活入口写入。
        Map<String, Integer> candidates = new LinkedHashMap<>();
        enchantments.forEach(enchantment -> {
            candidates.merge(enchantment.getEnchantmentId(), enchantment.getLevel(), Integer::sum);
        });
        EnchantmentManager.reconcileEntityEnchantments(this, candidates);
    }

    /**
     * 判断玩家是否拥有指定权限。
     *
     * @param permission 权限键，例如 {@code command.fly}
     * @return 拥有该权限返回 true
     */
    public boolean hasPermission(String permission) {
        return permissionUser.hasPermission(permission);
    }

}
