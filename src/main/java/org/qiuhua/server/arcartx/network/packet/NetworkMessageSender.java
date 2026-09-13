package org.qiuhua.server.arcartx.network.packet;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minestom.server.MinecraftServer;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.ItemStack;
import org.qiuhua.server.arcartx.core.config.camera.CameraElement;
import org.qiuhua.server.arcartx.core.config.camera.SceneCamera;
import org.qiuhua.server.arcartx.core.config.camera.SceneCameraFolder;
import org.qiuhua.server.arcartx.core.config.ui.type.UI;
import org.qiuhua.server.arcartx.core.effect.data.EffectPosition;
import org.qiuhua.server.arcartx.core.effect.data.WorldTextureBuilder;
import org.qiuhua.server.arcartx.core.entity.data.ArcartXPlayer;
import org.qiuhua.server.arcartx.event.client.ClientInitializedEvent;
import org.qiuhua.server.arcartx.network.BaseMessage;
import org.qiuhua.server.arcartx.network.encryptor.AESEncryptor;
import org.qiuhua.server.arcartx.network.encryptor.Base64Encryptor;
import org.qiuhua.server.arcartx.network.message.DecodeType;
import org.qiuhua.server.arcartx.network.message.MessageID;
import org.qiuhua.server.arcartx.network.packet.server.*;
import org.qiuhua.server.arcartx.util.ByteArrayUtils;
import org.qiuhua.server.arcartx.util.JsonUtils;

import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.scheduler.SchedulerManager;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

public class NetworkMessageSender {

    private static int id;

    private static final String CHANNEL_NAME = "arcartx:main";

    private static final AtomicInteger idCounter = new AtomicInteger(0);

    /**
     * 发送玩家加入包 这里会获取通讯解密用的秘钥
     *
     * @param rpgPlayer 目标玩家
     */
    public static void sendPlayerJoinPacket(RPGPlayer rpgPlayer) {
        sendPacketSync(rpgPlayer, MessageID.Server.CONNECTION, DecodeType.NORMAL, new SPackConnection(rpgPlayer));
    }

    /**
     * 发送资源重载通知（初始加载或增量更新）
     *
     * @param rpgPlayer 目标玩家
     * @param init 是否为首次初始化（true 触发 ClientInitializedEvent.Start）
     */
    public static void sendResourceReload(RPGPlayer rpgPlayer, boolean init){
        if(init){
            MinecraftServer.getGlobalEventHandler().call(new ClientInitializedEvent.Start(rpgPlayer));
        }
        sendPacketAsync(rpgPlayer, MessageID.Server.RESOURCE_RELOAD, DecodeType.AES, new SPackResourceReload(!init));
    }

    /**
     * 发送资源重载（指定文件映射）
     *
     * @param rpgPlayer 目标玩家
     * @param files 文件名 -> 下载链接或 "delete"
     */
    public static void sendResourceReload(RPGPlayer rpgPlayer, Map<String, String> files) {
        MSLogger.warn("sendResourceReload 方法暂未实现");
        //MinecraftServer.getGlobalEventHandler().call(new ClientInitializedEvent.Start(rpgPlayer));
        //sendPacketAsync(rpgPlayer, MessageID.Server.RESOURCE_RELOAD, DecodeType.AES, new SPackResourceReload(files));
    }

    /**
     * 发送执行脚本指令
     *
     * @param rpgPlayer 目标玩家
     * @param code  脚本代码
     * @param async 是否异步执行
     */
    public static void sendExecuteScript(RPGPlayer rpgPlayer, String code, boolean async) {
        sendPacketAsync(rpgPlayer, MessageID.Server.EXECUTE_SHIMMER, DecodeType.NORMAL, new SPackExecuteScript(code, async));
    }

    /**
     * 发送客户端设置（初始）
     *
     * @param rpgPlayer 目标玩家
     */
    public static void sendSetting(RPGPlayer rpgPlayer) {
        sendPacketAsync(rpgPlayer, MessageID.Server.SETTING, DecodeType.NORMAL, new SPackSettings());
    }

    /**
     * 发送客户端设置重载
     *
     * @param rpgPlayer 目标玩家
     */
    public static void sendSettingReload(RPGPlayer rpgPlayer) {
        sendPacketAsync(rpgPlayer, MessageID.Server.SETTING, DecodeType.NORMAL, new SPackSettings(true));
    }

    /**
     * 发送路径点创建数据包
     *
     * @param rpgPlayer 目标玩家
     * @param id 路径点ID
     * @param title 路径点标题
     * @param dataId 数据ID
     * @param x X坐标
     * @param y Y坐标
     * @param z Z坐标
     */
    public static void sendWaypointCreate(RPGPlayer rpgPlayer, String id, String title, String dataId, double x, double y, double z) {
        sendPacketAsync(rpgPlayer, MessageID.Server.WAYPOINT_CREATE, DecodeType.NORMAL, new SPackWaypointCreate(id, title, dataId, x, y, z));
    }

    /**
     * 发送删除路径点
     * @param rpgPlayer 目标玩家
     * @param id    路径点ID或正则表达式
     * @param regex true 表示 id 为正则表达式，false 表示精确匹配
     */
    public static void sendWaypointRemove(RPGPlayer rpgPlayer, String id, boolean regex) {
        sendPacketAsync(rpgPlayer, MessageID.Server.WAYPOINT_DELETE, DecodeType.NORMAL, new SPackWaypointRemove(id, regex, false));
    }

    /**
     * 移除全部世界锚点
     * 
     * @param rpgPlayer 目标玩家
     */
    public static void sendWaypointRemoveAll(RPGPlayer rpgPlayer) {
        sendPacketAsync(rpgPlayer, MessageID.Server.WAYPOINT_DELETE, DecodeType.NORMAL, new SPackWaypointRemove("", false, true));
    }

