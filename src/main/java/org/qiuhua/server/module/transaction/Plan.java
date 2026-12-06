package org.qiuhua.server.module.transaction;

import java.util.List;

/**
 * 一次正式扣除的完整计划。
 *
 * <p>拒绝时变更列表为空；成功时包含每个实际槽位和币种的唯一变更，以及提交后统一发布的通知。</p>
 */
final class Plan {

    private final Status rejection;
    private final List<Shortage> shortages;
    private final List<Deduction> deductions;
    private final List<AssetChange> changes;
    private final List<Runnable> publications;

    private Plan(Status rejection, List<Shortage> shortages, List<Deduction> deductions,
                 List<AssetChange> changes, List<Runnable> publications) {
        this.rejection = rejection;
        this.shortages = shortages;
        this.deductions = deductions;
        this.changes = changes;
        this.publications = publications;
    }

    /**
     * 创建一个拒绝计划。
     *
     * @param status 拒绝原因
     * @param shortages 缺口明细
     * @return 不包含任何变更的计划
     */
    static Plan rejected(Status status, List<Shortage> shortages) {
        return new Plan(status, List.copyOf(shortages), List.of(), List.of(), List.of());
    }

    /**
     * 创建一个可提交计划。
     *
     * @param changes 待应用的内存变更
     * @param publications 提交后的通知动作
     * @param deductions 实际扣除明细
     * @return 可提交计划
     */
    static Plan success(List<AssetChange> changes, List<Runnable> publications, List<Deduction> deductions) {
        return new Plan(null, List.of(), List.copyOf(deductions), List.copyOf(changes), List.copyOf(publications));
    }

    /**
     * @return 校验与分配是否都通过
     */
    boolean ready() {
        return rejection == null;
    }

    /**
     * @return 缺口明细
     */
    List<Shortage> shortages() {
        return shortages;
    }

    /**
     * @return 待提交的内存变更
     */
    List<AssetChange> changes() {
        return changes;
    }

    /**
     * @return 拒绝结果或与计划对应的成功明细
     */
    Result result() {
        if (rejection != null) {
            return new Result(rejection, shortages, List.of());
        }
        return new Result(Status.SUCCESS, List.of(), deductions);
    }

    /**
     * 在提交成功后通知客户端及监听器。
     */
    void publishChanges() {
        for (Runnable publication : publications) {
            publication.run();
        }
    }
}
