package org.qiuhua.server.module.skill.command;

import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentString;
import net.minestom.server.command.builder.arguments.ArgumentType;
import org.qiuhua.server.base.command.AbstractCommand;
import org.qiuhua.server.base.entity.monster.AbstractMonsterEntity;
import org.qiuhua.server.module.monster.MonsterManager;
import org.qiuhua.server.module.monster.config.MonsterFileConfig;
import org.qiuhua.server.module.player.PlayerState;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.skill.SkillManager;


public class SkillCommand extends AbstractCommand {



    public SkillCommand() {
        super("SkillSystem", "skill");
        addCommand(new Cast(), "由自身/指定玩家释放指定技能");
    }




    private static class Cast extends Command{

        public Cast() {
            super("cast");
            ArgumentString skillId = ArgumentType.String("skillId");
            skillId.setSuggestionCallback((commandSender, commandContext, suggestion) -> {
                SkillManager.skillGroupMap.keySet().forEach(key -> {
                    suggestion.addEntry(AbstractCommand.createStringSuggestion(key));
                });
            });


            skillId.setDefaultValue("");
            ArgumentString playerName = AbstractCommand.createPlayerNameArgument();


            addSyntax((sender, context) -> {
                RPGPlayer targetPlayer = AbstractCommand.resolveTargetPlayer(sender, context, playerName);
                if (targetPlayer == null || targetPlayer.getPlayerState() != PlayerState.Ready) {
                    return;
                }
                String skill = context.get(skillId);
                if(!skill.isEmpty()){
                    SkillManager.castSkill(skill, targetPlayer, targetPlayer, targetPlayer);
                }
            }, skillId, playerName);
        }

    }















}