    /**
     * 发送全息伤害文字
     * @param rpgPlayer 目标玩家
     * @param dataId 使用的配置
     * @param x      X 坐标
     * @param y      Y 坐标
     * @param z      Z 坐标
     * @param damage 伤害数值
     */
    public static void sendDamageDisplay(RPGPlayer rpgPlayer, String dataId, double x, double y, double z, double damage) {
        sendPacketAsync(rpgPlayer, MessageID.Server.DAMAGE_DISPLAY, DecodeType.NORMAL, new SPackDamageDisplay(dataId, damage, x, y, z));
    }

    /**
     * 发送装扮数据
     *
     * @param rpgPlayer   目标玩家
     * @param target   被装扮的实体 UUID
     * @param suit     套装名称（可为 null）
     * @param suitHide 是否隐藏套装
     * @param slots    槽位映射表（键为槽位名，值为 {@link SPackCostume.Slot} 对象）
     */
    public static void sendCostume(RPGPlayer rpgPlayer, UUID target, String suit, boolean suitHide, Map<String, SPackCostume.Slot> slots) {
        sendPacketSync(rpgPlayer, MessageID.Server.COSTUME, DecodeType.NORMAL, new SPackCostume(target, suit, suitHide, slots));
    }

    /**
     * 发送玩家变体
     *
     * @param rpgPlayer  目标玩家
     * @param target  目标实体 UUID
     * @param variant 变体名称
     */
    public static void sendPlayerVariant(RPGPlayer rpgPlayer, UUID target, String variant) {
        sendPacketSync(rpgPlayer, MessageID.Server.PLAYER_VARIANT, DecodeType.NORMAL, new SPackPlayerVariant(target, variant));
    }

    /**
     * 发送动画包
     *
     * @param rpgPlayer 目标玩家
     * @param target 目标实体 UUID
     * @param packId 动画包 ID
     */
    public static void sendAnimationPack(RPGPlayer rpgPlayer, UUID target, String packId) {
        sendPacketSync(rpgPlayer, MessageID.Server.ANIMATION_PACK, DecodeType.NORMAL, new SPackAnimationPack(target, packId));
    }

    /**
     * 发送位置声音（在指定坐标播放）
     *
     * @param rpgPlayer 目标玩家
     * @param path          声音资源路径
     * @param x             X 坐标
     * @param y             Y 坐标
     * @param z             Z 坐标
     * @param soundCategory 声音类别（如 "master", "music", "record" 等）
     * @param distOrRoll    音量衰减距离或滚降因子
     * @param pitch         音高（0.5 ~ 2.0）
     * @param keepTime      保持时间（毫秒）
     */
    public static void sendPlaySound(RPGPlayer rpgPlayer, String path, int x, int y, int z, String soundCategory, int distOrRoll, double pitch, int keepTime){
        sendPacketAsync(rpgPlayer, MessageID.Server.LOCATION_SOUND, DecodeType.NORMAL, new SPackPlaySound(path, x, y, z, soundCategory, distOrRoll, pitch, keepTime));
    }

    /**
     * 发送带唯一键的位置声音（可用于停止）
     *
     * @param rpgPlayer 目标玩家
     * @param path          声音资源路径
     * @param x             X 坐标
     * @param y             Y 坐标
     * @param z             Z 坐标
     * @param soundCategory 声音类别
     * @param distOrRoll    音量衰减距离
     * @param pitch         音高
     * @param keepTime      保持时间（毫秒）
     * @param key           唯一标识，用于后续停止该声音
     */
    public static void sendPlayNameSound(RPGPlayer rpgPlayer, String path, int x, int y, int z, String soundCategory, int distOrRoll, double pitch, int keepTime, String key) {
        sendPacketAsync(rpgPlayer, MessageID.Server.LOCATION_SOUND, DecodeType.NORMAL, new SPackPlaySound(key, path, x, y, z, soundCategory, distOrRoll, pitch, keepTime));
    }

    /**
     * 停止音效
     *
     * @param rpgPlayer 目标玩家
     * @param key    要停止的声音唯一键（与发送时一致）
     */
    public static void sendStopSound(RPGPlayer rpgPlayer, String key) {
        sendPacketAsync(rpgPlayer, MessageID.Server.LOCATION_SOUND, DecodeType.NORMAL, new SPackPlaySound(key, true));
    }

    /**
     * 播放实体音效
     *
     * @param rpgPlayer 目标玩家
     * @param path          声音资源路径
     * @param entity        实体标识（字符串形式）
     * @param soundCategory 声音类别
     * @param distOrRoll    音量衰减距离
     * @param pitch         音高
     * @param keepTime      保持时间（毫秒）
     * @param name          可选的自定义名称（可为 null）
     */
    public static void sendPlayEntitySound(RPGPlayer rpgPlayer, String path, String entity, String soundCategory, int distOrRoll, double pitch, int keepTime, String name) {
        sendPacketAsync(rpgPlayer, MessageID.Server.ENTITY_SOUND, DecodeType.NORMAL, new SPackPlayEntitySound(path, entity, soundCategory, distOrRoll, pitch, keepTime, name));
    }

    /**
     * 发送客户端占位符（替代 PlaceholderAPI 值）
     * @param rpgPlayer 目标玩家
     * @param key    占位符键名
     * @param value  占位符值
     */
    public static void sendClientPlaceholder(RPGPlayer rpgPlayer, String key, String value) {
        sendPacketSync(rpgPlayer, MessageID.Server.PAPI, DecodeType.NORMAL, new SPackPlaceholder(key, value, false, ""));
    }

