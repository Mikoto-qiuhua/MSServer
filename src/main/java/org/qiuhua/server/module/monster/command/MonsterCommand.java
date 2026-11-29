package org.qiuhua.server.module.monster.command;

import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentString;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import org.qiuhua.server.base.command.AbstractCommand;
import org.qiuhua.server.base.entity.monster.AbstractMonsterEntity;
import org.qiuhua.server.module.monster.MonsterManager;
import org.qiuhua.server.module.monster.config.MonsterFileConfig;
import org.qiuhua.server.module.player.RPGPlayer;


public class MonsterCommand extends AbstractCommand {



    public MonsterCommand() {
        super("MonsterSystem", "monster");
        addCommand(new Create(), "创建怪物");
    }




    private static class Create extends Command{

        public Create() {
            super("create");
            ArgumentString monsterId = ArgumentType.String("monsterId");
            monsterId.setSuggestionCallback((commandSender, commandContext, suggestion) -> {
                MonsterFileConfig.monsterConfigTemplates.keySet().forEach(key -> {
                    suggestion.addEntry(AbstractCommand.createStringSuggestion(key));
                });
            });


            ArgumentString level = ArgumentType.String("level");
            level.setSuggestionCallback((commandSender, commandContext, suggestion) -> {
                suggestion.addEntry(new SuggestionEntry("1"));
                suggestion.addEntry(new SuggestionEntry("2"));
                suggestion.addEntry(new SuggestionEntry("5"));
                suggestion.addEntry(new SuggestionEntry("10"));
            });
            monsterId.setDefaultValue("");
            level.setDefaultValue("");

            addSyntax((sender, context) -> {
                if(sender instanceof RPGPlayer rpgPlayer){
                    String a = context.get(monsterId);
                    String b = context.get(level);
                    if(!a.isEmpty()){
                        AbstractMonsterEntity<?> abstractMonsterEntity = MonsterManager.getMonsterEntity(a);
                        if(abstractMonsterEntity != null){
                            if(!b.isEmpty()){
                                abstractMonsterEntity.setLevel(Integer.parseInt(b));
                            }
                            abstractMonsterEntity.setInstance(rpgPlayer.getInstance(), rpgPlayer.getPosition());
                        }
                    }
                }
            }, monsterId, level);
        }

    }















}
