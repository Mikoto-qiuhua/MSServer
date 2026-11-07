package org.qiuhua.server.arcartx.core.entity.data;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.item.ItemStack;
import net.minestom.server.timer.Task;
import net.minestom.server.timer.TaskSchedule;
import org.apache.commons.math3.util.Pair;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.arcartx.ArcartX;
import org.qiuhua.server.arcartx.core.config.Setting;
import org.qiuhua.server.arcartx.core.effect.data.EffectPosition;
import org.qiuhua.server.arcartx.core.playerhost.HostProfileValidation;
import org.qiuhua.server.arcartx.core.playerhost.PlayerAppearance;
import org.qiuhua.server.arcartx.core.playerhost.PlayerAppearanceBuilder;
import org.qiuhua.server.arcartx.core.playerhost.PlayerHostBinding;
import org.qiuhua.server.arcartx.core.playerhost.PlayerHostCapabilities;
import org.qiuhua.server.arcartx.core.playerhost.PlayerHostCostume;
import org.qiuhua.server.arcartx.core.playerhost.PlayerHostHide;
import org.qiuhua.server.arcartx.core.playerhost.PlayerHostProfiles;
import org.qiuhua.server.arcartx.core.effect.data.WorldTextureBuilder;
import org.qiuhua.server.arcartx.event.player.PlayerAnimationPackChangeEvent;
import org.qiuhua.server.arcartx.event.player.PlayerAppearanceChangeEvent;
import org.qiuhua.server.arcartx.event.player.PlayerCostumeChangeEvent;
import org.qiuhua.server.arcartx.event.player.PlayerModelUpdateEvent;
import org.qiuhua.server.arcartx.event.player.PlayerVariantChangeEvent;
import org.qiuhua.server.arcartx.network.encryptor.AESEncryptor;
import org.qiuhua.server.arcartx.network.NetworkMessageSender;
import org.qiuhua.server.arcartx.network.packet.server.SPackCostume;
import org.qiuhua.server.arcartx.util.collections.CallBack;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.player.config.PlayerConfig;
import org.qiuhua.server.utils.TimeUtils;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.*;
import java.util.function.Consumer;

public class ArcartXPlayer extends ArcartXEntity{

    @Getter
    private final RPGPlayer rpgPlayer;


    @Setter @Getter
    @Nullable
    private AESEncryptor encryptor;


    @Setter @Getter
    @Nullable
    private String key;

    /**
     * 回调
     */
    @Getter
    private final Map<String, CallBack> callbacks = new HashMap<>();

    /**
     * crc64验证
     */
    @Getter
    private final Set<Long> crc64 = new HashSet<>();

    @Getter
    private final Map<String, Long> tagCooldown = new HashMap<>();

    /**
     * 临时模型使用的延迟任务
     */
    private Task tryModelTask;

    /**
     * 控制器id
     */
    @Getter
    private String controller = "";

    @Getter
    private boolean lastFlying = false;

    /**
     * 模型id
     */
    @Getter
    private String playerModel = "";

    /**
     * 玩家模型缩放
     */
    @Getter
    private double playerModelScale = 1;

    /**
     * 额外模型
     */
    @Getter
    private final Map<String, String> extraModels = new HashMap<>();

    @Getter
    private String costumeSuit;

    @Getter
    private boolean costumeSuitHide;

    @Getter
    private final HashMap<CostumeSlot, Pair<String, Boolean>> costumeSlots = new HashMap<>();

    @Getter
    private PlayerModelVariant variant = PlayerModelVariant.DEFAULT_BBMODEL;

    @Getter
    private String animationPackId = "";

    // ===== 玩家自定义宿主（新接口，当前阶段独立于旧版外观字段，不参与旧调用链）=====

    /** 统一外观快照 */
    private PlayerAppearance appearanceState = new PlayerAppearance();

    /** 外观版本号，每次成功提交递增 */
    private long appearanceRevision;

    /** 外观事件派发期间禁止再次提交，避免重入 */
    private boolean appearanceCommitInProgress;

    /** updateAppearance 回调期间禁止再次提交 */
    private boolean appearanceEditInProgress;

    /** 是否显式选择过自定义宿主 */
    private boolean explicitHostSelection;

    private volatile Set<String> clientCapabilities = Collections.emptySet();

    /**
     * 是否发送过资源
     */
    @Getter @Setter
    private boolean sentResource = false;

    public ArcartXPlayer(RPGPlayer rpgPlayer){
        super(rpgPlayer);
        this.rpgPlayer = rpgPlayer;
        if(!PlayerConfig.defaultModel.isEmpty()){
            setModel(PlayerConfig.defaultModel, 1);
            if(!PlayerConfig.defaultController.isEmpty()){
                setController(PlayerConfig.defaultController);
            }
        }
    }

