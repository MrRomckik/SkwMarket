package com.skwayzi.skwmarket.core.json;

import org.junit.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class JsonTest {

    @Test
    public void parsesNestedStructures() {
        String json = "{\"schema\":1,\"name\":\"Skw\",\"ratio\":1.5,\"ok\":true,"
                + "\"nothing\":null,\"list\":[1,\"two\",[3],{\"k\":\"v\"}]}";
        Map<String, Object> obj = Json.parseObject(json);
        assertEquals(1L, obj.get("schema"));
        assertEquals("Skw", obj.get("name"));
        assertEquals(1.5, ((Number) obj.get("ratio")).doubleValue(), 0.0001);
        assertEquals(Boolean.TRUE, obj.get("ok"));
        assertNull(obj.get("nothing"));
        List<?> list = (List<?>) obj.get("list");
        assertEquals(4, list.size());
        assertEquals("two", list.get(1));
        assertEquals(Long.valueOf(3), ((List<?>) list.get(2)).get(0));
        assertEquals("v", ((Map<?, ?>) list.get(3)).get("k"));
    }

    @Test
    public void parsesEscapesAndUnicode() {
        assertEquals("a\"b\\c/d\b\f\n\r\t", Json.parse("\"a\\\"b\\\\c\\/d\\b\\f\\n\\r\\t\""));
        assertEquals("Ж", Json.parse("\"\\u0416\""));
        // surrogate pair for U+1F600
        assertEquals("\uD83D\uDE00", Json.parse("\"\\uD83D\\uDE00\""));
    }

    @Test
    public void parsesNegativeAndExponentNumbers() {
        assertEquals(-42L, Json.parse("-42"));
        assertEquals(0L, Json.parse("0"));
        assertEquals(1.0e3, ((Number) Json.parse("1e3")).doubleValue(), 0.0001);
        assertEquals(-0.25, ((Number) Json.parse("-2.5E-1")).doubleValue(), 0.0001);
    }

    @Test
    public void stringifyRoundTrip() {
        Map<String, Object> obj = new LinkedHashMap<String, Object>();
        obj.put("s", "quote \" slash \\ tab\t newline\n control \u0001 кириллица \uD83D\uDE00");
        List<Object> arr = new ArrayList<Object>();
        arr.add(Long.valueOf(7));
        arr.add(null);
        arr.add(Boolean.FALSE);
        arr.add(Double.valueOf(2.5));
        obj.put("arr", arr);

        String json = Json.stringify(obj);
        @SuppressWarnings("unchecked")
        Map<String, Object> parsed = (Map<String, Object>) Json.parse(json);
        assertEquals(obj.get("s"), parsed.get("s"));
        assertEquals(7L, ((List<?>) parsed.get("arr")).get(0));
        assertNull(((List<?>) parsed.get("arr")).get(1));
        assertEquals(Boolean.FALSE, ((List<?>) parsed.get("arr")).get(2));
        assertEquals(2.5, ((Number) ((List<?>) parsed.get("arr")).get(3)).doubleValue(), 0.0001);
    }

    @Test
    public void canonicalSortsKeysAtAllLevels() {
        Map<String, Object> inner = new LinkedHashMap<String, Object>();
        inner.put("d", Long.valueOf(3));
        inner.put("c", Long.valueOf(2));
        Map<String, Object> root = new LinkedHashMap<String, Object>();
        root.put("b", inner);
        root.put("a", Long.valueOf(1));
        assertEquals("{\"a\":1,\"b\":{\"c\":2,\"d\":3}}", Json.stringifyCanonical(root));
    }

    @Test
    public void rejectsMalformedJson() {
        String[] bad = {
                "", "{", "[1,]", "{\"a\":}", "{\"a\":1} trailing", "\"unterminated",
                "01", "{\"a\":01}", "tru", "\"\\x\"", "\"\\u12\"", "{\"a\":1,}", "'single'"
        };
        for (String json : bad) {
            try {
                Json.parse(json);
                fail("Expected JsonException for: " + json);
            } catch (JsonException expected) {
                // ok
            }
        }
    }

    @Test
    public void rejectsRawControlCharInString() {
        try {
            Json.parse("\"line\nbreak\"");
            fail("Expected JsonException");
        } catch (JsonException expected) {
            // ok
        }
    }

    @Test
    public void rejectsTooDeepNesting() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 100; i++) {
            sb.append('[');
        }
        for (int i = 0; i < 100; i++) {
            sb.append(']');
        }
        try {
            Json.parse(sb.toString());
            fail("Expected JsonException");
        } catch (JsonException expected) {
            // ok
        }
    }

    @Test
    public void typedHelpersWork() {
        Map<String, Object> obj = Json.parseObject(
                "{\"s\":\"x\",\"l\":10,\"i\":5,\"b\":true,\"o\":{\"k\":1},\"arr\":[1,2]}");
        assertEquals("x", Json.getString(obj, "s"));
        assertEquals(10L, Json.getLong(obj, "l"));
        assertEquals(5, Json.getInt(obj, "i"));
        assertTrue(Json.getBoolean(obj, "b"));
        assertEquals(1, Json.getInt(Json.getObject(obj, "o"), "k"));
        assertEquals(2, Json.getList(obj, "arr").size());
        assertEquals("def", Json.optString(obj, "missing", "def"));
        assertNull(Json.optObject(obj, "missing"));
        try {
            Json.getString(obj, "missing");
            fail("Expected JsonException");
        } catch (JsonException expected) {
            // ok
        }
    }
}
