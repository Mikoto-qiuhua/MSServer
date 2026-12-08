package org.qiuhua.server.module.skill.skills;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.event.Event;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.buff.AbstractBuffEffect;
import org.qiuhua.server.base.meta.IMeta;
import org.qiuhua.server.module.monster.settings.TrainingDummySettings;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@ToString
public class SkillMetadata implements IMeta{


    /**
     * 是否是子技能
     */
    @Getter @Setter
    private boolean childSkill = false;

    /**
     * 技能的施法者
     */
    @Getter
    private final Entity caster;

    /**
     * 技能的触发者
     */
    @Getter
    private final Entity trigger;


    /**
     * 技能的释放原点
     */
    @Getter @Setter @Accessors(chain = true)
    private Pos originPos;

    /**
     * 技能的目标实体
     */
    @Getter @Setter @Accessors(chain = true)
    private List<Entity> targets = new ArrayList<>();

    /**
     * 技能的目标位置
     */
    @Getter @Setter @Accessors(chain = true)
    private List<Pos> poss = new ArrayList<>();

    /**
     * 技能的数据
     */
    @Getter @Setter @Accessors(chain = true)
    private ConcurrentHashMap<String, Object> meta = new ConcurrentHashMap<>();

    /**
     * 当技能由触发器激活时，会写入这个对象
     */
    @Getter @Setter @Accessors(chain = true)
    private Event event = null;

    /**
     * 当前机制运行的光环对象
     * 当技能由光环触发时会写入这个对象
     */
    @Getter @Setter @Accessors(chain = true)
    private AbstractBuffEffect aura = null;

    /**
     * 供占位符解析使用的变量视图。
     * <p>
     * 由光环触发时叠加整个光环对象到 "aura" 键，由触发器激活时叠加事件对象到 "event" 键，
     * 使技能内的 skill.var.aura-* / skill.var.damage-* 占位符可读取具体字段。预留污染扩展的
     * meta（meta 在技能组内共享引用，直接写入会波及兄弟技能或光环外技能），因此通过副本叠加；
     * 无光环且无事件时不复制，直接返回 meta 本身。光环与事件对象仅用于本次占位符解析，不会落库。
     * </p>
     *
     * @return 占位符解析用变量；无光环且无事件时返回 meta 引用
     */
    public Map<String, Object> getPlaceholderVariables() {
        if(aura == null && event == null){
            return meta;
        }
        Map<String, Object> overlaid = new HashMap<>(meta);
        if(aura != null){
            overlaid.put("aura", aura);
        }
        if(event != null){
            overlaid.put("event", event);
        }
        return overlaid;
    }


    /**
     * 技能组释放失败的原因，包括进入失败机制前拒绝执行的情况。
     */
    @Getter @Setter @Accessors(chain = true)
    private SkillFailureType failureType;


    /**
     * 创建技能元数据。
     *
     * @param caster 技能施法者
     * @param trigger 技能触发者
     */
    public SkillMetadata(Entity caster, Entity trigger){
        this.caster = caster;
        this.originPos = caster.getPosition();
        this.trigger = trigger;
    }


    public SkillMetadata(SkillMetadata other) {
        this.caster = other.caster;
        this.trigger = other.trigger;
        this.originPos = other.originPos;
        this.targets.addAll(other.targets);
        this.poss.addAll(other.poss);
        this.meta = other.meta;
        this.event = other.event;
        this.failureType = other.failureType;
        this.aura = other.aura;
        this.childSkill = true;
    }

}