    // ===== 玩家自定义宿主接口 =====

    /**
     * 客户端是否支持自定义玩家宿主协议。
     */
    public boolean supportsCustomPlayerHost() {
        return clientCapabilities.contains(PlayerHostCapabilities.CUSTOM_PLAYER_HOST);
    }

    /**
     * 保存客户端上报的能力列表。
     * 格式非法时抛出异常，由调用方决定是否中断握手。
     */
    public void setClientCapabilities(Collection<String> capabilities) {
        Set<String> supported = PlayerHostCapabilities.parse(
                capabilities == null ? null : new ArrayList<>(capabilities));
        if (supported == null) {
            throw new IllegalArgumentException("客户端能力列表无效");
        }
        this.clientCapabilities = supported;
    }

    public Set<String> getClientCapabilities() {
        return clientCapabilities;
    }

    /**
     * 获取当前统一外观快照。
     */
    public PlayerAppearance getAppearance() {
        return appearanceState;
    }

    /**
     * 获取外观版本号。
     */
    public long getAppearanceRevision() {
        return appearanceRevision;
    }

    /**
     * 设置玩家宿主模型。
     *
     * @param modelID   宿主模型 ID
     * @param profileId 宿主配置 ID，可为空
     * @param scale     缩放
     * @return 是否成功提交
     */
    public boolean setPlayerHost(String modelID, String profileId, double scale) {
        if (modelID == null || modelID.isBlank()) {
            throw new IllegalArgumentException("宿主模型 ID 不能为空");
        }
        PlayerAppearanceBuilder builder = new PlayerAppearanceBuilder(appearanceState);
        builder.setModel(modelID);
        builder.setProfileId(profileId == null ? "" : profileId);
        builder.setScale(scale);
        builder.setVariant("DEFAULT_BBMODEL");
        return commitAppearance(builder.build(), true);
    }

    public boolean setPlayerHost(String modelID) {
        return setPlayerHost(modelID, "", 1.0);
    }

    public boolean setPlayerHost(String modelID, String profileId) {
        return setPlayerHost(modelID, profileId, 1.0);
    }

    /**
     * 穿戴一个动态时装槽。
     *
     * @param slotId  自定义槽位 ID
     * @param modelID 时装模型 ID
     * @param binding 绑定方式，null 使用 mapped 默认值
     * @param hide    隐藏配置，null 表示不隐藏
     * @return 是否成功提交
     */
    public boolean equipCostume(String slotId, String modelID, PlayerHostBinding binding, PlayerHostHide hide) {
        HostProfileValidation.requireId(slotId, "时装槽位 ID");
        PlayerAppearanceBuilder builder = new PlayerAppearanceBuilder(appearanceState);
        builder.getSlots().put(slotId, new PlayerHostCostume(
                modelID,
                binding == null ? new PlayerHostBinding() : binding,
                hide,
                null
        ));
        return commitAppearance(builder.build(), null);
    }

    public boolean equipCostume(String slotId, String modelID) {
        return equipCostume(slotId, modelID, new PlayerHostBinding(), null);
    }

    /**
     * 移除一个动态时装槽。
     */
    public boolean removeCostume(String slotId) {
        HostProfileValidation.requireId(slotId, "时装槽位 ID");
        PlayerAppearanceBuilder builder = new PlayerAppearanceBuilder(appearanceState);
        builder.getSlots().remove(slotId);
        return commitAppearance(builder.build(), null);
    }

    /**
     * 直接提交一份完整外观快照。
     */
    public boolean setAppearance(PlayerAppearance appearance) {
        if (appearance == null) {
            throw new IllegalArgumentException("外观快照不能为空");
        }
        return commitAppearance(appearance, appearance.isCustomHost());
    }

    /**
     * 在构建器中批量修改外观，回调返回后统一校验并提交。
     */
    public boolean updateAppearance(Consumer<PlayerAppearanceBuilder> update) {
        requireAppearanceWriteAllowed();
        PlayerAppearanceBuilder builder = new PlayerAppearanceBuilder(appearanceState);
        appearanceEditInProgress = true;
        try {
            update.accept(builder);
        } finally {
            appearanceEditInProgress = false;
        }
        PlayerAppearance next = builder.build();
        return commitAppearance(next, builder.isHostSelectionChanged() ? next.isCustomHost() : null);
    }

