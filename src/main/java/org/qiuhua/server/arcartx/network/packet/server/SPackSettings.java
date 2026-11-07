package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.JsonAdapter;
import com.google.gson.annotations.SerializedName;
import org.qiuhua.server.arcartx.ArcartX;
import org.qiuhua.server.arcartx.core.config.Setting;
import org.qiuhua.server.arcartx.core.config.animation.Controller;
import org.qiuhua.server.arcartx.core.config.bossbar.BossBar;
import org.qiuhua.server.arcartx.core.config.bossbar.BossBarFolder;
import org.qiuhua.server.arcartx.core.config.camera.CameraElement;
import org.qiuhua.server.arcartx.core.config.camera.CameraPresetFolder;
import org.qiuhua.server.arcartx.core.config.camera.CameraSetting;
import org.qiuhua.server.arcartx.core.config.card.ChatCard;
import org.qiuhua.server.arcartx.core.config.card.ChatCardFolder;
import org.qiuhua.server.arcartx.core.config.damagedisplay.DamageDisplayData;
import org.qiuhua.server.arcartx.core.config.damagedisplay.DamageDisplayFolder;
import org.qiuhua.server.arcartx.core.config.font.FontIcon;
import org.qiuhua.server.arcartx.core.config.font.FontIconFolder;
import org.qiuhua.server.arcartx.core.config.hologram.data.Hologram;
import org.qiuhua.server.arcartx.core.config.hologram.data.HologramFolder;
import org.qiuhua.server.arcartx.core.config.hologram.entity.HologramEntityElement;
import org.qiuhua.server.arcartx.core.config.hologram.entity.HologramEntityFolder;
import org.qiuhua.server.arcartx.core.config.hologram.world.HologramLocationElement;
import org.qiuhua.server.arcartx.core.config.hologram.world.HologramLocationFolder;
import org.qiuhua.server.arcartx.core.config.itemeffect.ItemEffectData;
import org.qiuhua.server.arcartx.core.config.itemeffect.ItemEffectFolder;
import org.qiuhua.server.arcartx.core.config.key.client.ClientKeyElement;
import org.qiuhua.server.arcartx.core.config.key.group.KeyGroupElement;
import org.qiuhua.server.arcartx.core.config.key.simple.SimpleKeyElement;
import org.qiuhua.server.arcartx.core.config.model.EntityModelData;
import org.qiuhua.server.arcartx.core.config.model.EntityModelFolder;
import org.qiuhua.server.arcartx.core.config.modellink.ModelLinkData;
import org.qiuhua.server.arcartx.core.config.ui.folder.TipFolder;
import org.qiuhua.server.arcartx.core.config.ui.type.Tip;
import org.qiuhua.server.arcartx.core.config.ui.type.UI;
import org.qiuhua.server.arcartx.core.config.waypoint.WaypointData;
import org.qiuhua.server.arcartx.core.config.waypoint.WaypointFolder;
import org.qiuhua.server.arcartx.core.controller.ControllerRegistry;
import org.qiuhua.server.arcartx.core.keybind.ArcartXKeyBindRegistry;
import org.qiuhua.server.arcartx.core.playerhost.PlayerHostProfileMapAdapter;
import org.qiuhua.server.arcartx.core.playerhost.PlayerHostProfiles;
import org.qiuhua.server.arcartx.core.playerhost.PlayerHostRegistrySnapshot;
import org.qiuhua.server.arcartx.core.ui.ArcartXUIRegistry;
import org.qiuhua.server.base.config.ConfigManager;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

public class SPackSettings implements ServerPacket{

    /** 本次设置包使用的宿主配置快照，不参与 JSON 序列化 */
    private transient final PlayerHostRegistrySnapshot playerHostRegistry = hostSnapshot();

    /**
     * 玩家宿主配置注册表
     */
    @SerializedName(value="player_host_profiles")
    @JsonAdapter(PlayerHostProfileMapAdapter.class)
    private final Map<String, Map<String, Object>> playerHostProfiles = playerHostRegistry.profiles();

    /**
     * 玩家宿主配置版本号
     */
    @SerializedName(value="player_host_registry_revision")
    private final long playerHostRegistryRevision = playerHostRegistry.revision();

