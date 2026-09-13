package org.qiuhua.server.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.coordinate.Pos;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class StringUtils {

    @Nullable
    public static Boolean stringToBoolean(String string) {
        try {
            return Boolean.parseBoolean(string);
        } catch (NumberFormatException e) {
            return null;
        }
    }


    @Nullable
    public static Integer stringToInt(String string) {
        try {
            return Integer.parseInt(string);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Nullable
    public static Float stringToFloat(String string) {
        try {
            return Float.parseFloat(string);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Nullable
    public static Double stringToDouble(String string) {
        try {
            return Double.parseDouble(string);
        } catch (NumberFormatException e) {
            return null;
        }
    }


    /**
     * 将字符串转换成Component
     * @param string
     * @return
     */
    public static Component stringToComponent(String string){
        if (string == null || string.isEmpty()) {
            return Component.empty();
        }
        TextComponent.Builder builder = Component.text();
        StringBuilder text = new StringBuilder();
        TextColor color = null;
        for (int index = 0; index < string.length(); index++) {
            char character = string.charAt(index);
            if (character != '§' || index + 1 >= string.length()) {
                text.append(character);
                continue;
            }
            TextColor nextColor = legacyColor(string, index);
            if (nextColor == null) {
                text.append(character);
                continue;
            }
            if (!text.isEmpty()) {
                builder.append(Component.text(text.toString(), color));
                text.setLength(0);
            }
            color = nextColor;
            index += string.charAt(index + 1) == 'x' || string.charAt(index + 1) == 'X' ? 13 : 1;
        }
        if (!text.isEmpty()) {
            builder.append(Component.text(text.toString(), color));
        }
        return builder.build();
    }

    private static TextColor legacyColor(String text, int index) {
        char code = Character.toLowerCase(text.charAt(index + 1));
        if (code == 'x' && index + 13 < text.length()) {
            StringBuilder hex = new StringBuilder(6);
            for (int offset = 0; offset < 6; offset++) {
                int colorIndex = index + 2 + offset * 2;
                if (text.charAt(colorIndex) != '§') {
                    return null;
                }
                hex.append(text.charAt(colorIndex + 1));
            }
            return TextColor.fromHexString("#" + hex);
        }
        return NamedTextColor.NAMES.value(String.valueOf(code));
    }


    /**
     * 将字符串列表转换成 Component列表
     * @param list
     * @return
     */
    public static List<Component> stringToComponent(List<String> list){
        return list.stream()
                .map(StringUtils::stringToComponent)
                .collect(Collectors.toList());
    }


    /**
     * 将&的颜色代码转换成§
     * @param str 需要转换的字符串
     * @return 转换的结果
     */
    public static String colorCodeConversion(String str) {
        return str.replaceAll("&", "§");
    }

    /**
     * 将列表中全部字符串的&颜色代码转换成§
     * @param strList 需要转换颜色代码的字符串列表
     * @return 转换后的字符串列表
     */
    public static List<String> colorCodeConversion(List<String> strList) {
        List<String> convertedList = new ArrayList<>();
        for (String str : strList) {
            convertedList.add(colorCodeConversion(str));
        }
        return convertedList;
    }


    /**
     * 去除全部颜色代码
     * @param str 需要去除的字符串
     * @return 去除后的结果
     */
    public static String removeColorCode(String str) {
        return str.replaceAll("(?i)§[0-9a-fk-orx]", "");
    }

    /**
     * 去除列表中全部字符串的颜色代码
     * @param strList 需要去除颜色代码的字符串列表
     * @return 去除颜色代码后的字符串列表
     */
    public static List<String> removeColorCode(List<String> strList) {
        List<String> cleanedList = new ArrayList<>();
        for (String str : strList) {
            cleanedList.add(removeColorCode(str));
        }
        return cleanedList;
    }


    /**
     * 批量替换指定字符
     * @param textList 需要替换的字符串
     * @param replacements 替换的键对值  key是要替换的字符 value是替换后的
     * @return 返回替换完成的列表
     */
    public static List<String> replacePlaceholders(List<String> textList, Map<String, String> replacements) {
        return textList.stream()
                .map(s -> {
                    for (Map.Entry<String, String> entry : replacements.entrySet()) {
                        s = s.replace(entry.getKey(), entry.getValue());
                    }
                    return s;
                })
                .collect(Collectors.toList());
    }

    /**
     * 替换指定字符
     * @param text 需要替换的字符串
     * @param replacements 替换的键值对,key是要替换的字符,value是替换后的字符
     * @return 返回替换完成的字符串
     */
    public static String replacePlaceholders(String text, Map<String, String> replacements) {
        for (Map.Entry<String, String> entry : replacements.entrySet()) {
            text = text.replace(entry.getKey(), entry.getValue());
        }
        return text;
    }


    /**
     * 解析 x,y,z,yaw,pitch 格式的坐标字符串。
     *
     * @param string 坐标字符串
     * @return 解析后的坐标，输入为空时返回 null
     */
    @Nullable
    public static Pos parsePosition(String string) {
        if (string == null || string.trim().isEmpty()) {
            return null;
        }
        String[] parts = string.split(",");
        double x = parts.length > 0 && !parts[0].trim().isEmpty() ? Double.parseDouble(parts[0].trim()) : 0.0;
        double y = parts.length > 1 && !parts[1].trim().isEmpty() ? Double.parseDouble(parts[1].trim()) : 0.0;
        double z = parts.length > 2 && !parts[2].trim().isEmpty() ? Double.parseDouble(parts[2].trim()) : 0.0;
        float yaw = parts.length > 3 && !parts[3].trim().isEmpty() ? Float.parseFloat(parts[3].trim()) : 0.0f;
        float pitch = parts.length > 4 && !parts[4].trim().isEmpty() ? Float.parseFloat(parts[4].trim()) : 0.0f;
        return new Pos(x, y, z, yaw, pitch);
    }


}
