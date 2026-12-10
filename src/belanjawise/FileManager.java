package belanjawise;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * Saves every store to .txt files in the data folder and loads them back.
 * File formats (one record per line, fields separated by '|'):
 * <pre>
 * users.txt           username|passwordHash|ADMIN or MEMBER (passwordHash: pbkdf2$iterations$saltHex$hashHex)
 * transactions.txt    id|username|EXPENSE/INCOME/TRANSFER|yyyy-MM-dd|amountSen|CATEGORY|description|SOURCE
 *                     (SOURCE is a PaymentApp code: MANUAL, TNG, SHOPEEPAY, GRABPAY, BOOST, MAE, CIMB, OTHER_BANK)
 * budgets.txt         username|CATEGORY|limitSen
 * keywords.txt        KEYWORD|CATEGORY
 * merchant_rules.txt  username|MERCHANT_NORM|CATEGORY
 * profiles.txt        username|monthlyIncomeSen[|savingsTargetSen[|spendingLimitSen]] (target -1 = not set)
 * ai_log.txt          yyyy-MM-dd HH:mm:ss|username|feature|reply with newlines written as \n
 * goals.txt           id|username|name|targetSen|savedSen|deadline|savedMonth|savedThisMonthSen
 * accounts.txt        id|username|KIND|app|name|confirmedSen|confirmedDate|confirmedAfterTx
 * balance_log.txt     id|username|accountId|dateTime|KIND|estimatedSen|actualSen|accountName
 * money_moves.txt     txId|username|direction|counterpart
 * inbox.txt           pasted payment notifications, separated by a blank line (read by "Import notifications")
 * </pre>
 * (Task 2, Person A)
 */
public class FileManager {

    private static final String USERS = "users.txt";
    private static final String TRANSACTIONS = "transactions.txt";
    private static final String BUDGETS = "budgets.txt";
    private static final String KEYWORDS = "keywords.txt";
    private static final String MERCHANT_RULES = "merchant_rules.txt";
    private static final String PROFILES = "profiles.txt";
    private static final String AI_LOG = "ai_log.txt";
    private static final String INBOX = "inbox.txt";
    private static final String GOALS = "goals.txt";
    private static final String ACCOUNTS = "accounts.txt";
    private static final String BALANCE_LOG = "balance_log.txt";
    private static final String MONEY_MOVES = "money_moves.txt";
    private static final DateTimeFormatter LOG_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final String dataDir;

    /** @param dataDir folder for all data files, normally "data" */
    public FileManager(String dataDir) {
        this.dataDir = dataDir;
    }

    /**
     * Loads all data files into the stores. A missing file means no data.
     * Lines that cannot be read are skipped.
     *
     * @return how many lines were skipped
     */
    public int loadAll(UserStore users, TransactionStore transactions, BudgetStore budgets, RuleStore rules) {
        int skipped = 0;

        String[] lines = readLines(USERS);
        for (int i = 0; i < lines.length; i++) {
            try {
                if (!users.add(parseUser(lines[i]))) {
                    skipped++; // duplicate username
                }
            } catch (InvalidInputException e) {
                skipped++;
            }
        }

        lines = readLines(TRANSACTIONS);
        for (int i = 0; i < lines.length; i++) {
            try {
                Transaction t = parseTransaction(lines[i]);
                if (transactions.findById(t.getId()) == null) {
                    transactions.add(t);
                } else {
                    skipped++; // duplicate id
                }
            } catch (InvalidInputException e) {
                skipped++;
            }
        }

        lines = readLines(BUDGETS);
        for (int i = 0; i < lines.length; i++) {
            String[] f = lines[i].split("\\|", -1);
            long limit = f.length == 3 ? parseLongOrZero(f[2]) : 0;
            if (f.length == 3 && !f[0].isEmpty() && Category.isExpenseCategory(f[1]) && limit > 0) {
                budgets.setLimit(f[0], f[1], limit);
            } else {
                skipped++;
            }
        }

        lines = readLines(KEYWORDS);
        for (int i = 0; i < lines.length; i++) {
            String[] f = lines[i].split("\\|", -1);
            if (f.length != 2 || !Category.isKnown(f[1]) || !rules.addKeyword(f[0], f[1])) {
                skipped++;
            }
        }

        lines = readLines(MERCHANT_RULES);
        for (int i = 0; i < lines.length; i++) {
            String[] f = lines[i].split("\\|", -1);
            if (f.length == 3 && !f[0].isEmpty() && !f[1].isEmpty() && Category.isKnown(f[2])) {
                rules.learn(f[0], f[1], f[2]);
            } else {
                skipped++;
            }
        }
        return skipped;
    }

