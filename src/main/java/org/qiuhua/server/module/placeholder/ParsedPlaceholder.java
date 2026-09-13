package org.qiuhua.server.module.placeholder;

import java.util.Map;

/**
 * 已拆分的占位符。
 *
 * @param raw 原始占位符文本
 * @param path 占位符路径
 * @param attributes 占位符属性
 */
public record ParsedPlaceholder(String raw, String path, Map<String, String> attributes) {
}
