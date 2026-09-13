package org.qiuhua.server.base.config;
import org.qiuhua.server.utils.logger.MSLogger;

import java.lang.reflect.Field;
import java.util.*;

/**
 * 配置映射工具类
 * 负责将YAML的Map数据自动填充到对象中
 */
public class ConfigMapper {

    /**
     * 将Map配置映射到对象
     *
     * @param map 从YAML读取的配置Map（可能为null）
     * @param targetClass 目标类的Class对象
     * @return 填充后的对象，永远不会返回null
     */
    public static <T> T mapToClass(Map<String, Object> map, Class<T> targetClass) {
        //如果map为null，使用空Map
        if(map == null){
            map = new HashMap<>();
        }

        try {
            //创建目标类的实例
            T instance = targetClass.getDeclaredConstructor().newInstance();

            //递归获取所有父类字段
            List<Field> allFields = new ArrayList<>();
            Class<?> currentClass = targetClass;
            while (currentClass != null && currentClass != Object.class) {
                Collections.addAll(allFields, currentClass.getDeclaredFields());
                currentClass = currentClass.getSuperclass();
            }

            for (Field field : allFields) {
                ConfigField annotation = field.getAnnotation(ConfigField.class);

                //跳过没有注解的字段
                if(annotation == null) {
                    continue;
                }

                //确定配置中的key名称
                String configKey = getConfigKey(field, annotation);

                //从Map中获取值
                Object value = map.get(configKey);

                //如果Map中没有值，尝试使用默认值
                if (value == null){
                    String defaultValueStr = annotation.defaultValue();
                    if(!defaultValueStr.isEmpty()){
                        value = convertStringToValue(defaultValueStr, field.getType());
                    }else{
                        //没有默认值，跳过此字段（保持字段的初始值）
                        continue;
                    }
                }

                //转换值为字段所需的类型
                Object convertedValue = convertValueToFieldType(value, field.getType());

                //设置字段值（处理private字段）
                field.setAccessible(true);
                field.set(instance, convertedValue);
            }
            return instance;

        } catch (Exception e) {
            MSLogger.error("{} 配置映射失败", e, targetClass.getSimpleName());
            throw new RuntimeException(targetClass.getSimpleName() + " 配置映射失败", e);
        }
    }

    /**
     * 获取配置中的key名称
     */
    private static String getConfigKey(Field field, ConfigField annotation) {
        String key = annotation.value();
        if (key == null || key.isEmpty()) {
            key = field.getName();  // 使用字段名
        }
        return key;
    }

    /**
     * 将值转换为字段所需的类型
     */
    private static Object convertValueToFieldType(Object value, Class<?> targetType) {
        if (value == null) {
            return null;
        }

        // int / Integer
        if (targetType == int.class || targetType == Integer.class) {
            if (value instanceof Number) {
                return ((Number) value).intValue();
            }
            return Integer.parseInt(value.toString());
        }

        // long / Long
        if (targetType == long.class || targetType == Long.class) {
            if (value instanceof Number) {
                return ((Number) value).longValue();
            }
            return Long.parseLong(value.toString());
        }

        // double / Double
        if (targetType == double.class || targetType == Double.class) {
            if (value instanceof Number) {
                return ((Number) value).doubleValue();
            }
            return Double.parseDouble(value.toString());
        }

        // float / Float
        if (targetType == float.class || targetType == Float.class) {
            if (value instanceof Number) {
                return ((Number) value).floatValue();
            }
            return Float.parseFloat(value.toString());
        }

        // boolean / Boolean
        if (targetType == boolean.class || targetType == Boolean.class) {
            if (value instanceof Boolean) {
                return value;
            }
            if (value instanceof Number) {
                return ((Number) value).intValue() != 0;
            }
            String str = value.toString().toLowerCase();
            return str.equals("true") || str.equals("yes") || str.equals("1");
        }

        // String
        if (targetType == String.class) {
            return value.toString();
        }

        // List
        if (List.class.isAssignableFrom(targetType)) {
            if (value instanceof List) {
                return value;
            }
            return Collections.singletonList(value.toString());
        }

        // Map
        if (Map.class.isAssignableFrom(targetType)) {
            if (value instanceof Map) {
                return value;
            }
            return new HashMap<>();
        }

        // 其他类型直接返回
        return value;
    }

    /**
     * 将字符串默认值转换为对应的类型
     */
    private static Object convertStringToValue(String str, Class<?> targetType) {
        if (str == null || str.isEmpty()) {
            return getDefaultValueForType(targetType);
        }

        try {
            if (targetType == int.class || targetType == Integer.class) {
                return Integer.parseInt(str);
            }
            if (targetType == long.class || targetType == Long.class) {
                return Long.parseLong(str);
            }
            if (targetType == double.class || targetType == Double.class) {
                return Double.parseDouble(str);
            }
            if (targetType == float.class || targetType == Float.class) {
                return Float.parseFloat(str);
            }
            if (targetType == boolean.class || targetType == Boolean.class) {
                return Boolean.parseBoolean(str);
            }
        } catch (NumberFormatException e) {
            // 转换失败，返回默认值
            return getDefaultValueForType(targetType);
        }

        return str;
    }

    /**
     * 获取类型的默认值
     */
    private static Object getDefaultValueForType(Class<?> type) {
        if (type == int.class || type == Integer.class) return 0;
        if (type == long.class || type == Long.class) return 0L;
        if (type == double.class || type == Double.class) return 0.0;
        if (type == float.class || type == Float.class) return 0.0f;
        if (type == boolean.class || type == Boolean.class) return false;
        if (type == String.class) return "";
        return null;
    }
}