    /**
     * Same as the 4-argument loadAll, and also loads profiles.txt.
     *
     * @return how many lines were skipped in all files
     */
    public int loadAll(UserStore users, TransactionStore transactions, BudgetStore budgets, RuleStore rules,
                       ProfileStore profiles) {
        int skipped = loadAll(users, transactions, budgets, rules);
        String[] lines = readLines(PROFILES);
        for (int i = 0; i < lines.length; i++) {
            String[] f = lines[i].split("\\|", -1);
            boolean shape = f.length >= 2 && f.length <= 4;
            long income = shape ? parseLongOrZero(f[1]) : 0;
            long limit = f.length == 4 ? parseLongOrZero(f[3]) : 0;
            long target = Profile.NOT_SET;
            if (f.length >= 3) {
                try {
                    target = Long.parseLong(f[2].trim());
                } catch (NumberFormatException e) {
                    target = Profile.NOT_SET;
                }
            }
            if (shape && !f[0].isEmpty() && (income > 0 || target >= 0 || limit > 0)) {
                if (limit > 0) {
                    profiles.setSpendingLimit(f[0], limit);
                }
                if (income > 0) {
                    profiles.setIncome(f[0], income);
                }
                if (target >= 0) {
                    profiles.setSavingsTarget(f[0], target);
                }
            } else {
                skipped++;
            }
        }
        return skipped;
    }

    /** Same as the 4-argument saveAll, and also writes profiles.txt. */
    public void saveAll(UserStore users, TransactionStore transactions, BudgetStore budgets, RuleStore rules,
                        ProfileStore profiles) {
        saveAll(users, transactions, budgets, rules);
        String[] lines = new String[profiles.size()];
        for (int i = 0; i < profiles.size(); i++) {
            Profile p = profiles.get(i);
            lines[i] = p.getUsername() + "|" + p.getMonthlyIncomeSen()
                    + (p.getSpendingLimitSen() > 0 ? "|" + p.getSavingsTargetSen() + "|" + p.getSpendingLimitSen()
                    : p.getSavingsTargetSen() >= 0 ? "|" + p.getSavingsTargetSen() : "");
        }
        writeLines(PROFILES, lines);
    }

    /** Writes every store to its file, replacing the old contents. profiles.txt is left as it is. */
    public void saveAll(UserStore users, TransactionStore transactions, BudgetStore budgets, RuleStore rules) {
        String[] lines = new String[users.size()];
        for (int i = 0; i < users.size(); i++) {
            User u = users.get(i);
            lines[i] = Transaction.sanitize(u.getUsername()) + "|" + u.getPasswordHash() + "|" + u.getRole();
        }
        writeLines(USERS, lines);

        lines = new String[transactions.size()];
        for (int i = 0; i < transactions.size(); i++) {
            lines[i] = transactions.get(i).toFileLine();
        }
        writeLines(TRANSACTIONS, lines);

        lines = new String[budgets.size()];
        for (int i = 0; i < budgets.size(); i++) {
            Budget b = budgets.get(i);
            lines[i] = b.getUsername() + "|" + b.getCategory() + "|" + b.getLimitSen();
        }
        writeLines(BUDGETS, lines);

        lines = new String[rules.keywordCount()];
        for (int i = 0; i < rules.keywordCount(); i++) {
            KeywordRule k = rules.keywordAt(i);
            lines[i] = Transaction.sanitize(k.getKeyword()) + "|" + k.getCategory();
        }
        writeLines(KEYWORDS, lines);

        lines = new String[rules.merchantRuleCount()];
        for (int i = 0; i < rules.merchantRuleCount(); i++) {
            MerchantRule m = rules.merchantRuleAt(i);
            lines[i] = m.getUsername() + "|" + Transaction.sanitize(m.getMerchantNorm()) + "|" + m.getCategory();
        }
        writeLines(MERCHANT_RULES, lines);
    }

