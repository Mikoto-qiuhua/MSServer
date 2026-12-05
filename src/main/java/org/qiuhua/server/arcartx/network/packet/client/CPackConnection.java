package org.qiuhua.server.arcartx.network.packet.client;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import lombok.Setter;
import org.qiuhua.server.arcartx.core.config.Setting;
import org.qiuhua.server.arcartx.core.entity.data.ArcartXPlayer;
import org.qiuhua.server.arcartx.core.playerhost.PlayerHostValidation;
import org.qiuhua.server.arcartx.network.encryptor.AESEncryptor;
import org.qiuhua.server.arcartx.network.encryptor.Base64Encryptor;
import org.qiuhua.server.arcartx.network.encryptor.DHEncryptor;
import org.qiuhua.server.arcartx.network.NetworkMessageSender;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

import javax.crypto.SecretKey;
import java.util.*;

public class CPackConnection implements ClientPacket {


    /**
     * 消息内容（Base64编码的公钥或其他数据）
     */
    @SerializedName("message")
    @Setter @Getter
    private String message;

    /**
     * 客户端上报的CRC64校验码列表（每个条目对应一个资源文件的CRC）
     */
    @SerializedName("code")
    @Setter @Getter
    private List<String> code = new ArrayList<>();

    /**
     * 客户端已拥有的资源文件及其CRC64值
     */
    @SerializedName(value="resource")
    @Setter @Getter
    private Map<String, String> resource = new HashMap<>();

    /**
     * 客户端上报的能力列表（自定义玩家宿主、render_roots 等）
     */
    @SerializedName(value="capabilities")
    @Setter @Getter
    private List<String> capabilities = new ArrayList<>();

    /**
     * 客户端 Minecraft 版本
     */
    @SerializedName(value="minecraftVersion")
    @Setter @Getter
    private String minecraftVersion;

    /**
     * 最大密钥长度
     */
    private static final int MAX_KEY_LENGTH = 8192;

    /**
     * code列表最大条目
     */
    private static final int MAX_CODE_ENTRIES = 100000;

    /**
     * resource最大条目
     */
    private static final int MAX_RESOURCE_ENTRIES = 100000;

    /**
     * Minecraft 版本格式，例如 1.21.11
     */
    private static final java.util.regex.Pattern MINECRAFT_RELEASE =
            java.util.regex.Pattern.compile("[0-9]{1,3}(\\.[0-9]{1,3}){1,2}");

    /**
     * 处理数据包的核心方法
     * 1. 获取玩家实体
     * 2. 验证消息长度和条目数限制
     * 3. 基于DH和Base64生成共享密钥
     * 4. 创建AES加密器并保存
     * 5. 解析客户端CRC列表
     * 6. 校验CRC是否匹配
     * 7. 触发资源更新或直接通知客户端资源就绪
     *
     * @param rpgPlayer 玩家对象
     */
    @Override
    public void handle(RPGPlayer rpgPlayer) {
        //获取玩家的ArcartXPlayer对象
        ArcartXPlayer arcartXPlayer = rpgPlayer.getArcartXEntity();

        // 验证消息长度
        String msg = this.message;
        if(msg == null || msg.isEmpty() || msg.length() > MAX_KEY_LENGTH){
            return;
        }

        //验证code和resource条目数
        if(this.code.size() > MAX_CODE_ENTRIES || this.resource.size() > MAX_RESOURCE_ENTRIES){
            return;
        }

        //解析并校验客户端能力列表，畸形握手包直接丢弃
        Set<String> supported = PlayerHostValidation.parseCapabilities(this.capabilities);
        if(supported == null){
            return;
        }

        //根据本地密钥和客户端消息生成共享密钥（DH密钥交换）
        SecretKey secretKey = createSecretKey(arcartXPlayer.getKey());

        //创建AES加密器并设置密钥
        AESEncryptor encryptor = new AESEncryptor();
        encryptor.setAesKey(secretKey);
        arcartXPlayer.setEncryptor(encryptor);

        //解析客户端上报的CRC64列表（使用AES解密）
        List<Long> clientCrcList = parseClientCrc64(encryptor);

        //校验CRC是否匹配
        if(!checkCrc64(rpgPlayer, clientCrcList)){
            return;
        }

        //保存客户端能力，供外观广播按观察者分流
        String version = this.minecraftVersion != null && MINECRAFT_RELEASE.matcher(this.minecraftVersion).matches()
                ? this.minecraftVersion : "";
        arcartXPlayer.setClientCapabilities(supported, version);

        //发送资源更新或通知资源已加载
        sendOrUpdate(rpgPlayer);
    }



