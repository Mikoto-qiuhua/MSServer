package org.qiuhua.server.base.transaction;

import java.util.List;

/**
 * 一笔扣除的完成结果。
 */
public record Result(Status status, List<Shortage> shortages, List<Deduction> deductions) {


    public static Result failed(Status status) {
        return new Result(status, List.of(), List.of());
    }

    public boolean success() {
        return status == Status.SUCCESS;
    }
}
