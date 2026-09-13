package org.qiuhua.server.module.skill.mechanics;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.kyori.adventure.sound.Sound;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.instance.Instance;
import net.minestom.server.network.packet.server.play.SoundEffectPacket;
import net.minestom.server.sound.SoundEvent;
import org.qiuhua.server.arcartx.network.packet.NetworkMessageSender;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.AbstractSkillMechanic;
import org.qiuhua.server.base.skill.ITargetedEntitySkill;
import org.qiuhua.server.base.skill.ITargetedPosSkill;
import org.qiuhua.server.base.skill.selector.ISelector;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.placeholder.PlaceholderInt;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.placeholder.PlaceholderString;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.skill.config.SkillConfig;
import org.qiuhua.server.module.skill.skills.SkillExecution;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 在实体或坐标目标位置播放原版或 ArcartX 音效的技能机制。
 */
public class SoundMechanic extends AbstractSkillMechanic<ISelector> implements ITargetedEntitySkill, ITargetedPosSkill {

    /**
     * 音效名称；以 ax: 开头时使用 ArcartX 客户端音效，否则使用原版声音事件 ID。
     */
    @ConfigField(value = "sound", defaultValue = "")
    @Getter @Setter @Accessors(chain = true)
    private String sound = "";

    /**
     * 音效类别；原版音效使用 Minestom Sound.Source，ArcartX 音效将原样发送给客户端。
     */
    @ConfigField(value = "soundCategory", defaultValue = "master")
    @Getter @Setter @Accessors(chain = true)
    private String soundCategory = "master";

    /**
     * 音效可被听见的最大距离，单位为方块，支持占位符。
     */
    @ConfigField(value = "volume", defaultValue = "32")
    @Getter @Setter @Accessors(chain = true)
    private double volume = 32;

    /**
     * 音效音高，取值范围为 0.01 到 2，支持占位符。
     */
    @ConfigField(value = "pitch", defaultValue = "1")
    @Getter @Setter @Accessors(chain = true)
    private double pitch = 1;

    /**
     * ArcartX 音效的客户端保持时间，单位为毫秒，支持占位符。
     */
    @ConfigField(value = "keep", defaultValue = "2000")
    @Getter @Setter @Accessors(chain = true)
    private int keepTime = 2000;



    /**
     * 在实体当前位置播放音效。
     *
     * @param execution 当前技能执行实例
     * @param entity 音效位置所属实体
     */
    @Override
    public void castAtEntity(SkillExecution execution, Entity entity) {
        play(execution, entity, entity.getInstance(), entity.getPosition());
    }

    /**
     * 在指定坐标播放音效。
     *
     * @param execution 当前技能执行实例
     * @param position 音效播放坐标
     */
    @Override
    public void castAtLocation(SkillExecution execution, Pos position) {
        play(execution, null, execution.getMetadata().getCaster().getInstance(), position);
    }

    /**
     * 音效机制不持有需要取消的资源。
     *
     * @param execution 被取消的技能执行实例
     */
    @Override
    public void onCancelled(SkillExecution execution) {
    }

    private void play(SkillExecution execution, Entity target, Instance instance, Pos position) {
        if(instance == null || position == null) return;

        if(sound.isEmpty()) {
            MSLogger.warn("音效机制缺少 sound 参数");
            return;
        }
        double volumeValue = Math.max(0.0, volume);
        if(volumeValue <= 0.0) return;
        double pitchValue = Math.clamp(pitch, 0.01, 2.0);
        int keepTimeValue = Math.max(0, keepTime);

        if(sound.regionMatches(true, 0, "ax:", 0, 3)) {
            playArcartXSound(instance, position, sound.substring(3), soundCategory, volumeValue, pitchValue, keepTimeValue);
            return;
        }
        playVanillaSound(instance, position, sound, soundCategory, volumeValue, pitchValue);
    }

    private void playArcartXSound(Instance instance, Pos position, String soundPath, String soundCategory, double volume, double pitch, int keepTime) {
        if(soundPath.isEmpty()) {
            MSLogger.warn("ArcartX 音效路径不能为空");
            return;
        }
        int hearingDistance = toHearingDistance(volume);
        instance.getNearbyEntities(position, hearingDistance).stream()
                .filter(entity -> entity instanceof RPGPlayer && !entity.isRemoved())
                .map(entity -> (RPGPlayer) entity)
                .forEach(player -> NetworkMessageSender.sendPlaySound(player, soundPath, position.blockX(), position.blockY(), position.blockZ(), soundCategory, hearingDistance, pitch, keepTime));
    }

    private void playVanillaSound(Instance instance, Pos position, String soundKey, String category, double volume, double pitch) {
        SoundEvent soundEvent = SoundEvent.fromKey(soundKey);
        if(soundEvent == null) {
            MSLogger.warn("无法识别的原版音效: {}", soundKey);
            return;
        }
        Sound.Source source = resolveSoundSource(category.toUpperCase());
        if(source == null) return;
        SoundEffectPacket packet = new SoundEffectPacket(soundEvent, source, position, 1.0F, (float) pitch, ThreadLocalRandom.current().nextLong());
        int hearingDistance = toHearingDistance(volume);
        instance.getNearbyEntities(position, hearingDistance).stream()
                .filter(entity -> entity instanceof RPGPlayer && !entity.isRemoved())
                .forEach(entity -> ((RPGPlayer) entity).sendPacket(packet));
    }

    private Sound.Source resolveSoundSource(String category) {
        try {
            return Sound.Source.valueOf(category);
        } catch(IllegalArgumentException exception) {
            MSLogger.warn("无法识别的原版音效类别: {}", category);
            return null;
        }
    }

    private int toHearingDistance(double volume) {
        return (int) Math.min(Integer.MAX_VALUE, Math.ceil(volume));
    }
}