    /**
     * 将当前外观同步给自己和观察者。
     * 当前阶段不会自动调用，供后续接入观察者同步流程使用。
     */
    public void syncAppearanceProfiles() {
        sendAppearanceTo(rpgPlayer);
        rpgPlayer.getViewers().forEach(viewer -> {
            if (viewer instanceof RPGPlayer target) {
                sendAppearanceTo(target);
            }
        });
    }

    private boolean commitAppearance(PlayerAppearance candidate, Boolean hostSelected) {
        requireAppearanceWriteAllowed();
        PlayerAppearance next = validateAppearance(candidate);
        PlayerAppearance previous = appearanceState;
        boolean nextHostSelection = hostSelected == null ? explicitHostSelection : hostSelected;
        if (next.equals(previous) && nextHostSelection == explicitHostSelection) {
            return true;
        }

        appearanceCommitInProgress = true;
        try {
            PlayerAppearanceChangeEvent event = new PlayerAppearanceChangeEvent(rpgPlayer, previous, next);
            MinecraftServer.getGlobalEventHandler().call(event);
            if (event.isCancelled()) {
                return false;
            }
        } finally {
            appearanceCommitInProgress = false;
        }

        appearanceState = next;
        explicitHostSelection = nextHostSelection;
        appearanceRevision++;
        sendAppearanceTo(rpgPlayer);
        rpgPlayer.getViewers().forEach(viewer -> {
            if (viewer instanceof RPGPlayer target) {
                sendAppearanceTo(target);
            }
        });
        return true;
    }

    private PlayerAppearance validateAppearance(PlayerAppearance candidate) {
        PlayerAppearance next = candidate.validated();
        if (!next.getProfileId().isEmpty()) {
            PlayerHostProfiles registry = ArcartX.getPlayerHostProfiles();
            Map<String, Object> profile = registry == null ? null : registry.profile(next.getProfileId());
            if (profile == null) {
                throw new IllegalArgumentException("玩家宿主配置不存在: " + next.getProfileId());
            }
            if (!next.getModel().equals(profile.get("model"))) {
                throw new IllegalArgumentException("玩家宿主配置与模型不匹配");
            }
        }
        return next;
    }

    private void requireAppearanceWriteAllowed() {
        if (appearanceEditInProgress) {
            throw new IllegalStateException("请在 updateAppearance 回调中仅修改 builder，不要再次提交外观");
        }
        if (appearanceCommitInProgress) {
            throw new IllegalStateException("不能在外观变更事件中再次提交外观");
        }
    }

    private void sendAppearanceTo(RPGPlayer target) {
        ArcartXPlayer recipient = target.getArcartXEntity();
        if (recipient == null || !recipient.supportsCustomPlayerHost()) {
            return;
        }
        PlayerHostProfiles registry = ArcartX.getPlayerHostProfiles();
        long profileRevision = registry == null ? 0L : registry.snapshot().revision();
        NetworkMessageSender.sendPlayerAppearance(
                target, getUuid(), appearanceRevision, appearanceState, profileRevision);
    }


    /**
     * 设置玩家模型
     * @param modelID 模型ID
     * @param scale 缩放比例
     */
    @Override
    public void setModel(String modelID, double scale) {
        PlayerModelUpdateEvent playerModelUpdateEvent = new PlayerModelUpdateEvent(rpgPlayer, modelID);
        MinecraftServer.getGlobalEventHandler().call(playerModelUpdateEvent);
        if(playerModelUpdateEvent.isCancelled()) return;

        //调用父类方法
        super.setModel(modelID, scale);
        //更新本地变量
        playerModel = modelID;
        playerModelScale = scale;
    }

    /**
     * 移除玩家模型
     */
    @Override
    public void removeModel() {
        //调用父类方法
        super.removeModel();
        //重置本地变量
        playerModel = "";
        playerModelScale = 1.0;
    }

    /**
     * 添加额外模型
     * @param locator 定位器
     * @param modelID 模型ID
     */
    public void addExtraModel(String locator, String modelID) {
        //添加到本地映射
        this.extraModels.put(locator, modelID);
        NetworkMessageSender.sendAddExtraModel(rpgPlayer, getUuid(), locator, modelID);
        //对所有能看到该实体的玩家执行操作
        rpgPlayer.getViewers().forEach(viewer -> {
            RPGPlayer rpgPlayerViewer = (RPGPlayer) viewer;
            NetworkMessageSender.sendAddExtraModel(rpgPlayerViewer, getUuid(), locator, modelID);
        });
    }

    /**
     * 移除额外模型
     * @param locator 定位器
     */
    public void removeExtraModel(String locator) {
        //从本地映射移除
        this.extraModels.remove(locator);
        NetworkMessageSender.sendRemoveExtraModel(rpgPlayer, getUuid(), locator);
        //对所有能看到该实体的玩家执行操作
        rpgPlayer.getViewers().forEach(viewer -> {
            RPGPlayer rpgPlayerViewer = (RPGPlayer) viewer;
            NetworkMessageSender.sendRemoveExtraModel(rpgPlayerViewer, getUuid(), locator);
        });
    }

