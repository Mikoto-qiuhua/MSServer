package org.qiuhua.server.module.transaction;

import java.util.List;

/**
 * 一笔扣除的完成结果。
 *
 * @param status 完成状态
 * @param shortages 资产不足时的缺口明细
 * @param deductions 成功时实际扣除的币种及物品明细
 */
public record Result(Status status, List<Shortage> shortages, List<Deduction> deductions) {

    /**
     * 固化结果明细，支持将结果交给其他线程处理。
     */
    public Result {
        shortages = List.copyOf(shortages);
        deductions = List.copyOf(deductions);
    }

    /**
     * 构造没有扣除明细的结束结果，供会话关闭和未预期的执行异常使用。
     *
     * @param status 终止原因
     * @return 对应的失败结果
     */
    public static Result failed(Status status) {
        return new Result(status, List.of(), List.of());
    }

    /**
     * @return 是否已成功扣除全部资产
     */
    public boolean success() {
        return status == Status.SUCCESS;
    }
}
