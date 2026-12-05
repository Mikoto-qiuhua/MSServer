package org.qiuhua.server.arcartx.core.entity.data;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.item.ItemStack;
import net.minestom.server.timer.Task;
import net.minestom.server.timer.TaskSchedule;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.arcartx.core.config.Setting;
import org.qiuhua.server.arcartx.core.effect.data.EffectPosition;
import org.qiuhua.server.arcartx.core.effect.data.WorldTextureBuilder;
import org.qiuhua.server.arcartx.core.playerhost.PlayerAppearance;
import org.qiuhua.server.arcartx.core.playerhost.PlayerHostBinding;
import org.qiuhua.server.arcartx.core.playerhost.PlayerHostCostume;
import org.qiuhua.server.arcartx.core.playerhost.PlayerHostHide;
import org.qiuhua.server.arcartx.core.playerhost.PlayerHostProfiles;
import org.qiuhua.server.arcartx.core.playerhost.PlayerHostValidation;
import org.qiuhua.server.arcartx.event.player.PlayerAnimationPackChangeEvent;
import org.qiuhua.server.arcartx.event.player.PlayerAppearanceChangeEvent;
import org.qiuhua.server.arcartx.event.player.PlayerModelUpdateEvent;
import org.qiuhua.server.arcartx.event.player.PlayerVariantChangeEvent;
import org.qiuhua.server.arcartx.network.encryptor.AESEncryptor;
import org.qiuhua.server.arcartx.network.NetworkMessageSender;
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

    /**
     * 玩家外观的唯一状态源
     */
    @Getter
    private PlayerAppearance appearance = PlayerAppearance.empty();

    /**
     * 外观修订号，用于客户端丢弃过期快照
     */
    @Getter
    private long appearanceRevision = 0L;

    /**
     * 临时试穿外观
     */
    @Nullable
    private PlayerAppearance appearancePreview;

    /**
     * 客户端上报的能力列表
     */
    private Set<String> clientCapabilities = Collections.emptySet();

    /**
     * 客户端 Minecraft 版本
     */
    @Getter
    private String clientMinecraftVersion = "";

    @Getter
    private PlayerModelVariant variant = PlayerModelVariant.DEFAULT_BBMODEL;

    @Getter
    private String animationPackId = "";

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


    /**
     * 设置玩家模型
     * @param modelID 模型ID
     * @param scale 缩放比例
     */
    @Override
    public void setModel(String modelID, double scale) {
        setModel(modelID, scale, true);
    }

    /**
     * 设置玩家模型
     * @param modelID 模型ID
     * @param scale 缩放比例
     * @param reset 是否重置模型本体
     */
    @Override
    public void setModel(String modelID, double scale, boolean reset) {
        PlayerModelUpdateEvent playerModelUpdateEvent = new PlayerModelUpdateEvent(rpgPlayer, modelID);
        MinecraftServer.getGlobalEventHandler().call(playerModelUpdateEvent);
        if(playerModelUpdateEvent.isCancelled()) return;

        commitAppearance(new PlayerAppearance.Builder(appearance)
                .model(modelID)
                .scale(scale)
                .profileId("")
                .clearSlots()
                .build(), reset);
    }

    /**
     * 移除玩家模型
     */
    @Override
    public void removeModel() {
        commitAppearance(new PlayerAppearance.Builder(appearance)
                .model("")
                .scale(1.0)
                .profileId("")
                .clearSlots()
                .build(), false);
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
     * 设置为自定义玩家宿主。
     *
     * @param modelID   宿主模型 ID，必须与客户端资源一致
     * @param profileID 服务端宿主配置 ID；只使用模型 axmeta 时填空字符串
     * @param scale     模型缩放
     * @return true 表示外观已提交
     */
    public boolean setPlayerHost(String modelID, String profileID, double scale) {
        if (modelID == null || modelID.isBlank()) {
            MSLogger.error(rpgPlayer, "宿主模型 ID 不能为空");
            return false;
        }
        String profile = profileID == null ? "" : profileID;
        if (!profile.isEmpty()) {
            PlayerHostValidation.requireId(profile);
            Map<String, Object> config = PlayerHostProfiles.profile(profile);
            if (config == null) {
                MSLogger.error(rpgPlayer, "玩家宿主配置不存在: {}", profile);
                return false;
            }
            if (!modelID.equals(config.get("model"))) {
                MSLogger.error(rpgPlayer, "玩家宿主配置与模型不匹配: {}", profile);
                return false;
            }
        }
        return commitAppearance(new PlayerAppearance.Builder(appearance)
                .model(modelID)
                .scale(scale)
                .variant(PlayerAppearance.VARIANT_DEFAULT)
                .profileId(profile)
                .build(), true);
    }

    /**
     * 使用模型 axmeta 中的宿主配置设置自定义玩家宿主。
     *
     * @param modelID 宿主模型 ID
     * @return true 表示外观已提交
     */
    public boolean setPlayerHost(String modelID) {
        return setPlayerHost(modelID, "", 1.0);
    }

    /**
     * 穿戴宿主时装（mapped，同名骨绑定）。
     *
     * @param slotID  槽位 ID
     * @param modelID 时装模型 ID
     * @return true 表示外观已提交
     */
    public boolean equipCostume(String slotID, String modelID) {
        return equipCostume(slotID, modelID, new PlayerHostBinding(), null);
    }

    /**
     * 穿戴宿主时装，使用指定绑定方式。
     *
     * @param slotID  槽位 ID
     * @param modelID 时装模型 ID
     * @param binding 绑定方式
     * @return true 表示外观已提交
     */
    public boolean equipCostume(String slotID, String modelID, PlayerHostBinding binding) {
        return equipCostume(slotID, modelID, binding, null);
    }

    /**
     * 穿戴宿主时装，使用指定绑定方式和隐藏配置。
     *
     * @param slotID  槽位 ID
     * @param modelID 时装模型 ID
     * @param binding 绑定方式
     * @param hide    穿戴后需要隐藏的宿主几何，可为空
     * @return true 表示外观已提交
     */
    public boolean equipCostume(String slotID, String modelID, PlayerHostBinding binding, PlayerHostHide hide) {
        return equipCostume(slotID, new PlayerHostCostume(modelID, binding, hide, null));
    }

    /**
     * 穿戴一个已构造好的宿主时装槽位。
     *
     * @param slotID  槽位 ID
     * @param costume 时装数据
     * @return true 表示外观已提交
     */
    public boolean equipCostume(String slotID, PlayerHostCostume costume) {
        PlayerHostValidation.requireId(slotID);
        return commitAppearance(new PlayerAppearance.Builder(appearance)
                .putSlot(slotID, costume)
                .build(), null);
    }

    /**
     * 移除指定宿主时装槽位。
     *
     * @param slotID 槽位 ID
     * @return true 表示外观已提交
     */
    public boolean removeCostume(String slotID) {
        PlayerHostValidation.requireId(slotID);
        if (!appearance.getSlots().containsKey(slotID)) {
            return false;
        }
        return commitAppearance(new PlayerAppearance.Builder(appearance)
                .removeSlot(slotID)
                .build(), null);
    }

    /**
     * 清除所有宿主时装槽位。
     *
     * @return true 表示外观已提交
     */
    public boolean clearCostume() {
        if (appearance.getSlots().isEmpty()) {
            return false;
        }
        return commitAppearance(new PlayerAppearance.Builder(appearance)
                .clearSlots()
                .build(), null);
    }

    /**
     * 在一次回调中批量修改外观，回调结束后统一提交与广播。
     *
     * @param updater 外观编辑器回调
     * @return true 表示外观已提交
     */
    public boolean updateAppearance(Consumer<PlayerAppearance.Builder> updater) {
        PlayerAppearance.Builder builder = new PlayerAppearance.Builder(appearance);
        updater.accept(builder);
        return commitAppearance(builder.build(), null);
    }

    /**
     * 提交外观：校验、事件、状态同步和广播。
     *
     * @param next  新外观快照
     * @param reset 是否要求客户端重置模型本体
     * @return true 表示外观已提交
     */
    public boolean commitAppearance(PlayerAppearance next, Boolean reset) {
        if (!next.getProfileId().isEmpty()) {
            Map<String, Object> config = PlayerHostProfiles.profile(next.getProfileId());
            if (config == null) {
                MSLogger.error(rpgPlayer, "玩家宿主配置不存在: {}", next.getProfileId());
                return false;
            }
            if (!Objects.equals(config.get("model"), next.getModel())) {
                MSLogger.error(rpgPlayer, "玩家宿主配置不存在: {}", next.getProfileId());
                return false;
            }
        }

        PlayerAppearanceChangeEvent event = new PlayerAppearanceChangeEvent(rpgPlayer, appearance, next);
        MinecraftServer.getGlobalEventHandler().call(event);
        if (event.isCancelled()) {
            return false;
        }

        //普通外观提交会中断临时试穿
        if (appearancePreview != null) {
            appearancePreview = null;
            if (tryModelTask != null) {
                tryModelTask.cancel();
                tryModelTask = null;
            }
        }

        this.appearance = next;
        this.appearanceRevision++;
        this.playerModel = next.getModel();
        this.playerModelScale = next.getScale();
        this.variant = PlayerModelVariant.valueOf(next.getVariant());
        this.animationPackId = next.getPackId();
        // 同步父类模型字段，保证 getModel()/碰撞箱等读取到最新值
        super.setModel(next.getModel());
        setScale(next.getScale());

        broadcastAppearance(reset);
        return true;
    }

    /**
     * 向自己与所有观察者广播当前外观。
     *
     * @param reset 是否要求客户端重置模型本体
     */
    private void broadcastAppearance(Boolean reset) {
        sendAppearanceTo(rpgPlayer, reset);
        rpgPlayer.getViewers().forEach(viewer -> {
            if (viewer instanceof RPGPlayer rpgPlayerViewer) {
                sendAppearanceTo(rpgPlayerViewer, reset);
            }
        });
    }

    /**
     * 向指定观察者发送当前外观。
     *
     * @param target 观察者
     */
    public void sendAppearanceTo(RPGPlayer target) {
        sendAppearanceTo(target, null);
    }

    /**
     * 按观察者能力选择完整外观包或基础模型包。
     */
    private void sendAppearanceTo(RPGPlayer target, Boolean reset) {
        ArcartXPlayer recipient = target == rpgPlayer ? this : target.getArcartXEntity();
        PlayerAppearance displayed = appearancePreview != null ? appearancePreview : appearance;
        if (recipient == null || !recipient.supportsCustomPlayerHost()) {
            NetworkMessageSender.setEntityModel(target, getUuid(), displayed.getModel(), displayed.getScale());
            return;
        }
        PlayerAppearance projection = recipient.supportsCapability(PlayerHostValidation.CAP_COSTUME_RENDER_ROOTS)
                ? displayed
                : displayed.withoutRenderRoots();
        NetworkMessageSender.sendPlayerAppearance(target, getUuid(), appearanceRevision,
                projection, PlayerHostProfiles.revision, reset);
    }

    /**
     * 宿主配置重载后，向所有观察者重发当前外观。
     */
    public void syncAppearanceProfiles() {
        sendAppearanceTo(rpgPlayer);
        rpgPlayer.getViewers().forEach(viewer -> {
            if (viewer instanceof RPGPlayer rpgPlayerViewer) {
                sendAppearanceTo(rpgPlayerViewer);
            }
        });
    }

    /**
     * 客户端是否支持自定义玩家宿主协议。
     *
     * @return true 表示可以向该客户端发送完整外观包
     */
    public boolean supportsCustomPlayerHost() {
        return supportsCapability(PlayerHostValidation.CAP_CUSTOM_PLAYER_HOST);
    }

    /**
     * 客户端是否上报了指定能力。
     *
     * @param capability 能力名称
     * @return true 表示客户端支持该能力
     */
    public boolean supportsCapability(String capability) {
        return clientCapabilities.contains(capability);
    }

    /**
     * 保存客户端握手阶段上报的能力。
     *
     * @param capabilities     客户端能力列表
     * @param minecraftVersion 客户端 Minecraft 版本
     */
    public void setClientCapabilities(Collection<String> capabilities, String minecraftVersion) {
        this.clientCapabilities = Set.copyOf(capabilities);
        this.clientMinecraftVersion = minecraftVersion == null ? "" : minecraftVersion;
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

        commitAppearance(new PlayerAppearance.Builder(appearance)
                .model(PlayerAppearance.DEFAULT_PLAYER_MODEL)
                .scale(scale)
                .variant(PlayerAppearance.VARIANT_DEFAULT)
                .profileId("")
                .clearSlots()
                .build(), true);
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

        commitAppearance(new PlayerAppearance.Builder(appearance)
                .model(modelID)
                .scale(scale)
                .variant(PlayerAppearance.VARIANT_CUSTOM)
                .profileId("")
                .clearSlots()
                .build(), true);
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
     * 设置动画包
     *
     * @param packId 动画包 ID
     */
    public void setAnimationPack(String packId) {
        PlayerAnimationPackChangeEvent playerAnimationPackChangeEvent = new PlayerAnimationPackChangeEvent(rpgPlayer, packId);
        MinecraftServer.getGlobalEventHandler().call(playerAnimationPackChangeEvent);
        if(playerAnimationPackChangeEvent.isCancelled()) return;

        commitAppearance(new PlayerAppearance.Builder(appearance)
                .packId(packId)
                .build(), null);
    }

    /**
     * 清除动画包
     */
    public void clearAnimationPack() {
        PlayerAnimationPackChangeEvent playerAnimationPackChangeEvent = new PlayerAnimationPackChangeEvent(rpgPlayer, "");
        MinecraftServer.getGlobalEventHandler().call(playerAnimationPackChangeEvent);
        if(playerAnimationPackChangeEvent.isCancelled()) return;

        commitAppearance(new PlayerAppearance.Builder(appearance)
                .packId("")
                .build(), null);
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
     * 玩家被新观察者看到时始终发送完整外观状态，包含空模型/空时装/默认变体/空动画包，
     * 避免客户端保留该实体上次离屏时的旧状态。
     *
     * @param target 观察者
     */
    @Override
    protected void sendModelOnStartSeenBy(RPGPlayer target) {
        sendAppearanceTo(target);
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

        //完整外观由父类通过 sendModelOnStartSeenBy 发送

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
     * @param time 持续时间（秒）
     */
    public void tryModel(String modelID, double scale, long time) {
        Task running = this.tryModelTask;
        if(running != null){
            running.cancel();
        }

        PlayerAppearance preview = new PlayerAppearance.Builder(PlayerAppearance.empty())
                .model(modelID)
                .scale(scale)
                .variant(PlayerAppearance.VARIANT_CUSTOM)
                .build();
        this.appearancePreview = preview;
        this.appearanceRevision++;
        super.setModel(preview.getModel());
        setScale(preview.getScale());
        broadcastAppearance(true);

        this.tryModelTask = rpgPlayer.scheduler().
                buildTask(()->{
                    this.appearancePreview = null;
                    this.appearanceRevision++;
                    super.setModel(appearance.getModel());
                    setScale(appearance.getScale());
                    broadcastAppearance(true);
                    this.tryModelTask = null;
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
