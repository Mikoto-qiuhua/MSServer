package org.qiuhua.server.module.world.region;

import lombok.Getter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;

import org.qiuhua.server.base.world.AbstractWorldInstance;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.StringUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.script.JavaScript;
import org.qiuhua.server.utils.yaml.ConfigurationSection;


import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class RegionData {

    @Getter
    private final String id;

    /**
     * 按顺序存储相对于区域中心的顶点
     */
    private final List<Vec> boundaryPoints = new ArrayList<>();

    /**
     * 区域中心的位置
     */
    private Vec spawnPoint = null;


    @Getter
    private final boolean protect_customBlockBreak;

    @Getter
    private final boolean protect_customBlockPlace;

    /**
     * 玩家进入区域后执行的行内 JavaScript 源码，不为文件路径。
     */
    private final String enterScript;

    /**
     * 玩家离开区域后执行的行内 JavaScript 源码，不为文件路径。
     */
    private final String leaveScript;

    @Getter
    private RegionTrigger regionTrigger = null;

    /**
     * 从配置加载区域的静态几何和保护规则，并将区域顶点转换为相对于中心点的坐标。
     *
     * @param id 区域唯一标识
     * @param config 区域配置节点
     */
    public RegionData(String id, ConfigurationSection config){
        this.id = id;

        this.protect_customBlockBreak = config.getBoolean("protect.customBlockBreak", true);
        this.protect_customBlockPlace = config.getBoolean("protect.customBlockPlace", true);
        this.enterScript = config.getString("script.enter", "");
        this.leaveScript = config.getString("script.leave", "");

        List<String> areaList = config.getStringList("area");
        areaList.forEach(string -> {
            Pos pos = StringUtils.parsePosition(string);
            if(pos == null){
                MSLogger.warn("区域 {} 出现了错误的坐标信息 {}", id, string);
                return;
            }
            boundaryPoints.add(pos.asVec());
        });

        Pos centerPos = StringUtils.parsePosition(config.getString("point"));
        if(centerPos != null){
            spawnPoint = centerPos.asVec();
        }

        if(!boundaryPoints.isEmpty()){
            double minX = boundaryPoints.stream().mapToDouble(Vec::x).min().orElse(0);
            double minY = boundaryPoints.stream().mapToDouble(Vec::y).min().orElse(0);
            double minZ = boundaryPoints.stream().mapToDouble(Vec::z).min().orElse(0);
            double maxX = boundaryPoints.stream().mapToDouble(Vec::x).max().orElse(0);
            double maxY = boundaryPoints.stream().mapToDouble(Vec::y).max().orElse(0);
            double maxZ = boundaryPoints.stream().mapToDouble(Vec::z).max().orElse(0);
            Vec areaCenter = new Vec(
                    (minX + maxX) / 2,
                    (minY + maxY) / 2,
                    (minZ + maxZ) / 2
            );
            boundaryPoints.replaceAll(point -> point.sub(areaCenter));
        }

        if(!enterScript.isEmpty()) JavaScript.precompile(enterScript);
        if(!leaveScript.isEmpty()) JavaScript.precompile(leaveScript);

        if(boundaryPoints.size() < 4){
            MSLogger.warn("区域 {} 的坐标数量不足4个，无法创建3D触发器", id);
        }else if(spawnPoint == null){
            MSLogger.warn("区域 {} 的中心点位为null，无法创建3D触发器", id);
        } else  {
            regionTrigger = RegionTriggerManager.createTrigger(
                    boundaryPoints,
                    spawnPoint,
                    UUID.randomUUID(),
                    Component.text(id),
                    id,
                    NamedTextColor.BLUE,
                    null
            );
        }

    }

    /**
     * 为指定世界实例创建独立的运行时区域触发器。
     *
     * @param worldInstance 注册触发器的世界实例
     * @return 独立的运行时触发器；区域配置无效时返回 {@code null}
     */
    public RegionTrigger createRuntimeTrigger(AbstractWorldInstance worldInstance){
        if(regionTrigger == null) return null;
        return RegionTriggerManager.createTrigger(
                boundaryPoints,
                spawnPoint,
                UUID.randomUUID(),
                Component.text(id),
                id,
                NamedTextColor.BLUE,
                    callback -> executeScript(worldInstance, callback)
        );
    }

    /**
     * 根据区域触发类型执行对应的配置脚本。
     *
     * @param worldInstance 当前运行的世界实例
     * @param callback 区域触发上下文
     */
    private void executeScript(AbstractWorldInstance worldInstance, RegionTriggeredCallback callback){
        worldInstance.onRegionTriggered(id, callback);
        String scriptPath = switch (callback.type()) {
            case ENTERED -> enterScript;
            case EXITED -> leaveScript;
            case TICK -> "";
        };
        if(scriptPath.isEmpty()) return;
        JavaScript.executeInline(scriptPath, Map.of(
                "player", callback.player(),
                "world", worldInstance,
                "regionId", id,
                "trigger", callback.regionTrigger(),
                "triggerType", callback.type().name(),
                "regionCallback", callback
        ), value -> null);
    }


    /**
     * 检查这个坐标是否在区域内
     * @param point
     * @return
     */
    public boolean isPointInRegion(Point point) {
        if(regionTrigger == null) return false;
        double checkRadius = regionTrigger.getCheckRadius();
        Vec vec = point.asVec();
        if(regionTrigger.getPosition().distanceSquared(vec) > checkRadius * checkRadius) {
            return false;
        }
        return regionTrigger.contains(List.of(vec));
    }

    /**
     * 检查玩家是否在保护区域内
     * @param rpgPlayer
     * @return
     */
    public boolean isPlayerInRegion(RPGPlayer rpgPlayer) {
        if(regionTrigger == null) return false;

        double checkRadius = regionTrigger.getCheckRadius();
        Vec playerVec = rpgPlayer.getPosition().asVec();

        if(regionTrigger.getPosition().distanceSquared(playerVec) > checkRadius * checkRadius) {
            return false;
        }

        List<Vec> playerPoints = RegionTrigger.getHitboxPoints(rpgPlayer.getPosition(), rpgPlayer);
        return regionTrigger.contains(playerPoints);
    }


}
