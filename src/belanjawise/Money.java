package belanjawise;

/**
 * Converts between what people type ("RM12.50") and how we store money:
 * a long number of sen (RM12.50 = 1250). Using whole sen avoids rounding errors.
 */
public final class Money {

    private Money() {
    }

    /**
     * Reads an amount such as "12", "12.5", "RM12.50" or "RM 1,234.50" and returns it in sen.
     *
     * @throws InvalidInputException if the text is blank, not a number, zero or negative,
     *                               or has more than 2 decimal places
     */
    public static long parseSen(String text) throws InvalidInputException {
        String original = text == null ? "" : text.trim();
        String s = original;
        if (s.length() >= 2 && s.substring(0, 2).equalsIgnoreCase("RM")) {
            s = s.substring(2).trim();
        }
        s = s.replace(",", "");
        if (s.isEmpty()) {
            throw new InvalidInputException("Please enter an amount, for example 12.50");
        }

        int dot = s.indexOf('.');
        String whole = dot < 0 ? s : s.substring(0, dot);
        String fraction = dot < 0 ? "" : s.substring(dot + 1);
        if (whole.isEmpty() || whole.length() > 10 || fraction.length() > 2
                || !allDigits(whole) || !allDigits(fraction)) {
            throw new InvalidInputException("\"" + original + "\" is not a valid amount. "
                    + "Use a positive number with at most 2 decimals, for example 12.50");
        }
        while (fraction.length() < 2) {
            fraction = fraction + "0";
        }

        long sen = Long.parseLong(whole) * 100 + Long.parseLong(fraction);
        if (sen <= 0) {
            throw new InvalidInputException("The amount must be more than RM0.00");
        }
        return sen;
    }

    /** Formats sen as ringgit with thousands separators: 123450 becomes "RM1,234.50". */
    public static String format(long sen) {
        if (sen < 0) {
            return "-" + format(-sen);
        }
        String ringgit = Long.toString(sen / 100);
        long cents = sen % 100;

        StringBuilder grouped = new StringBuilder();
        for (int i = 0; i < ringgit.length(); i++) {
            if (i > 0 && (ringgit.length() - i) % 3 == 0) {
                grouped.append(',');
            }
            grouped.append(ringgit.charAt(i));
        }
        return "RM" + grouped + "." + (cents < 10 ? "0" : "") + cents;
    }

    /** True when every character is 0-9 (an empty string counts as true). */
    private static boolean allDigits(String s) {
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) < '0' || s.charAt(i) > '9') {
                return false;
            }
        }
        return true;
    }
}
