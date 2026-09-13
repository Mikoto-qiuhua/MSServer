package org.qiuhua.server.module.party;


import lombok.Getter;
import lombok.Setter;
import net.minestom.server.MinecraftServer;
import net.minestom.server.timer.Task;
import net.minestom.server.timer.TaskSchedule;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.module.party.config.PartyConfig;
import org.qiuhua.server.module.party.event.PartyPostEvent;
import org.qiuhua.server.module.party.event.PartyPreEvent;
import org.qiuhua.server.module.party.event.PartyVoteEvent;
import org.qiuhua.server.module.world.instance.DungeonWorldInstance;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.TimeUtils;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public class PartyData {


    /**
     * 队长玩家
     */
    @Getter @Setter
    private RPGPlayer owner;

    /**
     * 成员玩家列表
     */
    @Getter
    private final CopyOnWriteArrayList<RPGPlayer> memberList = new CopyOnWriteArrayList<>();

    /**
     * 被邀请的玩家列表
     * key是玩家对象 value是邀请过期的时间
     */
    private final ConcurrentHashMap<RPGPlayer, Long> inviteMap = new ConcurrentHashMap<>();

    /**
     * 当前活跃的投票会话，无投票时为 {@code null}。
     * <p>投票期间队伍锁定，不允许解散、退出、加入等敏感操作。</p>
     */
    @Getter
    @Nullable
    private volatile PartyVoteSession currentVoteSession;

    /**
     * 队伍是否正在地牢运行中。
     * <p>地牢运行期间队伍锁定，不允许解散、退出、加入等敏感操作。由地牢模块在创建运行时设置为 {@code true}，结算后设置为 {@code false}。</p>
     */
    @Getter @Setter
    private DungeonWorldInstance dungeonWorldInstance;

    /**
     * 投票冷却截止时间戳（毫秒），投票失败后设置。
     * <p>冷却期间不允许再次发起投票。冷却时间由 {@link #startVote} 调用方传入。</p>
     */
    private volatile long voteCooldownUntilMillis;

    public PartyData(RPGPlayer owner){
        this.owner = owner;
        MSLogger.debug(owner, "成功创建一个派对");
    }

    /**
     * 判断队伍是否处于锁定状态（投票中或地牢运行中）。
     * <p>锁定期间不允许解散、退出、加入、邀请等敏感操作。</p>
     *
     * @return 锁定返回 {@code true}
     */
    public boolean isLocked(){
        //投票中
        if(currentVoteSession != null && !currentVoteSession.isTerminated()) {
            String meg = PartyConfig.getMessage("lock", owner);
            if(meg != null && !meg.isEmpty()){
                forEachPlayer(player -> {
                    player.sendTopMessage(5, meg);
                });
            };
            return true;
        }
        //地牢运行中
        if(dungeonWorldInstance != null){
            String meg = PartyConfig.getMessage("lock", owner);
            if(meg != null && !meg.isEmpty()){
                forEachPlayer(player -> {
                    player.sendTopMessage(5, meg);
                });
            };
            return true;
        }
        return false;
    }


    /**
     * 玩家拒绝加入派对
     * @param rpgPlayer
     * @return
     */
    public boolean refuse(RPGPlayer rpgPlayer){
        if(!inviteMap.containsKey(rpgPlayer)) return false;

        PartyPreEvent.Refuse partyPreEvent = new PartyPreEvent.Refuse(rpgPlayer, this);
        MinecraftServer.getGlobalEventHandler().call(partyPreEvent);
        if(partyPreEvent.isCancelled()) return false;

        Long nowTime = TimeUtils.systemTimestamp();
        inviteMap.put(rpgPlayer, nowTime + (PartyConfig.inviteCd * 1000L));

        String meg = PartyConfig.getMessage("refuse", rpgPlayer);
        if(meg != null && !meg.isEmpty()){
            forEachPlayer(player -> {
                player.sendTopMessage(5, meg);
            });
        };

        PartyPostEvent.Refuse partyPostEvent = new PartyPostEvent.Refuse(rpgPlayer, this);
        MinecraftServer.getGlobalEventHandler().call(partyPostEvent);
        MSLogger.debug(rpgPlayer,"拒绝加入 {} 的派对,邀请过期剩余时间 {}s", owner.getUsername(), (inviteMap.get(rpgPlayer) - nowTime)/1000);
        return true;
    }

    /**
     * 加入派对
     * @param rpgPlayer
     * @return
     */
    public boolean join(RPGPlayer rpgPlayer){
        if(isLocked()){
            MSLogger.debug(rpgPlayer, "派对已锁定,无法加入 {} 的派对", owner.getUsername());
            return false;
        }

        if(getSize() >= PartyConfig.size) return false;

        if(memberList.contains(rpgPlayer) || rpgPlayer == owner) return false;

        PartyPreEvent.Join partyPreEvent = new PartyPreEvent.Join(rpgPlayer, this);
        MinecraftServer.getGlobalEventHandler().call(partyPreEvent);
        if(partyPreEvent.isCancelled()) return false;

        //处理玩家可能已经在其他派对的情况
        PartyData oldParty = rpgPlayer.getPartyData();
        if (oldParty != null && oldParty != this) {
            if (!oldParty.leave(rpgPlayer)) {
                return false;
            }
        }

        rpgPlayer.setPartyData(this);
        memberList.add(rpgPlayer);

        PartyPostEvent.Join partyPostEvent = new PartyPostEvent.Join(rpgPlayer, this);
        MinecraftServer.getGlobalEventHandler().call(partyPostEvent);

        String meg = PartyConfig.getMessage("join", rpgPlayer);
        if(meg != null && !meg.isEmpty()){
            forEachPlayer(player -> {
                if(player == rpgPlayer) return;
                player.sendTopMessage(5, meg);
            });
        };

        MSLogger.debug(rpgPlayer, "加入 {} 的派对", owner.getUsername());
        return true;
    }

    /**
     * 邀请目标玩家加入派对
     * @param rpgPlayer
     * @return
     */
    public boolean inviteJoin(RPGPlayer rpgPlayer){
        if(isLocked()){
            MSLogger.debug("派对已锁定,无法邀请玩家 {} 加入 {} 的派对", rpgPlayer.getUsername(), owner.getUsername());
            return false;
        }
        if(rpgPlayer == owner || memberList.contains(rpgPlayer)) return false;

        if(getSize() >= PartyConfig.size) return false;

        PartyPreEvent.Invite partyPreEvent = new PartyPreEvent.Invite(rpgPlayer, this);
        MinecraftServer.getGlobalEventHandler().call(partyPreEvent);
        if(partyPreEvent.isCancelled()) return false;

        Long nowTime = TimeUtils.systemTimestamp();
        //检查邀请是否过期
        if(!inviteMap.containsKey(rpgPlayer) || nowTime > inviteMap.get(rpgPlayer)){
            inviteMap.put(rpgPlayer, nowTime + (PartyConfig.inviteTime * 1000L));
            PartyPostEvent.Invite partyPostEvent = new PartyPostEvent.Invite(rpgPlayer, this);
            MinecraftServer.getGlobalEventHandler().call(partyPostEvent);

            String meg = PartyConfig.getMessage("invite", rpgPlayer);
            if(meg != null && !meg.isEmpty()){
                forEachPlayer(player -> {
                    player.sendTopMessage(5, meg);
                });
            };

            MSLogger.debug("成功邀请玩家 {} 加入 {} 的派对", rpgPlayer.getUsername(), owner.getUsername());
            return true;
        }

        String meg = PartyConfig.getMessage("inviteCd", rpgPlayer);
        if(meg != null && !meg.isEmpty()){
            forEachPlayer(player -> {
                player.sendTopMessage(5, meg);
            });
        };

        MSLogger.debug("无法邀请玩家 {} 加入 {} 的派对,邀请过期剩余时间 {}s", rpgPlayer.getUsername(), owner.getUsername(), (inviteMap.get(rpgPlayer) - nowTime)/1000);
        return false;
    }

    /**
     * 离开派对
     * 如果是队长 那则解散
     * @param rpgPlayer
     * @return
     */
    public boolean leave(RPGPlayer rpgPlayer){
        if(isLocked()){
            MSLogger.debug(rpgPlayer,"派对已锁定,无法离开 {} 的派对", owner.getUsername());
            return false;
        }

        //队长离开则解散整个队伍
        if(rpgPlayer == owner){
            disband();
            return true;
        }

        if(!memberList.contains(rpgPlayer)) return false;

        PartyPreEvent.Leave partyPreEvent = new PartyPreEvent.Leave(rpgPlayer, this);
        MinecraftServer.getGlobalEventHandler().call(partyPreEvent);
        if(partyPreEvent.isCancelled()) return false;

        memberList.remove(rpgPlayer);
        rpgPlayer.setPartyData(null);

        PartyPostEvent.Leave partyPostEvent = new PartyPostEvent.Leave(rpgPlayer, this);
        MinecraftServer.getGlobalEventHandler().call(partyPostEvent);

        String meg = PartyConfig.getMessage("leave", rpgPlayer);
        if(meg != null && !meg.isEmpty()){
            forEachPlayer(player -> {
                player.sendTopMessage(5, meg);
            });
        };

        MSLogger.debug(rpgPlayer, "已离开 {} 的派对", owner.getUsername());
        return true;
    }

    public boolean leave(UUID uuid){
        RPGPlayer rpgPlayer = memberList.stream().filter(p -> p.getUuid().equals(uuid)).findFirst().orElse(null);
        return leave(rpgPlayer);
    }




    /**
     * 解散派对
     */
    public void disband(){
        if(isLocked()){
            MSLogger.debug("派对已锁定,无法解散 {} 的派对", owner.getUsername());
            return;
        }

        PartyPreEvent partyPreEvent = new PartyPreEvent.Disband(owner, this);
        MinecraftServer.getGlobalEventHandler().call(partyPreEvent);
        if(partyPreEvent.isCancelled()) return;

        String meg = PartyConfig.getMessage("disband", owner);
        if(meg != null && !meg.isEmpty()){
            forEachPlayer(player -> {
                player.sendTopMessage(5, meg);
            });
        };

        //清理所有成员的队伍引用
        for(RPGPlayer member : memberList){
            member.setPartyData(null);
        }
        owner.setPartyData(null);
        memberList.clear();
        inviteMap.clear();

        PartyPostEvent partyPostEvent = new PartyPostEvent.Disband(owner, this);
        MinecraftServer.getGlobalEventHandler().call(partyPostEvent);

        MSLogger.debug("玩家 {} 的派对已解散", owner.getUsername());
    }




    /**
     * 获取全部玩家 第一个为主人
     * @return
     */
    public List<RPGPlayer> getPlayer(){
        List<RPGPlayer> playerList = new ArrayList<>();
        playerList.add(owner);
        playerList.addAll(memberList);
        return playerList;
    }



    /**
     * 获取派对当前的大小
     * @return
     */
    public Integer getSize(){
        return memberList.size()+1;
    }


    // ==================== 投票机制 ====================

    /**
     * 发起一次队伍投票，投票结果通过回调通知调用方。
     * <p>
     * 校验锁定状态与冷却后创建 {@link PartyVoteSession}，
     * 并通过全局调度器调度超时任务。发起者自动投同意，单人队伍立即触发回调。
     * </p>
     * <p>投票期间队伍自动锁定，不允许解散、退出、加入等敏感操作。投票失败后设置冷却。</p>
     *
     * @param initiator       发起投票的玩家
     * @param durationSeconds 投票时限（秒），超时视为失败
     * @param cooldownSeconds 投票失败后的冷却时间（秒），冷却期间不允许再次发起投票
     * @param message         本次投票的消息
     * @param callback        投票完成回调，传递投票回调数据
     * @return 创建的投票会话，校验失败返回 {@code null}
     */
    @Nullable
    public PartyVoteSession startVote(@NotNull RPGPlayer initiator,
                                        long durationSeconds,
                                        long cooldownSeconds,
                                        @NotNull List<String> message,
                                        @NotNull PartyVoteSession.VoteCallback callback){
        //校验发起者是否在队伍中
        if(!getPlayer().contains(initiator)){
            MSLogger.debug(initiator, "玩家不在队伍中,无法发起投票");
            return null;
        }

        //已有进行中的投票，一次只能触发一个投票
        if(currentVoteSession != null && !currentVoteSession.isTerminated()){
            MSLogger.debug(initiator, "队伍已有进行中的投票,无法再次发起");
            return null;
        }

        //检查冷却
        long now = TimeUtils.currentTimestamp();
        if(voteCooldownUntilMillis > now){
            MSLogger.debug(initiator, "投票冷却中,剩余 {} 秒", (voteCooldownUntilMillis - now) / 1000);
            return null;
        }

        //收集全队在线玩家 UUID
        Set<UUID> requiredUuids = new HashSet<>();
        for(RPGPlayer player : getPlayer()){
            if(player.isOnline()){
                requiredUuids.add(player.getUuid());
            }
        }
        if(requiredUuids.isEmpty()){
            return null;
        }

        //超时任务引用持有数组，回调中取消
        Task[] taskHolder = new Task[1];
        PartyVoteSession[] sessionHolder = new PartyVoteSession[1];

        //创建投票会话，包装回调以处理冷却、取消超时任务与清理
        PartyVoteSession session = new PartyVoteSession(this, initiator, requiredUuids, durationSeconds, message, data -> {
            logVoteResult(data);
            if(!data.isAgreed()){
                //投票失败，设置冷却
                voteCooldownUntilMillis = TimeUtils.currentTimestamp() + cooldownSeconds * 1000;
            }
            //取消超时任务（投票提前完成时）
            if(taskHolder[0] != null && taskHolder[0].isAlive()){
                taskHolder[0].cancel();
            }
            PartyVoteEvent.End partyVoteEndEvent = new PartyVoteEvent.End(data.getParty().getOwner(), this, sessionHolder[0]);
            MinecraftServer.getGlobalEventHandler().call(partyVoteEndEvent);
            currentVoteSession = null;
            callback.onCompleted(data);
        });
        sessionHolder[0] = session;
        this.currentVoteSession = session;

        MSLogger.debug(initiator, "发起队伍投票,需投票 {} 人 时限 {} 秒", requiredUuids.size(), durationSeconds);

        //调度超时任务（使用全局调度器，因为投票不绑定世界实例，发起者离线后仍可正常触发）
        taskHolder[0] = MinecraftServer.getSchedulerManager().buildTask(session::onTimeout)
                .delay(TaskSchedule.seconds(durationSeconds))
                .schedule();

        PartyVoteEvent.Start partyVoteEvent = new PartyVoteEvent.Start(initiator, this, session);
        MinecraftServer.getGlobalEventHandler().call(partyVoteEvent);

        //发起者自动同意，检查是否已全部同意（单人队伍）
        session.checkInitiatorAutoAgree();

        return session;
    }

    /**
     * 玩家提交队伍投票。
     *
     * @param player 投票玩家
     * @param agreed 是否同意
     */
    public void vote(@NotNull RPGPlayer player, boolean agreed){
        PartyVoteSession session = currentVoteSession;
        if(session == null || session.isTerminated()) return;

        //已投票的玩家无法再次投票
        if(session.getVoteResults().containsKey(player.getUuid())) return;

        PartyVoteEvent.Vote partyVoteEvent = new PartyVoteEvent.Vote(player, this, session, agreed);
        MinecraftServer.getGlobalEventHandler().call(partyVoteEvent);
        session.vote(player.getUuid(), partyVoteEvent.isVote());
    }

    /**
     * 在控制台记录投票最终结果和每名需要投票玩家的状态。
     *
     * @param data 投票回调数据
     */
    private void logVoteResult(@NotNull PartyVoteSession.VoteCallbackData data){
        String result = data.isAgreed() ? "通过" : "失败";
        MSLogger.debug(owner ,"队伍投票结束,结果 {}", result);
        for(RPGPlayer player : getPlayer()){
            UUID playerUuid = player.getUuid();
            if(!data.getVoteResults().containsKey(playerUuid)) continue;
            MSLogger.debug(owner, "队伍投票玩家 {}：{}", player.getUsername(), Boolean.TRUE.equals(data.getVoteResults().get(playerUuid)) ? "同意" : "拒绝");
        }
    }


    /**
     * 给当前队伍内每个玩家执行操作
     * @param operation
     */
    public void forEachPlayer(Consumer<RPGPlayer> operation) {
        for (RPGPlayer p : getPlayer()) {
            operation.accept(p);
        }
    }

}
