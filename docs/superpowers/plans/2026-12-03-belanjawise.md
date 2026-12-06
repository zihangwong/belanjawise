# BelanjaWise Implementation Plan (team of 4)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build BelanjaWise, a Java console expense tracker with Admin and Member roles. It stores data in arrays and .txt files, sorts Malaysian merchants into categories automatically, and has an AI helper with a fallback when the AI is unavailable.

**Architecture:** One package, `belanjawise`, compiled with plain `javac`. Task 1 lands first and creates **every class**. The model classes are complete; every other class is a stub with its final public signatures, and each stub method throws `UnsupportedOperationException("TODO Task N")`. The four people then fill in only the files they own, in parallel, and nobody waits on anybody else to compile. Tests use a hand-written runner, `TestMain`.

**Tech Stack:** Java 17 (`--release 17`; JDK 17+ works), `java.util.Scanner`, `java.io`, `java.net.HttpURLConnection`, `java.security.MessageDigest`, `java.time.LocalDate`. No external libraries.

**Spec:** `docs/superpowers/specs/2026-12-03-belanjawise-design.md`

## Who does what

| Task | Owner | Files they own | When |
|---|---|---|---|
| 1 Foundation | **Lead** (built with Claude) | model classes, all stubs, test runner, scripts, README skeleton | Wed 3 Dec – Thu 4 Dec; merge first |
| 2 Data layer | **Person A** | `PasswordUtil`, `UserStore`, `TransactionStore`, `BudgetStore`, `RuleStore`, `FileManager` | Thu 4 – Sun 7 Dec |
| 3 Menus & roles | **Person B** | `InputHelper`, `App`, `Main`, `AdminUser`, `MemberUser` | Thu 4 – Sun 7 Dec (flow tests pass once A and C have merged) |
| 4 Smart features | **Person C** | `MerchantClassifier`, `TngNotificationParser`, `ReportGenerator` | Thu 4 – Sun 7 Dec |
| 5 AI | **Person D** | `AIHelper`, `AIAdvisor`, `config.example.txt`, README AI/SDG/file-format sections | Thu 4 – Sun 7 Dec |
| 7 Multi-app, income, advice | **B, C, D** (A's part done) | see Task 7 | Sun 6 – Mon 8 Dec |
| 6 Integration & demo | **Everyone** | bug fixes in their own files, `docs/DEMO.md` | Mon 8 – Tue 9 Dec |
| Submit | Lead | — | by Wed 10 Dec, 11:00 pm |

**Git rules:** `main` is protected by convention. Each person works on `feat/<area>` (`feat/data`, `feat/menus`, `feat/smart`, `feat/ai`), changes **only their own files plus their own test file**, runs `./scripts/test.sh` before pushing, and opens a pull request to `main`. Merge order is A → C → D → B. B rebases last because B's flow tests need everyone else's code.

## Global Constraints

- Package `belanjawise`. Sources go in `src/belanjawise/`, tests in `test/belanjawise/`.
- **No `ArrayList`, `LinkedList`, `HashMap`, `HashSet` or any other collection for storing objects.** Use plain arrays plus an `int` counter. Arrays start at capacity 100 and double, copied in a `for` loop, when full.
- Money is `long` sen. Dates are `yyyy-MM-dd` and months are `yyyy-MM`, both as `String`.
- Category codes and labels, exactly: `FOOD` Food · `SHOPPING` Shopping & Daily · `TRANSPORT` Transport · `BILLS` Bills · `ENTERTAINMENT` Entertainment · `TRANSFER_OUT` Transfer to People · `OTHER` Other · `TRANSFER_IN` Transfer In · `REFUND` Refund/Cashback · `OTHER_INCOME` Other Income · `INTERNAL` Internal Transfer
- Data lives in `data/` (git-ignored). File formats exactly as spec §5.7. Inside user text, replace `|` with `/`, and `\r`/`\n` with a space.
- All console output is ASCII. Bars use `#`, at most 20.
- Every class and every public method has a `/** ... */` comment.
- No JSON library. The only API configuration is `config.txt` (git-ignored); `config.example.txt` is committed.
- Every AI reply shown to a user is appended to `data/ai_log.txt`.
- The first run creates admin account `admin` / `admin123`.
- Build and test: `./scripts/test.sh` (Git Bash/macOS/Linux) or `./scripts/test.ps1` (PowerShell). It compiles with `javac --release 17 -encoding UTF-8` and runs `belanjawise.TestMain`. It exits non-zero if any check fails.

## Review Focus

1. **Bad typing anywhere in the menus** (letters where a number is expected, blank input, negative or zero amounts, an impossible date like 2026-02-30): the program re-prompts and never crashes. → Task 3 tests.
2. **Missing or corrupted data files at startup** (deleted `data/`, a truncated line, a non-numeric amount): the program starts, skips the bad lines and prints how many were skipped. → Task 2 tests.
3. **AI unavailable in every way** (no `config.txt`, empty key, no internet, HTTP 401/500, an unexpected JSON shape): `AIServiceException` is thrown, the fallback message is shown, and the expense is still saved after the user picks a category. → Task 5 tests and Task 3 flow test.
4. **User text that would break the file format** (`|` or a line break in a description, a merchant or a pasted notification): it is sanitised on save and reloads as one record. → Task 1 and Task 2 tests.
5. **More records than the starting array size** (over 100 transactions): the arrays grow and nothing is lost. → Task 2 tests.

---

### Task 1: Foundation — model classes, all stubs, test runner (Lead)

**Files (all new):**
- Complete: `src/belanjawise/Money.java`, `Category.java`, `Transaction.java`, `Expense.java`, `Income.java`, `Transfer.java`, `User.java`, `InvalidInputException.java`, `AIServiceException.java`, `ParsedNotification.java`, `Budget.java`, `KeywordRule.java`, `MerchantRule.java`
- Stubs with final signatures (every method throws `UnsupportedOperationException("TODO Task N")`; `getRole()` is implemented in the user subclasses): `PasswordUtil`, `UserStore`, `TransactionStore`, `BudgetStore`, `RuleStore`, `FileManager` (Task 2); `InputHelper`, `App`, `Main`, `AdminUser`, `MemberUser` (Task 3); `MerchantClassifier`, `TngNotificationParser`, `ReportGenerator` (Task 4); `AIHelper`, `AIAdvisor` (Task 5)
- Tests: `test/belanjawise/TestMain.java`, `Check.java`, `ModelTest.java`, plus empty `run()` bodies in `StoresTest`, `FileManagerTest`, `InputHelperTest`, `AppFlowTest`, `ClassifierTest`, `ParserTest`, `ReportTest`, `AIHelperTest`, `AIAdvisorTest` (each owner fills their own)
- Other: `scripts/test.sh`, `scripts/test.ps1`, `scripts/run.sh`, `scripts/run.ps1` (compile `src` to `out/`, run `belanjawise.Main`), `.gitignore` (`out/`, `data/`, `config.txt`, `*.class`, `nbproject/private/`), `README.md` (section headings only; Task 5 and the Lead fill them in)

**Interfaces — Produces (every later task relies on these exact names):**
```java
// Money (final, static only)
static long parseSen(String text) throws InvalidInputException // "12", "12.5", "RM12.50", "RM 1,234.50"; rejects <=0, >2 decimals, non-numbers, blank
static String format(long sen)                                // 123450 -> "RM1,234.50"
// Category (final, constants + static helpers)
String FOOD="FOOD", SHOPPING, TRANSPORT, BILLS, ENTERTAINMENT, TRANSFER_OUT, OTHER, TRANSFER_IN, REFUND, OTHER_INCOME, INTERNAL;
String[] EXPENSE = {FOOD,SHOPPING,TRANSPORT,BILLS,ENTERTAINMENT,TRANSFER_OUT,OTHER}; String[] INCOME = {TRANSFER_IN,REFUND,OTHER_INCOME};
static String label(String code); static boolean isExpenseCategory(String code); static boolean isIncomeCategory(String code)
// Transaction (abstract)
protected Transaction(int id, String username, String date, long amountSen, String category, String description, String source) // source "MANUAL" | "TNG"
int getId(); String getUsername(); String getDate(); long getAmountSen(); String getCategory(); void setCategory(String c); String getDescription(); String getSource();
abstract String getType();       // "EXPENSE" | "INCOME" | "TRANSFER"
abstract long signedAmount();    // Expense -amount, Income +amount, Transfer 0
abstract String describe();      // "#7  2026-12-03  -RM12.50  Food  Restoran A"   (sign: Expense "-", Income "+", Transfer "~")
String toFileLine();             // id|username|TYPE|date|amountSen|CATEGORY|description|source  (description sanitised)
static String sanitize(String text) // '|' -> '/', '\r' and '\n' -> ' '
// Expense, Income, Transfer: same constructor arguments as Transaction
// User (abstract)
protected User(String username, String passwordHash)
String getUsername(); String getPasswordHash(); void setPasswordHash(String h); boolean checkPassword(String plain) // PasswordUtil.hash(plain).equals(hash)
abstract String getRole();       // "ADMIN" | "MEMBER"
abstract void runMenu(App app);  // role menu loop; returns on logout
// InvalidInputException, AIServiceException: checked, extends Exception, constructor (String message)
// ParsedNotification: final fields + getters: String type, long amountSen, String merchant, String fixedCategory (null when it must be classified)
// Budget(String username, String category, long limitSen) + getters, setLimitSen
// KeywordRule(String keyword, String category) + getters
// MerchantRule(String username, String merchantNorm, String category) + getters, setCategory
```
Test runner: `Check.equal(String name, Object expected, Object actual)`, `Check.isTrue(String name, boolean condition)`, `Check.throwsType(String name, Class<? extends Throwable> type, Check.Block block)` where `interface Block { void run() throws Exception; }`. `TestMain.main` calls every `XxxTest.run()` in a fixed order, catches anything a test throws (an unexpected exception counts as a failure), prints `PASSED n, FAILED m`, and calls `System.exit(1)` if `m > 0`.

- [ ] **Step 1: Create the folder layout, `.gitignore`, `scripts/test.sh` and `scripts/test.ps1`, and `Check`/`TestMain` with `ModelTest` called first.**
- [ ] **Step 2: Write the failing `ModelTest.run()`:**
  - `Money.parseSen("12")` = 1200; `"12.5"` = 1250; `"RM12.50"` = 1250; `"RM 1,234.50"` = 123450
  - `Money.parseSen` throws `InvalidInputException` for `"0"`, `"-5"`, `"12.345"`, `"abc"`, `""`
  - `Money.format(123450)` = `"RM1,234.50"`; `Money.format(5)` = `"RM0.05"`
  - `new Expense(7,"ali","2026-12-03",1250,"FOOD","Restoran A|B\nC","MANUAL").toFileLine()` = `"7|ali|EXPENSE|2026-12-03|1250|FOOD|Restoran A/B C|MANUAL"`
  - `signedAmount()`: Expense −1250, Income +1250, Transfer 0; `getType()`: `"EXPENSE"`, `"INCOME"`, `"TRANSFER"`
  - `new Expense(7,"ali","2026-12-03",1250,"FOOD","Restoran A","MANUAL").describe()` = `"#7  2026-12-03  -RM12.50  Food  Restoran A"`; the same data as Income starts the amount with `+`, as Transfer with `~`
  - `Category.label("SHOPPING")` = `"Shopping & Daily"`; `isExpenseCategory("FOOD")` true; `isExpenseCategory("TRANSFER_IN")` false; `isIncomeCategory("REFUND")` true
- [ ] **Step 3:** Run `./scripts/test.sh`. Expected: compile errors or FAILED > 0.
- [ ] **Step 4:** Implement the complete model classes listed above, and create every stub with the exact signatures from each later task's **Interfaces** block.
- [ ] **Step 5:** Run `./scripts/test.sh`. Expected: `FAILED 0`. The other test classes are empty, so they pass.
- [ ] **Step 6:** Import into NetBeans ("Java Project with Existing Sources": source root `src`, test root `test`), run `belanjawise.Main`, and check that it starts. It prints the TODO exception, which is expected at this stage.
- [ ] **Step 7:** Commit `feat: foundation — model classes, stubs, test runner`, push `main`, and send the four teammates the repository link and this plan.

---

### Task 2: Data layer — arrays and text files (Person A)

**Files:** Modify `src/belanjawise/PasswordUtil.java`, `UserStore.java`, `TransactionStore.java`, `BudgetStore.java`, `RuleStore.java`, `FileManager.java`. Test: `test/belanjawise/StoresTest.java`, `FileManagerTest.java`.

**Interfaces:**
- Consumes: the Task 1 model classes.
- Produces:
```java
// PasswordUtil
static String hash(String plain)                       // SHA-256, lower-case hex
// UserStore
boolean add(User u)                 // false if the username exists (case-insensitive)
User find(String username)          // case-insensitive, null if none
boolean delete(String username)
int size(); User get(int index); int countByRole(String role)
// TransactionStore
int nextId()                        // 1 + highest id ever added or loaded
void add(Transaction t)
Transaction findById(int id)
boolean delete(int id, String username)                // false unless it exists and belongs to username
int deleteAllForUser(String username)                  // returns how many were removed
Transaction[] forUser(String username)                 // new array sized exactly, oldest first
Transaction[] forUserInMonth(String username, String month)
Transaction[] inMonth(String month)                    // all users (admin report)
Transaction[] search(String username, String keyword)  // description contains keyword, case-insensitive
int size(); Transaction get(int index)
// BudgetStore
void setLimit(String username, String category, long limitSen)  // replaces an existing one
long getLimit(String username, String category)                  // 0 = no budget
Budget[] forUser(String username); int deleteAllForUser(String username); int size(); Budget get(int i)
// RuleStore
boolean addKeyword(String keyword, String category)    // stored upper-case; false if it exists
boolean deleteKeyword(String keyword)
int keywordCount(); KeywordRule keywordAt(int i)
void learn(String username, String merchantNorm, String category)  // replaces an existing rule
String learnedCategory(String username, String merchantNorm)       // null if none
int deleteAllForUser(String username); int merchantRuleCount(); MerchantRule merchantRuleAt(int i)
// FileManager
FileManager(String dataDir)
int loadAll(UserStore u, TransactionStore t, BudgetStore b, RuleStore r) // returns the number of skipped bad lines; missing files = empty
void saveAll(UserStore u, TransactionStore t, BudgetStore b, RuleStore r)
static Transaction parseTransaction(String line) throws InvalidInputException // picks Expense/Income/Transfer by TYPE
String saveReport(String fileName, String content)    // writes dataDir/reports/fileName, returns its path
void appendAiLog(String username, String feature, String reply) // "yyyy-MM-dd HH:mm:ss|user|feature|reply" with newlines as \n
String readAiLog()                                     // whole log, or "(no AI replies yet)"
```
`loadAll` does **not** seed anything. `App` (Task 3) creates the admin account and the default keywords when the stores are empty.

- [ ] **Step 1: Write the failing `StoresTest.run()`:**
  - `PasswordUtil.hash("admin123")` = `"240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9"`
  - `UserStore`: after adding `ali`, adding `ALI` returns false; `find("Ali")` returns it; `countByRole("MEMBER")` = 1; after `delete("ali")`, `find` returns null
  - `TransactionStore`: add 250 expenses → `size()` = 250 and `findById(250)` is not null (the array grew); `delete(5,"someoneElse")` = false; `forUserInMonth("ali","2026-12")` returns only December and only ali's; `search("ali","ah seng")` finds `"RESTORAN AH SENG"`; after adding id 300, `nextId()` = 301
  - `BudgetStore`: `setLimit` twice for the same user and category keeps one record holding the second value; `getLimit` for an unset category = 0
  - `RuleStore`: `addKeyword("mamak","FOOD")` then `addKeyword("MAMAK","FOOD")` = false; `learn` twice keeps one rule with the newer category; `learnedCategory("ali","NOPE")` = null; `deleteAllForUser("ali")` removes only ali's rules
- [ ] **Step 2: Write the failing `FileManagerTest.run()`** (use a fresh directory from `Files.createTempDirectory`):
  - Save stores holding one admin, one member, 3 transactions (one of each type, one description containing `|` and `\n`), 1 budget, 2 keywords and 1 merchant rule; load them into new stores → same sizes and same `toFileLine()` values; `nextId()` continues after the highest loaded id
  - A `transactions.txt` containing one good line, `"garbage"` and `"1|ali|EXPENSE|2026-12-03|notanumber|FOOD|x|MANUAL"` → `loadAll` returns 2 and loads 1 transaction
  - `loadAll` on a directory with no files returns 0 and leaves the stores empty
  - `parseTransaction("1|ali|BOGUS|2026-12-03|100|FOOD|x|MANUAL")` throws `InvalidInputException`
  - `saveReport("ali_2026-12.txt","hello")` → the returned path exists and contains `hello`
  - `appendAiLog("ali","advice","line1\nline2")` → `readAiLog()` contains `|ali|advice|line1\nline2` (a literal backslash-n)
- [ ] **Step 3:** Run `./scripts/test.sh`. Expected: FAILED > 0 (TODO exceptions).
- [ ] **Step 4:** Implement. Use `BufferedReader`/`FileReader` and `PrintWriter`/`FileWriter` (UTF-8), `split("\\|", -1)`, and `Long.parseLong` inside a `try`. Count the bad lines. Write the whole file on save. `appendAiLog` opens the file in append mode.
- [ ] **Step 5:** Run `./scripts/test.sh`. Expected: `FAILED 0`.
- [ ] **Step 6:** Commit `feat: array stores and text-file persistence`, push `feat/data`, open a PR.

---

### Task 3: Menus and roles (Person B)

**Files:** Modify `src/belanjawise/InputHelper.java`, `App.java`, `Main.java`, `AdminUser.java`, `MemberUser.java`. Test: `test/belanjawise/InputHelperTest.java`, `AppFlowTest.java`.

**Interfaces:**
- Consumes: Task 2 stores and `FileManager`; Task 4 `MerchantClassifier`, `TngNotificationParser`, `ReportGenerator`; Task 5 `AIHelper`, `AIAdvisor`.
- Produces:
```java
// InputHelper — every method re-prompts until the input is valid
InputHelper(Scanner in)
int readMenuChoice(String prompt, int min, int max)
String readNonEmpty(String prompt)
long readMoney(String prompt)                  // via Money.parseSen
String readDate(String prompt)                 // blank = today; must be a real date (LocalDate.parse)
String readMonth(String prompt)                // blank = current month; yyyy-MM
String readCategory(String prompt, String[] codes) // numbered list "1) Food" ...; returns the code
boolean readYesNo(String prompt)               // y/yes/n/no, any case
// App
App(Scanner in, String dataDir, String configPath)
void run()      // load; seed admin/admin123 if there are no users and seed keywords if there are none; main menu 1 Login, 2 Register, 0 Exit; save on exit
void save()
UserStore users(); TransactionStore transactions(); BudgetStore budgets(); RuleStore rules(); FileManager files();
MerchantClassifier classifier(); TngNotificationParser parser(); ReportGenerator reports(); AIAdvisor advisor(); InputHelper input();
Transaction addExpense(MemberUser u, String description, long amountSen, String date, String source)
    // classifier.classify → else advisor.suggestCategory (show "AI suggests: <label>", ask y/n) → else readCategory;
    // on AIServiceException print the spec §5.6 message; learn the chosen category; store; save; print the budget warning if there is one
// Main
public static void main(String[] args)   // new App(new Scanner(System.in), "data", "config.txt").run()
```
Member menu, numbered exactly: `1` Add expense · `2` Add income · `3` Paste TNG notification · `4` View a month · `5` Search · `6` Delete a transaction · `7` Change category · `8` Set budget · `9` Monthly report (print it and save it with `files().saveReport(username+"_"+month+".txt", …)`) · `10` AI spending advice · `11` Change password · `0` Logout.
Admin menu: `1` List users · `2` Delete user (cannot delete itself; removes the user's transactions, budgets and rules) · `3` List keyword rules · `4` Add keyword rule · `5` Delete keyword rule · `6` System report (print and save as `system_<month>.txt`) · `7` View AI log · `0` Logout.
Add expense asks for description, then amount, then date. Register asks for username, then password; a new account is always a MEMBER, and you return to the main menu afterwards. When the input runs out (`NoSuchElementException`), `run()` saves and returns quietly.

- [ ] **Step 1: Write the failing `InputHelperTest.run()`** (feed input with `new Scanner("...")`):
  - `readMenuChoice("> ",1,5)` with `"abc\n0\n3\n"` → 3
  - `readMoney` with `"x\n-1\n12.50\n"` → 1250
  - `readDate` with `"\n"` → `LocalDate.now().toString()`; with `"2026-02-30\n2026-12-03\n"` → `"2026-12-03"`
  - `readCategory("> ", Category.EXPENSE)` with `"9\n1\n"` → `"FOOD"`
  - `readYesNo` with `"maybe\nY\n"` → true
- [ ] **Step 2: Write the failing `AppFlowTest.run()`.** Each case uses a fresh temp data directory, a config path that does not exist, and captured `System.out` (restore it afterwards).
  - **Keyword expense:** input `"2\nali\npw123\n1\nali\npw123\n1\nRestoran Ah Seng\n12.50\n2026-12-03\n0\n0\n"` → `transactions.txt` contains `"|ali|EXPENSE|2026-12-03|1250|FOOD|Restoran Ah Seng|MANUAL"`
  - **AI fallback:** register and log in as above, then `"1\nWarung Pak Abu\n9\n2026-12-03\n1\n0\n0\n"` → the output contains `"AI is unavailable right now"`, `transactions.txt` contains `"|FOOD|Warung Pak Abu|"`, and `merchant_rules.txt` contains `"ali|WARUNG PAK ABU|FOOD"`
  - **Admin:** first run, `"1\nadmin\nadmin123\n1\n0\n0\n"` → the output contains `"admin"` and `"ADMIN"`
  - **Garbage input:** `"x\n9\n\n0\n"` at the main menu → returns normally, no exception
  - **Input ends mid-menu:** `"1\nadmin\nadmin123\n"` → `run()` returns normally and `users.txt` exists
- [ ] **Step 3:** Run `./scripts/test.sh`. Expected: FAILED > 0.
- [ ] **Step 4:** Implement `InputHelper`, then `App`, `Main` and both `runMenu` methods. `MemberUser.runMenu` and `AdminUser.runMenu` are the overridden behaviour the brief asks for. Paste TNG notification: `parser().parse(text)`. If it has a `fixedCategory`, store it as an `Income`/`Transfer` with source `TNG`; otherwise call `addExpense(..., "TNG")`. On `InvalidInputException`, print its message and return to the menu.
- [ ] **Step 5:** Run `./scripts/test.sh`. `InputHelperTest` should pass straight away. `AppFlowTest` passes once Tasks 2 and 4 have merged into your branch (`git rebase main`). Expected at the end: `FAILED 0`.
- [ ] **Step 6:** Commit `feat: menus for admin and member roles`, push `feat/menus`, open a PR (merged last).

---

### Task 4: Smart features — classification, TNG parser, reports (Person C)

**Files:** Modify `src/belanjawise/MerchantClassifier.java`, `TngNotificationParser.java`, `ReportGenerator.java`. Test: `test/belanjawise/ClassifierTest.java`, `ParserTest.java`, `ReportTest.java`.

**Interfaces:**
- Consumes: Task 2 `RuleStore`, `TransactionStore`, `BudgetStore`, `UserStore` (tests build them directly).
- Produces:
```java
// MerchantClassifier
MerchantClassifier(RuleStore rules)
static String normalize(String merchant)        // spec §5.3 rules
String classify(String username, String merchant) // learned rule -> keyword (whole word) -> null
void learn(String username, String merchant, String category)
static void seedDefaultKeywords(RuleStore rules)  // the Malaysian table below
// TngNotificationParser
ParsedNotification parse(String text) throws InvalidInputException
// ReportGenerator
ReportGenerator(TransactionStore t, BudgetStore b, UserStore u)
String monthlyReport(String username, String month)
String budgetWarning(String username, String category, String month) // null below 80% or with no budget
String systemReport(String month)
String monthSummaryForAi(String username, String month)  // short plain text: totals + per-category amounts + budgets
```
Default keywords: **FOOD** `RESTORAN RESTAURANT KEDAI MAKAN MAMAK KOPITIAM NASI CAFE KAFE BAKERY MCDONALDS KFC STARBUCKS TEALIVE ZUS MARRYBROWN PIZZA SUSHI OLDTOWN` (`KEDAI MAKAN` is one keyword). **SHOPPING** `99 SPEEDMART`, `MYDIN`, `LOTUS`, `AEON`, `MR DIY`, `WATSONS`, `GUARDIAN`, `7-ELEVEN`, `FAMILYMART`, `KK MART`, `GIANT`, `JAYA GROCER`, `SHOPEE`, `LAZADA`. **TRANSPORT** `PETRONAS SHELL PETRON CALTEX BHPETROL PARKING PLUS GRAB`. **BILLS** `TNB`, `TENAGA`, `UNIFI`, `CELCOM`, `MAXIS`, `DIGI`, `U MOBILE`, `AIR SELANGOR`, `INDAH WATER`. **ENTERTAINMENT** `GSC TGV MBO NETFLIX SPOTIFY`. Whole-word match means the characters just before and after the keyword are not letters or digits; check this with `indexOf` in a loop.

Parser rules (spec §5.4): the amount is the first `RM` followed by digits, commas and an optional `.dd`. Type keywords are checked case-insensitively, in this order: `received`/`收到` → INCOME/TRANSFER_IN; `refund`/`cashback`/`退款` → INCOME/REFUND; `reload`/`top up`/`top-up`/`go+`/`充值` → TRANSFER/INTERNAL; otherwise EXPENSE with `fixedCategory` null. The merchant is the text after the first ` to `, ` from `, ` at `, `给` or `向`, trimmed, with trailing `.`/`!` removed; `""` if there is none.

Monthly report format (lines that must appear):
```
BelanjaWise monthly report - <username> - <month>
Total spending: RM40.00
Total income:   RM0.00
Spending by category:
  Food                 RM30.00  ####################  75%
  Shopping & Daily     RM10.00  #######  25%
Budgets:
  Food                 RM30.00 of RM50.00 (60%)
```
Bars: `round(20 * amount / largest)` `#`s. Budget warning text: `Warning: Food RM25.00 of RM30.00 used (83%)`.

- [ ] **Step 1: Write the failing `ClassifierTest.run()`:**
  - `normalize("  99 Speedmart  (Taman Megah) ")` = `"99 SPEEDMART"`; `normalize("Restoran Ah Seng Sdn. Bhd.")` = `"RESTORAN AH SENG"`; `normalize("MR. DIY (M) SDN BHD")` = `"MR DIY"`
  - after `seedDefaultKeywords`: `classify("ali","Restoran Ah Seng")` = `"FOOD"`; `classify("ali","Petronas SS2")` = `"TRANSPORT"`; `classify("ali","Plush Toys")` = null; `classify("ali","Tan Ah Kow")` = null
  - after `learn("ali","Restoran Ah Seng","SHOPPING")`: `classify("ali", "RESTORAN AH SENG")` = `"SHOPPING"` and `classify("bob", "Restoran Ah Seng")` = `"FOOD"`
- [ ] **Step 2: Write the failing `ParserTest.run()`.** These are placeholders in the expected style; **before the PR, add at least one real notification per type copied from a teammate's TNG app**, and adjust the keywords if the real text differs:
  - `"You have paid RM12.50 to RESTORAN AH SENG."` → EXPENSE, 1250, merchant `"RESTORAN AH SENG"`, fixedCategory null
  - `"You have received RM50.00 from TAN AH KOW"` → INCOME, 5000, `"TAN AH KOW"`, TRANSFER_IN
  - `"Reload of RM100.00 is successful"` → TRANSFER, 10000, INTERNAL
  - `"Refund of RM5.00 from Shopee"` → INCOME, 500, REFUND
  - `"RM1,234.50 paid to KEDAI X"` → amount 123450
  - `"Weekend deal! Grab your vouchers"` → throws `InvalidInputException`
- [ ] **Step 3: Write the failing `ReportTest.run()`** (food 3000 + shopping 1000 + one Transfer of 5000 in `2026-12`, food budget 5000):
  - the monthly report contains `"Total spending: RM40.00"`, a line containing `Food` and exactly 20 `#`, and a line containing `"(60%)"`; it does not contain `"Internal"`
  - with the budget at 3000 and food spending at 2500: `budgetWarning` contains `"(83%)"`; with the budget at 3000 and food spending at 1000: it returns null
  - `systemReport("2026-12")` with 2 users contains `"Users: 2"`
  - `monthSummaryForAi` contains `"Food"` and `"RM30.00"`
- [ ] **Step 4:** Run `./scripts/test.sh`. Expected: FAILED > 0.
- [ ] **Step 5:** Implement.
- [ ] **Step 6:** Run `./scripts/test.sh`. Expected: `FAILED 0`.
- [ ] **Step 7:** Commit `feat: Malaysian merchant classifier, TNG parser, reports`, push `feat/smart`, open a PR.

---

### Task 5: AI helper, advisor, setup docs, SDG (Person D)

**Files:** Modify `src/belanjawise/AIHelper.java`, `AIAdvisor.java`, `README.md` (sections *Setup*, *AI configuration*, *File formats*, *SDG*). Create `config.example.txt`. Test: `test/belanjawise/AIHelperTest.java`, `AIAdvisorTest.java`.

**Interfaces:**
- Consumes: Task 2 `FileManager.appendAiLog`.
- Produces:
```java
// AIHelper — not final, so tests can subclass it
AIHelper(String configPath)                                         // reads key=value lines; '#' lines ignored; never throws
AIHelper(String apiFormat, String apiUrl, String apiKey, String model)
String ask(String prompt) throws AIServiceException                 // THE single entry point for every AI request
String buildRequestBody(String prompt)
static String escapeJson(String s)          // \  "  newline  tab  carriage return
static String unescapeJson(String s)        // reverses those, plus \/ and \\uXXXX
static String extractContent(String json, String apiFormat) throws AIServiceException
// AIAdvisor
AIAdvisor(AIHelper ai, FileManager files)
String suggestCategory(String username, String merchant, long amountSen) throws AIServiceException // a code from Category.EXPENSE, or null if the reply has none
String monthlyAdvice(String username, String monthSummary) throws AIServiceException
```
Request formats (`max_tokens` 1024; connect and read timeouts 20000 ms):
- `openai`: `POST api_url`, header `Authorization: Bearer <key>`, body `{"model":"<m>","max_tokens":1024,"messages":[{"role":"user","content":"<escaped prompt>"}]}`; the reply is in `choices[0].message.content`. Find `"content":"` after `"message"`, then read to the next unescaped `"`.
- `anthropic`: `POST https://api.anthropic.com/v1/messages`, headers `x-api-key: <key>`, `anthropic-version: 2023-06-01` (check this against the current Anthropic docs before the demo), `content-type: application/json`, the same body shape; the reply is the first `"text":"` after `"content":[`.
- Any of these throws `AIServiceException` with a readable reason: a missing file, a blank `api_key` or `api_url`, an unknown `api_format`, an `IOException`, a status outside 200–299 (include the status code), or a reply with no content.

`suggestCategory` prompt: give the merchant name (Malaysian; Malay/English/Chinese), the amount and the list of codes, and ask for exactly one code. Upper-case the reply and return the first code from `Category.EXPENSE` it contains as a whole word, or null. `monthlyAdvice` prompt: the summary plus "3-5 short, practical tips in plain English, no markdown". Both log every reply with `files.appendAiLog(username, "category" or "advice", reply)` **before** returning.

`config.example.txt`:
```
# Copy this file to config.txt and fill in your key. Never commit config.txt.
# api_format: openai (OpenAI-compatible chat completions, e.g. ILMU if it is compatible) or anthropic
api_format=openai
api_url=https://YOUR-PROVIDER/v1/chat/completions
api_key=PUT-YOUR-KEY-HERE
model=YOUR-MODEL-NAME
```

- [ ] **Step 1: Write the failing `AIHelperTest.run()`** (no network calls except to a closed local port):
  - `escapeJson("He said \"hi\"\n\\")` = `He said \"hi\"\n\\`, written as the Java literal `"He said \\\"hi\\\"\\n\\\\"`
  - `new AIHelper("openai","u","k","m").buildRequestBody("hello")` contains `"model":"m"` and `"messages":[{"role":"user","content":"hello"}]`
  - `extractContent("{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"Hi \\\"there\\\"\\nbye\"}}]}", "openai")` = `Hi "there"` + newline + `bye`
  - `extractContent("{\"content\":[{\"type\":\"text\",\"text\":\"caf\\u00e9\"}]}", "anthropic")` = `"café"`
  - `extractContent("{\"error\":{\"message\":\"bad key\"}}", "openai")` throws `AIServiceException`
  - `new AIHelper("no-such-config.txt").ask("x")` throws `AIServiceException` whose message contains `config.txt`
  - `new AIHelper("openai","http://127.0.0.1:9/v1","k","m").ask("x")` throws `AIServiceException`
- [ ] **Step 2: Write the failing `AIAdvisorTest.run()`.** `FakeAIHelper extends AIHelper` and overrides `ask` to return a fixed reply or throw. `FileManager` points at a temp directory.
  - reply `" food "` → `"FOOD"`; reply `"I think TRANSPORT."` → `"TRANSPORT"`; reply `"no idea"` → null
  - after one `suggestCategory`, `readAiLog()` contains `|ali|category|`
  - `monthlyAdvice` returns the trimmed reply and logs it with feature `advice`
  - when the fake throws `AIServiceException`, `suggestCategory` throws it too
- [ ] **Step 3:** Run `./scripts/test.sh`. Expected: FAILED > 0.
- [ ] **Step 4:** Implement with `HttpURLConnection` (`setDoOutput(true)`, write the body as UTF-8, read the input or error stream with `BufferedReader`) and parse with `indexOf`/`substring`/`charAt` only.
- [ ] **Step 5:** Run `./scripts/test.sh`. Expected: `FAILED 0`.
- [ ] **Step 6: Live check with a real key** (not an automated test): create `config.txt` and write a throwaway `main` or use the app to call `ask("Reply with the word OK")` → prints a reply containing OK. Then set a wrong key and confirm that the 401 becomes an `AIServiceException` message.
- [ ] **Step 7:** Write the README sections:
  - **Setup:** install JDK 17+, copy `config.example.txt` to `config.txt`, run in NetBeans or with `./scripts/run.sh`
  - **AI configuration:** both formats
  - **File formats:** spec §5.7 table
  - **SDG 8.10 and SDG 12.8:** one short user story each
- [ ] **Step 8:** Commit `feat: AI helper with fallback, advisor, setup docs`, push `feat/ai`, open a PR.

---

### Task 7: Multi-app notifications, income and advice (added 2026-12-06; spec §0 and §5.9)

**Already on `main` (Lead/Person A, commit "feat: multi-app foundation"):** `PaymentApp` (codes and labels), `ParsedNotification.getApp()` plus a 5-argument constructor (the 4-argument one still works and means TNG), the abstract `NotificationParser`, `Profile` and `ProfileStore`, `FileManager.loadAll/saveAll` overloads with a 5th `ProfileStore` argument (`profiles.txt`), `FileManager.readInbox()` and `clearInbox()`, transaction `source` = any `PaymentApp` code. Stubs that throw `TODO Multi-app`: `NotificationReader`, `ShopeePayParser`, `GrabPayParser`, `BankParser`, `TngNotificationParser.canParse`, `ReportGenerator.spendingByApp`, `AIAdvisor.monthlyAdvice(username, summary, incomeSen)`, `AdviceRules.basicAdvice`. Empty test classes: `NotificationReaderTest` (C), `AdviceRulesTest` (D).

**Interfaces (exact):**
```java
// PaymentApp: MANUAL TNG SHOPEEPAY GRABPAY BOOST MAE CIMB OTHER_BANK; String[] ALL; label(code); isKnown(code)
// abstract NotificationParser: String getApp(); boolean canParse(String text); ParsedNotification parse(String text) throws InvalidInputException
// NotificationReader(): ParsedNotification read(String text) throws InvalidInputException   // first parser whose canParse is true
// ParsedNotification(String app, String type, long amountSen, String merchant, String fixedCategory); getApp()
// ProfileStore: setIncome(user, sen); long getIncome(user) /*0 = not set*/; boolean deleteForUser(user); size(); get(i)
// FileManager: loadAll(u,t,b,r,profiles); saveAll(u,t,b,r,profiles); String[] readInbox(); void clearInbox()
// ReportGenerator: String spendingByApp(String username, String month)
// AIAdvisor: String monthlyAdvice(String username, String summary, long monthlyIncomeSen) throws AIServiceException
// AdviceRules: static String basicAdvice(Transaction[] monthTransactions, long monthlyIncomeSen)
```

#### Person C — parsers and app report
- [ ] Collect real notifications from the team's phones: for TNG, ShopeePay, GrabPay and at least one bank (MAE or CIMB, DuitNow QR): one payment and one money-received each, plus **both sides of a bank → TNG reload**. Save them in `docs/samples/notifications.txt` (blank line between notifications; mask names and account numbers).
- [ ] Fix from review: `findMerchant` must use the **earliest** marker in the text, not the longest one (`"Payment to SHOP from wallet"` → `"SHOP"`).
- [ ] Fix from review: an `RM` amount only counts when `RM` is not preceded by a letter (`"confirm 2 items RM5.00"` → 500, not 200). `"RM12.5"` → 1250.
- [ ] `TngNotificationParser.canParse`, then `ShopeePayParser`, `GrabPayParser`, `BankParser` (sets `MAE`/`CIMB`/`OTHER_BANK` in the result from the text), each extending `NotificationParser`. Move shared code (amount, merchant) into `protected` helpers of `NotificationParser` instead of copying it.
- [ ] Transfers between own accounts (reload, top-up, "to own account", bank → TNG) → `TRANSFER` / `INTERNAL`.
- [ ] `NotificationReader` with a `NotificationParser[]` array; unknown text → `InvalidInputException` whose message starts `Unknown app`.
- [ ] `ReportGenerator.spendingByApp`, and add it to `monthlyReport` after "Spending by category".
- [ ] `NotificationReaderTest`: every sample in `docs/samples/notifications.txt` → the expected app, type, amount, merchant; one unknown text throws; the reload pair gives two `INTERNAL` transfers. `ReportTest`: a month with TNG + ShopeePay expenses shows both apps and 20 `#` for the larger.

#### Person B — menus
- [ ] Fix from review: Register refuses usernames containing `|` or whitespace (re-prompt with a clear message).
- [ ] Fix from review: in `askForCategory`, also catch `RuntimeException` from the AI and treat it like `AIServiceException`, so nothing in the AI path can crash the app.
- [ ] `App`: add `ProfileStore profiles()` and `NotificationReader notifications()`; use the 5-argument `loadAll`/`saveAll`; Admin "Delete user" also calls `profiles().deleteForUser`.
- [ ] Register: after the password, ask `Monthly income in RM (optional, press Enter to skip): ` — blank skips, otherwise `Money.parseSen` with re-prompt.
- [ ] Menu item 3 (Paste notification) uses `notifications().read(text)` and stores the transaction with `source = n.getApp()`.
- [ ] New member menu items, appended before `0` Logout: `12` Import notifications from data/inbox.txt (one line per notification: `"#id ..."` from `describe()` or `"Skipped: <reason>"`, then `"Imported X, skipped Y"`, then `files().clearInbox()`); `13` Set monthly income.
- [ ] Item 10 AI advice: pass `profiles().getIncome(user)` to the 3-argument `monthlyAdvice`; on `AIServiceException` print the spec fallback line **and then** `AdviceRules.basicAdvice(...)`.
- [ ] `AppFlowTest`: import flow with a 2-notification inbox (one known, one `"hello"`) → output contains `Imported 1, skipped 1` and `inbox.txt` is empty after; register with income `3000` → `profiles.txt` contains `|300000`.

#### Person D — AI (Task 5) plus advice
- [ ] Task 5 exactly as written above (still not started; this is now the blocker for `AppFlowTest`).
- [ ] `AIAdvisor.monthlyAdvice(username, summary, incomeSen)`: with income > 0 the prompt adds the income and asks for a short "Savings and investing" section — general education only (emergency fund, EPF, ASB, fixed deposits; no specific products) ending with `This is general information, not financial advice.` With income 0 it behaves like the 2-argument version. Logs with feature `advice`.
- [ ] `AdviceRules.basicAdvice`: spending total and top category; with income: savings rate, a 50/30/20 comparison and "build an emergency fund of 3-6 months of expenses" first; without income: a line inviting the user to set it (menu 13). Always ends with the same not-financial-advice line when income is known.
- [ ] `AdviceRulesTest`: income 300000 with 240000 spent → mentions `20%` savings rate; income 0 → mentions setting your income; no transactions → no exception.
- [ ] README: replace the intro with the problem statement from spec §0; SDG section mentions consolidating all apps.

---

### Task 6: Integration, demo, submission (everyone)

**Files:** `docs/DEMO.md` (new), fixes in each owner's own files.

- [ ] **Step 1 (Lead):** Merge in the order A → C → D → B. After each merge, run `./scripts/test.sh` on `main`. Expected: `FAILED 0`.
- [ ] **Step 2 (everyone):** Delete `data/` and run the app from NetBeans. Click through every menu item for both roles, with a working `config.txt` and then without one. Note every crash or confusing message in a shared list; each owner fixes theirs, adding a test first.
- [ ] **Step 3 (B and C):** Paste **real** TNG notifications from at least two phones. Every type should be parsed correctly.
- [ ] **Step 4 (Lead + D):** Write `docs/DEMO.md`, a 5-minute script:
  1. Register a member
  2. Add a keyword expense
  3. Paste a TNG notification
  4. Add an unknown merchant → AI suggests a category
  5. Set a budget and trigger the warning
  6. Monthly report, saved to a file
  7. AI advice
  8. Rename `config.txt`, then show the fallback
  9. Admin: system report, add a keyword, view the AI log
  10. Restart to show the data reloads
- [ ] **Step 5 (Lead):** Fill in the README team section (names, roles) and run the requirement checklist from spec §2 against the code:
  - 10+ classes
  - no collections: run `grep -rn "ArrayList\|LinkedList\|HashMap\|HashSet" src/` → no output
  - `Scanner` menu
  - `.txt` save and reload
  - the brief's rules for `AIHelper.ask` / `AIServiceException` / `ai_log.txt`
  - comments on every class
- [ ] **Step 6 (Lead):** Confirm what the brief's "all four items" are, prepare them, and submit to both the hackathon portal and Spectrum **before 10 Dec 2026, 11:00 pm**.
