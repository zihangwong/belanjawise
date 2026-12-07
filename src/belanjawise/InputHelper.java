package belanjawise;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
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
        while (true) {
            System.out.print(prompt);
            String line = nextLine().trim();
            try {
                int choice = Integer.parseInt(line);
                if (choice >= min && choice <= max) {
                    return choice;
                }
                System.out.println("Please enter a number between " + min + " and " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("Please enter a number, for example " + min + ".");
            }
        }
    }

    /** Reads a line that is not blank, trimmed. */
    public String readNonEmpty(String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = nextLine().trim();
            if (!line.isEmpty()) {
                return line;
            }
            System.out.println("This cannot be empty. Please try again.");
        }
    }

    /** Reads an amount (via Money.parseSen) and returns sen. */
    public long readMoney(String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = nextLine().trim();
            try {
                return Money.parseSen(line);
            } catch (InvalidInputException e) {
                System.out.println(e.getMessage());
            }
        }
    }

    /** Reads a real date as yyyy-MM-dd; a blank line means today. */
    public String readDate(String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = nextLine().trim();
            if (line.isEmpty()) {
                return LocalDate.now().toString();
            }
            try {
                return LocalDate.parse(line).toString();
            } catch (DateTimeParseException e) {
                System.out.println("That is not a real date. Use yyyy-MM-dd, for example 2026-12-03.");
            }
        }
    }

    /** Reads a month as yyyy-MM; a blank line means this month. */
    public String readMonth(String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = nextLine().trim();
            if (line.isEmpty()) {
                return LocalDate.now().toString().substring(0, 7);
            }
            if (line.length() == 7 && line.charAt(4) == '-') {
                try {
                    LocalDate first = LocalDate.parse(line + "-01");
                    return first.toString().substring(0, 7);
                } catch (DateTimeParseException e) {
                    // fall through to the re-prompt below
                }
            }
            System.out.println("That is not a valid month. Use yyyy-MM, for example 2026-12.");
        }
    }

    /** Shows a numbered list of category labels and returns the chosen code. */
    public String readCategory(String prompt, String[] codes) {
        for (int i = 0; i < codes.length; i++) {
            System.out.println("  " + (i + 1) + ") " + Category.label(codes[i]));
        }
        int choice = readMenuChoice(prompt, 1, codes.length);
        return codes[choice - 1];
    }

    /** Reads y / yes / n / no in any case. */
    public boolean readYesNo(String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = nextLine().trim().toLowerCase();
            if (line.equals("y") || line.equals("yes")) {
                return true;
            }
            if (line.equals("n") || line.equals("no")) {
                return false;
            }
            System.out.println("Please answer y or n.");
        }
    }

    /**
     * Reads a username. '|' and whitespace are refused with a clear message, because
     * they would break the users.txt file format and lose the account on restart.
     */
    public String readUsername(String prompt) {
        while (true) {
            String line = readNonEmpty(prompt);
            boolean bad = line.indexOf('|') >= 0;
            for (int i = 0; !bad && i < line.length(); i++) {
                if (Character.isWhitespace(line.charAt(i))) {
                    bad = true;
                }
            }
            if (!bad) {
                return line;
            }
            System.out.println("A username cannot contain '|' or spaces. Please try again.");
        }
    }

    /**
     * Reads an optional monthly income in sen. A blank line skips it (returns 0);
     * anything else is read as money and re-prompted until it parses.
     */
    public long readIncomeSen(String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = nextLine().trim();
            if (line.isEmpty()) {
                return 0;
            }
            try {
                return Money.parseSen(line);
            } catch (InvalidInputException e) {
                System.out.println(e.getMessage());
            }
        }
    }

    /**
     * Reads one line. When the input has ended (scripted tests, closed console) this lets
     * NoSuchElementException propagate, so App.run() can save and finish quietly.
     */
    private String nextLine() {
        return in.nextLine();
    }
}
