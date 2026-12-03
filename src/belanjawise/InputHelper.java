package belanjawise;

import java.util.Scanner;

/** Reads and checks keyboard input; every method asks again until the input is valid. (Task 3, Person B) */
public class InputHelper {

    private final Scanner in;

    /** @param in where input comes from (System.in, or a String in tests) */
    public InputHelper(Scanner in) {
        this.in = in;
    }

    /** Reads a whole number between min and max. */
    public int readMenuChoice(String prompt, int min, int max) {
        throw new UnsupportedOperationException("TODO Task 3");
    }

    /** Reads a line that is not blank, trimmed. */
    public String readNonEmpty(String prompt) {
        throw new UnsupportedOperationException("TODO Task 3");
    }

    /** Reads an amount (via Money.parseSen) and returns sen. */
    public long readMoney(String prompt) {
        throw new UnsupportedOperationException("TODO Task 3");
    }

    /** Reads a real date as yyyy-MM-dd; a blank line means today. */
    public String readDate(String prompt) {
        throw new UnsupportedOperationException("TODO Task 3");
    }

    /** Reads a month as yyyy-MM; a blank line means this month. */
    public String readMonth(String prompt) {
        throw new UnsupportedOperationException("TODO Task 3");
    }

    /** Shows a numbered list of category labels and returns the chosen code. */
    public String readCategory(String prompt, String[] codes) {
        throw new UnsupportedOperationException("TODO Task 3");
    }

    /** Reads y / yes / n / no in any case. */
    public boolean readYesNo(String prompt) {
        throw new UnsupportedOperationException("TODO Task 3");
    }
}
