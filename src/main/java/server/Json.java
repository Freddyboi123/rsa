package server;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A tiny JSON writer, so the project needs no libraries. */
final class Json {

    private Json() {
    }

    /** Json.object("n", 143, "e", 7)  ->  a map that is written as {"n":143,"e":7} */
    static Map<String, Object> object(Object... keysAndValues) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < keysAndValues.length; i += 2) {
            map.put((String) keysAndValues[i], keysAndValues[i + 1]);
        }
        return map;
    }

    static String write(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        }
        if (value instanceof String text) {
            return quote(text);
        }
        if (value instanceof long[] numbers) {
            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < numbers.length; i++) {
                json.append(i > 0 ? "," : "").append(numbers[i]);
            }
            return json.append(']').toString();
        }
        if (value instanceof List<?> list) {
            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < list.size(); i++) {
                json.append(i > 0 ? "," : "").append(write(list.get(i)));
            }
            return json.append(']').toString();
        }
        if (value instanceof Map<?, ?> map) {
            StringBuilder json = new StringBuilder("{");
            boolean first = true;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                json.append(first ? "" : ",").append(quote(entry.getKey().toString())).append(':')
                        .append(write(entry.getValue()));
                first = false;
            }
            return json.append('}').toString();
        }
        throw new IllegalArgumentException("Cannot write " + value.getClass() + " as JSON");
    }

    private static String quote(String text) {
        StringBuilder json = new StringBuilder("\"");
        for (char c : text.toCharArray()) {
            switch (c) {
                case '"' -> json.append("\\\"");
                case '\\' -> json.append("\\\\");
                case '\n' -> json.append("\\n");
                case '\r' -> json.append("\\r");
                case '\t' -> json.append("\\t");
                default -> {
                    if (c < 0x20) {
                        json.append(String.format("\\u%04x", (int) c));
                    } else {
                        json.append(c);
                    }
                }
            }
        }
        return json.append('"').toString();
    }
}
