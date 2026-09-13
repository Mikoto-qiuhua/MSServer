//@RegionEnter("测试区域")
function enterBossRoom(player, regionId) {
    if(dungeon.markOnce("测试区域首次进入")){
        player.sendMessage("首次进入区域 " + regionId);
    }
    
}