    /**
     * Loads goals.txt into the store. A missing file means no goals.
     *
     * @return how many lines were skipped
     */
    public int loadGoals(GoalStore goals) {
        int skipped = 0;
        String[] lines = readLines(GOALS);
        for (int i = 0; i < lines.length; i++) {
            String[] f = lines[i].split("\\|", -1);
            try {
                if (f.length != 8 || f[1].isEmpty() || f[2].isEmpty()) {
                    throw new NumberFormatException("wrong number of fields");
                }
                long target = Long.parseLong(f[3]);
                if (target <= 0) {
                    throw new NumberFormatException("target");
                }
                goals.add(new Goal(Integer.parseInt(f[0]), f[1], f[2], target, Long.parseLong(f[4]), f[5], f[6],
                        Long.parseLong(f[7])));
            } catch (NumberFormatException e) {
                skipped++;
            }
        }
        return skipped;
    }

    /** Writes goals.txt: one goal per line, id|username|name|targetSen|savedSen|deadline|savedMonth|savedThisMonthSen. */
    public void saveGoals(GoalStore goals) {
        String[] lines = new String[goals.size()];
        for (int i = 0; i < goals.size(); i++) {
            lines[i] = goals.get(i).toFileLine();
        }
        writeLines(GOALS, lines);
    }

    /**
     * Loads the Unified Money files (accounts.txt, balance_log.txt, money_moves.txt) into the stores.
     * Missing files mean no data.
     *
     * @return how many lines were skipped
     */
    public int loadMoney(AccountStore accounts, BalanceLog log, MoneyMoves moves) {
        int skipped = 0;
        String[] lines = readLines(ACCOUNTS);
        for (int i = 0; i < lines.length; i++) {
            String[] f = lines[i].split("\\|", -1);
            try {
                if (f.length != 8 || f[1].isEmpty() || f[4].isEmpty()) {
                    throw new InvalidInputException("wrong number of fields");
                }
                accounts.add(MoneyAccount.create(f[2], Integer.parseInt(f[0]), f[1], f[4], f[3], Long.parseLong(f[5]), f[6],
                        Integer.parseInt(f[7])));
            } catch (InvalidInputException | NumberFormatException e) {
                skipped++;
            }
        }
        lines = readLines(BALANCE_LOG);
        for (int i = 0; i < lines.length; i++) {
            String[] f = lines[i].split("\\|", -1);
            try {
                if (f.length != 8 || f[1].isEmpty()) {
                    throw new NumberFormatException("wrong number of fields");
                }
                log.add(new BalanceChange(Integer.parseInt(f[0]), f[1], Integer.parseInt(f[2]), f[7], f[3], f[4],
                        Long.parseLong(f[5]), Long.parseLong(f[6])));
            } catch (NumberFormatException e) {
                skipped++;
            }
        }
        lines = readLines(MONEY_MOVES);
        for (int i = 0; i < lines.length; i++) {
            String[] f = lines[i].split("\\|", -1);
            try {
                if (f.length != 4 || f[1].isEmpty()) {
                    throw new NumberFormatException("wrong number of fields");
                }
                moves.record(Integer.parseInt(f[0]), f[1], f[2].isEmpty() ? null : f[2], f[3]);
            } catch (NumberFormatException e) {
                skipped++;
            }
        }
        return skipped;
    }

    /** Writes accounts.txt, balance_log.txt and money_moves.txt. */
    public void saveMoney(AccountStore accounts, BalanceLog log, MoneyMoves moves) {
        String[] lines = new String[accounts.size()];
        for (int i = 0; i < accounts.size(); i++) {
            lines[i] = accounts.get(i).toFileLine();
        }
        writeLines(ACCOUNTS, lines);
        lines = new String[log.size()];
        for (int i = 0; i < log.size(); i++) {
            lines[i] = log.get(i).toFileLine();
        }
        writeLines(BALANCE_LOG, lines);
        lines = new String[moves.size()];
        for (int i = 0; i < moves.size(); i++) {
            lines[i] = moves.lineAt(i);
        }
        writeLines(MONEY_MOVES, lines);
    }

