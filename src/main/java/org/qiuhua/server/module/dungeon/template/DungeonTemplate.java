package org.qiuhua.server.module.dungeon.template;

import lombok.Getter;
import org.qiuhua.server.module.dungeon.script.DungeonScriptLoader;
import org.qiuhua.server.module.dungeon.script.DungeonScriptLoader.DungeonScriptTemplate;
import org.qiuhua.server.module.quest.Task;
import org.qiuhua.server.module.world.config.WorldConfigData;
import org.qiuhua.server.module.world.config.WorldFileConfig;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.ConfigurationSection;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Stream;

public class DungeonTemplate {

    /**
     * 地牢模版id
     */
    @Getter
    private final String templateId;

    /**
     * 这个地图使用的地图id
     * 必须是地牢类型的世界
     */
    @Getter
    private final String worldConfigName;

    /**
     * 地牢模版的全部生成组
     */
    @Getter
    private final Map<String, DungeonSpawnGroup> spawnGroupsMap = new HashMap<>();

    @Getter
    private final DungeonScriptTemplate scriptTemplate;

    /**
     * 地牢通关条件任务条目。
     */
    @Getter
    private final LinkedHashMap<String, Task> taskMap = new LinkedHashMap<>();

    public  DungeonTemplate(String templateId) {
        this.templateId = templateId;
        YamlConfiguration settings = FileUtils.loadFile("dungeon/templates/" + templateId + "/settings.yml");
        this.worldConfigName = settings.getString("WorldConfigName", "");
        this.scriptTemplate = DungeonScriptLoader.load(templateId, worldConfigName);

        ConfigurationSection completionSection = settings.getConfigurationSection("Task");
        if(completionSection != null){
            for(String taskId : completionSection.getKeys(false)){
                Task task = new Task(templateId, taskId, completionSection.getConfigurationSection(taskId));
                if(task.getObjective() == null) continue;
                taskMap.put(taskId, task);
            }
        }

        //加载地牢的怪物组
        if((new File(FileUtils.getDataFolder() , "dungeon/templates/" + templateId + "/spawn_groups.yml").exists())){
            YamlConfiguration spawnGroups = FileUtils.loadFile("dungeon/templates/" + templateId + "/spawn_groups.yml");
            for(String groupKey : spawnGroups.getKeys(false)){
                ConfigurationSection spawnGroupSection = spawnGroups.getConfigurationSection(groupKey);
                spawnGroupsMap.put(groupKey, new DungeonSpawnGroup(spawnGroupSection));
            }
        }
    }


}
