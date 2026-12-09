package belanjawise.web;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/**
 * The fields of a submitted form or a query string ("a=1&b=two"), kept in two parallel arrays.
 */
public class Form {

    private final String[] names;
    private final String[] values;
    private final int count;

    /** Parses "name=value&name2=value2" (URL-encoded); null or "" gives an empty form. */
    public Form(String encoded) {
        String text = encoded == null ? "" : encoded;
        String[] pairs = text.isEmpty() ? new String[0] : text.split("&");
        names = new String[pairs.length];
        values = new String[pairs.length];
        int n = 0;
        for (int i = 0; i < pairs.length; i++) {
            if (pairs[i].isEmpty()) {
                continue;
            }
            int equals = pairs[i].indexOf('=');
            String name = equals < 0 ? pairs[i] : pairs[i].substring(0, equals);
            String value = equals < 0 ? "" : pairs[i].substring(equals + 1);
            names[n] = decode(name);
            values[n] = decode(value);
            n++;
        }
        count = n;
    }

    /** The first value of this field, or "" when it is missing. */
    public String get(String name) {
        for (int i = 0; i < count; i++) {
            if (names[i].equals(name)) {
                return values[i];
            }
        }
        return "";
    }

    /** The field as a whole number, or the fallback when it is missing or not a number. */
    public int getInt(String name, int fallback) {
        try {
            return Integer.parseInt(get(name).trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /** URL-decodes one part; a broken encoding gives the raw text. */
    private static String decode(String s) {
        try {
            return URLDecoder.decode(s, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return s;
        }
    }
}