    /**
     * Reads one transactions.txt line and creates an Expense, Income or Transfer by its TYPE.
     *
     * @throws InvalidInputException if the line is not in the expected format
     */
    public static Transaction parseTransaction(String line) throws InvalidInputException {
        String[] f = line.split("\\|", -1);
        if (f.length != 8) {
            throw new InvalidInputException("Expected 8 fields but found " + f.length);
        }
        int id;
        long amount;
        try {
            id = Integer.parseInt(f[0]);
            amount = Long.parseLong(f[4]);
            LocalDate.parse(f[3]);
        } catch (NumberFormatException | DateTimeParseException e) {
            throw new InvalidInputException("Bad number or date in: " + line);
        }
        if (id <= 0 || amount <= 0 || f[1].isEmpty() || !Category.isKnown(f[5])) {
            throw new InvalidInputException("Bad id, amount, user or category in: " + line);
        }
        if (!PaymentApp.isKnown(f[7])) {
            throw new InvalidInputException("Unknown source: " + f[7]);
        }
        if (f[2].equals("EXPENSE")) {
            return new Expense(id, f[1], f[3], amount, f[5], f[6], f[7]);
        } else if (f[2].equals("INCOME")) {
            return new Income(id, f[1], f[3], amount, f[5], f[6], f[7]);
        } else if (f[2].equals("TRANSFER")) {
            return new Transfer(id, f[1], f[3], amount, f[5], f[6], f[7]);
        }
        throw new InvalidInputException("Unknown transaction type: " + f[2]);
    }

    /** Writes a report to dataDir/reports/fileName and returns the file's path. */
    public String saveReport(String fileName, String content) {
        File folder = new File(dataDir, "reports");
        folder.mkdirs();
        File file = new File(folder, fileName);
        try (PrintWriter out = openWriter(file, false)) {
            out.print(content);
        } catch (IOException e) {
            System.out.println("Could not save the report: " + e.getMessage());
        }
        return file.getPath();
    }

    /** Appends one AI reply to ai_log.txt: "yyyy-MM-dd HH:mm:ss|username|feature|reply" (newlines as \n). */
    public void appendAiLog(String username, String feature, String reply) {
        new File(dataDir).mkdirs();
        String oneLine = (reply == null ? "" : reply).replace("\r", "").replace("\n", "\\n");
        String line = LocalDateTime.now().format(LOG_TIME) + "|" + Transaction.sanitize(username) + "|"
                + Transaction.sanitize(feature) + "|" + oneLine;
        try (PrintWriter out = openWriter(new File(dataDir, AI_LOG), true)) {
            out.println(line);
        } catch (IOException e) {
            System.out.println("Could not write the AI log: " + e.getMessage());
        }
    }

