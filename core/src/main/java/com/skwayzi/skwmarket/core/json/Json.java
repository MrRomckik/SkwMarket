package com.skwayzi.skwmarket.core.json;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Minimal JSON parser/writer with no dependencies.
 *
 * <p>Parsed values are: {@link LinkedHashMap} (objects), {@link ArrayList} (arrays),
 * {@link String}, {@link Long}, {@link Double}, {@link Boolean} and {@code null}.</p>
 */
public final class Json {

    private static final int MAX_DEPTH = 64;

    private Json() {
    }

    // ---------------------------------------------------------------- parsing

    public static Object parse(String json) {
        if (json == null) {
            throw new JsonException("JSON is null");
        }
        Parser p = new Parser(json);
        p.skipWhitespace();
        Object value = p.readValue(0);
        p.skipWhitespace();
        if (!p.atEnd()) {
            throw p.error("Trailing data");
        }
        return value;
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> parseObject(String json) {
        Object value = parse(json);
        if (!(value instanceof Map)) {
            throw new JsonException("Expected JSON object as root");
        }
        return (Map<String, Object>) value;
    }

    // --------------------------------------------------------------- writing

    /** Compact JSON, object keys in map iteration order. */
    public static String stringify(Object value) {
        StringBuilder sb = new StringBuilder();
        writeValue(sb, value, false, 0);
        return sb.toString();
    }

    /** Compact deterministic JSON: object keys sorted lexicographically. */
    public static String stringifyCanonical(Object value) {
        StringBuilder sb = new StringBuilder();
        writeValue(sb, value, true, 0);
        return sb.toString();
    }

    private static void writeValue(StringBuilder sb, Object value, boolean sortKeys, int depth) {
        if (depth > MAX_DEPTH) {
            throw new JsonException("JSON nesting too deep");
        }
        if (value == null) {
            sb.append("null");
        } else if (value instanceof String) {
            writeString(sb, (String) value);
        } else if (value instanceof Boolean) {
            sb.append(((Boolean) value).booleanValue() ? "true" : "false");
        } else if (value instanceof Number) {
            writeNumber(sb, (Number) value);
        } else if (value instanceof Map) {
            writeObject(sb, (Map<?, ?>) value, sortKeys, depth);
        } else if (value instanceof List) {
            writeArray(sb, (List<?>) value, sortKeys, depth);
        } else {
            throw new JsonException("Unsupported value type: " + value.getClass().getName());
        }
    }

    private static void writeObject(StringBuilder sb, Map<?, ?> map, boolean sortKeys, int depth) {
        List<String> keys = new ArrayList<String>(map.size());
        for (Object key : map.keySet()) {
            if (!(key instanceof String)) {
                throw new JsonException("Object keys must be strings");
            }
            keys.add((String) key);
        }
        if (sortKeys) {
            Collections.sort(keys);
        }
        sb.append('{');
        boolean first = true;
        for (String key : keys) {
            if (!first) {
                sb.append(',');
            }
            first = false;
            writeString(sb, key);
            sb.append(':');
            writeValue(sb, map.get(key), sortKeys, depth + 1);
        }
        sb.append('}');
    }

    private static void writeArray(StringBuilder sb, List<?> list, boolean sortKeys, int depth) {
        sb.append('[');
        boolean first = true;
        for (Object item : list) {
            if (!first) {
                sb.append(',');
            }
            first = false;
            writeValue(sb, item, sortKeys, depth + 1);
        }
        sb.append(']');
    }

    private static void writeNumber(StringBuilder sb, Number n) {
        if (n instanceof Double || n instanceof Float) {
            double d = n.doubleValue();
            if (Double.isNaN(d) || Double.isInfinite(d)) {
                throw new JsonException("Non-finite numbers are not allowed in JSON");
            }
            if (d == Math.rint(d) && Math.abs(d) < 1e15) {
                sb.append((long) d);
            } else {
                sb.append(Double.toString(d));
            }
        } else if (n instanceof Long || n instanceof Integer || n instanceof Short || n instanceof Byte) {
            sb.append(n.longValue());
        } else {
            throw new JsonException("Unsupported number type: " + n.getClass().getName());
        }
    }

    private static void writeString(StringBuilder sb, String s) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\b':
                    sb.append("\\b");
                    break;
                case '\f':
                    sb.append("\\f");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append("\\u");
                        String hex = Integer.toHexString(c);
                        for (int k = hex.length(); k < 4; k++) {
                            sb.append('0');
                        }
                        sb.append(hex);
                    } else {
                        sb.append(c);
                    }
                    break;
            }
        }
        sb.append('"');
    }

    // -------------------------------------------------------- typed helpers

    public static String getString(Map<String, Object> obj, String key) {
        Object v = obj.get(key);
        if (!(v instanceof String)) {
            throw new JsonException("Missing or non-string field '" + key + "'");
        }
        return (String) v;
    }

    public static String optString(Map<String, Object> obj, String key, String def) {
        Object v = obj.get(key);
        if (v == null) {
            return def;
        }
        if (!(v instanceof String)) {
            throw new JsonException("Field '" + key + "' must be a string");
        }
        return (String) v;
    }

    public static long getLong(Map<String, Object> obj, String key) {
        Object v = obj.get(key);
        if (!(v instanceof Number)) {
            throw new JsonException("Missing or non-numeric field '" + key + "'");
        }
        return ((Number) v).longValue();
    }

    public static Long optLong(Map<String, Object> obj, String key, Long def) {
        Object v = obj.get(key);
        if (v == null) {
            return def;
        }
        if (!(v instanceof Number)) {
            throw new JsonException("Field '" + key + "' must be a number");
        }
        return Long.valueOf(((Number) v).longValue());
    }

    public static int getInt(Map<String, Object> obj, String key) {
        return checkedInt(obj.get(key), key);
    }

    public static Integer optInt(Map<String, Object> obj, String key, Integer def) {
        Object v = obj.get(key);
        if (v == null) {
            return def;
        }
        return Integer.valueOf(checkedInt(v, key));
    }

    private static int checkedInt(Object v, String key) {
        if (!(v instanceof Number)) {
            throw new JsonException("Missing or non-numeric field '" + key + "'");
        }
        long l = ((Number) v).longValue();
        if (l < Integer.MIN_VALUE || l > Integer.MAX_VALUE) {
            throw new JsonException("Field '" + key + "' is out of int range");
        }
        return (int) l;
    }

    public static boolean getBoolean(Map<String, Object> obj, String key) {
        Object v = obj.get(key);
        if (!(v instanceof Boolean)) {
            throw new JsonException("Missing or non-boolean field '" + key + "'");
        }
        return ((Boolean) v).booleanValue();
    }

    public static boolean optBoolean(Map<String, Object> obj, String key, boolean def) {
        Object v = obj.get(key);
        if (v == null) {
            return def;
        }
        if (!(v instanceof Boolean)) {
            throw new JsonException("Field '" + key + "' must be a boolean");
        }
        return ((Boolean) v).booleanValue();
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> getObject(Map<String, Object> obj, String key) {
        Object v = obj.get(key);
        if (!(v instanceof Map)) {
            throw new JsonException("Missing or non-object field '" + key + "'");
        }
        return (Map<String, Object>) v;
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> optObject(Map<String, Object> obj, String key) {
        Object v = obj.get(key);
        if (v == null) {
            return null;
        }
        if (!(v instanceof Map)) {
            throw new JsonException("Field '" + key + "' must be an object");
        }
        return (Map<String, Object>) v;
    }

    @SuppressWarnings("unchecked")
    public static List<Object> getList(Map<String, Object> obj, String key) {
        Object v = obj.get(key);
        if (!(v instanceof List)) {
            throw new JsonException("Missing or non-array field '" + key + "'");
        }
        return (List<Object>) v;
    }

    @SuppressWarnings("unchecked")
    public static List<Object> optList(Map<String, Object> obj, String key) {
        Object v = obj.get(key);
        if (v == null) {
            return null;
        }
        if (!(v instanceof List)) {
            throw new JsonException("Field '" + key + "' must be an array");
        }
        return (List<Object>) v;
    }

    // ---------------------------------------------------------------- parser

    private static final class Parser {
        private final String s;
        private int pos;

        Parser(String s) {
            this.s = s;
        }

        boolean atEnd() {
            return pos >= s.length();
        }

        JsonException error(String message) {
            return new JsonException(message + " at position " + pos);
        }

        void skipWhitespace() {
            while (pos < s.length()) {
                char c = s.charAt(pos);
                if (c == ' ' || c == '\t' || c == '\n' || c == '\r') {
                    pos++;
                } else {
                    break;
                }
            }
        }

        Object readValue(int depth) {
            if (depth > MAX_DEPTH) {
                throw error("Nesting too deep");
            }
            if (atEnd()) {
                throw error("Unexpected end of input");
            }
            char c = s.charAt(pos);
            switch (c) {
                case '{':
                    return readObject(depth);
                case '[':
                    return readArray(depth);
                case '"':
                    return readString();
                case 't':
                    expectWord("true");
                    return Boolean.TRUE;
                case 'f':
                    expectWord("false");
                    return Boolean.FALSE;
                case 'n':
                    expectWord("null");
                    return null;
                default:
                    if (c == '-' || (c >= '0' && c <= '9')) {
                        return readNumber();
                    }
                    throw error("Unexpected character '" + c + "'");
            }
        }

        private void expectWord(String word) {
            if (!s.startsWith(word, pos)) {
                throw error("Expected '" + word + "'");
            }
            pos += word.length();
        }

        private Map<String, Object> readObject(int depth) {
            pos++; // '{'
            Map<String, Object> map = new LinkedHashMap<String, Object>();
            skipWhitespace();
            if (pos < s.length() && s.charAt(pos) == '}') {
                pos++;
                return map;
            }
            while (true) {
                skipWhitespace();
                if (atEnd() || s.charAt(pos) != '"') {
                    throw error("Expected object key string");
                }
                String key = readString();
                skipWhitespace();
                if (atEnd() || s.charAt(pos) != ':') {
                    throw error("Expected ':'");
                }
                pos++;
                skipWhitespace();
                Object value = readValue(depth + 1);
                map.put(key, value);
                skipWhitespace();
                if (atEnd()) {
                    throw error("Unterminated object");
                }
                char c = s.charAt(pos);
                if (c == ',') {
                    pos++;
                } else if (c == '}') {
                    pos++;
                    return map;
                } else {
                    throw error("Expected ',' or '}'");
                }
            }
        }

        private List<Object> readArray(int depth) {
            pos++; // '['
            List<Object> list = new ArrayList<Object>();
            skipWhitespace();
            if (pos < s.length() && s.charAt(pos) == ']') {
                pos++;
                return list;
            }
            while (true) {
                skipWhitespace();
                list.add(readValue(depth + 1));
                skipWhitespace();
                if (atEnd()) {
                    throw error("Unterminated array");
                }
                char c = s.charAt(pos);
                if (c == ',') {
                    pos++;
                } else if (c == ']') {
                    pos++;
                    return list;
                } else {
                    throw error("Expected ',' or ']'");
                }
            }
        }

        private String readString() {
            pos++; // opening quote
            StringBuilder sb = new StringBuilder();
            while (true) {
                if (atEnd()) {
                    throw error("Unterminated string");
                }
                char c = s.charAt(pos++);
                if (c == '"') {
                    return sb.toString();
                }
                if (c == '\\') {
                    if (atEnd()) {
                        throw error("Unterminated escape");
                    }
                    char e = s.charAt(pos++);
                    switch (e) {
                        case '"':
                            sb.append('"');
                            break;
                        case '\\':
                            sb.append('\\');
                            break;
                        case '/':
                            sb.append('/');
                            break;
                        case 'b':
                            sb.append('\b');
                            break;
                        case 'f':
                            sb.append('\f');
                            break;
                        case 'n':
                            sb.append('\n');
                            break;
                        case 'r':
                            sb.append('\r');
                            break;
                        case 't':
                            sb.append('\t');
                            break;
                        case 'u':
                            sb.append(readHexEscape());
                            break;
                        default:
                            throw error("Illegal escape '\\" + e + "'");
                    }
                } else if (c < 0x20) {
                    throw error("Unescaped control character in string");
                } else {
                    sb.append(c);
                }
            }
        }

        private char readHexEscape() {
            if (pos + 4 > s.length()) {
                throw error("Incomplete \\u escape");
            }
            int value = 0;
            for (int i = 0; i < 4; i++) {
                char h = s.charAt(pos++);
                int d;
                if (h >= '0' && h <= '9') {
                    d = h - '0';
                } else if (h >= 'a' && h <= 'f') {
                    d = h - 'a' + 10;
                } else if (h >= 'A' && h <= 'F') {
                    d = h - 'A' + 10;
                } else {
                    throw error("Illegal hex digit '" + h + "'");
                }
                value = (value << 4) | d;
            }
            return (char) value;
        }

        private Object readNumber() {
            int start = pos;
            if (s.charAt(pos) == '-') {
                pos++;
            }
            if (pos >= s.length()) {
                throw error("Incomplete number");
            }
            char c = s.charAt(pos);
            if (c == '0') {
                pos++;
            } else if (c >= '1' && c <= '9') {
                pos++;
                while (pos < s.length() && isDigit(s.charAt(pos))) {
                    pos++;
                }
            } else {
                throw error("Illegal number");
            }
            boolean floating = false;
            if (pos < s.length() && s.charAt(pos) == '.') {
                floating = true;
                pos++;
                if (pos >= s.length() || !isDigit(s.charAt(pos))) {
                    throw error("Digits expected after '.'");
                }
                while (pos < s.length() && isDigit(s.charAt(pos))) {
                    pos++;
                }
            }
            if (pos < s.length() && (s.charAt(pos) == 'e' || s.charAt(pos) == 'E')) {
                floating = true;
                pos++;
                if (pos < s.length() && (s.charAt(pos) == '+' || s.charAt(pos) == '-')) {
                    pos++;
                }
                if (pos >= s.length() || !isDigit(s.charAt(pos))) {
                    throw error("Digits expected in exponent");
                }
                while (pos < s.length() && isDigit(s.charAt(pos))) {
                    pos++;
                }
            }
            String text = s.substring(start, pos);
            try {
                if (floating) {
                    return Double.valueOf(text);
                }
                return Long.valueOf(text);
            } catch (NumberFormatException ex) {
                throw error("Number out of range: " + text);
            }
        }

        private static boolean isDigit(char c) {
            return c >= '0' && c <= '9';
        }
    }
}
