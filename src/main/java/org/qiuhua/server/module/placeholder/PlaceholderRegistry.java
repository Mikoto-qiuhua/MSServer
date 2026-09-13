package org.qiuhua.server.module.placeholder;

import org.qiuhua.server.base.placeholder.PlaceholderResolver;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

/**
 * 占位符注册表。
 */
public class PlaceholderRegistry {

    private final Map<String, PlaceholderResolver> exactResolvers = new HashMap<>();
    private final Map<String, PlaceholderResolver> prefixResolvers = new HashMap<>();
    private boolean frozen;

    /**
     * 注册精确路径解析器。
     *
     * @param path 占位符路径
     * @param resolver 解析器
     */
    public void registerExact(String path, PlaceholderResolver resolver) {
        checkMutable();
        if (exactResolvers.putIfAbsent(path, resolver) != null) {
            throw new IllegalArgumentException("重复注册精确占位符: " + path);
        }
    }

    /**
     * 注册路径前缀解析器。
     *
     * @param prefix 占位符路径前缀
     * @param resolver 解析器
     */
    public void registerPrefix(String prefix, PlaceholderResolver resolver) {
        checkMutable();
        if (prefixResolvers.putIfAbsent(prefix, resolver) != null) {
            throw new IllegalArgumentException("重复注册前缀占位符: " + prefix);
        }
    }

    /**
     * 查找路径对应的解析器。
     *
     * @param path 占位符路径
     * @return 匹配的解析器；不存在时返回 null
     */
    public PlaceholderResolver findResolver(String path) {
        PlaceholderResolver exactResolver = exactResolvers.get(path);
        if (exactResolver != null) {
            return exactResolver;
        }
        return prefixResolvers.entrySet().stream()
                .filter(entry -> path.startsWith(entry.getKey()))
                .max(Map.Entry.comparingByKey(Comparator.comparingInt(String::length)))
                .map(Map.Entry::getValue)
                .orElse(null);
    }

    /**
     * 冻结注册表，禁止继续注册。
     */
    public void freeze() {
        frozen = true;
    }

    private void checkMutable() {
        if (frozen) {
            throw new IllegalStateException("占位符注册表已冻结");
        }
    }
}
