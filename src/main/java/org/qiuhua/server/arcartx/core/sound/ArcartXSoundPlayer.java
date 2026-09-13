package org.qiuhua.server.arcartx.core.sound;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import org.qiuhua.server.arcartx.network.packet.NetworkMessageSender;
import org.qiuhua.server.module.player.RPGPlayer;

public class ArcartXSoundPlayer {

    /**
     * 为指定玩家播放音效
     *
     * @param instance 音效所在世界
     * @param rpgPlayer 目标玩家
     * @param pos 音效位置
     * @param resourcePath 音效资源路径
     * @param soundCategory 音效分类
     * @param distOrRoll 距离或衰减系数
     * @param pitch 音调
     * @param keepTime 持续时间
     */
    public static void playSoundForPlayer(Instance instance, RPGPlayer rpgPlayer, Pos pos, String resourcePath, String soundCategory, int distOrRoll, double pitch, int keepTime) {
        if(rpgPlayer.getInstance() == instance && rpgPlayer.getPosition().distanceSquared(pos) < distOrRoll * distOrRoll){
            NetworkMessageSender.sendPlaySound(rpgPlayer, resourcePath, pos.blockX(), pos.blockY(), pos.blockZ(), soundCategory, distOrRoll, pitch, keepTime);
        }
    }

    /**
     * 在世界中播放音效（所有附近玩家都能听到）
     *
     * @param instance 音效所在世界
     * @param pos 音效位置
     * @param resourcePath 音效资源路径
     * @param soundCategory 音效分类
     * @param distOrRoll 距离或衰减系数
     * @param pitch 音调
     * @param keepTime 持续时间
     */
    public static void playSoundOnWorld(Instance instance, Pos pos, String resourcePath, String soundCategory, int distOrRoll, double pitch, int keepTime){
        //获取指定范围内的所有实体
        instance.getNearbyEntities(pos, distOrRoll)
                .parallelStream()
                .forEach(entity -> {
                    //只对玩家播放音效
                    if(entity instanceof RPGPlayer rpgPlayer){
                        NetworkMessageSender.sendPlaySound(rpgPlayer, resourcePath, pos.blockX(), pos.blockY(), pos.blockZ(), soundCategory, distOrRoll, pitch, keepTime);
                    }
                });
    }


}
