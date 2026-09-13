package org.qiuhua.server.module.skill.mechanics;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.instance.Instance;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.AbstractSkillMechanic;
import org.qiuhua.server.base.skill.ITargetedEntitySkill;
import org.qiuhua.server.base.skill.ITargetedPosSkill;
import org.qiuhua.server.base.skill.selector.ISelector;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.skill.config.SkillConfig;
import org.qiuhua.server.module.skill.skills.SkillExecution;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

public class TeleportMechanic extends AbstractSkillMechanic<ISelector> implements ITargetedEntitySkill, ITargetedPosSkill {



    /**
     * 传送目的地水平偏差的范围半径
     */
    @ConfigField(value = "spreadH", defaultValue = "0")
    @Getter @Setter
    @Accessors(chain = true)
    private String spreadH = "0";

    /**
     * 传送目的地垂直偏差的范围半径
     */
    @ConfigField(value = "spreadV", defaultValue = "0")
    @Getter @Setter
    @Accessors(chain = true)
    private String spreadV = "0";

    /**
     * 是否看向传送的目标地点
     */
    @ConfigField(value = "lookAt", defaultValue = "false")
    @Getter @Setter
    @Accessors(chain = true)
    private boolean lookAt = false;


    private PlaceholderDouble spreadHPlaceholder;
    private PlaceholderDouble spreadVPlaceholder;




    /**
     * 初始化击退参数。
     *
     * @param config 技能配置
     */
    @Override
    public void init(SkillConfig config) {
        super.init(config);
        spreadHPlaceholder = PlaceholderDouble.of(spreadH, 0);
        spreadVPlaceholder = PlaceholderDouble.of(spreadV, 0);
    }

    /**
     * 当整个技能被取消时调用
     * 机制可以在此清理资源
     *
     * @param execution 技能执行实例
     */
    @Override
    public void onCancelled(SkillExecution execution) {

    }

    /**
     * 对实体释放
     *
     * @param skillExecution
     * @param entity
     */
    @Override
    public void castAtEntity(SkillExecution skillExecution, Entity entity) {
        Entity caster = skillExecution.getMetadata().getCaster();
        SkillMetadata skillMetadata = skillExecution.getMetadata();

        // 明确命名：targetPos 是目标实体的位置
        Pos targetEntityPos = entity.getPosition();
        double spreadH = spreadHPlaceholder.get(skillMetadata, entity);
        double spreadV = spreadVPlaceholder.get(skillMetadata, entity);

        // 如果没有偏移，直接传送到目标位置
        if (spreadH == 0 && spreadV == 0) {
            caster.teleport(targetEntityPos).thenAccept(result -> {
                if (lookAt) {
                    caster.lookAt(targetEntityPos);
                }
            });
            return;
        }

        // 尝试找到有效的偏移位置
        Instance instance = entity.getInstance();
        Pos finalPos = null;

        for (int attempts = 0; attempts < 20; attempts++) {
            double offsetX = (random.nextDouble() - 0.5) * 2 * spreadH;
            double offsetZ = (random.nextDouble() - 0.5) * 2 * spreadH;
            double offsetY = (random.nextDouble() - 0.5) * 2 * spreadV;

            Pos testPos = targetEntityPos.add(offsetX, offsetY, offsetZ);

            if (instance != null &&
                    instance.getBlock(testPos).isAir() &&
                    instance.getBlock(testPos.add(0, 1, 0)).isAir()) {
                finalPos = testPos;
                break;
            }
        }

        // 如果没找到有效位置，使用目标实体位置（或原位置）
        if (finalPos == null) {
            finalPos = targetEntityPos; //降级方案
        }

        // 执行传送
        caster.teleport(finalPos).thenAccept(result -> {
            if (lookAt) {
                // 看向目标实体
                caster.lookAt(entity);
            }
        });
    }

    /**
     * 对目标释放
     *
     * @param skillExecution
     * @param pos
     */
    @Override
    public void castAtLocation(SkillExecution skillExecution, Pos pos) {
        Entity caster = skillExecution.getMetadata().getCaster();


        SkillMetadata skillMetadata = skillExecution.getMetadata();

        double spreadH = spreadHPlaceholder.get(skillMetadata, null);
        double spreadV = spreadVPlaceholder.get(skillMetadata, null);

        // 如果没有偏移，直接传送到目标位置
        if (spreadH == 0 && spreadV == 0) {
            caster.teleport(pos).thenAccept(result -> {
                if (lookAt) {
                    caster.lookAt(pos);
                }
            });
            return;
        }

        // 尝试找到有效的偏移位置
        Instance instance = caster.getInstance();
        Pos finalPos = null;

        for (int attempts = 0; attempts < 20; attempts++) {
            double offsetX = (random.nextDouble() - 0.5) * 2 * spreadH;
            double offsetZ = (random.nextDouble() - 0.5) * 2 * spreadH;
            double offsetY = (random.nextDouble() - 0.5) * 2 * spreadV;

            Pos testPos = pos.add(offsetX, offsetY, offsetZ);

            if (instance != null &&
                    instance.getBlock(testPos).isAir() &&
                    instance.getBlock(testPos.add(0, 1, 0)).isAir()) {
                finalPos = testPos;
                break;
            }
        }

        // 如果没找到有效位置，使用目标实体位置（或原位置）
        if (finalPos == null) {
            finalPos = pos; //降级方案
        }

        // 执行传送
        caster.teleport(finalPos).thenAccept(result -> {
            if (lookAt) {
                caster.lookAt(pos);
            }
        });
    }
}
