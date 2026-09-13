package org.qiuhua.server.module.skill.selector.position;

import java.util.List;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 选择施法者视角前方指定距离坐标的选择器。
 */
public class ForwardPosSelector extends AbstractPosSelector {

    /** 前方距离。 */
    @ConfigField(value = "d", defaultValue = "5.0")
    @Getter @Setter @Accessors(chain = true)
    private String forward = "5.0";

    /** 水平旋转角度。 */
    @ConfigField(value = "y", defaultValue = "0")
    @Getter @Setter @Accessors(chain = true)
    private String rotate = "0";

    /** 是否从眼睛位置开始计算。 */
    @ConfigField(value = "e", defaultValue = "false")
    @Getter @Setter @Accessors(chain = true)
    private boolean useEyeDirection = false;

    /** 是否忽略施法者俯仰角。 */
    @ConfigField(value = "h", defaultValue = "false")
    @Getter @Setter @Accessors(chain = true)
    private boolean lockPitch = false;

    private PlaceholderDouble forwardPlaceholder;
    private PlaceholderDouble rotatePlaceholder;

    /**
     * 预编译坐标和偏移参数。
     */
    @Override
    public void init() {
        initOffsets();
        forwardPlaceholder = PlaceholderManager.doubleValue(forward, 5.0);
        rotatePlaceholder = PlaceholderManager.doubleValue(rotate, 0.0);
    }

    /**
     * 选择施法者视角前方坐标。
     *
     * @param metadata 技能元数据
     * @return 前方坐标列表
     */
    @Override
    public List<Pos> selectPos(SkillMetadata metadata) {
        Entity caster = metadata.getCaster();
        Pos pos = caster.getPosition();
        if (useEyeDirection) {
            pos = pos.add(0, caster.getEyeHeight(), 0);
        }
        float finalPitch = lockPitch ? 0.0f : pos.pitch();
        Vec direction = getDirectionVector(pos.yaw(), finalPitch);
        float rotateValue = rotatePlaceholder.get(metadata, null).floatValue();
        if (rotateValue != 0.0f) {
            direction = rotateDirectionVector(direction, rotateValue);
        }
        direction = direction.normalize().mul(forwardPlaceholder.get(metadata, null));
        float finalYaw = pos.yaw() + rotateValue;
        Pos target = new Pos(pos.x() + direction.x(), pos.y() + direction.y(), pos.z() + direction.z(), finalYaw, finalPitch);
        return List.of(applyConfiguredOffset(target, metadata));
    }

    private Vec getDirectionVector(float yaw, float pitch) {
        double yawRadians = Math.toRadians(yaw);
        double pitchRadians = Math.toRadians(pitch);
        return new Vec(-Math.sin(yawRadians) * Math.cos(pitchRadians), -Math.sin(pitchRadians), Math.cos(yawRadians) * Math.cos(pitchRadians));
    }

    private Vec rotateDirectionVector(Vec direction, float rotateAngle) {
        double rotateRadians = Math.toRadians(rotateAngle);
        double cos = Math.cos(rotateRadians);
        double sin = Math.sin(rotateRadians);
        return new Vec(direction.x() * cos - direction.z() * sin, direction.y(), direction.x() * sin + direction.z() * cos);
    }
}
