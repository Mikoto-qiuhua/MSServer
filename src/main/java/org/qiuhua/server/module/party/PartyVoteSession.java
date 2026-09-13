package org.qiuhua.server.module.party;

import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.module.player.RPGPlayer;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 队伍投票会话，属于队伍的通用投票机制，可用于地牢开始前确认、结束地牢投票等场景。
 * <p>
 * 会话自包含全部投票状态：发起者、需要投票的玩家集合、玩家投票结果与最终结果。
 * 投票结果只有两种：{@link Result#AGREED}（全部同意）和 {@link Result#FAILED}（任一反对或超时）。
 * 投票完成时通过 {@link VoteCallback} 回调通知宿主并传递 {@link VoteCallbackData}，宿主负责后续业务逻辑。
 * </p>
 * <p>
 * 超时调度由宿主负责，在超时任务中调用 {@link #onTimeout()} 触发回调。
 * 会话本身不绑定调度器，宿主可以选择合适的调度器（实例调度器或全局调度器）。
 * </p>
 */
public class PartyVoteSession {

    /**
     * 投票结果枚举。
     */
    public enum Result {
        /** 全部同意。 */
        AGREED,
        /** 任一玩家反对或超时。 */
        FAILED
    }

    /**
     * 投票完成回调。
     */
    @FunctionalInterface
    public interface VoteCallback {
        /**
         * 投票完成时调用，每种结果仅回调一次。
         *
         * @param data 投票回调数据
         */
        void onCompleted(@NotNull VoteCallbackData data);
    }

    /**
     * 投票完成后的不可变回调数据。
     */
    public static final class VoteCallbackData {

        /**
         * 所属派对。
         */
        @Getter
        private final PartyData party;

        /**
         * 投票最终结果。
         */
        @Getter
        private final Result result;

        /**
         * 所有需要投票玩家的最终状态，{@code true} 表示同意，{@code false} 表示反对或未投票。
         */
        @Getter
        private final Map<UUID, Boolean> voteResults;

        private VoteCallbackData(@NotNull PartyData party,
                                 @NotNull Result result,
                                 @NotNull Map<UUID, Boolean> voteResults){
            this.party = party;
            this.result = result;
            this.voteResults = Map.copyOf(voteResults);
        }

        /**
         * 判断投票是否通过。
         *
         * @return 全部玩家同意返回 {@code true}
         */
        public boolean isAgreed(){
            return result == Result.AGREED;
        }
    }

    /**
     * 所属队伍。
     */
    @Getter
    private final PartyData party;

    /**
     * 发起投票的玩家。
     */
    @Getter
    private final RPGPlayer initiator;

    /**
     * 需要投票的玩家 UUID 集合。
     * <p>发起者包含在此集合中，同时自动计入投票结果。</p>
     */
    @Getter
    private final Set<UUID> requiredPlayerUuids;

    /**
     * 玩家投票结果映射，{@code true} 表示同意，{@code false} 表示反对，不存在表示未投票。
     */
    @Getter
    private final Map<UUID, Boolean> voteResults;

    /**
     * 投票时限（秒）。
     */
    @Getter
    private final long durationSeconds;

    /**
     * 投票完成回调。
     */
    @Getter
    private final VoteCallback callback;

    /**
     * 投票结果，终止前为 {@code null}，终止后不可修改。
     */
    /**
     * 投票最终结果的原子引用。
     * <p>投票提交与超时任务可能并发到达，只有首个 CAS 成功的调用方可以确定结果并执行回调。</p>
     */
    private final AtomicReference<Result> resultReference = new AtomicReference<>();

    /**
     * 本次投票的消息记录
     */
    @Getter
    private final List<String> message;

    /**
     * 构造投票会话。
     * <p>发起者自动投同意，若全队仅发起者一人则 {@link #checkInitiatorAutoAgree()} 会立即触发回调。</p>
     *
     * @param party               所属队伍
     * @param initiator           发起投票的玩家
     * @param requiredPlayerUuids 需要投票的玩家 UUID 集合
     * @param durationSeconds     投票时限（秒）
     * @param message             投票的原因
     * @param callback            投票完成回调
     */
    public PartyVoteSession(@NotNull PartyData party,
                            @NotNull RPGPlayer initiator,
                            @NotNull Set<UUID> requiredPlayerUuids,
                            long durationSeconds,
                            @NotNull List<String> message,
                            @NotNull VoteCallback callback){
        this.party = party;
        this.initiator = initiator;
        this.requiredPlayerUuids = Set.copyOf(requiredPlayerUuids);
        this.voteResults = new ConcurrentHashMap<>();
        this.voteResults.put(initiator.getUuid(), true);
        this.durationSeconds = durationSeconds;
        this.callback = callback;
        this.message = message;
    }

    /**
     * 判断会话是否已终止。
     *
     * @return 已终止返回 {@code true}
     */
    public boolean isTerminated(){
        return resultReference.get() != null;
    }

    /**
     * 获取已确定的投票结果。
     *
     * @return 投票尚未结束时返回 {@code null}，否则返回不可再变更的最终结果
     */
    @Nullable
    public Result getResult(){
        return resultReference.get();
    }

    /**
     * 玩家提交投票。
     * <p>
     * 同意时累加同意数，全部同意则触发 {@link Result#AGREED} 回调。
     * 反对时直接触发 {@link Result#FAILED} 回调。
     * 会话已终止或玩家不在需要投票集合中时忽略。
     * </p>
     *
     * @param playerId 投票玩家 UUID
     * @param agreed   是否同意
     * @return 触发了回调返回 {@code true}，否则返回 {@code false}
     */
    public boolean vote(@NotNull UUID playerId, boolean agreed){
        if(isTerminated()) return false;
        if(!requiredPlayerUuids.contains(playerId)) return false;

        if(voteResults.putIfAbsent(playerId, agreed) != null) return false;
        if(!agreed) return markResult(Result.FAILED);
        if(requiredPlayerUuids.stream().allMatch(id -> Boolean.TRUE.equals(voteResults.get(id)))){
            return markResult(Result.AGREED);
        }
        return false;
    }

    /**
     * 超时处理，由宿主在超时任务中调用。
     * <p>标记结果为 {@link Result#FAILED} 并触发回调。会话已终止时不生效。</p>
     *
     * @return 触发了回调返回 {@code true}，会话已终止返回 {@code false}
     */
    public boolean onTimeout(){
        return markResult(Result.FAILED);
    }

    /**
     * 检查发起者自动同意后是否已全部同意（单人场景）。
     * <p>构造后由宿主调用，若返回 {@code true} 则已触发回调。</p>
     *
     * @return 已全部同意并触发回调返回 {@code true}
     */
    public boolean checkInitiatorAutoAgree(){
        if(requiredPlayerUuids.stream().allMatch(id -> Boolean.TRUE.equals(voteResults.get(id)))){
            return markResult(Result.AGREED);
        }
        return false;
    }

    /**
     * 标记投票结果并触发回调。
     * <p>使用 CAS 语义保证只有第一次写入生效。</p>
     *
     * @param newResult 投票结果
     * @return 写入成功并触发回调返回 {@code true}，会话已终止返回 {@code false}
     */
    private boolean markResult(@NotNull Result newResult){
        if(!resultReference.compareAndSet(null, newResult)) return false;
        requiredPlayerUuids.forEach(playerId -> voteResults.putIfAbsent(playerId, false));
        callback.onCompleted(new VoteCallbackData(party, newResult, voteResults));
        return true;
    }
}
