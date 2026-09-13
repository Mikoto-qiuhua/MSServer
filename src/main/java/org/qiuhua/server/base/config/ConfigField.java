package org.qiuhua.server.base.config;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 配置字段注解
 * 用于标记配置类中需要从YAML自动映射的字段
 */
@Retention(RetentionPolicy.RUNTIME)  // 运行时保留
@Target(ElementType.FIELD)           // 只能用在字段上
public @interface ConfigField {

    /**
     * 配置中的key名
     * 如果不指定，则使用字段名
     */
    String value() default "";

    /**
     * 默认值（字符串形式）
     * 当配置中没有该字段时使用
     */
    String defaultValue() default "";
}
