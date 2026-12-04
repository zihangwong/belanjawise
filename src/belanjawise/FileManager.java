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
 * users.txt           username|sha256PasswordHex|ADMIN or MEMBER
 * transactions.txt    id|username|EXPENSE/INCOME/TRANSFER|yyyy-MM-dd|amountSen|CATEGORY|description|MANUAL or TNG
 * budgets.txt         username|CATEGORY|limitSen
 * keywords.txt        KEYWORD|CATEGORY
 * merchant_rules.txt  username|MERCHANT_NORM|CATEGORY
 * ai_log.txt          yyyy-MM-dd HH:mm:ss|username|feature|reply with newlines written as \n
 * </pre>
 * (Task 2, Person A)
 */
public class FileManager {

    private static final String USERS = "users.txt";
    private static final String TRANSACTIONS = "transactions.txt";
    private static final String BUDGETS = "budgets.txt";
    private static final String KEYWORDS = "keywords.txt";
    private static final String MERCHANT_RULES = "merchant_rules.txt";
    private static final String AI_LOG = "ai_log.txt";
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

    /** Writes every store to its file, replacing the old contents. */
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
        if (!f[7].equals("MANUAL") && !f[7].equals("TNG")) {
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

    /**
     * Returns the non-blank lines of a data file; an empty array if it does not exist.
     * A byte-order mark (added by some editors such as Notepad) is removed.
     */
    private String[] readLines(String fileName) {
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
                if (count == 0 && line.startsWith("﻿")) {
                    line = line.substring(1);
                }
                if (!line.trim().isEmpty()) {
                    if (count == lines.length) {
                        String[] bigger = new String[lines.length * 2];
                        for (int i = 0; i < count; i++) {
                            bigger[i] = lines[i];
                        }
                        lines = bigger;
                    }
                    lines[count] = line;
                    count++;
                }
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
