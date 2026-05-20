package com.library.web.core;

import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class Json {
    public static String ok(Object data) {
        return "{\"ok\":true,\"data\":" + value(data) + "}";
    }

    public static String message(String message) {
        return "{\"ok\":true,\"message\":" + quote(message) + "}";
    }

    public static String error(String message) {
        return "{\"ok\":false,\"error\":" + quote(message) + "}";
    }

    @SuppressWarnings("unchecked")
    public static String value(Object data) {
        if (data == null) return "null";
        if (data instanceof String s) return quote(s);
        if (data instanceof Number || data instanceof Boolean) return String.valueOf(data);
        if (data instanceof Map<?, ?> map) return map((Map<String, Object>) map);
        if (data instanceof List<?> list) return list(list);
        return quote(String.valueOf(data));
    }

    private static String map(Map<String, Object> map) {
        StringBuilder json = new StringBuilder("{");
        Iterator<Map.Entry<String, Object>> iterator = map.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Object> entry = iterator.next();
            json.append(quote(entry.getKey())).append(":").append(value(entry.getValue()));
            if (iterator.hasNext()) json.append(",");
        }
        return json.append("}").toString();
    }

    private static String list(List<?> list) {
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            json.append(value(list.get(i)));
            if (i < list.size() - 1) json.append(",");
        }
        return json.append("]").toString();
    }

    public static String quote(String text) {
        if (text == null) return "\"\"";
        StringBuilder escaped = new StringBuilder("\"");
        for (char c : text.toCharArray()) {
            switch (c) {
                case '"' -> escaped.append("\\\"");
                case '\\' -> escaped.append("\\\\");
                case '\n' -> escaped.append("\\n");
                case '\r' -> escaped.append("\\r");
                case '\t' -> escaped.append("\\t");
                default -> escaped.append(c);
            }
        }
        return escaped.append("\"").toString();
    }
}
