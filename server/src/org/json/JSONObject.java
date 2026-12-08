package org.json;

import java.util.*;

public class JSONObject {
    private final Map<String, Object> map = new LinkedHashMap<>();

    public JSONObject() {}

    public JSONObject(String jsonStr) {
        if (jsonStr == null) return;
        String s = jsonStr.trim();
        if (s.isEmpty() || s.charAt(0) != '{') return;
        int[] idx = new int[]{0};
        parseObject(s, idx, this);
    }

    static JSONObject parseObject(String s, int[] idx, JSONObject target) {
        JSONObject obj = target != null ? target : new JSONObject();
        int len = s.length();
        idx[0]++; // skip '{'
        while (idx[0] < len) {
            skipWhitespace(s, idx);
            if (idx[0] >= len) break;
            char c = s.charAt(idx[0]);
            if (c == '}') {
                idx[0]++;
                return obj;
            }
            if (c == ',') {
                idx[0]++;
                continue;
            }
            if (c != '"') break;
            String key = parseString(s, idx);
            skipWhitespace(s, idx);
            if (idx[0] < len && s.charAt(idx[0]) == ':') idx[0]++;
            skipWhitespace(s, idx);
            Object val = parseValue(s, idx);
            obj.map.put(key, val);
        }
        return obj;
    }

    static Object parseValue(String s, int[] idx) {
        skipWhitespace(s, idx);
        if (idx[0] >= s.length()) return null;
        char c = s.charAt(idx[0]);
        if (c == '"') {
            return parseString(s, idx);
        } else if (c == '{') {
            return parseObject(s, idx, null);
        } else if (c == '[') {
            return JSONArray.parseArray(s, idx, null);
        } else {
            int start = idx[0];
            while (idx[0] < s.length()) {
                char ch = s.charAt(idx[0]);
                if (ch == ',' || ch == '}' || ch == ']' || Character.isWhitespace(ch)) break;
                idx[0]++;
            }
            String raw = s.substring(start, idx[0]).trim();
            if ("true".equalsIgnoreCase(raw)) return Boolean.TRUE;
            if ("false".equalsIgnoreCase(raw)) return Boolean.FALSE;
            if ("null".equalsIgnoreCase(raw) || raw.isEmpty()) return null;
            try {
                if (raw.contains(".") || raw.contains("e") || raw.contains("E")) {
                    return Double.parseDouble(raw);
                }
                long l = Long.parseLong(raw);
                if (l >= Integer.MIN_VALUE && l <= Integer.MAX_VALUE) return (int) l;
                return l;
            } catch (Exception e) {
                return raw;
            }
        }
    }

    static String parseString(String s, int[] idx) {
        StringBuilder sb = new StringBuilder();
        int len = s.length();
        idx[0]++; // skip opening '"'
        while (idx[0] < len) {
            char c = s.charAt(idx[0]++);
            if (c == '"') {
                return sb.toString();
            }
            if (c == '\\' && idx[0] < len) {
                char esc = s.charAt(idx[0]++);
                switch (esc) {
                    case '"': sb.append('"'); break;
                    case '\\': sb.append('\\'); break;
                    case '/': sb.append('/'); break;
                    case 'b': sb.append('\b'); break;
                    case 'f': sb.append('\f'); break;
                    case 'n': sb.append('\n'); break;
                    case 'r': sb.append('\r'); break;
                    case 't': sb.append('\t'); break;
                    case 'u':
                        if (idx[0] + 4 <= len) {
                            try {
                                int code = Integer.parseInt(s.substring(idx[0], idx[0] + 4), 16);
                                sb.append((char) code);
                                idx[0] += 4;
                            } catch (Exception e) {
                                sb.append("\\u");
                            }
                        }
                        break;
                    default: sb.append(esc); break;
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    static void skipWhitespace(String s, int[] idx) {
        while (idx[0] < s.length() && Character.isWhitespace(s.charAt(idx[0]))) {
            idx[0]++;
        }
    }

    public JSONObject put(String key, Object value) {
        map.put(key, value);
        return this;
    }

    public Object opt(String key) { return map.get(key); }

    public String optString(String key) { return optString(key, ""); }

    public String optString(String key, String def) {
        Object val = map.get(key);
        return val != null ? val.toString() : def;
    }

    public int optInt(String key) { return optInt(key, 0); }

    public int optInt(String key, int def) {
        Object val = map.get(key);
        if (val instanceof Number) return ((Number) val).intValue();
        if (val instanceof String) {
            try { return Integer.parseInt(((String) val).trim()); } catch (Exception ignored) {}
        }
        return def;
    }

    public double optDouble(String key) { return optDouble(key, 0.0); }

    public double optDouble(String key, double def) {
        Object val = map.get(key);
        if (val instanceof Number) return ((Number) val).doubleValue();
        if (val instanceof String) {
            try { return Double.parseDouble(((String) val).trim()); } catch (Exception ignored) {}
        }
        return def;
    }

    public boolean optBoolean(String key) { return optBoolean(key, false); }

    public boolean optBoolean(String key, boolean def) {
        Object val = map.get(key);
        if (val instanceof Boolean) return (Boolean) val;
        if (val instanceof String) return Boolean.parseBoolean((String) val);
        return def;
    }

    public JSONObject optJSONObject(String key) {
        Object val = map.get(key);
        if (val instanceof JSONObject) return (JSONObject) val;
        return null;
    }

    public JSONArray optJSONArray(String key) {
        Object val = map.get(key);
        if (val instanceof JSONArray) return (JSONArray) val;
        return null;
    }

    public boolean has(String key) { return map.containsKey(key); }

    public Set<String> keySet() { return map.keySet(); }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Object> e : map.entrySet()) {
            if (!first) sb.append(",");
            first = false;
            sb.append("\"").append(escape(e.getKey())).append("\":");
            appendJsonValue(sb, e.getValue());
        }
        sb.append("}");
        return sb.toString();
    }

    static void appendJsonValue(StringBuilder sb, Object val) {
        if (val == null) {
            sb.append("null");
        } else if (val instanceof String) {
            sb.append("\"").append(escape((String) val)).append("\"");
        } else if (val instanceof Number || val instanceof Boolean || val instanceof JSONObject || val instanceof JSONArray) {
            sb.append(val);
        } else {
            sb.append("\"").append(escape(val.toString())).append("\"");
        }
    }

    static String escape(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '\\': sb.append("\\\\"); break;
                case '"': sb.append("\\\""); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                default: sb.append(c); break;
            }
        }
        return sb.toString();
    }
}
