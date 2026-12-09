package belanjawise;

import java.time.LocalDate;
import java.util.Scanner;

/** Tests for Task 3 (Person B): InputHelper. Filled in by the owner of that task. */
public class InputHelperTest {

    /** Runs every check in this class. Called by TestMain. */
    static void run() throws Exception {
        InputHelper a = new InputHelper(new Scanner("abc\n0\n3\n"));
        Check.equal("readMenuChoice re-prompts until valid", 3, a.readMenuChoice("> ", 1, 5));

        InputHelper b = new InputHelper(new Scanner("x\n-1\n12.50\n"));
        Check.equal("readMoney re-prompts until valid", 1250, b.readMoney("Amount: "));

        InputHelper c = new InputHelper(new Scanner("\n"));
        Check.equal("readDate blank means today", LocalDate.now().toString(), c.readDate("Date: "));

        InputHelper d = new InputHelper(new Scanner("2026-02-30\n2026-12-03\n"));
        Check.equal("readDate rejects an impossible date", "2026-12-03", d.readDate("Date: "));

        InputHelper e = new InputHelper(new Scanner("9\n1\n"));
        Check.equal("readCategory re-prompts until valid", "FOOD", e.readCategory("> ", Category.EXPENSE));

        InputHelper f = new InputHelper(new Scanner("maybe\nY\n"));
        Check.isTrue("readYesNo accepts Y", f.readYesNo("Confirm? "));

        InputHelper g = new InputHelper(new Scanner("  \nnO\n"));
        Check.isTrue("readYesNo accepts nO as false", !g.readYesNo("Confirm? "));

        InputHelper h = new InputHelper(new Scanner("\nhello \n"));
        Check.equal("readNonEmpty re-prompts on blank", "hello", h.readNonEmpty("Name: "));

        InputHelper i = new InputHelper(new Scanner("2027-13\n2027-05\n"));
        Check.equal("readMonth rejects a bad month then accepts a real one", "2027-05", i.readMonth("Month: "));

        InputHelper j = new InputHelper(new Scanner("\n"));
        Check.equal("readMonth blank means this month",
                LocalDate.now().toString().substring(0, 7), j.readMonth("Month: "));

        InputHelper k = new InputHelper(new Scanner("bad|name\nhas space\nali\n"));
        Check.equal("readUsername refuses | and whitespace", "ali", k.readUsername("Username: "));

        InputHelper l = new InputHelper(new Scanner("3000\nx\n12.50\n"));
        Check.equal("readIncomeSen parses money", 300000, l.readIncomeSen("Income: "));

        InputHelper m = new InputHelper(new Scanner("\n"));
        Check.equal("readIncomeSen blank skips (returns 0)", 0, m.readIncomeSen("Income: "));
    }
}
