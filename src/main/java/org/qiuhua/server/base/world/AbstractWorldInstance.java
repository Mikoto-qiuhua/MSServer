package org.qiuhua.server.base.world;

import lombok.Getter;

import lombok.Setter;
import net.kyori.adventure.key.Key;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.event.instance.InstanceChunkLoadEvent;
import net.minestom.server.event.player.PlayerRespawnEvent;
import net.minestom.server.instance.Chunk;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.instance.LightingChunk;
import net.minestom.server.instance.anvil.AnvilLoader;
import net.minestom.server.timer.TaskSchedule;
import net.minestom.server.utils.chunk.ChunkUtils;
import net.minestom.server.world.DimensionType;
import org.jetbrains.annotations.NotNull;
import org.qiuhua.server.base.entity.AbstractEntityCache;
import org.qiuhua.server.base.meta.IMeta;
import org.qiuhua.server.module.furniture.event.FurnitureEvent;
import org.qiuhua.server.module.world.WorldManager;
import org.qiuhua.server.module.world.WorldState;
import org.qiuhua.server.module.world.WorldType;
import org.qiuhua.server.module.world.config.WorldConfigData;
import org.qiuhua.server.module.world.region.RegionData;
import org.qiuhua.server.module.world.region.RegionTrigger;
import org.qiuhua.server.module.world.region.RegionTriggerManager;
import org.qiuhua.server.module.world.region.RegionTriggeredCallback;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.TimeUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.scheduler.SchedulerManager;
import org.qiuhua.server.utils.script.JavaScript;


