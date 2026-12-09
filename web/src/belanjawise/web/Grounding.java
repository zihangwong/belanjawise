package belanjawise.web;

/**
 * Keeps AI text honest: every ringgit amount in it must be one of the amounts BelanjaWise gave the AI
 * (within RM1, for rounding). A line that mentions any other amount is left out, so the AI can explain
 * the user's numbers but never invent new ones.
 */
final class Grounding {

    /** An amount within this many sen of a known one counts as the same (RM12.40 written as RM12). */
    static final long TOLERANCE = 100;

    private Grounding() {
    }

    /** The amounts in sen written after "RM" in the text, in order (at most 64). */
    static long[] amounts(String text) {
        long[] found = new long[64];
        int n = 0;
        String s = text == null ? "" : text;
        int i = 0;
        while (i < s.length() - 2 && n < found.length) {
            char a = s.charAt(i);
            char b = s.charAt(i + 1);
            boolean rm = (a == 'R' || a == 'r') && (b == 'M' || b == 'm')
                    && (i == 0 || !Character.isLetter(s.charAt(i - 1)));
            if (!rm) {
                i++;
                continue;
            }
            int j = i + 2;
            while (j < s.length() && s.charAt(j) == ' ') {
                j++;
            }
            long whole = 0;
            int digits = 0;
            while (j < s.length() && (Character.isDigit(s.charAt(j)) || s.charAt(j) == ',' && digits > 0
                    && j + 1 < s.length() && Character.isDigit(s.charAt(j + 1)))) {
                if (s.charAt(j) != ',') {
                    whole = whole * 10 + (s.charAt(j) - '0');
                    digits++;
                }
                j++;
            }
            if (digits == 0 || digits > 12) {
                i = j;
                continue;
            }
            long sen = whole * 100;
            if (j + 1 < s.length() && s.charAt(j) == '.' && Character.isDigit(s.charAt(j + 1))) {
                sen += (s.charAt(j + 1) - '0') * 10;
                j += 2;
                if (j < s.length() && Character.isDigit(s.charAt(j))) {
                    sen += s.charAt(j) - '0';
                    j++;
                }
            }
            found[n++] = sen;
            i = j;
        }
        long[] result = new long[n];
        for (int k = 0; k < n; k++) {
            result[k] = found[k];
        }
        return result;
    }

    /** True when every amount in the line is within TOLERANCE of one of the known amounts. */
    static boolean grounded(String line, long[] known) {
        long[] used = amounts(line);
        for (int i = 0; i < used.length; i++) {
            boolean ok = false;
            for (int k = 0; k < known.length && !ok; k++) {
                ok = Math.abs(used[i] - known[k]) <= TOLERANCE;
            }
            if (!ok) {
                return false;
            }
        }
        return true;
    }

    /**
     * The lines of the answer whose amounts all appear in the facts, joined by new lines.
     *
     * @param dropped dropped[0] gets how many lines were left out
     */
    static String keepGrounded(String answer, String facts, int[] dropped) {
        long[] known = amounts(facts);
        String[] lines = (answer == null ? "" : answer).split("\r?\n");
        StringBuilder kept = new StringBuilder();
        dropped[0] = 0;
        for (int i = 0; i < lines.length; i++) {
            if (grounded(lines[i], known)) {
                kept.append(kept.length() == 0 ? "" : "\n").append(lines[i]);
            } else {
                dropped[0]++;
            }
        }
        return kept.toString();
    }
}
