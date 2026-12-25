package org.qiuhua.server.module.permission.config;

import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.module.permission.PermissionManager;
import org.qiuhua.server.module.permission.model.Node;
import org.qiuhua.server.module.permission.model.PermissionGroup;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.ConfigurationSection;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class GroupConfig implements IConfig {

    @Override
    public void reload() {
        load();
        for(Player player : MinecraftServer.getConnectionManager().getOnlinePlayers()){
            if(player instanceof RPGPlayer rpgPlayer){
                rpgPlayer.scheduler().scheduleNextTick(() -> rpgPlayer.getPermissionUser().recalculate(PermissionManager.groupSource()));
            }
        }
    }

    @Override
    public void load() {
        if(!new File(FileUtils.getDataFolder(), "permission/groups.yml").exists()){
            FileUtils.saveResource("permission/groups.yml", false);
        }

        YamlConfiguration config = FileUtils.loadFile("permission/groups.yml");

        Map<String, GroupDefinition> definitions = new LinkedHashMap<>();

        for(String key : config.getKeys(false)) {
            ConfigurationSection section = config.getConfigurationSection(key);
            definitions.put(key, new GroupDefinition(key, section));
        }

        Map<String, PermissionGroup> groups = buildGroups(definitions);

        PermissionManager.groups.clear();
        PermissionManager.groups.putAll(groups);

        MSLogger.info("加载权限组 {} 个", groups.size());
    }

    /**
     * 根据配置定义构建组对象。
     *
     * @param definitions 名称到定义的映射，名称已转小写
     * @return 名称到组对象的映射，保持配置顺序
     */
    private Map<String, PermissionGroup> buildGroups(Map<String, GroupDefinition> definitions) {
        Map<String, List<String>> parents = new LinkedHashMap<>();
        definitions.forEach((name, definition) -> parents.put(name, new ArrayList<>(definition.getParents())));

        //父组不存在时直接移除，避免解析阶段静默丢失整条继承链。
        parents.forEach((name, list) -> list.removeIf(parent -> {
            if (definitions.containsKey(parent)) return false;
            MSLogger.warn("权限组 {} 的父组 {} 不存在,已忽略该继承关系", name, parent);
            return true;
        }));

        //循环继承会让解析无法结束 这里在构建阶段直接把闭环的边移除。
        for(String name : definitions.keySet()){
            breakCycles(name, parents, new LinkedHashSet<>());
        }

        Map<String, PermissionGroup> groups = new LinkedHashMap<>();
        for(GroupDefinition definition : definitions.values()) {
            PermissionGroup group = new PermissionGroup(definition.getName(), definition.getWeight(), parents.get(definition.getName()));
            for(String permission : definition.getPermissions()){
                if (permission == null || permission.isBlank()) continue;
                group.data().add(Node.builder(permission.trim()).build());
            }

            //否定节点与授予节点走同一个容器，按 key + value 区分，解析时否定优先。
            for(String denied : definition.getDenied()){
                if (denied == null || denied.isBlank()) continue;
                group.data().add(Node.builder(denied.trim()).value(false).build());
            }

            groups.put(definition.getName(), group);
        }
        return groups;
    }

    /**
     * 深度优先断开循环继承。
     *
     * @param name 当前遍历到的组名称
     * @param parents 可变的父组关系表
     * @param path 当前递归路径上的组名称
     */
    private void breakCycles(String name, Map<String, List<String>> parents, Set<String> path) {
        if(!path.add(name)) return;
        List<String> list = parents.get(name);
        if(list != null){
            Iterator<String> iterator = list.iterator();
            while(iterator.hasNext()){
                String parent = iterator.next();
                if(path.contains(parent)){
                    MSLogger.warn("权限组 {} 与父组 {} 构成循环继承,已移除该继承关系", name, parent);
                    iterator.remove();
                    continue;
                }
                breakCycles(parent, parents, path);
            }
        }
        path.remove(name);
    }
}
