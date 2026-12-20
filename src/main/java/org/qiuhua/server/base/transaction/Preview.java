package org.qiuhua.server.base.transaction;

import java.util.List;

/**
 * 资产的检查结果
 * @param executable 是否通过
 * @param shortages 不足的资产明细
 */
public record Preview(boolean executable, List<Shortage> shortages) {

}
