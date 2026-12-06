package org.qiuhua.server.module.transaction;

/**
 * 一处已经完成校验的内存变更。
 *
 * @param apply 写入预先构造的新值
 * @param restore 写回原值，能覆盖写入中途发生的异常
 */
record AssetChange(Runnable apply, Runnable restore) {
}