    /**
     * 清空所有额外模型
     */
    public void clearExtraModels() {
        //清空本地映射
        this.extraModels.clear();
        NetworkMessageSender.sendClearExtraModel(rpgPlayer, getUuid());
        //对所有能看到该实体的玩家执行操作
        rpgPlayer.getViewers().forEach(viewer -> {
            RPGPlayer rpgPlayerViewer = (RPGPlayer) viewer;
            NetworkMessageSender.sendClearExtraModel(rpgPlayerViewer, getUuid());
        });
    }

    /**
     * 穿上整套装扮
     *
     * @param modelID 套装模型 ID
     * @param hide    是否隐藏原模型
     */
    public void equipSuit(String modelID, boolean hide) {
        PlayerCostumeChangeEvent playerCostumeChangeEvent = new PlayerCostumeChangeEvent(rpgPlayer, PlayerCostumeChangeEvent.Type.EQUIP_SUIT, null, modelID, hide);
        MinecraftServer.getGlobalEventHandler().call(playerCostumeChangeEvent);
        if(playerCostumeChangeEvent.isCancelled()) return;

        this.costumeSlots.clear();
        this.costumeSuit = modelID;
        this.costumeSuitHide = hide;
        broadcastCostume();
    }

    /**
     * 穿上整套装扮（默认隐藏）
     *
     * @param modelID 套装模型 ID
     */
    public void equipSuit(String modelID) {
        equipSuit(modelID, true);
    }

    /**
     * 穿戴单个部位
     *
     * @param slot    部位枚举
     * @param modelID 模型 ID
     * @param hide    是否隐藏原部位
     */
    public void equipCostume(CostumeSlot slot, String modelID, boolean hide) {
        PlayerCostumeChangeEvent playerCostumeChangeEvent = new PlayerCostumeChangeEvent(rpgPlayer, PlayerCostumeChangeEvent.Type.EQUIP_SUIT, slot, modelID, hide);
        MinecraftServer.getGlobalEventHandler().call(playerCostumeChangeEvent);
        if(playerCostumeChangeEvent.isCancelled()) return;

        this.costumeSuit = null;
        this.costumeSlots.put(slot, new Pair<>(modelID, hide));
        broadcastCostume();
    }

    /**
     * 穿戴单个部位（默认不隐藏）
     *
     * @param slot    部位枚举
     * @param modelID 模型 ID
     */
    public void equipCostume(CostumeSlot slot, String modelID) {
        equipCostume(slot, modelID, false);
    }

    /**
     * 移除单个部位装扮
     *
     * @param slot 部位枚举
     */
    public void removeCostume(CostumeSlot slot) {
        PlayerCostumeChangeEvent playerCostumeChangeEvent = new PlayerCostumeChangeEvent(rpgPlayer, PlayerCostumeChangeEvent.Type.REMOVE_SLOT, slot, null, false);
        MinecraftServer.getGlobalEventHandler().call(playerCostumeChangeEvent);
        if(playerCostumeChangeEvent.isCancelled()) return;

        this.costumeSuit = null;
        this.costumeSlots.remove(slot);
        broadcastCostume();
    }

    /**
     * 清除所有装扮
     */
    public void clearCostume() {
        PlayerCostumeChangeEvent playerCostumeChangeEvent = new PlayerCostumeChangeEvent(rpgPlayer, PlayerCostumeChangeEvent.Type.CLEAR, null, null, false);
        MinecraftServer.getGlobalEventHandler().call(playerCostumeChangeEvent);
        if(playerCostumeChangeEvent.isCancelled()) return;

        this.costumeSuit = null;
        this.costumeSlots.clear();
        broadcastCostume();
    }

    /**
     * 将装扮转换为 DTO，用于网络传输
     * @return
     */
    private Map<String, SPackCostume.Slot> costumeSlotsDto() {
        Map<String, SPackCostume.Slot> result = new LinkedHashMap<>();
        for (Map.Entry<CostumeSlot, Pair<String, Boolean>> entry : this.costumeSlots.entrySet()) {
            CostumeSlot slot = entry.getKey();
            Pair<String, Boolean> v = entry.getValue();
            result.put(slot.getId(), new SPackCostume.Slot(v.getFirst(), v.getSecond()));
        }
        return result;
    }

