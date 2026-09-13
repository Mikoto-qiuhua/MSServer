package org.qiuhua.server.module.skill.config;

import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.module.skill.skills.SkillGroup;
import org.qiuhua.server.module.skill.SkillManager;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class SkillFileConfig implements IConfig {


    /**
     * 全部可用的技能对应class
     */
    private static final Map<String, Class<? extends SkillGroup>> skillGroupClassMap = new HashMap<>();


    /**
     * 重载配置
     */
    @Override
    public void reload() {
        load();
    }

    /**
     * 加载配置
     */
    @Override
    public void load() {
        SkillManager.skillGroupMap.clear();

        //如果文件夹不在 才生成
        if (!(new File(FileUtils.getDataFolder() , "skills").exists())){
            FileUtils.saveResource("skills/示例技能配置.yml", false);
        }

        Map<String, YamlConfiguration> map = FileUtils.loadFiles("skills");

        map.forEach((ymlId, config) -> {
            for (String key : config.getKeys(false)){
                if(SkillManager.skillGroupMap.containsKey(key)){
                    MSLogger.warn("出现重名技能 {} 请注意修改,本次将越过该配置读取", key);
                    continue;
                }
                // 使用 SkillGroupParser 解析
                SkillGroup skillGroup = SkillGroupParser.parse(key, config.getConfigurationSection(key));
                if (skillGroup != null) {
                    SkillManager.skillGroupMap.put(skillGroup.getSkillId(), skillGroup);
                }
            }
        });

        MSLogger.info("加载技能配置 {} 个", SkillManager.skillGroupMap.size());
    }




}