    /**
     * 发送服务端变量（在客户端缓存）
     *
     * @param rpgPlayer 目标玩家
     * @param key    变量名
     * @param value  变量值（任意对象）
     */
    public static void sendServerVariable(RPGPlayer rpgPlayer, String key, Object value) {
        sendPacketSync(rpgPlayer, MessageID.Server.PAPI, DecodeType.NORMAL, new SPackPlaceholder(key, value, false, ""));
    }

    /**
     * 发送移除变量指令
     *
     * @param rpgPlayer    目标玩家
     * @param key       变量名或前缀（取决于 startWith）
     * @param startWith true 表示 key 为前缀匹配，false 表示精确匹配
     */
    public static void sendRemoveServerVariable(RPGPlayer rpgPlayer, String key, boolean startWith) {
        sendPacketSync(rpgPlayer, MessageID.Server.REMOVE_VARIABLE, DecodeType.NORMAL, new SPackRemoveVariable(key, startWith));
    }

    /**
     * 发送屏幕数据包（用于 UI 变量更新）
     *
     * @param rpgPlayer   目标玩家
     * @param key      变量键
     * @param value    变量值
     * @param updateID 更新标识（用于客户端区分不同更新）
     */
    public static void sendScreenPacket(RPGPlayer rpgPlayer, String key, Object value, String updateID) {
        sendPacketSync(rpgPlayer, MessageID.Server.PAPI, DecodeType.NORMAL, new SPackPlaceholder(key, value, true, updateID));
    }

    /**
     * 打开ui
     *
     * @param rpgPlayer 目标玩家
     * @param screenID UI名称
     */
    public static void sendOpenUI(RPGPlayer rpgPlayer, String screenID) {
        sendPacketSync(rpgPlayer, MessageID.Server.SCREEN_COMMAND, DecodeType.NORMAL, new SPackScreenCommand("open", screenID, null));
    }

    /**
     * 关闭ui
     *
     * @param rpgPlayer 目标玩家
     * @param screenID UI名称
     */
    public static void sendCloseUI(RPGPlayer rpgPlayer, String screenID) {
        sendPacketSync(rpgPlayer, MessageID.Server.SCREEN_COMMAND, DecodeType.NORMAL, new SPackScreenCommand("close", screenID, null));
    }

    /**
     * ui中执行代码
     *
     * @param rpgPlayer 目标玩家
     * @param screenID UI名称
     * @param code 要执行的代码
     */
    public static void sendUIRunCode(RPGPlayer rpgPlayer, String screenID, String code) {
        sendPacketSync(rpgPlayer, MessageID.Server.SCREEN_COMMAND, DecodeType.NORMAL, new SPackScreenCommand("run", screenID, code));
    }

    /**
     * 发送玩家发光颜色
     *
     * @param rpgPlayer 目标玩家
     * @param target 目标实体 UUID
     * @param r      红色分量 (0-255)
     * @param g      绿色分量 (0-255)
     * @param b      蓝色分量 (0-255)
     */
    public static void sendPlayerGlowColor(RPGPlayer rpgPlayer, UUID target, int r, int g, int b) {
        sendPacketSync(rpgPlayer, MessageID.Server.ENTITY_GLOW, DecodeType.NORMAL, new SPackEntityGlow(target, "color", r + "," + g + "," + b));
    }

    /**
     * 发送实体发光开启
     *
     * @param rpgPlayer 目标玩家
     * @param target 目标实体 UUID
     */
    public static void sendEntityGlowEnable(RPGPlayer rpgPlayer, UUID target) {
        sendPacketSync(rpgPlayer, MessageID.Server.ENTITY_GLOW, DecodeType.NORMAL, new SPackEntityGlow(target, "glow", ""));
    }

    /**
     * 发送实体发光关闭
     *
     * @param rpgPlayer 目标玩家
     * @param target 目标实体 UUID
     */
    public static void sendEntityGlowDisable(RPGPlayer rpgPlayer, UUID target) {
        sendPacketSync(rpgPlayer, MessageID.Server.ENTITY_GLOW, DecodeType.NORMAL, new SPackEntityGlow(target, "unglow", ""));
    }

    /**
     * 发送 Base64 图片数据（用于自定义纹理）
     *
     * @param rpgPlayer 目标玩家
     * @param name   图片名称（客户端用于引用）
     * @param base64 Base64 编码的图片数据
     */
    public static void sendBase64Image(RPGPlayer rpgPlayer, String name, String base64) {
        sendPacketAsync(rpgPlayer, MessageID.Server.BASE64_IMAGE, DecodeType.NORMAL, new SPackBase64Image(name, base64));
    }

    /**
     * 发送物品冷却
     *
     * @param rpgPlayer 目标玩家
     * @param key    冷却标识
     * @param time   冷却时长（毫秒）
     */
    public static void sendItemCoolDown(RPGPlayer rpgPlayer, String key, long time) {
        sendPacketSync(rpgPlayer, MessageID.Server.ITEM_COOLDOWN, DecodeType.NORMAL, new SPackItemCoolDown(key, time));
    }

    /**
     * 给一个槽位发送物品
     *
     * @param rpgPlayer 目标玩家
     * @param id        槽位 ID
     * @param itemStack 物品栈（不能为 null）
     */
    public static void sendSlotItemStack(RPGPlayer rpgPlayer, String id, ItemStack itemStack) {
        sendPacketSync(rpgPlayer, MessageID.Server.SLOT_ITEM_STACK, DecodeType.NORMAL, new SPackSlotItemStack(id, itemStack));
    }

