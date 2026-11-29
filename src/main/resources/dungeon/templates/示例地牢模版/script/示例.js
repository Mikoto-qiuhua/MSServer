// 每条事件注解的下一行紧跟入口函数声明，函数名在同一文件内保持唯一。
// 区块预加载和自动生成组执行完成后触发，此时队伍尚未入场。
//@DungeonLoad
function dungeonLoad() {
    MSLogger.debug("地牢 {} 准备完成", dungeon.getDungeonTheme().getThemeId())
}

// 在线队员入场完成后触发。回调无参数，可通过全局 dungeon 访问当前实例。
//@DungeonStart
function dungeonStart() {
    MSLogger.debug("地牢 {} 开始", dungeon.getDungeonTheme().getThemeId())
}

// 结算对象生成后、地牢进入已结束状态前触发。回调无参数。
//@DungeonFinish
function dungeonFinish() {
    MSLogger.debug("地牢 {} 已生成结算", dungeon.getDungeonTheme().getThemeId())
}

// 玩家进入区域时触发。省略 id 匹配任意区域。
// 如需限定区域，将注解改为 //@RegionEnter(id="入口区域")，id 填该地图 region.yml 的一级键。
//@RegionEnter
function onRegionEnter(player, regionId) {
    MSLogger.debug("玩家 {} 进入了区域 {}", player.getUsername(), regionId)
}

// 玩家离开区域时触发。可以用 //@RegionLeave(id="入口区域") 限定区域。
//@RegionLeave
function onRegionLeave(player, regionId) {
    MSLogger.debug("玩家 {} 离开了区域 {}", player.getUsername(), regionId)
}

// 玩家击杀怪物时触发
// id 使用怪物id。改为无参数注解 //@MonsterDeath 可匹配任意怪物。
//@MonsterDeath(id="默认怪物")
function onMonsterDeath(player, monster) {
    MSLogger.debug("玩家 {} 击杀了怪物", player.getUsername())
}

// 玩家耗尽采集物时触发
// id 使用采集物id。改为无参数注解 //@GatherDeath 可匹配任意采集物。
//@GatherDeath(id="采集物实体")
function onGatherDeath(player, gather) {
    MSLogger.debug("玩家 {} 耗尽了采集物", player.getUsername())
}