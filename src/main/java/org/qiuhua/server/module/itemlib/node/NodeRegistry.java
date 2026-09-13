package org.qiuhua.server.module.itemlib.node;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 节点类型注册表。
 */
public class NodeRegistry {

    /**
     * 已注册的节点解析器。
     */
    private final Map<String, NodeParser> parsers = new LinkedHashMap<>();

    /**
     * 注册节点解析器。
     *
     * @param type 节点类型
     * @param parser 节点解析器
     */
    public void register(String type, NodeParser parser) {
        if (type == null || type.isEmpty() || parser == null) {
            throw new IllegalArgumentException("节点类型和解析器不能为空");
        }
        parsers.put(normalizeType(type), parser);
    }

    /**
     * 获取节点解析器。
     *
     * @param type 节点类型
     * @return 节点解析器，不存在时返回 null
     */
    public NodeParser getParser(String type) {
        return type == null ? null : parsers.get(normalizeType(type));
    }

    private String normalizeType(String type) {
        return type.toLowerCase(Locale.ROOT);
    }
}