    /**
     * 客户端标题
     */
    @SerializedName(value="title")
    private final String title = Setting.clientTitle;

    /**
     * 字体图标
     */
    @SerializedName(value="fontIconSetting")
    private final Map<String, FontIcon> fontIconSetting = FontIconFolder.fontIcons;

    /**
     * 客户端按键
     */
    @SerializedName(value="clientKeyElements")
    private final Map<String, ClientKeyElement> clientKeyElements = ArcartXKeyBindRegistry.clientKeyBind;

    /**
     * 按键组
     */
    @SerializedName(value="keyGroupElements")
    private final Map<String, KeyGroupElement> keyGroupElements = ArcartXKeyBindRegistry.keyGroupBind;

    /**
     * 简单按键
     */
    @SerializedName(value="simpleKeyElements")
    private final Map<String, SimpleKeyElement> simpleKeyElements = ArcartXKeyBindRegistry.simpleKeyBind;

    /**
     * UI配置
     */
    @SerializedName(value= "ui")
    private final Collection<UI> uiData = ArcartXUIRegistry.registeredUI.values();

    /**
     * Tip配置
     */
    @SerializedName(value="tip")
    private final Collection<Tip> tipData = TipFolder.tips.values();

    /**
     * 聊天卡片
     */
    @SerializedName(value="chat_card")
    private final Collection<ChatCard> chatCardData = ChatCardFolder.chatCardData.values();

    /**
     * BOSS血条
     */
    @SerializedName(value="boss_bar")
    private final Collection<BossBar> bossBarData = BossBarFolder.bossBarData.values();

    /**
     * 物品背景渲染
     */
    @SerializedName(value="item_effect")
    private final Map<String, ItemEffectData> itemEffectData = ItemEffectFolder.itemEffectData;

    /**
     * 全息数据
     */
    @SerializedName(value="hologram_data")
    private final Map<String, Hologram> hologramData = HologramFolder.hologramData;

    /**
     * 坐标全息
     */
    @SerializedName(value="hologram_location")
    private final Map<String, HologramLocationElement> hologramLocation = HologramLocationFolder.hologramLocation;

    /**
     * 实体全息 血条
     */
    @SerializedName(value="hologram_entity")
    private final Map<String, HologramEntityElement> hologramEntity = HologramEntityFolder.hologramEntity;

    /**
     * 实体模型
     */
    @SerializedName(value="entity_model")
    private final Map<String, EntityModelData> entityModelData = EntityModelFolder.entityModelData;

    /**
     * 动作控制器
     */
    @SerializedName(value="action_controller")
    private final Map<String, Controller> actionControllerData = ControllerRegistry.getAllController();


    /**
     * 相机
     */
    @SerializedName(value="camera_preset")
    private final Map<String, CameraElement> cameraData = CameraPresetFolder.cameraPresets;

    /**
     * 相机设置
     */
    @SerializedName(value="camera_setting")
    private final CameraSetting cameraSetting = (CameraSetting) ConfigManager.getAllConfig().get("arcartx:camera_setting");

    /**
     * 导航点
     * 未实现
     */
    @SerializedName(value="waypoint")
    private final Map<String, WaypointData> waypoint = WaypointFolder.waypoint;

    /**
     * 全息伤害
     */
    @SerializedName(value="damage_display")
    private final Map<String, DamageDisplayData> damageDisplay = DamageDisplayFolder.damageDisplay;


    @SerializedName(value="model_link")
    private final Map<String, ModelLinkData> modelLink = new HashMap<>();

    /**
     * 是否重载客户端资源
     */
    @SerializedName(value="isReload")
    private final boolean isReload;

    public SPackSettings() {
        this.isReload = false;
    }

    public SPackSettings(boolean isReload) {
        this.isReload = isReload;
    }

    /**
     * 获取当前宿主配置快照；配置尚未初始化时返回空快照。
     */
    private static PlayerHostRegistrySnapshot hostSnapshot() {
        PlayerHostProfiles registry = ArcartX.getPlayerHostProfiles();
        return registry == null ? PlayerHostRegistrySnapshot.empty() : registry.snapshot();
    }
}
