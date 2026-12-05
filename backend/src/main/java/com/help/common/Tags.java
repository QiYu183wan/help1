package com.help.common;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 需求/技能标签在数据库中以英文逗号分隔存储，接口统一使用字符串数组。
 */
public final class Tags {

    private Tags() {
    }

    public static List<String> split(String value) {
        List<String> result = new ArrayList<>();
        if (value == null || value.isBlank()) {
            return result;
        }
        for (String part : value.split(",")) {
            String tag = part.trim();
            if (!tag.isEmpty()) {
                result.add(tag);
            }
        }
        return result;
    }

    public static List<String> normalize(List<String> values) {
        if (values == null) {
            return List.of();
        }
        Set<String> unique = new LinkedHashSet<>();
        for (String value : values) {
            if (value == null) {
                continue;
            }
            String tag = value.trim();
            if (!tag.isEmpty()) {
                unique.add(tag);
            }
        }
        return new ArrayList<>(unique);
    }

    public static String join(List<String> values) {
        List<String> normalized = normalize(values);
        return normalized.isEmpty() ? null : String.join(",", normalized);
    }
}
