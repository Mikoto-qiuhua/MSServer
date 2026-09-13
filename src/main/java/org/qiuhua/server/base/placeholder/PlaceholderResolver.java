package org.qiuhua.server.base.placeholder;

import java.util.Map;

import net.minestom.server.entity.Entity;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.module.placeholder.ParsedPlaceholder;
import org.qiuhua.server.module.placeholder.PlaceholderResult;

/**
 * 占位符解析器。
 */
@FunctionalInterface
public interface PlaceholderResolver {

    /**
     * 解析一个占位符。
     *
     * @param caster 施法者，可为空
     * @param target 当前目标，可为空
     * @param variables 变量
     * @param placeholder 已拆分的占位符
     * @return 解析结果
     */
    PlaceholderResult resolve(@Nullable Entity caster, @Nullable Entity target, Map<String, Object> variables,
                              ParsedPlaceholder placeholder);
}
