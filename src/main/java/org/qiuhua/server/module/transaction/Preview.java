package org.qiuhua.server.module.transaction;

import java.util.List;

/**
 * 只读预检结果，只对检查时的资产状态有效。
 *
 * @param executable 按当前状态是否可以执行本次扣除
 * @param shortages 费用缺口明细
 */
public record Preview(boolean executable, List<Shortage> shortages) {

    public Preview {
        shortages = List.copyOf(shortages);
    }
}