    /**
     * 广播装扮给所有可见玩家
     */
    private void broadcastCostume() {
        Map<String, SPackCostume.Slot> dto = costumeSlotsDto();
        NetworkMessageSender.sendCostume(rpgPlayer, getUuid(), costumeSuit, costumeSuitHide, dto);
        //对所有能看到该实体的玩家执行操作
        rpgPlayer.getViewers().forEach(viewer -> {
            RPGPlayer rpgPlayerViewer = (RPGPlayer) viewer;
            NetworkMessageSender.sendCostume(rpgPlayerViewer, getUuid(), costumeSuit, costumeSuitHide, dto);
        });
    }

    /**
     * 模型变体
     */
    private void broadcastVariant() {
        NetworkMessageSender.sendPlayerVariant(rpgPlayer, getUuid(), variant.name());
        //对所有能看到该实体的玩家执行操作
        rpgPlayer.getViewers().forEach(viewer -> {
            RPGPlayer rpgPlayerViewer = (RPGPlayer) viewer;
            NetworkMessageSender.sendPlayerVariant(rpgPlayerViewer, getUuid(), variant.name());
        });
    }

    /**
     * 设置为默认玩家模型
     *
     * @param scale 缩放
     */
    public void setDefaultModel(double scale) {
        PlayerVariantChangeEvent playerVariantChangeEvent = new PlayerVariantChangeEvent(rpgPlayer, PlayerModelVariant.DEFAULT_BBMODEL);
        MinecraftServer.getGlobalEventHandler().call(playerVariantChangeEvent);
        if(playerVariantChangeEvent.isCancelled()) return;

        this.variant = PlayerModelVariant.DEFAULT_BBMODEL;
        this.setModel("__default_player__", scale);
        broadcastVariant();
    }

    /**
     * 设置为默认玩家模型，缩放 1.0
     */
    public void setDefaultModel() {
        setDefaultModel(1.0);
    }

    /**
     * 设置为自定义模型
     *
     * @param modelID 模型 ID
     * @param scale   缩放
     */
    public void setCustomModel(String modelID, double scale) {
        PlayerVariantChangeEvent playerVariantChangeEvent = new PlayerVariantChangeEvent(rpgPlayer, PlayerModelVariant.CUSTOM_BBMODEL);
        MinecraftServer.getGlobalEventHandler().call(playerVariantChangeEvent);
        if(playerVariantChangeEvent.isCancelled()) return;

        this.variant = PlayerModelVariant.CUSTOM_BBMODEL;
        this.setModel(modelID, scale);
        broadcastVariant();
    }

    /**
     * 设置为自定义模型，缩放 1.0
     *
     * @param modelID 模型 ID
     */
    public void setCustomModel( String modelID) {
        setCustomModel(modelID, 1.0);
    }

    /**
     * 动画包
     */
    private void broadcastAnimationPack() {
        NetworkMessageSender.sendAnimationPack(rpgPlayer, getUuid(), animationPackId);
        //对所有能看到该实体的玩家执行操作
        rpgPlayer.getViewers().forEach(viewer -> {
            RPGPlayer rpgPlayerViewer = (RPGPlayer) viewer;
            NetworkMessageSender.sendAnimationPack(rpgPlayerViewer, getUuid(), animationPackId);
        });
    }

    /**
     * 设置动画包
     *
     * @param packId 动画包 ID
     */
    public void setAnimationPack(String packId) {
        PlayerAnimationPackChangeEvent playerAnimationPackChangeEvent = new PlayerAnimationPackChangeEvent(rpgPlayer, packId);
        MinecraftServer.getGlobalEventHandler().call(playerAnimationPackChangeEvent);
        this.animationPackId = packId;
        broadcastAnimationPack();
    }

    /**
     * 清除动画包
     */
    public void clearAnimationPack() {
        PlayerAnimationPackChangeEvent playerAnimationPackChangeEvent = new PlayerAnimationPackChangeEvent(rpgPlayer, "");
        MinecraftServer.getGlobalEventHandler().call(playerAnimationPackChangeEvent);
        this.animationPackId = "";
        broadcastAnimationPack();
        MSLogger.debug("清除动作包");
    }

    /**
     * 按时间播放第一人称动画
     * @param animation 动画名称
     * @param speed 播放速度
     * @param keepTime 持续时间
     */
    public void playFirstPersonAnimationByTime(String animation, double speed, int keepTime) {
        NetworkMessageSender.sendPlayerFirstPersonAnimationByTime(rpgPlayer, animation, keepTime, speed);
    }

    /**
     * 按次数播放第一人称动画
     * @param animation 动画名称
     * @param speed 播放速度
     * @param count 播放次数
     */
    public void playFirstPersonAnimationByCountOf(String animation, double speed, int count) {
        NetworkMessageSender.sendPlayerFirstPersonAnimationByCount(rpgPlayer, animation, count, speed);
    }