    /**
     * 移除一个槽位物品
     *
     * @param rpgPlayer 目标玩家
     * @param id           槽位 ID
     * @param isFirstWith  true 表示只移除第一个匹配的项，false 表示移除所有匹配项
     */
    public static void sendSlotItemRemove(RPGPlayer rpgPlayer, String id, boolean isFirstWith) {
        sendPacketSync(rpgPlayer, MessageID.Server.SLOT_ITEM_STACK, DecodeType.NORMAL, new SPackSlotItemStack(id, isFirstWith, true));
    }

    /**
     * 发送自定义数据包
     *
     * @param rpgPlayer 目标玩家
     * @param key    数据包类型键
     * @param value  可变参数，字符串数组
     */
    public static void sendCustomPacket(RPGPlayer rpgPlayer, String key, String ... value) {
        sendPacketSync(rpgPlayer, MessageID.Server.CUSTOM, DecodeType.NORMAL, new SPackCustomPacket(key, Arrays.asList(Arrays.copyOf(value, value.length))));
    }


    /**
     * 发送开始一个着色器
     *
     * @param rpgPlayer 目标玩家
     * @param name   着色器名称
     */
    public static void sendStartShader(RPGPlayer rpgPlayer, String name) {
        sendPacketAsync(rpgPlayer, MessageID.Server.SHADER, DecodeType.NORMAL, new SPackShader(name, true));
    }

    /**
     * 停止着色器
     *
     * @param rpgPlayer 目标玩家
     */
    public static void sendCloseShader(RPGPlayer rpgPlayer) {
        sendPacketAsync(rpgPlayer, MessageID.Server.SHADER, DecodeType.NORMAL, new SPackShader("", false));
    }

    /**
     * 发送天空盒纹理
     *
     * @param rpgPlayer 目标玩家
     * @param path         纹理资源路径
     * @param forceNoCloud true 强制不显示云层
     */
    public static void sendSetSkyBoxTexture(RPGPlayer rpgPlayer, String path, boolean forceNoCloud) {
        sendPacketAsync(rpgPlayer, MessageID.Server.SKYBOX, DecodeType.NORMAL, new SPackSkyBox(path, forceNoCloud, false));
    }

    /**
     * 清除天空盒纹理（恢复默认）
     *
     * @param rpgPlayer 目标玩家
     */
    public static void sendClearSkyBoxTexture(RPGPlayer rpgPlayer) {
        sendPacketAsync(rpgPlayer, MessageID.Server.SKYBOX, DecodeType.NORMAL, new SPackSkyBox("", false, true));
    }

    /**
     * 发送世界改变
     *
     * @param rpgPlayer 目标玩家
     * @param instance 目标世界
     */
    public static void sendWorldChange(RPGPlayer rpgPlayer, Instance instance) {
        sendPacketSync(rpgPlayer, MessageID.Server.WORLD_CHANGE, DecodeType.NORMAL, new SPackWorldChange(instance.getDimensionName()));
    }

    /**
     * 发送交互实体
     *
     * @param rpgPlayer 目标玩家
     * @param uuid   目标实体 UUID
     * @param type   交互类型
     */
    public static void sendEntityInteraction(RPGPlayer rpgPlayer, UUID uuid, int type) {
        sendPacketAsync(rpgPlayer, MessageID.Server.ENTITY_INTERACTION, DecodeType.NORMAL, new SPackInteraction(uuid, type));
    }

    /**
     * 发送玩家跳跃
     *
     * @param rpgPlayer 目标玩家
     * @param jumper 跳跃的玩家
     */
    public static void sendPlayerJump(RPGPlayer rpgPlayer, RPGPlayer jumper) {
        sendPacketAsync(rpgPlayer, MessageID.Server.PLAYER_JUMP, DecodeType.NORMAL, new SPackPlayerJump(jumper));
    }

    /**
     * 发送玩家状态
     *
     * @param rpgPlayer 目标玩家
     * @param target    目标实体 UUID
     * @param controller 控制器名称
     * @param state     状态名称
     * @param speed     动画速度
     * @param moveBreak 移动中断时间
     */
    public static void sendState(RPGPlayer rpgPlayer, UUID target, String controller, String state, double speed, long moveBreak) {
        sendPacketSync(rpgPlayer, MessageID.Server.STATE_CHANGE, DecodeType.NORMAL, new SPackSetState(target, controller, state, speed, moveBreak));
    }

    /**
     * 发送玩家控制器
     *
     * @param rpgPlayer 目标玩家
     * @param target     目标实体 UUID
     * @param controller 控制器名称
     */
    public static void sendSetController(RPGPlayer rpgPlayer, UUID target, String controller) {
        sendPacketSync(rpgPlayer, MessageID.Server.CONTROLLER, DecodeType.NORMAL, new SPackSetController(target, controller));
    }

    /**
     * 发送飞行状态
     *
     * @param rpgPlayer 目标玩家
     * @param target 目标实体 UUID
     * @param flying true 表示飞行，false 表示着陆
     */
    public static void sendFlyingState(RPGPlayer rpgPlayer, UUID target, boolean flying) {
        sendPacketAsync(rpgPlayer, MessageID.Server.FLYING_STATE, DecodeType.NORMAL, new SPackFlyingState(target, flying));
    }

    /**
     * 发送一个场景相机
     *
     * @param rpgPlayer 目标玩家
     * @param name 场景相机名称
     */
    public static void sendSceneCamera(RPGPlayer rpgPlayer, String name) {
        SceneCamera sceneCamera = SceneCameraFolder.sceneCameras.get(name);
        if(sceneCamera == null) return;
        sendPacketAsync(rpgPlayer, MessageID.Server.SCENE_CAMERA, DecodeType.NORMAL, new SPackSceneCamera(sceneCamera));
    }