    /**
     * 通过DH密钥交换生成共享密钥
     *
     * @param localKey 本地私钥（Base64编码）
     * @return 共享密钥
     */
    private SecretKey createSecretKey(String localKey) {
        byte[] clientPublic = Base64Encryptor.base64DecryptByte(this.message);
        byte[] localPrivate = Base64Encryptor.base64DecryptByte(localKey);
        return DHEncryptor.getSecretKey(clientPublic, localPrivate);
    }


    /**
     * 解析客户端上报的CRC64列表
     * 对code中的每个条目使用AES解密，并转换为Long
     *
     * @param encryptor AES加密器
     * @return CRC64数值列表
     */
    private List<Long> parseClientCrc64(AESEncryptor encryptor) {
        List<Long> result = new ArrayList<>();
        try{
            for(String encoded : this.code){
                String decoded = encryptor.decode(encoded);
                long crc = decoded != null ? Long.parseLong(decoded) : 0L;
                result.add(crc);
            }
        }catch(Exception e){
            //如果解析失败，返回包含单个0的列表
            return Collections.singletonList(0L);
        }
        return result;
    }

    /**
     * 校验客户端上报的CRC64是否与服务器一致
     *
     * @param rpgPlayer     玩家
     * @param clientCrc  客户端CRC列表
     * @return true表示校验通过，false表示失败
     */
    private boolean checkCrc64(RPGPlayer rpgPlayer, List<Long> clientCrc) {
        //如果未启用CRC64校验,直接通过
        if (!Setting.crc64_enable) {
            return true;
        }

        //获取服务器配置的CRC64列表
        List<Long> serverCrcList = Setting.crc64_list;
        boolean isAdmin = rpgPlayer.isAdmin();

        //检查大小是否匹配（允许部分匹配时忽略）
        boolean sizeMismatch;
        if(!Setting.crc64_allowPartial && clientCrc.size() != serverCrcList.size()){
            sizeMismatch = true;
        }else{
            sizeMismatch = clientCrc.size() > serverCrcList.size();
        }


        // 检查值是否匹配（按索引比较）
        boolean valueMismatch = false;
        int minSize = Math.min(clientCrc.size(), serverCrcList.size());
        for (int i = 0; i < minSize; i++) {
            long client = clientCrc.get(i);
            long server = serverCrcList.get(i);
            if (client != server) {
                valueMismatch = true;
                break;
            }
        }

        if(sizeMismatch || valueMismatch){
            return handleCrcMismatch(rpgPlayer, clientCrc, isAdmin);
        }
        return true;
    }


    /**
     * 处理CRC校验不匹配的情况
     * 如果是OP玩家，记录新的CRC并提示更新，否则踢出玩家
     *
     * @param rpgPlayer    玩家
     * @param clientCrc 客户端上报的CRC列表
     * @param isAdmin      是否为管理员
     * @return true表示校验通过（仅当管理员时），false表示校验失败
     */
    private boolean handleCrcMismatch(RPGPlayer rpgPlayer, List<Long> clientCrc, boolean isAdmin){
        if(isAdmin){
            //管理员玩家：更新服务器记录的CRC并发送提示
            ArcartXPlayer arcartXPlayer = rpgPlayer.getArcartXEntity();
            if(arcartXPlayer.getCrc64() != null) {
                //将客户端CRC添加到玩家的CRC列表中（原逻辑是addAll）
                arcartXPlayer.getCrc64().addAll(clientCrc);
            }
            rpgPlayer.sendMessage("您的拓展CRC64列表和服务器不匹配(§a注: DEBUG下可在后台复制进行同步)");
            //逐个打印客户端CRC值
            for(Long crc : clientCrc){
                MSLogger.debug(rpgPlayer,"§7 - §f" + crc);
            }
            return true; //管理员玩家允许通过
        }else {
            rpgPlayer.scheduler().buildTask(()->{
                rpgPlayer.kick("你的模组列表未通过效验");
            });
            return false;
        }
    }





    /**
     * 发送资源更新或通知资源已就绪
     * 1. 如果玩家已收到过资源，直接通知加载完成
     * 2. 否则，获取资源客户端并计算差异文件
     * 3. 若有差异，生成下载链接并发送给客户端
     *
     * @param rpgPlayer 玩家
     */
    private void sendOrUpdate(RPGPlayer rpgPlayer){
        ArcartXPlayer arcartXPlayer = rpgPlayer.getArcartXEntity();
        if(arcartXPlayer.isSentResource()){
            //已发送过资源，直接通知客户端重新加载
            NetworkMessageSender.sendResourceReload(rpgPlayer, true);
            return;
        }
        arcartXPlayer.setSentResource(true);
        //这里要实现通过远程下载服务器同步文件
        NetworkMessageSender.sendResourceReload(rpgPlayer, true);
    }


    /**
     * 是否异步执行
     * @return true表示异步执行
     */
    @Override
    public boolean isAsync() {
        return false;
    }

}