    /**
     * 开始被其他玩家观察
     * @param target 观察者
     */
    @Override
    public void startSeenBy(RPGPlayer target) {
        //调用父类方法
        super.startSeenBy(target);

        UUID uuid = getUuid();

        // 控制器
        String controller = this.controller != null ? this.controller : "";
        NetworkMessageSender.sendSetController(target, uuid, controller);

        //额外模型
        for(Map.Entry<String, String> entry : this.extraModels.entrySet()) {
            NetworkMessageSender.sendAddExtraModel(target, uuid, entry.getKey(), entry.getValue());
        }

        //装扮
        if(this.costumeSuit != null || !this.costumeSlots.isEmpty()){
            NetworkMessageSender.sendCostume(target, uuid, this.costumeSuit, this.costumeSuitHide, costumeSlotsDto());
        }

        //变体
        if (this.variant != PlayerModelVariant.DEFAULT_BBMODEL){
            NetworkMessageSender.sendPlayerVariant(target, uuid, this.variant.name());
        }

        //动画包
        if(!this.animationPackId.isEmpty()){
            NetworkMessageSender.sendAnimationPack(target, uuid, this.animationPackId);
        }

        //飞行状态
        NetworkMessageSender.sendFlyingState(target, uuid, rpgPlayer.isFlying());

    }

    /**
     * 行状态更新
     */
    public void updateFlyingState() {
        boolean flying = this.rpgPlayer.isFlying();
        if (flying != this.lastFlying) {
            this.lastFlying = flying;
            rpgPlayer.getViewers().forEach(viewer -> {
                RPGPlayer rpgPlayerViewer = (RPGPlayer) viewer;
                NetworkMessageSender.sendFlyingState(rpgPlayerViewer, getUuid(), flying);
            });
        }
    }

    /**
     * 设置控制器
     * @param controller 控制器名称
     */
    public void setController(String controller) {
        //更新本地变量
        this.controller = controller;
        NetworkMessageSender.sendSetController(rpgPlayer, getUuid(), controller);
        //对所有能看到该实体的玩家执行操作
        rpgPlayer.getViewers().forEach(viewer -> {
            RPGPlayer rpgPlayerViewer = (RPGPlayer) viewer;
            NetworkMessageSender.sendSetController(rpgPlayerViewer, getUuid(), controller);
        });
    }

    /**
     * 尝试使用模型（临时）
     * @param modelID 模型ID
     * @param scale 缩放比例
     * @param time 持续时间（毫秒）
     */
    public void tryModel(String modelID, double scale, long time) {
        // 设置临时模型
        setModel(modelID, scale);
        Task tryModelTask = this.tryModelTask;
        if(tryModelTask != null){
            tryModelTask.cancel();
        }

        this.tryModelTask = rpgPlayer.scheduler().
                buildTask(()->{
                    setModel(playerModel, playerModelScale);
                })
                .delay(TaskSchedule.seconds(time))
                .schedule();
    }

    /**
     * 设置客户端槽位物品
     * @param slotID
     * @param itemStack
     */
    public void setSlotItemStackOnlyClient(String slotID, ItemStack itemStack) {
        NetworkMessageSender.sendSlotItemStack(rpgPlayer, slotID, itemStack);
    }

    /**
     * 移除客户端槽位物品
     * @param slotID
     * @param startWith
     */
    public void removeSlotItemStackOnlyClient(String slotID, boolean startWith) {
        NetworkMessageSender.sendSlotItemRemove(rpgPlayer, slotID, startWith);
    }

    /**
     * 获取tag冷却时间
     * @param tag
     * @return
     */
    public long getTagCooldown(String tag) {
        if (tagCooldown.containsKey(tag)) {
            Long l = tagCooldown.get(tag);
            return Math.max(l - TimeUtils.systemTimestamp(), 0L);
        }
        return 0L;
    }

    /**
     * 设置tag冷却时间
     * @param tag
     * @param time
     */
    public void setTagCooldown(String tag, long time) {
        tagCooldown.put(tag, time + TimeUtils.systemTimestamp());
        NetworkMessageSender.sendItemCoolDown(rpgPlayer, tag, time);
    }

    /**
     * 设置状态（默认速度 1.0，不中断移动）
     * @param controller 控制器
     * @param state 状态
     */
    public void setState(String controller, String state) {
        NetworkMessageSender.sendState(rpgPlayer, getUuid(), controller, state, 1, -1);
        //对所有能看到该实体的玩家执行操作
        rpgPlayer.getViewers().forEach(viewer -> {
            RPGPlayer rpgPlayerViewer = (RPGPlayer) viewer;
            NetworkMessageSender.sendState(rpgPlayerViewer, getUuid(), controller, state, 1, -1);
        });
    }