    /**
     * 停止玩家当前的场景相机
     *
     * @param rpgPlayer 目标玩家
     */
    public static void sendSceneCameraStop(RPGPlayer rpgPlayer) {
        sendPacketAsync(rpgPlayer, MessageID.Server.SCENE_CAMERA, DecodeType.NORMAL, new SPackSceneCamera(null));
    }

    /**
     * 发送客户端标题
     *
     * @param rpgPlayer 目标玩家
     * @param text 显示文字
     */
    public static void sendClientTitle(RPGPlayer rpgPlayer, String text) {
        sendPacketAsync(rpgPlayer, MessageID.Server.CLIENT_TITLE, DecodeType.NORMAL, new SPackClientTitle(text));
    }

    /**
     * 给玩家设置相机
     *
     * @param rpgPlayer 目标玩家
     * @param x        X 坐标
     * @param y        Y 坐标
     * @param z        Z 坐标
     * @param freeView true 允许自由视角，false 锁定相机
     */
    public static void setCamera(RPGPlayer rpgPlayer, double x, double y, double z, boolean freeView) {
        sendPacketAsync(rpgPlayer, MessageID.Server.CAMERA_SET, DecodeType.NORMAL, new SPackCamera(x, y, z, freeView));
    }

    /**
     * 给玩家设置一个预设相机
     *
     * @param rpgPlayer 目标玩家
     * @param presetName 预设名称
     */
    public static void setCameraFromPreset(RPGPlayer rpgPlayer, String presetName) {
        sendPacketAsync(rpgPlayer, MessageID.Server.CAMERA_PRESET, DecodeType.NORMAL, new SPackCameraPreset(presetName));
    }

    /**
     * 给玩家设置一个相机
     *
     * @param rpgPlayer 目标玩家
     * @param element 相机元素配置
     */
    public static void setCameraFromElement(RPGPlayer rpgPlayer, CameraElement element) {
        sendPacketAsync(rpgPlayer, MessageID.Server.CAMERA_ELEMENT, DecodeType.NORMAL, new SPackCameraElement(element));
    }

    /**
     * 发送控制器数据
     *
     * @param rpgPlayer 目标玩家 目标玩家
     */
    public static void sendController(RPGPlayer rpgPlayer) {
        sendPacketSync(rpgPlayer, MessageID.Server.CONTROLLER_DATA, DecodeType.NORMAL, new SPackController());
    }

    /**
     * 隐藏/显示名字
     *
     * @param rpgPlayer 目标玩家
     * @param target 目标实体 UUID
     * @param hide   true 隐藏名字，false 显示名字
     */
    public static void sendHideName(RPGPlayer rpgPlayer, UUID target, boolean hide) {
        sendPacketSync(rpgPlayer, MessageID.Server.ENTITY_HIDE_NAME, DecodeType.NORMAL, new SPackHideName(target, hide));
    }

    /**
     * 发送一个ui
     *
     * @param rpgPlayer 目标玩家
     * @param ui UI配置对象
     */
    public static void sendUI(RPGPlayer rpgPlayer, UI ui) {
        sendPacketSync(rpgPlayer, MessageID.Server.SCREEN, DecodeType.NORMAL, new SPackScreen(ui));
    }

    /**
     * 设置视角锁定
     * @param rpgPlayer 目标玩家
     * @param lockMode 锁定模式
     */
    public static void setViewLock(RPGPlayer rpgPlayer, int lockMode) {
        sendPacketSync(rpgPlayer, MessageID.Server.CAMERA_LOCK_MODE, DecodeType.NORMAL, new SPackLockView(lockMode));
    }

    /**
     * 设置第三人称视角
     *
     * @param rpgPlayer 目标玩家
     * @param thirdPerson true 第三人称，false 第一人称
     */
    public static void setThirdPerson(RPGPlayer rpgPlayer, boolean thirdPerson) {
        sendPacketSync(rpgPlayer, MessageID.Server.CAMERA_THIRD_PERSON, DecodeType.NORMAL, new SPackThirdPerson(thirdPerson));
    }

    /**
     * 发送玩家视角偏航角
     *
     * @param rpgPlayer 目标玩家 目标玩家
     * @param yaw 偏航角
     */
    public static void sendPlayerLook(RPGPlayer rpgPlayer, float yaw) {
        sendPacketSync(rpgPlayer, MessageID.Server.PLAYER_LOOK, DecodeType.NORMAL, new SPackPlayerLook(yaw));
    }

    /**
     * 设置实体模型
     *
     * @param rpgPlayer 目标玩家
     * @param entity  目标实体 UUID
     * @param modelID 模型 ID
     * @param scale   缩放比例
     * @param reset   true 表示重置模型到默认状态
     */
    public static void setEntityModel(RPGPlayer rpgPlayer, UUID entity, String modelID, double scale, boolean reset) {
        sendPacketSync(rpgPlayer, MessageID.Server.ENTITY_MODEL, DecodeType.NORMAL, new SPackEntityModel(entity, modelID, scale, reset));
    }

    /**
     * 设置实体模型
     *
     * @param rpgPlayer  目标玩家
     * @param entity  目标实体 UUID
     * @param modelID 模型 ID
     * @param scale   缩放比例
     */
    public static void setEntityModel(RPGPlayer rpgPlayer, UUID entity, String modelID, double scale) {
        setEntityModel(rpgPlayer, entity, modelID, scale, false);
    }

    /**
     * 设置实体大小
     *
     * @param rpgPlayer 目标玩家
     * @param entity 目标实体 UUID
     * @param width  宽度
     * @param height 高度
     */
    public static void sendEntitySize(RPGPlayer rpgPlayer, UUID entity, double width, double height) {
        sendPacketSync(rpgPlayer, MessageID.Server.ENTITY_SIZE, DecodeType.NORMAL, new SPackEntitySize(entity, width, height));
    }

