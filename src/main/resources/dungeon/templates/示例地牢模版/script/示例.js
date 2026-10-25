//@DungeonLoad
function dungeonLoad() {
    MSLogger.debug("地牢 {} 进入加载阶段", dungeon.getDungeonTheme().getThemeId())
}


//@DungeonStart
function dungeonStart() {
    MSLogger.debug("地牢 {} 进入开始阶段", dungeon.getDungeonTheme().getThemeId())
}

//@DungeonFinish
function dungeonFinish() {
    MSLogger.debug("地牢 {} 进入结束阶段", dungeon.getDungeonTheme().getThemeId())
}