    /**
     * 设置状态（指定速度，不中断移动）
     * @param controller 控制器
     * @param state 状态
     * @param speed 速度
     */
    public void setState(String controller, String state, double speed) {
        NetworkMessageSender.sendState(rpgPlayer, getUuid(), controller, state, speed, -1);
        rpgPlayer.getViewers().forEach(viewer -> {
            RPGPlayer rpgPlayerViewer = (RPGPlayer) viewer;
            NetworkMessageSender.sendState(rpgPlayerViewer, getUuid(), controller, state, speed, -1);
        });
    }

    /**
     * 设置状态（带速度和移动打断）
     * @param controller 控制器
     * @param state 状态名称
     * @param speed 播放速度
     * @param moveBreak 移动打断时间
     */
    public void setState(String controller, String state, double speed, long moveBreak) {
        NetworkMessageSender.sendState(rpgPlayer, getUuid(), controller, state, speed, moveBreak);
        rpgPlayer.getViewers().forEach(viewer -> {
            RPGPlayer rpgPlayerViewer = (RPGPlayer) viewer;
            NetworkMessageSender.sendState(rpgPlayerViewer, getUuid(), controller, state, speed, moveBreak);
        });
    }

    /**
     * 添加路径点
     * @param id 路径点ID
     * @param title 标题
     * @param waypointConfigId 路径点配置ID
     * @param x X坐标
     * @param y Y坐标
     * @param z Z坐标
     */
    public void addWayPoint(String id, String title, String waypointConfigId, double x, double y, double z) {
        NetworkMessageSender.sendWaypointCreate(rpgPlayer, id, title, waypointConfigId, x, y, z);
    }

    /**
     * 删除路径点
     * @param id 路径点ID
     * @param regex 是否使用正则表达式匹配
     */
    public void deleteWayPoint(String id, boolean regex) {
        NetworkMessageSender.sendWaypointRemove(rpgPlayer, id, regex);
    }

    /**
     * 清空所有路径点
     */
    public final void clearWayPoint() {
        NetworkMessageSender.sendWaypointRemoveAll(rpgPlayer);
    }


    /**
     * 添加伤害显示（指定坐标）
     * @param damageDisplayConfigId 伤害显示配置ID
     * @param x X坐标
     * @param y Y坐标
     * @param z Z坐标
     * @param damage 伤害值
     */
    public void addDamageDisplay(String damageDisplayConfigId, double x, double y, double z, double damage) {
        NetworkMessageSender.sendDamageDisplay(rpgPlayer, damageDisplayConfigId, x, y, z, damage);
    }

    /**
     * 添加伤害显示（指定实体）
     * @param damageDisplayConfigId
     * @param target
     * @param damage
     */
    public void addDamageDisplay(String damageDisplayConfigId, Entity target, double damage) {
        Pos pos = target.getPosition();
        double x = pos.x();
        double y = pos.y() + target.getEyeHeight();
        double z = pos.z();
        NetworkMessageSender.sendDamageDisplay(rpgPlayer, damageDisplayConfigId, x, y, z, damage);
    }

    /**
     * 为自己播放音效
     * @param resourcePath 资源路径
     * @param soundCategory 音效类别
     * @param pitch 音调
     * @param keepTime 持续时间
     */
    public void playSoundForSelf(String resourcePath, String soundCategory, float pitch, int keepTime) {
        NetworkMessageSender.sendPlayEntitySound(rpgPlayer, resourcePath, getUuid().toString(), soundCategory, 16, pitch, keepTime, null);
    }


    /**
     * 发送自定义数据包
     * @param id 数据包ID
     * @param data 数据
     */
    public void sendCustomPacket(String id, String... data) {
        NetworkMessageSender.sendCustomPacket(rpgPlayer, id, Arrays.copyOf(data, data.length));
    }

    /**
     * 设置客户端标题
     * @param text 标题文本
     */
    public void setClientTitle(String text) {
        NetworkMessageSender.sendClientTitle(rpgPlayer, text);
    }

    /**
     * 设置第三人称视角
     * @param enable 是否启用
     */
    public void setThirdPerson(boolean enable) {
        NetworkMessageSender.setThirdPerson(rpgPlayer, enable);
    }

    /**
     * 设置视角锁定
     * @param enable 是否启用
     */
    public void setViewLock(boolean enable) {
        NetworkMessageSender.setViewLock(rpgPlayer, enable ? 2 : 0);
    }