    /**
     * 设置实体动作
     *
     * @param rpgPlayer 目标玩家
     * @param entity         目标实体 UUID
     * @param animationName  动画名称
     * @param speed          动画速度
     * @param transitionTime 过渡时间（毫秒）
     * @param time           动画时长（毫秒）
     */
    public static void sendEntityAnimation(RPGPlayer rpgPlayer, UUID entity, String animationName, double speed, int transitionTime, long time) {
        sendPacketSync(rpgPlayer, MessageID.Server.ENTITY_ANIMATION, DecodeType.NORMAL, new SPackAnimation(entity, animationName, speed, transitionTime, time, false));
    }

    /**
     * 设置实体的默认动作
     *
     * @param rpgPlayer 目标玩家
     * @param entity         目标实体 UUID
     * @param animationName  动画名称
     * @param toName         目标状态名称
     */
    public static void sendEntityDefaultAnimationState(RPGPlayer rpgPlayer, UUID entity, String animationName, String toName) {
        sendPacketSync(rpgPlayer, MessageID.Server.ENTITY_ANIMATION_DEFAULT_STATE, DecodeType.NORMAL, new SPackEntityDefaultState(entity, animationName, toName));
    }

    /**
     * 隐藏实体谷歌
     *
     * @param rpgPlayer 目标玩家
     * @param entity   目标实体 UUID
     * @param boneName 骨骼名称
     * @param hide     true 隐藏，false 显示
     */
    public static void sendEntityHideBone(RPGPlayer rpgPlayer, UUID entity, String boneName, boolean hide) {
        sendPacketSync(rpgPlayer, MessageID.Server.ENTITY_HIDE_BONE, DecodeType.NORMAL, new SPackHideBone(entity, boneName, hide));
    }

    /**
     * 发送模型特效（在世界中显示模型特效）
     *
     * @param rpgPlayer 目标玩家
     * @param modelID        模型 ID
     * @param scale          缩放比例
     * @param keepTime       保持时间（毫秒）
     * @param glow           是否发光
     * @param effectPosition 特效位置（坐标及朝向）
     */
    public static void sendModelEffect(RPGPlayer rpgPlayer, String modelID, float scale, int keepTime, boolean glow, EffectPosition effectPosition) {
        sendPacketSync(rpgPlayer, MessageID.Server.MODEL_EFFECT, DecodeType.NORMAL, new SPackModelEffect(modelID, scale, keepTime, glow, effectPosition));
    }

    /**
     * 发送锤地特效
     *
     * @param rpgPlayer 目标玩家
     * @param x      X 坐标
     * @param y      Y 坐标
     * @param z      Z 坐标
     * @param radius 裂纹半径
     * @param depth  裂纹深度
     * @param in     裂纹出现持续时间（毫秒）
     * @param keep   保持时间（毫秒）
     * @param out    消失时间（毫秒）
     * @param mode   模式
     */
    public static void sendHammerCrack(RPGPlayer rpgPlayer, int x, int y, int z, float radius, float depth, int in, int keep, int out, int mode) {
        sendPacketSync(rpgPlayer, MessageID.Server.HAMMER_CRACK, DecodeType.NORMAL, new SPackHammerCrackEffect(x, y, z, radius, depth, in, keep, out, mode));
    }

    /**
     * 发送方块动画
     *
     * @param rpgPlayer 目标玩家
     * @param x              X 坐标
     * @param y              Y 坐标
     * @param z              Z 坐标
     * @param animation      动画名称
     * @param speed          动画速度
     * @param transitionTime 过渡时间（毫秒）
     * @param keepTime       保持时间（毫秒）
     */
    public static void sendBlockAnimation(RPGPlayer rpgPlayer, int x, int y, int z, String animation, double speed, int transitionTime, long keepTime) {
        sendPacketSync(rpgPlayer, MessageID.Server.BLOCK_ANIMATION, DecodeType.NORMAL, new SPackBlockAnimation(x, y, z, animation, speed, transitionTime, keepTime));
    }

    /**
     * 发送添加额外模型
     *
     * @param rpgPlayer 目标玩家
     * @param target  目标实体 UUID
     * @param locator 骨骼定位点
     * @param modelID 模型 ID
     */
    public static void sendAddExtraModel(RPGPlayer rpgPlayer, UUID target, String locator, String modelID) {
        sendPacketSync(rpgPlayer, MessageID.Server.EXTRA_MODEL, DecodeType.NORMAL, new SPackExtraModel(target, locator, false, modelID));
    }

    /**
     * 移除额外模型
     *
     * @param rpgPlayer 目标玩家
     * @param target  目标实体 UUID
     * @param locator 骨骼定位点
     */
    public static void sendRemoveExtraModel(RPGPlayer rpgPlayer, UUID target, String locator) {
        sendPacketSync(rpgPlayer, MessageID.Server.EXTRA_MODEL, DecodeType.NORMAL, new SPackExtraModel(target, locator, true, ""));
    }

    /**
     * 清理全部额外模型
     *
     * @param rpgPlayer 目标玩家
     * @param target 目标实体 UUID
     */
    public static void sendClearExtraModel(RPGPlayer rpgPlayer, UUID target) {
        sendPacketSync(rpgPlayer, MessageID.Server.EXTRA_MODEL, DecodeType.NORMAL, new SPackExtraModel(target, "", true, "clear_all"));
    }

