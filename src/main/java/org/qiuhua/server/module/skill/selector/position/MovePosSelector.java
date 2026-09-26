package org.qiuhua.server.module.skill.selector.position;

import java.util.List;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Player;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 按施法者当前移动输入方向选择坐标；没有方向输入时使用当前视线方向。
 */
public class MovePosSelector extends AbstractPosSelector {

    /** 沿当前移动输入或视线方向的距离。 */
    @ConfigField(value = "d", defaultValue = "5.0")
    @Getter @Setter @Accessors(chain = true)
    private String distance = "5.0";

    private PlaceholderDouble distancePlaceholder;

    /**
     * 预编译距离和坐标偏移参数。
     */
    @Override
    public void init() {
        initOffsets();
        distancePlaceholder = PlaceholderManager.doubleValue(distance, 5.0);
    }

    /**
     * 按施法者当前的前后左右移动输入选择坐标；没有方向输入时按当前视线方向选择。
     *
     * @param metadata 技能元数据
     * @return 目标坐标；施法者不是玩家时返回空列表
     */
    @Override
    public List<Pos> selectPos(SkillMetadata metadata) {
        if (!(metadata.getCaster() instanceof Player player)) {
            return List.of();
        }

        var inputs = player.inputs();
        int forwardInput = (inputs.forward() ? 1 : 0) - (inputs.backward() ? 1 : 0);
        int sideInput = (inputs.left() ? 1 : 0) - (inputs.right() ? 1 : 0);
        Pos pos = player.getPosition();
        Vec direction;
        float targetYaw = pos.yaw();
        float targetPitch = pos.pitch();
        if (forwardInput == 0 && sideInput == 0) {
            direction = getDirectionVector(pos.yaw(), pos.pitch());
        } else {
            Vec forward = getDirectionVector(pos.yaw(), 0.0f);
            Vec left = getDirectionVector(pos.yaw() - 90.0f, 0.0f);
            double directionX = forward.x() * forwardInput + left.x() * sideInput;
            double directionZ = forward.z() * forwardInput + left.z() * sideInput;
            double directionLength = Math.hypot(directionX, directionZ);
            if (directionLength == 0.0) {
                direction = getDirectionVector(pos.yaw(), pos.pitch());
            } else {
                direction = new Vec(directionX / directionLength, 0.0, directionZ / directionLength);
                targetYaw = (float) Math.toDegrees(Math.atan2(-direction.x(), direction.z()));
                targetPitch = 0.0f;
            }
        }

        double distanceValue = distancePlaceholder.get(metadata, null);
        Pos target = new Pos(
                pos.x() + direction.x() * distanceValue,
                pos.y() + direction.y() * distanceValue,
                pos.z() + direction.z() * distanceValue,
                targetYaw,
                targetPitch
        );
        return List.of(applyConfiguredOffset(target, metadata));
    }
}