    /**
     * 设置视角锁定模式
     * @param mode 模式 0-关闭，1-强制锁定第一人称，2-强制锁定第三人称
     */
    public void setViewLockMode(int mode) {
        NetworkMessageSender.setViewLock(rpgPlayer, mode);
    }

    /**
     * 从预设设置摄像机
     * @param id 预设ID
     */
    public void setCameraFromPreset(String id) {
        NetworkMessageSender.setCameraFromPreset(rpgPlayer, id);
    }

    /**
     * 设置摄像机位置
     * @param offsetX X偏移
     * @param offsetY Y偏移
     * @param offsetZ Z偏移
     * @param freeView 是否自由视角
     */
    public void setCameraLocation(double offsetX, double offsetY, double offsetZ, boolean freeView) {
        NetworkMessageSender.setCamera(rpgPlayer, offsetX, offsetY, offsetZ, freeView);
    }

    /**
     * 开始场景摄像机
     * @param sceneId 场景ID
     */
    public void startSceneCamera(String sceneId) {
        NetworkMessageSender.sendSceneCamera(rpgPlayer, sceneId);
    }

    /**
     * 停止场景摄像机
     */
    public void stopSceneCamera() {
        NetworkMessageSender.sendSceneCameraStop(rpgPlayer);
    }

    /**
     * 启用着色器
     * @param shader 着色器名称
     */
    public void enableShader(String shader) {
        NetworkMessageSender.sendStartShader(rpgPlayer, shader);
    }

    /**
     * 禁用着色器
     */
    public void disableShader() {
        NetworkMessageSender.sendCloseShader(rpgPlayer);
    }

    /**
     * 设置天空盒纹理
     * @param texturePath 纹理路径
     * @param forceNoCloud 是否强制无云
     */
    public void setSkyTexture(String texturePath, boolean forceNoCloud) {
        NetworkMessageSender.sendSetSkyBoxTexture(rpgPlayer, texturePath, forceNoCloud);
    }

    /**
     * 清空天空盒纹理
     */
    public void clearSkyTexture() {
        NetworkMessageSender.sendClearSkyBoxTexture(rpgPlayer);
    }


    /**
     * 生成基岩版粒子（新版本）
     * @param particleID 粒子ID
     * @param effectPosition 特效位置
     */
    public void spawnBedrockParticle(String particleID, EffectPosition effectPosition) {
        NetworkMessageSender.sendBedrockParticle(rpgPlayer, particleID, effectPosition);
    }

    /**
     * 播放方块动画
     * @param x X坐标
     * @param y Y坐标
     * @param z Z坐标
     * @param animation 动画名称
     * @param speed 速度
     * @param transitionTime 过渡时间
     * @param keepTime 持续时间
     */
    public final void playBlockAnimation(int x, int y, int z, String animation, double speed, int transitionTime, long keepTime) {
        NetworkMessageSender.sendBlockAnimation(rpgPlayer, x, y, z, animation, speed, transitionTime, keepTime);
    }

    /**
     * 生成锤子破裂效果
     * @param x X坐标
     * @param y Y坐标
     * @param z Z坐标
     * @param radius 半径
     * @param depth 深度
     * @param in 进入时间
     * @param keep 保持时间
     * @param out 退出时间
     * @param mode 模式
     */
    public final void spawnHammerCrackEffect(int x, int y, int z, float radius, float depth, int in, int keep, int out, int mode) {
        NetworkMessageSender.sendHammerCrack(rpgPlayer, x, y, z, radius, depth, in, keep, out, mode);
    }

    /**
     * 发送聊天卡片
     * @param cardID 卡片ID
     * @param cardData 卡片数据
     */
    public final void sendChatCard(String cardID, Map<String, String> cardData) {
        NetworkMessageSender.sendCardMessage(rpgPlayer, cardID, cardData);
    }

    /**
     * 添加世界纹理
     * @param id 纹理ID
     * @param builder 纹理构建器
     * @param effectPosition 效果位置
     */
    public final void addWorldTexture(String id, WorldTextureBuilder builder, EffectPosition effectPosition) {
        NetworkMessageSender.sendWorldTexture(rpgPlayer, id, builder, effectPosition);
    }

    /**
     * 移除世界纹理
     * @param id 纹理ID
     */
    public final void removeWorldTexture(String id) {
        NetworkMessageSender.sendWorldTextureRemove(rpgPlayer, id);
    }

    /**
     * 视角抖动
     * @param duration
     * @param amplitude
     */
    public void shake(int duration, int amplitude){
        NetworkMessageSender.sendShake(rpgPlayer, duration, amplitude);
    }


}