    /** The whole AI log, or "(no AI replies yet)". */
    public String readAiLog() {
        String[] lines = readLines(AI_LOG);
        if (lines.length == 0) {
            return "(no AI replies yet)";
        }
        StringBuilder all = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            all.append(lines[i]).append(System.lineSeparator());
        }
        return all.toString();
    }

    /** This user's lines of the AI log ("yyyy-MM-dd HH:mm:ss|username|feature|reply"), oldest first. */
    public String[] aiLogFor(String username) {
        String[] lines = readLines(AI_LOG);
        String[] mine = new String[lines.length];
        int n = 0;
        for (int i = 0; i < lines.length; i++) {
            if (isAiLogOf(lines[i], username)) {
                mine[n++] = lines[i];
            }
        }
        String[] result = new String[n];
        for (int i = 0; i < n; i++) {
            result[i] = mine[i];
        }
        return result;
    }

    /** Removes this user's lines from the AI log; returns how many were removed. */
    public int deleteAiLogFor(String username) {
        String[] lines = readLines(AI_LOG);
        int removed = aiLogFor(username).length;
        if (removed == 0) {
            return 0;
        }
        try (PrintWriter out = openWriter(new File(dataDir, AI_LOG), false)) {
            for (int i = 0; i < lines.length; i++) {
                if (!isAiLogOf(lines[i], username)) {
                    out.println(lines[i]);
                }
            }
        } catch (IOException e) {
            System.out.println("Could not write the AI log: " + e.getMessage());
            return 0;
        }
        return removed;
    }

    /** True when the second field of this AI log line is the username. */
    private static boolean isAiLogOf(String line, String username) {
        int first = line.indexOf('|');
        int second = first < 0 ? -1 : line.indexOf('|', first + 1);
        return second > first && line.substring(first + 1, second).equals(username);
    }

    /**
     * The notifications waiting in dataDir/inbox.txt, one string per notification.
     * Notifications are separated by one or more blank lines; one notification may span several
     * lines, which are trimmed and joined with a newline. Returns an empty array if there is no file.
     */
    public String[] readInbox() {
        String[] lines = readAllLines(INBOX);
        String[] blocks = new String[lines.length];
        int count = 0;
        StringBuilder current = new StringBuilder();
        for (int i = 0; i <= lines.length; i++) {
            boolean blank = i == lines.length || lines[i].trim().isEmpty();
            if (blank) {
                if (current.length() > 0) {
                    blocks[count] = current.toString();
                    count++;
                    current = new StringBuilder();
                }
            } else {
                if (current.length() > 0) {
                    current.append('\n');
                }
                current.append(lines[i].trim());
            }
        }
        String[] result = new String[count];
        for (int i = 0; i < count; i++) {
            result[i] = blocks[i];
        }
        return result;
    }

    /** Empties inbox.txt after its notifications were imported, so they are not imported twice. */
    public void clearInbox() {
        writeLines(INBOX, new String[0]);
    }

    /** Reads one users.txt line. */
    private static User parseUser(String line) throws InvalidInputException {
        String[] f = line.split("\\|", -1);
        if (f.length != 3 || f[0].isEmpty() || f[1].isEmpty()) {
            throw new InvalidInputException("Bad user line: " + line);
        }
        if (f[2].equals("ADMIN")) {
            return new AdminUser(f[0], f[1]);
        } else if (f[2].equals("MEMBER")) {
            return new MemberUser(f[0], f[1]);
        }
        throw new InvalidInputException("Unknown role: " + f[2]);
    }

    private static long parseLongOrZero(String text) {
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Returns the non-blank lines of a data file; an empty array if it does not exist. */
    private String[] readLines(String fileName) {
        String[] all = readAllLines(fileName);
        int count = 0;
        for (int i = 0; i < all.length; i++) {
            if (!all[i].trim().isEmpty()) {
                count++;
            }
        }
        String[] result = new String[count];
        int next = 0;
        for (int i = 0; i < all.length; i++) {
            if (!all[i].trim().isEmpty()) {
                result[next] = all[i];
                next++;
            }
        }
        return result;
    }

    /**
     * Returns every line of a data file, blank ones included; an empty array if it does not exist.
     * A byte-order mark at the start (added by some editors such as Notepad) is removed.
     */
    private String[] readAllLines(String fileName) {
        File file = new File(dataDir, fileName);
        if (!file.exists()) {
            return new String[0];
        }
        String[] lines = new String[100];
        int count = 0;
        try (BufferedReader in = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line = in.readLine();
            while (line != null) {
                if (count == 0 && line.length() > 0 && line.charAt(0) == '﻿') {
                    line = line.substring(1);
                }
                if (count == lines.length) {
                    String[] bigger = new String[lines.length * 2];
                    for (int i = 0; i < count; i++) {
                        bigger[i] = lines[i];
                    }
                    lines = bigger;
                }
                lines[count] = line;
                count++;
                line = in.readLine();
            }
        } catch (IOException e) {
            System.out.println("Could not read " + fileName + ": " + e.getMessage());
        }
        String[] result = new String[count];
        for (int i = 0; i < count; i++) {
            result[i] = lines[i];
        }
        return result;
    }

    /** Replaces a data file with these lines, creating the data folder if needed. */
    private void writeLines(String fileName, String[] lines) {
        new File(dataDir).mkdirs();
        try (PrintWriter out = openWriter(new File(dataDir, fileName), false)) {
            for (int i = 0; i < lines.length; i++) {
                out.println(lines[i]);
            }
        } catch (IOException e) {
            System.out.println("Could not save " + fileName + ": " + e.getMessage());
        }
    }

    private static PrintWriter openWriter(File file, boolean append) throws IOException {
        return new PrintWriter(new OutputStreamWriter(new FileOutputStream(file, append), StandardCharsets.UTF_8));
    }
}