    /**
     * 发送卡片消息
     *
     * @param rpgPlayer 目标玩家
     * @param cardID   卡片 ID
     * @param cardData 卡片数据（键值对）
     */
    public static void sendCardMessage(RPGPlayer rpgPlayer, String cardID, Map<String, String> cardData) {
        sendPacketSync(rpgPlayer, MessageID.Server.CARD_MESSAGE, DecodeType.NORMAL, new SPackCardMessage(cardID, cardData));
    }

    /**
     * 发送方块模型
     *
     * @param rpgPlayer 目标玩家
     * @param x       X 坐标
     * @param y       Y 坐标
     * @param z       Z 坐标
     * @param modelID 模型 ID
     */
    public static void sendBlockModel(RPGPlayer rpgPlayer, int x, int y, int z, String modelID) {
        sendPacketSync(rpgPlayer, MessageID.Server.BLOCK_MODEL, DecodeType.NORMAL, new SPackBlockModel(x, y, z, modelID));
    }

    /**
     * 是否开启槽位debug
     *
     * @param rpgPlayer 目标玩家
     * @param enable true 启用调试，false 禁用
     */
    public static void sendSlotDebug(RPGPlayer rpgPlayer, boolean enable) {
        sendPacketAsync(rpgPlayer, MessageID.Server.SLOT_DEBUG, DecodeType.NORMAL, new SPackSlotDebug(enable));
    }

    /**
     * 发送世界贴图
     *
     * @param rpgPlayer 目标玩家
     * @param id             纹理 ID
     * @param builder        纹理构建器
     * @param effectPosition 特效位置
     */
    public static void sendWorldTexture(RPGPlayer rpgPlayer, String id, WorldTextureBuilder builder, EffectPosition effectPosition) {
        sendPacketAsync(rpgPlayer, MessageID.Server.WORLD_TEXTURE, DecodeType.NORMAL, new SPackWorldTexture(id, builder, effectPosition));
    }

    /**
     * 发送移除世界贴图
     *
     * @param rpgPlayer 目标玩家
     * @param id  纹理 ID
     */
    public static void sendWorldTextureRemove(RPGPlayer rpgPlayer, String id) {
        sendPacketAsync(rpgPlayer, MessageID.Server.WORLD_TEXTURE_REMOVE, DecodeType.NORMAL, new SPackRemoveWorldTexture(id));
    }

    /**
     * 发送基岩版粒子数据包
     *
     * @param rpgPlayer 目标玩家 目标玩家
     * @param particleID 粒子ID
     * @param effectPosition 特效位置
     */
    public static void sendBedrockParticle(RPGPlayer rpgPlayer, String particleID, EffectPosition effectPosition) {
        sendPacketAsync(rpgPlayer, MessageID.Server.BEDROCK_PARTICLES, DecodeType.NORMAL, new SPackBedrockParticle(particleID, effectPosition));
    }

    /**
     * 发送第一人称动画数据包（按时间）
     *
     * @param rpgPlayer 目标玩家 目标玩家
     * @param animation 动画名称
     * @param keepTime 持续时间
     * @param speed 速度
     */
    public static void sendPlayerFirstPersonAnimationByTime(RPGPlayer rpgPlayer, String animation, int keepTime, double speed) {
        sendPacketAsync(rpgPlayer, MessageID.Server.FIRST_PERSON_ANIMATION, DecodeType.NORMAL, new SPackFirstPersonAnimation(animation, keepTime, speed, false));
    }

    /**
     * 发送第一人称动画数据包（按次数）
     *
     * @param rpgPlayer 目标玩家 目标玩家
     * @param animation 动画名称
     * @param count 次数
     * @param speed 速度
     */
    public static void sendPlayerFirstPersonAnimationByCount(RPGPlayer rpgPlayer, String animation, int count, double speed) {
        sendPacketAsync(rpgPlayer, MessageID.Server.FIRST_PERSON_ANIMATION, DecodeType.NORMAL, new SPackFirstPersonAnimation(animation, count, speed, true));
    }

    /**
     * 发送文件列表数据包
     *
     * @param rpgPlayer 目标玩家 目标玩家
     * @param files 文件映射表
     */
    public final void sendFiles(RPGPlayer rpgPlayer, Map<String, String> files) {
        MSLogger.warn("sendFiles 方法暂未实现");
//        if(files.isEmpty()) return;
//        sendPacketAsync(rpgPlayer, MessageID.Server.FILE_LIST, DecodeType.NORMAL, new SPackFilesUpdate(files));
    }

    /**
     * 隐藏/显示实体碰撞箱
     *
     * @param rpgPlayer 目标玩家
     * @param entity 目标实体 UUID
     * @param hide   true 隐藏，false 显示
     */
    public static void setEntityHitBoxHide(RPGPlayer rpgPlayer, UUID entity, boolean hide) {
        sendPacketSync(rpgPlayer, MessageID.Server.HIDE_HIT_BOX, DecodeType.NORMAL, new SPackHideHitBox(entity, hide));
    }

    /**
     * 设置模型效果
     *
     * @param rpgPlayer 目标玩家
     * @param modelID        模型 ID
     * @param identifier     特效唯一标识（用于后续移除）
     * @param animation      动画名称
     * @param speed          动画速度
     * @param scale          缩放
     * @param keepTime       保持时间（毫秒）
     * @param glow           是否发光
     * @param effectPosition 特效位置
     */
    public static void sendModelEffect(RPGPlayer rpgPlayer, String modelID, String identifier, String animation, double speed, float scale, int keepTime, boolean glow, EffectPosition effectPosition) {
        sendPacketSync(rpgPlayer, MessageID.Server.NAMED_MODEL_EFFECT, DecodeType.NORMAL, new SPackNamedModelEffect(identifier, modelID, animation, speed, scale, keepTime, glow, effectPosition));
    }

