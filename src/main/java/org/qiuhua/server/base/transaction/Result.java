package org.qiuhua.server.base.transaction;

import java.util.List;

/**
 * 一笔扣除的完成结果
 * @param status 完成状态
 * @param shortages 失败的明细
 * @param operates 操作成功的明细
 */
public record Result(Status status, List<Shortage> shortages, List<Operate> operates) {

    public static Result failed(Status status) {
        return new Result(status, List.of(), List.of());
    }

    public boolean success() {
        return status == Status.SUCCESS;
    }
}
