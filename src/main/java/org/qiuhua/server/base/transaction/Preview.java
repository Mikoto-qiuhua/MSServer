package org.qiuhua.server.base.transaction;

import java.util.List;

/**
 * 资产的检查结果
 */
public record Preview(boolean executable, List<Shortage> shortages) {

}
