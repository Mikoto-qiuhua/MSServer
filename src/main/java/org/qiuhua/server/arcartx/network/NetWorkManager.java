package org.qiuhua.server.arcartx.network;


import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import lombok.Getter;
import lombok.Setter;
import net.minestom.server.MinecraftServer;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.event.player.PlayerPluginMessageEvent;
import org.qiuhua.server.arcartx.core.entity.data.ArcartXPlayer;
import org.qiuhua.server.arcartx.network.encryptor.AESEncryptor;
import org.qiuhua.server.arcartx.network.encryptor.Base64Encryptor;
import org.qiuhua.server.arcartx.network.message.DecodeType;
import org.qiuhua.server.arcartx.network.message.MessageID;
import org.qiuhua.server.arcartx.network.packet.client.*;
import org.qiuhua.server.arcartx.util.ByteArrayUtils;
import org.qiuhua.server.arcartx.util.JsonUtils;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class NetWorkManager {


    /**
     * 插件消息通道名称
     */
    public static final String CHANNEL = "arcartx:main";


    /**
     * 压缩标志（数据包第一个字节为32表示后续数据被压缩）
     */
    public static final int COMPRESSED_FLAG = 32;

    /**
     * 最大分片数量
     */
    private static final int MAX_FRAGMENT_COUNT = 1024;

    /**
     * 单个部分消息的最大长度（4MB）
     */
    private static final int MAX_PART_MESSAGE_LENGTH = 0x400000;

    /**
     * 部分消息缓存的最大条目数
     */
    private static final int MAX_PART_ENTRIES = 512;

    /**
     * 部分消息的过期时间（30秒）
     */
    private static final long PART_MESSAGE_EXPIRE_MS = 30000L;


    /**
     * 消息ID到客户端数据包类的映射
     */
    private final HashMap<Integer, Class<? extends ClientPacket>> packets = new HashMap<>();

    /**
     * 存储未完成分片消息的缓存（key: UUID + 消息ID, value: 部分消息对象）
     */
    private final Map<String, PartialMessage> partMessage = new ConcurrentHashMap<>();


    /**
     * 构造函数
     * 注册插件消息通道，注册所有客户端数据包类型。
     */
    public NetWorkManager(){
        //注册所有客户端数据包类型
        this.registerPacket(MessageID.Client.CONNECTION, CPackConnection.class);
        this.registerPacket(MessageID.Client.KEY_GROUP_PRESS, CPackKeyGroupPress.class);
        this.registerPacket(MessageID.Client.SIMPLE_KEY_PRESS, CPackSimpleKeyPress.class);
        this.registerPacket(MessageID.Client.CUSTOM, CPackCustomPacket.class);
        this.registerPacket(MessageID.Client.SCREEN_DO, CPackDoWithScreen.class);
        this.registerPacket(MessageID.Client.ENTITY_JOIN, CPackEntityJoin.class);
        this.registerPacket(MessageID.Client.PAPI, CPackRequestPlaceholder.class);
        this.registerPacket(MessageID.Client.INITIALIZE, CPackInitialized.class);
        this.registerPacket(MessageID.Client.CLICK_SLOT, CPackClickSlot.class);
        this.registerPacket(MessageID.Client.GET_SLOT, CPackRequestSlot.class);
        this.registerPacket(MessageID.Client.SIZE_DATE, CPackSizeUpdate.class);
        this.registerPacket(MessageID.Client.BONE_HIT, CPackHitBone.class);
        this.registerPacket(MessageID.Client.KEY_PRESS, CPackClientKey.class);
        this.registerPacket(MessageID.Client.DONE, CPackResourceLoaded.class);
        this.registerPacket(MessageID.Client.BLOCK_MODEL, CPackEntityBlockJoin.class);
        this.registerPacket(MessageID.Client.MOUSE_CLICK, CPacketMouseClick.class);
        this.registerPacket(MessageID.Client.UI_DATA, CPackUIData.class);
        this.registerPacket(MessageID.Client.MOVE_BREAK, CPackMoveBreak.class);
        this.registerPacket(MessageID.Client.CONTAINER_CLICK, CPackContainerClick.class);

        //注册插件消息监听器
        MinecraftServer.getGlobalEventHandler().addListener(PlayerPluginMessageEvent.class, this::onPlayerPluginMessageEvent);
        //注册玩家退出 清理消息缓存
        MinecraftServer.getGlobalEventHandler().addListener(PlayerDisconnectEvent.class, event -> {
            clearPartMessages(event.getPlayer().getUuid().toString());
        });
    }



    /**
     * 注册一个消息ID与对应数据包类的映射。
     *
     * @param enumMessage 消息ID枚举
     * @param packetBase  对应的ClientPacket子类
     */
    private void registerPacket(MessageID enumMessage, Class<? extends ClientPacket> packetBase) {
        packets.put(enumMessage.getId(), packetBase);
    }

    /**
     * 清除指定玩家的所有部分消息缓存（用于玩家退出等场景）。
     *
     * @param playerUUID 玩家UUID字符串
     */
    public void clearPartMessages(String playerUUID) {
        //移除所有以该UUID开头的键
        partMessage.keySet().removeIf(key -> key.startsWith(playerUUID));
    }

    /**
     * 清理过期的部分消息（超过30秒未更新的将被移除）。
     */
    private void purgeExpiredParts() {
        long now = System.currentTimeMillis();
        partMessage.entrySet().removeIf(entry -> now - entry.getValue().getLastUpdate() > PART_MESSAGE_EXPIRE_MS);
    }



    /**
     * 注册插件消息监听器
     */
    private void onPlayerPluginMessageEvent(PlayerPluginMessageEvent event) {

        //检查通道是否匹配（忽略大小写）
        if(!event.getIdentifier().equalsIgnoreCase(CHANNEL)) {
            return;
        }

        RPGPlayer rpgPlayer = (RPGPlayer) event.getPlayer();
        byte[] bytes = event.getMessage();

        //包装字节数据为ByteBuf
        ByteBuf buf = Unpooled.wrappedBuffer(bytes);
        String jsonSrc = "";

        try{
            //检查第一个字节是否为压缩标志
            if(buf.readByte() == COMPRESSED_FLAG){
                //读取剩余数据并解压
                byte[] compressedData = readBytes(buf);
                byte[] decompressed = ByteArrayUtils.decompress(compressedData);
                ByteBuf newBuf = Unpooled.wrappedBuffer(decompressed);
                jsonSrc = newBuf.toString(StandardCharsets.UTF_8);
                newBuf.release();
            }
        }catch(Exception e) {
            //解压或读取失败则忽略
            return;
        }finally{
            buf.release();
        }

        if(jsonSrc.isEmpty()){
            return;
        }

        //将JSON反序列化为BaseMessage
        BaseMessage message = JsonUtils.fromJson(jsonSrc, BaseMessage.class);
        int id = message.getId();           //消息唯一ID
        int level = message.getType();      //加密类型（AES或Base64）
        int code = message.getCode();       //数据包类型代码
        String msg = message.getMessage();  //消息内容（字符串）
        int part = message.getPart();       //当前分片索引
        int size = message.getSize();       //总分片数

        //校验分片参数合法性
        if(size > MAX_FRAGMENT_COUNT || part < 0 || part >= size){
            return;
        }

        //构造该消息在缓存中的键：玩家UUID + 消息ID
        String partKey = rpgPlayer.getUuid().toString() + id;

        //如果还有后续分片（即不是最后一个分片）
        if(size - part != 1){
            //先清理过期条目
            purgeExpiredParts();
            //如果缓存已满且该键不存在，则丢弃
            if(partMessage.size() >= MAX_PART_ENTRIES && !partMessage.containsKey(partKey)){
                return;
            }

            //获取或创建部分消息对象
            PartialMessage partial = partMessage.get(partKey);
            if(partial == null){
                partial = new PartialMessage();
                partMessage.put(partKey, partial);
            }

            //检查长度是否超限
            String piece = msg; //消息内容应均为字符串
            if (partial.getBuilder().length() + (piece != null ? piece.length() : 0) > MAX_PART_MESSAGE_LENGTH) {
                partMessage.remove(partKey);
                return;
            }
            //追加当前分片
            partial.getBuilder().append(piece);
            partial.setLastUpdate(System.currentTimeMillis());
            return;
        }

        //如果总大小 > 1，表示有多个分片，需要合并
        if(size > 1){
            PartialMessage partial = partMessage.remove(partKey);
            if (partial != null) {
                String prev = partial.getBuilder().toString();
                msg = prev + msg; // 合并所有分片
            }
        }

        //处理解密
        try{
            String decodedMsg = null;
            if(level == DecodeType.AES.getId()){
                //AES解密
                ArcartXPlayer axPlayer = rpgPlayer.getArcartXEntity();
                if(axPlayer != null && axPlayer.getEncryptor() != null){
                    AESEncryptor encryptor = axPlayer.getEncryptor();
                    decodedMsg = encryptor.decode(msg);
                }
                //如果解密失败，decodedMsg保持null，后续将忽略
            }else{
                //Base64解码
                decodedMsg = Base64Encryptor.base64Decrypt(msg);
            }

            if(decodedMsg == null){
                return;
            }

            //根据code获取对应的数据包类
            Class<? extends ClientPacket> clazz = packets.get(code);
            if(clazz == null){
                MSLogger.warn("未注册的消息类型: {}", code);
                return; //未知数据包类型
            }

            //反序列化为数据包对象并执行
            ClientPacket packet = JsonUtils.fromJson(decodedMsg, clazz);
            if (packet != null) {
                packet.run(rpgPlayer);
            }
        } catch (Exception e) {
            //发送异常信息
            MSLogger.error("处理数据包时发生异常", e);
        }

    }


    /**
     * 从ByteBuf中读取所有可读字节并返回新数组。
     *
     * @param buf ByteBuf对象
     * @return 字节数组
     */
    private byte[] readBytes(ByteBuf buf) {
        byte[] bytes = new byte[buf.readableBytes()];
        int readerIndex = buf.readerIndex();
        buf.getBytes(readerIndex, bytes);
        return bytes;
    }

    /**
     * 内部类：表示一个未完成的分片消息，包含StringBuilder和最后更新时间。
     */
    @Getter
    private static final class PartialMessage {
        private final StringBuilder builder = new StringBuilder();
        @Setter
        private long lastUpdate = System.currentTimeMillis();
    }



}
