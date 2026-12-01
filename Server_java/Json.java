import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Very small JSON helper: turns Java values into JSON text,
// and reads simple JSON objects sent by the web page.
public final class Json {
    private Json() {}

    // Java value -> JSON text
    public static String write(Object v) {
        StringBuilder sb = new StringBuilder();
        write(v, sb);
        return sb.toString();
    }

    private static void write(Object v, StringBuilder sb) {
        if (v == null) sb.append("null");
        else if (v instanceof String s) quote(s, sb);
        else if (v instanceof LocalDate d) quote(d.toString(), sb);
        else if (v instanceof Number || v instanceof Boolean) sb.append(v);
        else if (v instanceof Map<?, ?> m) {
            sb.append('{');
            boolean first = true;
            for (Map.Entry<?, ?> e : m.entrySet()) {
                if (!first) sb.append(',');
                first = false;
                quote(String.valueOf(e.getKey()), sb);
                sb.append(':');
                write(e.getValue(), sb);
            }
            sb.append('}');
        } else if (v instanceof List<?> list) {
            sb.append('[');
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) sb.append(',');
                write(list.get(i), sb);
            }
            sb.append(']');
        } else quote(v.toString(), sb);
    }

    private static void quote(String s, StringBuilder sb) {
        sb.append('"');
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
                }
            }
        }
        sb.append('"');
    }

    // JSON text like {"a":"x","b":5} -> Map (only flat objects are needed)
    public static Map<String, Object> readObject(String text) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (text == null || text.isBlank()) return out;
        Reader r = new Reader(text.trim());
        r.expect('{');
        r.skipSpace();
        if (r.peek() == '}') return out;
        while (true) {
            r.skipSpace();
            String key = r.readString();
            r.skipSpace();
            r.expect(':');
            r.skipSpace();
            out.put(key, r.readValue());
            r.skipSpace();
            char c = r.next();
            if (c == '}') break;
            if (c != ',') throw new IllegalArgumentException("Bad request data.");
        }
        return out;
    }

    private static final class Reader {
        private final String s;
        private int i = 0;
        Reader(String s) { this.s = s; }

        char peek() { if (i >= s.length()) throw bad(); return s.charAt(i); }
        char next() { char c = peek(); i++; return c; }
        void expect(char c) { if (next() != c) throw bad(); }
        void skipSpace() { while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++; }

        String readString() {
            expect('"');
            StringBuilder sb = new StringBuilder();
            while (true) {
                char c = next();
                if (c == '"') return sb.toString();
                if (c == '\\') {
                    char e = next();
                    switch (e) {
                        case 'n' -> sb.append('\n');
                        case 't' -> sb.append('\t');
                        case 'r' -> sb.append('\r');
                        case 'b' -> sb.append('\b');
                        case 'f' -> sb.append('\f');
                        case 'u' -> { sb.append((char) Integer.parseInt(s.substring(i, i + 4), 16)); i += 4; }
                        default -> sb.append(e);
                    }
                } else sb.append(c);
            }
        }

        Object readValue() {
            char c = peek();
            if (c == '"') return readString();
            if (s.startsWith("null", i)) { i += 4; return null; }
            if (s.startsWith("true", i)) { i += 4; return Boolean.TRUE; }
            if (s.startsWith("false", i)) { i += 5; return Boolean.FALSE; }
            int start = i;
            while (i < s.length() && "+-0123456789.eE".indexOf(s.charAt(i)) >= 0) i++;
            if (start == i) throw bad();
            String num = s.substring(start, i);
            return num.matches("-?\\d+") ? (Object) Long.parseLong(num) : (Object) Double.parseDouble(num);
        }

        IllegalArgumentException bad() { return new IllegalArgumentException("Bad request data."); }
    }
}
