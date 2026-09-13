package org.qiuhua.server.module.placeholder;

/**
 * 占位符解析结果。
 *
 * @param value 解析出的文本；未解析时为 null
 */
public record PlaceholderResult(String value) {

    /**
     * 创建已解析结果。
     *
     * @param value 解析文本
     * @return 已解析结果
     */
    public static PlaceholderResult resolved(String value) {
        return new PlaceholderResult(value);
    }

    /**
     * 创建未解析结果。
     *
     * @return 未解析结果
     */
    public static PlaceholderResult unresolved() {
        return new PlaceholderResult(null);
    }

    /**
     * 判断是否已解析。
     *
     * @return 已解析时为 true
     */
    public boolean isResolved() {
        return value != null;
    }
}
