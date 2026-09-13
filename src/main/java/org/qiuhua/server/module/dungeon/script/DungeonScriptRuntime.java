package org.qiuhua.server.module.dungeon.script;

import net.minestom.server.entity.Entity;
import net.minestom.server.event.entity.EntityDeathEvent;
import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.Value;
import org.qiuhua.server.base.entity.monster.AbstractMonsterEntity;
import org.qiuhua.server.module.dungeon.script.DungeonScriptLoader.DungeonScriptFile;
import org.qiuhua.server.module.dungeon.script.DungeonScriptLoader.DungeonScriptFunction;
import org.qiuhua.server.module.dungeon.script.DungeonScriptLoader.DungeonScriptTemplate;
import org.qiuhua.server.module.dungeon.template.DungeonScriptType;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.world.instance.DungeonWorldInstance;
import org.qiuhua.server.module.world.region.RegionTriggeredCallback;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.script.JavaScript;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 单个地牢实例的脚本运行时。
 * <p>为模板中的每个脚本文件维护独立 JavaScript 上下文，并负责传递事件参数、分发注解函数和回收上下文资源。</p>
 */
public class DungeonScriptRuntime implements AutoCloseable {

    /**
     * 当前脚本运行时所属的地牢实例。
     */
    private final DungeonWorldInstance dungeon;

    /**
     * 已成功初始化的脚本文件及其独立 JavaScript 上下文。
     */
    private final List<RuntimeFile> files = new ArrayList<>();

    /**
     * 当前对局中执行异常后被禁用的注解函数名称。
     */
    private final Set<String> disabledFunctions = new HashSet<>();

    /**
     * 创建并初始化当前地牢实例的全部脚本上下文。
     * <p>每个文件只注入固定的 {@code dungeon} 变量并执行一次顶层代码。任一文件初始化失败时会关闭已创建的上下文并终止本次创建。</p>
     *
     * @param dungeon 当前地牢实例
     * @param template 已加载的模板脚本定义
     */
    public DungeonScriptRuntime(DungeonWorldInstance dungeon, DungeonScriptTemplate template) {
        this.dungeon = dungeon;
        for(DungeonScriptFile file : template.files()){
            Context context = JavaScript.createContext(Map.of("dungeon", dungeon));
            try{
                context.eval(file.source());
                files.add(new RuntimeFile(file, context));
            }catch(RuntimeException exception){
                context.close();
                close();
                throw new IllegalStateException("初始化地牢脚本失败: " + file.filePath(), exception);
            }
        }
    }

    /**
     * 分发地牢准备阶段的 {@code @DungeonLoad} 回调。
     * <p>该回调不接收事件参数，只能使用固定注入的 {@code dungeon}。</p>
     */
    public void onDungeonLoad(){
        execute(DungeonScriptType.DUNGEON_LOAD, null);
    }

    /**
     * 分发玩家全部进入地牢后的 {@code @DungeonStart} 回调。
     * <p>该回调不接收事件参数，只能使用固定注入的 {@code dungeon}。</p>
     */
    public void onDungeonStart(){
        execute(DungeonScriptType.DUNGEON_START, null);
    }

    /**
     * 分发地牢实例销毁前的 {@code @DungeonFinish} 回调。
     * <p>该回调不接收事件参数，只能使用固定注入的 {@code dungeon}。</p>
     */
    public void onDungeonFinish(){
        execute(DungeonScriptType.DUNGEON_FINISH, null);
    }

    /**
     * 将区域运行时回调转换为对应的地牢脚本事件，并将玩家和区域 ID 作为函数参数传递。
     * <p>地牢脚本只处理进入和离开事件，不处理通用区域系统的 Tick 回调。</p>
     *
     * @param regionId 被触发区域的稳定 ID
     * @param callback 区域触发时携带的玩家和触发类型
     */
    public void onRegionTriggered(String regionId, RegionTriggeredCallback callback){
        if(!(callback.player() instanceof RPGPlayer player)) return;
        DungeonScriptType type = switch(callback.type()){
            case ENTERED -> DungeonScriptType.REGION_ENTER;
            case EXITED -> DungeonScriptType.REGION_LEAVE;
            case TICK -> null;
        };
        if(type == null) return;
        execute(type, regionId, player, regionId);
    }

    /**
     * 将怪物、击杀者和死亡事件作为函数参数传递，并分发 {@code @EntityDeath} 回调。
     *
     * @param entity 在当前地牢内死亡的怪物实体
     * @param killer 最后伤害来源中的攻击实体，没有攻击者时为 {@code null}
     * @param event Minestom 实体死亡事件
     */
    public void onEntityDeath(AbstractMonsterEntity<?> entity, Entity killer, EntityDeathEvent event){
        execute(DungeonScriptType.ENTITY_DEATH, null, entity, killer, event);
    }


    /**
     * 按加载顺序执行匹配事件类型和区域 ID 的注解函数，并传递当前事件的专属参数。
     * <p>函数执行异常时，仅在当前对局中禁用该函数，不影响其他文件、函数或地牢流程。</p>
     *
     * @param type 当前要分发的脚本事件类型
     * @param regionId 区域事件对应的区域 ID；非区域事件为 {@code null}
     * @param arguments 当前事件传递给 JavaScript 函数的参数
     */
    private void execute(DungeonScriptType type, String regionId, Object... arguments){
        for(RuntimeFile file : files){
            for(DungeonScriptFunction function : file.file.functions()){
                if(function.type() != type || (regionId != null && !regionId.equals(function.regionId())) || disabledFunctions.contains(function.functionName())) continue;
                try{
                    Value functionValue = file.context.getBindings("js").getMember(function.functionName());
                    if(functionValue == null || !functionValue.canExecute()) {
                        MSLogger.warn("地牢 {} 脚本未找到可执行函数 {}", dungeon.getDimensionName(), function.functionName());
                        continue;
                    }
                    functionValue.execute(arguments);
                }catch(Exception exception){
                    disabledFunctions.add(function.functionName());
                    MSLogger.error("地牢 {} 脚本函数 {} 执行失败,已在本局禁用", exception, dungeon.getDimensionName(), function.functionName());
                }
            }
        }
    }

    /**
     * 关闭全部脚本文件的 JavaScript 上下文，并清空本局的函数禁用和 Tick 限流状态。
     */
    @Override
    public void close(){
        for(RuntimeFile file : files){
            file.context.close();
        }
        files.clear();
        disabledFunctions.clear();
    }

    /**
     * 脚本文件定义和其当前地牢实例专属 JavaScript 上下文的关联。
     */
    private record RuntimeFile(DungeonScriptFile file, Context context) {
    }
}