import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public abstract class AbstractWorldInstance extends InstanceContainer implements IMeta {

    /**
     * 引用的世界配置
     */
    @Getter
    protected final WorldConfigData worldConfigData;

    /**
     * 当前世界实例独立持有的区域触发器管理器。
     */
    @Getter
    protected final RegionTriggerManager regionTriggerManager;

    /**
     * 世界的创建时间
     */
    @Getter
    protected final Long createTime = System.currentTimeMillis();

    /**
     * 存储区块生成后的时间
     */
    protected final ConcurrentHashMap<Chunk, Long> allChunkTime = new ConcurrentHashMap<>();

    /**
     * 世界卸载的剩余时间
     */
    @Getter
    protected int worldTimeLeft;

    /**
     * 世界当前状态
     */
    @Getter
    protected WorldState worldState = WorldState.CREATING;

    /**
     * 区块卸载的剩余时间
     */
    @Getter
    protected int chunkTimeLeft;

    public AbstractWorldInstance(WorldConfigData worldConfigData, UUID uuid) {
        super(uuid, DimensionType.OVERWORLD, Key.key(worldConfigData.getWorldType().toString().toLowerCase(), uuid.toString()));
        setChunkLoader(new AnvilLoader(new File(FileUtils.getDataFolder(), worldConfigData.getPath()).getPath()));
        setChunkSupplier(LightingChunk::new);
        this.worldConfigData = worldConfigData;
        worldTimeLeft = worldConfigData.getValidTime();
        chunkTimeLeft = worldConfigData.getChuck_autoUnload();
        regionTriggerManager = new RegionTriggerManager(this);
        worldConfigData.getRegionDataMap().values().forEach(regionData -> {
            RegionTrigger regionTrigger = regionData.createRuntimeTrigger(this);
            if(regionTrigger != null) regionTriggerManager.register(regionTrigger);
        });

        eventNode().addListener(InstanceChunkLoadEvent.class, this::onInstanceChunkLoadEvent);
        eventNode().addListener(FurnitureEvent.Break.class, this::onFurnitureBreakEvent);
        eventNode().addListener(FurnitureEvent.Place.class, this::onFurniturePlaceEvent);

        //这里创建一个每秒的定时任务用于卸载世界和区块 每秒执行一次
        scheduler().buildTask(this::worldScheduledTasks).repeat(TaskSchedule.seconds(1)).schedule();

        worldState = WorldState.ACTIVE;
    }

    /**
     * 接收当前实例内区域触发器的运行时回调。
     * <p>普通世界默认不处理；地牢实例可重写该方法，将区域 ID 和触发数据转发到本局脚本注册中心。</p>
     *
     * @param regionId 区域配置的稳定 ID
     * @param callback 区域触发运行时数据
     */
    public void onRegionTriggered(@NotNull String regionId, @NotNull RegionTriggeredCallback callback){
    }

    /**
     * 重写卸载区块
     * @param chunk
     */
    @Override
    public void unloadChunk(@NotNull Chunk chunk){
        super.unloadChunk(chunk);
        allChunkTime.remove(chunk);
    }

    /**
     * 移除当前世界
     */
    public CompletableFuture<Boolean> remove(){
        worldState = WorldState.UNLOADING;
        regionTriggerManager.close();
        //收集所有玩家的传送Future
        List<CompletableFuture<?>> transferFutures = new ArrayList<>();
        for(Player player : getPlayers()) {
            transferFutures.add(kick((RPGPlayer) player));
        }

        //等待所有玩家传送完成后再注销世界
        return CompletableFuture.allOf(transferFutures.toArray(new CompletableFuture[0]))
                .thenApply(v -> {
                    if (MinecraftServer.getInstanceManager().getInstances().contains(this)) {
                        MinecraftServer.getInstanceManager().unregisterInstance(this);
                        MSLogger.debug("卸载世界 {}", getDimensionName());
                    }
                    WorldManager.allWorldInstanceMap.remove(getUuid());
                    worldState = WorldState.REMOVED;
                    return true;
                });
    }

    /**
     * 将玩家踢出这个世界
     * @param rpgPlayer
     */
    public CompletableFuture<Void> kick(RPGPlayer rpgPlayer){
        if (rpgPlayer.getInstance() != this) {
            return CompletableFuture.completedFuture(null);
        }
        AbstractWorldInstance lobby = WorldManager.getIdleWorld(WorldType.LOBBY);
        if (lobby == null || lobby == rpgPlayer.getInstance() || lobby.getWorldState() != WorldState.ACTIVE) {
            rpgPlayer.kick("未找到可用大厅");
            return CompletableFuture.completedFuture(null);
        }
        return lobby.tp(rpgPlayer);
    }


    /**
     * 将指定玩家传送到这个世界
     * @param rpgPlayer
     * @return
     */
    public CompletableFuture<Void> tp(RPGPlayer rpgPlayer){
        if(rpgPlayer.getInstance() == this) return CompletableFuture.completedFuture(null);
        Pos pos = worldConfigData.getRespawnPoint();
        return rpgPlayer.setInstance(this, pos);
    }


    /**
     * 尝试卸载区块
     */
    public void tryChunkUnload(){
        Integer chunk_validTime = worldConfigData.getChuck_validTime();
        if(chunk_validTime == -1) return;

        //等待卸载的区块列表
        List<Chunk> chunkList = new ArrayList<>();
        Long startTime = TimeUtils.systemTimestamp();

        allChunkTime.forEach((chuck, time) ->{
            //如果区块存活时间小于配置的时间则跳过
            if(startTime - time < chunk_validTime * 1000L) return;
            //如果区块有玩家可见 那就跳过
            if(!chuck.getViewers().isEmpty()) return;
            //满足卸载条件就添加到列表
            chunkList.add(chuck);
        });
        chunkList.forEach(this::unloadChunk);
        MSLogger.debug("世界 {} 卸载区块 {}、剩余区块 {}", getDimensionName(), chunkList.size(), allChunkTime.size());
    }


    /**
     * 在区域内禁止破坏家具
     * @param event
     */
    private void onFurnitureBreakEvent(FurnitureEvent.Break event){
        Pos pos = event.getPos();
        for(RegionData regionData : worldConfigData.getRegionDataMap().values()){
            if(regionData.isPointInRegion(pos)){
                //不能放就直接结束代码
                if(regionData.isProtect_customBlockBreak()){
                    MSLogger.debug("区域 {} 禁止破坏家具", regionData.getId());
                    event.setCancelled(true);
                    return;
                }
            }
        }
    }

    /**
     * 在区域内禁止放置家具
     * @param event
     */
    private void onFurniturePlaceEvent(FurnitureEvent.Place event){
        Pos pos = event.getPos();
        for(RegionData regionData : worldConfigData.getRegionDataMap().values()){
            if(regionData.isPointInRegion(pos)){
                if(regionData.isProtect_customBlockPlace()){
                    MSLogger.debug("区域 {} 禁止放置家具", regionData.getId());
                    event.setCancelled(true);
                    return;
                }
            }
        }
    }

    /**
     * 区块被加载的事件
     * 这里将区块生成时间写入
     * @param event
     */
    private void onInstanceChunkLoadEvent(InstanceChunkLoadEvent event){
        Chunk chunk = event.getChunk();

        allChunkTime.put(chunk, TimeUtils.systemTimestamp());

        //从缓存中还原实体
        ChunkPoint chunkPoint = new ChunkPoint(event.getChunkX(), event.getChunkZ());
        Map<UUID, AbstractEntityCache> abstractEntityCacheMap = worldConfigData.getEntityCacheMap().get(chunkPoint);
        if(abstractEntityCacheMap != null){
            int i = 0;
            for(AbstractEntityCache abstractEntityCache : abstractEntityCacheMap.values()){
                if(abstractEntityCache.spawnEntity(this)){
                    i++;
                }
            }
            MSLogger.debug("区块 {} 成功还原实体 {} 个,失败 {} 个", chunkPoint, i, abstractEntityCacheMap.size() - i);
        }
    }


    /**
     * 异步预加载当前世界存档中的全部区块。
     * <p>
     * 扫描 {@code region/} 目录下的全部 {@code .mca} 文件，读取区域文件头中的实际区块位置，
     * 然后异步加载已写入存档的区块。目录扫描和区块加载均不会阻塞调用线程。
     * </p>
     *
     * @return 全部区块加载完成后完成的 Future；扫描或加载失败时异常完成
     */
    public CompletableFuture<Void> preloadAllChunks(){
        Path regionPath = new File(FileUtils.getDataFolder(), worldConfigData.getPath())
                .toPath()
                .resolve("region");
        return CompletableFuture.supplyAsync(() -> scanChunkPoints(regionPath))
                .thenCompose(points -> {
                    List<CompletableFuture<Chunk>> futures = new ArrayList<>(points.size());
                    for(ChunkPoint point : points){
                        futures.add(loadChunk(point.x(), point.z()));
                    }
                    return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]));
                })
                .whenComplete((ignored, exception) -> {
                    if(exception != null){
                        MSLogger.warn("世界 {} 预加载区块出现异常 {}", getDimensionName(), exception.getMessage());
                    }
                });
    }

    /**
     * 扫描 Anvil 存档中的区域文件并转换为区块坐标。
     *
     * @param regionPath 当前世界的 region 目录
     * @return 存档区域文件中实际存在的全部区块坐标
     * @throws IOException 区域目录无法读取时抛出
     */
    private List<ChunkPoint> scanChunkPoints(Path regionPath){
        if(!Files.exists(regionPath)) return List.of();
        List<ChunkPoint> allPoints = new ArrayList<>();
        try(DirectoryStream<Path> stream = Files.newDirectoryStream(regionPath, "*.mca")){
            for(Path regionFile : stream){
                String fileName = regionFile.getFileName().toString();
                String[] parts = fileName.substring(2, fileName.length() - 4).split("\\.");
                int regionX = Integer.parseInt(parts[0]);
                int regionZ = Integer.parseInt(parts[1]);
                readExistingChunkPoints(regionFile, regionX, regionZ, allPoints);
            }
        }catch(IOException | RuntimeException exception){
            throw new IllegalStateException("读取世界区块存档失败: " + regionPath, exception);
        }
        return allPoints;
    }

    /**
     * 读取 Anvil 区域文件的位置表，并将实际存在的区块加入预加载列表。
     * <p>Anvil 文件头前 4096 字节由 1024 个三字节区块偏移和一字节扇区数量组成；
     * 偏移为零表示对应区块从未写入存档，因此不能仅依据区域文件名将其展开为 1024 个区块。</p>
     *
     * @param regionFile 区域存档文件
     * @param regionX 区域 X 坐标
     * @param regionZ 区域 Z 坐标
     * @param chunkPoints 用于接收实际存在区块坐标的列表
     * @throws IOException 区域文件读取失败或文件头不完整时抛出
     */
    private void readExistingChunkPoints(Path regionFile, int regionX, int regionZ,
                                         List<ChunkPoint> chunkPoints) throws IOException{
        try(RandomAccessFile file = new RandomAccessFile(regionFile.toFile(), "r")){
            byte[] locationTable = new byte[4096];
            file.readFully(locationTable);
            for(int index = 0; index < 1024; index++){
                int offset = ((locationTable[index * 4] & 0xFF) << 16)
                        | ((locationTable[index * 4 + 1] & 0xFF) << 8)
                        | (locationTable[index * 4 + 2] & 0xFF);
                if(offset == 0) continue;
                int localX = index & 31;
                int localZ = index >> 5;
                chunkPoints.add(new ChunkPoint(regionX * 32 + localX, regionZ * 32 + localZ));
            }
        }
    }


    /**
     * 世界定时任务
     */
    protected void worldScheduledTasks(){
        //世界剩余时间大于0的时候 并且是活跃状态 才减少剩余时间
        if(worldTimeLeft > 0 && worldState == WorldState.ACTIVE){
            worldTimeLeft--;
        }

        //世界剩余时间等于0的情况下 尝试卸载当前世界
        if(worldTimeLeft == 0 && worldState == WorldState.ACTIVE){
            //设置为超时状态
            worldState = WorldState.EXPIRE;
            remove();
            return;
        }

        //区块卸载倒计时大于0的时候 则减少时间
        if(chunkTimeLeft > 0){
            chunkTimeLeft--;
        }

        //区块卸载时间等于0的时候 尝卸载全部区块
        if(chunkTimeLeft == 0){
            tryChunkUnload();
            chunkTimeLeft = worldConfigData.getChuck_autoUnload();
        }
    }



    /**
     * 这里存储了当前世界的全部临时数据
     */
    protected final Map<String, Object> meta = new HashMap<>();

    /**
     *
     * 获取原始数据存储的 Map。
     * <p>
     * 该 Map 中的值必须符合接口注释中定义的类型规则（基础类型、嵌套 Map、嵌套 List）。
     * 实现类应尽量返回不可修改的视图，以保证数据不被意外改变。
     * </p>
     *
     * @return 存储键值对的 Map
     */
    @Override
    public Map<String, Object> getMeta() {
        return meta;
    }


    /**
     * 区块点类
     */
    public record ChunkPoint(int x, int z) {

    }


}
