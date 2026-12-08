package org.json;

import java.util.*;

public class JSONArray {
    private final List<Object> list = new ArrayList<>();

    public JSONArray() {}

    public JSONArray(Collection<?> col) {
        if (col != null) list.addAll(col);
    }

    public JSONArray(String jsonStr) {
        if (jsonStr == null) return;
        String s = jsonStr.trim();
        if (s.isEmpty() || s.charAt(0) != '[') return;
        int[] idx = new int[]{0};
        parseArray(s, idx, this);
    }

    static JSONArray parseArray(String s, int[] idx, JSONArray target) {
        JSONArray arr = target != null ? target : new JSONArray();
        int len = s.length();
        idx[0]++; // skip '['
        while (idx[0] < len) {
            JSONObject.skipWhitespace(s, idx);
            if (idx[0] >= len) break;
            char c = s.charAt(idx[0]);
            if (c == ']') {
                idx[0]++;
                return arr;
            }
            if (c == ',') {
                idx[0]++;
                continue;
            }
            Object val = JSONObject.parseValue(s, idx);
            arr.list.add(val);
        }
        return arr;
    }

    public JSONArray put(Object value) {
        list.add(value);
        return this;
    }

    public int length() { return list.size(); }

    public JSONObject optJSONObject(int index) {
        if (index >= 0 && index < list.size()) {
            Object val = list.get(index);
            if (val instanceof JSONObject) return (JSONObject) val;
        }
        return null;
    }

    public String optString(int index) {
        if (index >= 0 && index < list.size()) {
            Object val = list.get(index);
            return val != null ? val.toString() : "";
        }
        return "";
    }

    public Object get(int index) {
        return list.get(index);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (Object item : list) {
            if (!first) sb.append(",");
            first = false;
            JSONObject.appendJsonValue(sb, item);
        }
        sb.append("]");
        return sb.toString();
    }
}