    /**
     * 移除模型效果
     *
     * @param rpgPlayer 目标玩家
     * @param identifier 特效唯一标识（与发送时一致）
     */
    public static void sendRemoveModelEffect(RPGPlayer rpgPlayer, String identifier) {
        sendPacketSync(rpgPlayer, MessageID.Server.REMOVE_NAMED_EFFECT, DecodeType.NORMAL, new SPackNamedModelEffectRemove(identifier));
    }

    /**
     * 发送视角抖动
     *
     * @param rpgPlayer 目标玩家
     * @param duration  震动持续时间（毫秒）
     * @param amplitude 震动幅度
     */
    public static void sendShake(RPGPlayer rpgPlayer, int duration, int amplitude) {
        sendPacketAsync(rpgPlayer, MessageID.Server.CAMERA_SHAKE, DecodeType.NORMAL, new SPackShake(duration, amplitude));
    }

    /**
     * 设置是否允许使用（如禁止交互）
     *
     * @param rpgPlayer 目标玩家
     * @param enable true 允许使用，false 禁止
     */
    public static void setUse(RPGPlayer rpgPlayer, boolean enable) {
        sendPacketSync(rpgPlayer, MessageID.Server.SET_USE, DecodeType.NORMAL, new SPackSetUse(enable));
    }

    /**
     * 同步发送数据包（确保在主线程执行）
     *
     * @param rpgPlayer     目标玩家
     * @param messageID  消息 ID 枚举
     * @param decodeType 编码类型（AES 或 NORMAL）
     * @param packet     服务端数据包对象
     */
    public static void sendPacketSync(RPGPlayer rpgPlayer, MessageID messageID, DecodeType decodeType, ServerPacket packet) {
        buildAndSend(rpgPlayer, messageID, decodeType, packet);
    }

    /**
     * 异步发送数据包
     *
     * @param rpgPlayer     目标玩家
     * @param messageID  消息 ID 枚举
     * @param decodeType 编码类型（AES 或 NORMAL）
     * @param packet     服务端数据包对象
     */
    public static void sendPacketAsync(RPGPlayer rpgPlayer, MessageID messageID, DecodeType decodeType, ServerPacket packet) {
        SchedulerManager.submitAsync(()->{
            buildAndSend(rpgPlayer, messageID, decodeType, packet);
        });
    }

    /**
     * 构建并发送数据包
     *
     * @param rpgPlayer     目标玩家
     * @param messageID  消息 ID
     * @param decodeType 编码类型
     * @param packet     数据包对象
     */
    private static void buildAndSend(RPGPlayer rpgPlayer, MessageID messageID, DecodeType decodeType, ServerPacket packet) {
        List<BaseMessage> messages = createMessage(message -> {
            message.setType(decodeType.getId());
            message.setCode(messageID.getId());
            message.setId(getNextID());

            if(decodeType == DecodeType.AES){
                ArcartXPlayer axPlayer = rpgPlayer.getArcartXEntity();
                if(axPlayer != null && axPlayer.getEncryptor() != null){
                    AESEncryptor encryptor = axPlayer.getEncryptor();
                    String json = JsonUtils.toJson(packet);
                    String encrypted = encryptor.encode(json);
                    message.setMessage(encrypted);
                }
            }else{
                String json = JsonUtils.toJson(packet);
                String base64 = Base64Encryptor.base64Encrypt(json);
                message.setMessage(base64);
            }
        });

        for(BaseMessage msg : messages){
            String json = JsonUtils.toJson(msg);
            byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
            byte[] compressed = ByteArrayUtils.compressIfNeeded(bytes);
            ByteBuf buf = Unpooled.buffer(compressed.length + 1);
            buf.writeByte(32); //压缩标志
            buf.writeBytes(compressed);
            rpgPlayer.sendPluginMessage(CHANNEL_NAME, buf.array());
            buf.release();
        }
    }


    /**
     * 生成消息列表（自动分片）
     *
     * @param writer 消息写入器
     * @return BaseMessage 列表
     */
    private static List<BaseMessage> createMessage(IPacketWriter writer) {
        BaseMessage message = new BaseMessage();
        writer.write(message);
        List<BaseMessage> result = new ArrayList<>();
        String content = message.getMessage();
        if (content.length() > 30000) {
            int size = content.length() / 30000 + (content.length() % 30000 > 0 ? 1 : 0);
            for (int part = 0; part < size; part++) {
                BaseMessage mul = getBaseMessage(message, part, size);
                result.add(mul);
            }
        } else {
            result.add(message);
        }
        return result;
    }

    /**
     * 获取分片后的消息
     *
     * @param original 原始消息
     * @param part     当前分片索引（从 0 开始）
     * @param size     总分片数
     * @return 分片后的 BaseMessage
     */
    private static BaseMessage getBaseMessage(BaseMessage original, int part, int size) {
        BaseMessage mul = new BaseMessage();
        mul.setType(original.getType());
        mul.setId(original.getId());
        mul.setCode(original.getCode());
        String content = original.getMessage();
        String cut;
        if (part + 1 == size) {
            cut = content.substring(30000 * part);
        } else {
            cut = content.substring(30000 * part, 30000 * (part + 1));
        }
        mul.setMessage(cut);
        mul.setPart(part);
        mul.setSize(size);
        return mul;
    }

    /**
     * 获取下一个消息 ID（自增）
     *
     * @return 下一个 ID
     */
    private static int getNextID() {
        return idCounter.getAndIncrement();
    }


    /**
     * 内部函数式接口，用于写入 BaseMessage
     */
    @FunctionalInterface
    private interface IPacketWriter {
        void write(BaseMessage message);
    }





}
