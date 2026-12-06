# BelanjaWise — Design

Date: 2026-12-03 · Deadline: 10 December 2026, 11:00 pm · Team: 4 people

BelanjaWise ("spend wisely") is a Java console expense tracker for Malaysian e-wallet users. It records spending and income, sorts each payment into a category automatically (including Malaysian merchant names, and Touch 'n Go notification text pasted in), warns when a budget is nearly used up, and uses an AI model to classify unfamiliar merchants and give monthly spending advice.

It is the Java hackathon version of an earlier Telegram-bot design (`财报/docs/superpowers/specs/2026-11-18-tng-telegram-bot-design.md`). The categories, the Malaysian keyword table, the merchant-name normalisation and the layered classification carry over; the code is new.

## 0. Problem statement (updated 2026-12-06)

Malaysia's e-payment ecosystem is booming. Besides e-wallets like Touch 'n Go, banks (Maybank MAE, CIMB, RHB…) compete for QR payments through DuitNow, and even ShopeePay and GrabPay now pay by QR. Each app shows its own spending analysis, but none can see the others, so a user with five payment apps has five partial pictures and no complete one.

**BelanjaWise reads payment notifications from every app, consolidates them into one ledger, categorises each payment automatically, and gives monthly improvement points. Users can optionally enter their income to receive savings and investment-education guidance.**

On a phone, notifications would be forwarded automatically (Android notification forwarding, or a future app or Telegram bot). The hackathon deliverable is the Java core: the member pastes one notification, or imports a file of notifications collected from real phones (§5.9).

## 1. Why — SDG

- **SDG 8, target 8.10:** expand access to financial services. Many students and B40 households live on e-wallets but have no simple way to see where the money goes. BelanjaWise gives them a free tool and plain-language AI advice.
- **SDG 12, target 12.8:** awareness for sustainable lifestyles. Category breakdowns and budget warnings make over-consumption visible.

The README explains both, with one concrete user story each.

## 2. Hard requirements (from the hackathon brief — non-negotiable)

- Java console program with a text menu that reads input with `Scanner`; it shows topics from Java Fundamentals (Week 1) through Classes (Week 10); **at least 10 classes**.
- Objects are stored in **plain arrays** (`Transaction[]`, `User[]` …), each with its own `int` counter. Searching, adding and deleting use loops. **No `ArrayList`, `LinkedList`, `HashMap` or other collections for storing objects.**
- All data is saved to `.txt` files and reloaded on restart. File formats are documented. Generated reports are saved to files.
- Menus and business rules work for **every user role**.
- Clear names, consistent indentation, a comment on every class and key method. Compiles and runs in NetBeans or any IDE.
- **AI:** every request goes through `AIHelper.ask(String prompt)`, using `java.net.HttpURLConnection`. JSON is built and parsed with `String` methods (`indexOf`, `substring` …), **no JSON library**. The API key is read from `config.txt`, which is never committed; setup instructions are provided for the evaluator.
- **Fallback:** when the key or the internet is unavailable, `AIHelper` throws `AIServiceException`; the caller catches it, shows a clear fallback message, and the program keeps working.
- Every AI reply shown to a user is appended to `ai_log.txt`.
- Optional but assessed: an abstract parent with ≥2 subclasses, overridden methods, custom exceptions, invalid input handled without crashing. **We do all of these.**

## 3. Goals, non-goals, anti-goals

**Goals:** everything in §2; two roles (Admin, Member); automatic categorisation; pasted TNG notification → transaction in one step; budgets with warnings; monthly report saved to file; AI category suggestion and AI monthly advice; a 5-minute demo that shows all of it.

**Non-goals:** a GUI, a web or mobile app, reading TNG automatically, multiple currencies, editing amounts (delete and re-add instead), password recovery.

**Anti-goals (a failure even if it "works"):**
- The program crashes on any user input, or on a missing or corrupted data file.
- The AI being unavailable blocks any feature other than the AI answer itself.
- The real API key appears in the repository.
- A collection class is used to store objects (instant mark loss).

## 4. Approaches considered

| Approach | Trade-off |
|---|---|
| **A. One package `belanjawise`, plain `javac`, no build tool** ✅ chosen | Imports into NetBeans as "Java Project with Existing Sources"; nothing to install; matches the course level. |
| B. Maven project | Standard layout, but adds a tool the course does not require and may confuse teammates. |
| C. Port the TypeScript bot | Not allowed — the brief requires Java and the rules above. |

**Test approach:** a tiny hand-written test runner (`TestMain` + `Check`) in `test/`, instead of JUnit — no external jar, and it runs with one `java` command. *(builder's call)*

## 5. Design decisions

### 5.1 Roles and menus

- `User` (abstract) → `AdminUser`, `MemberUser`. Each overrides `getRole()` and `runMenu(App)` — polymorphism: after login the program calls `user.runMenu(app)` without knowing which role it is.
- On the first run (no `users.txt`), an admin account `admin` / `admin123` is created and a notice is printed. *(builder's call)*
- **Member menu:** add expense · add income · paste TNG notification · view a month's transactions · search transactions · delete a transaction · change a transaction's category · set a monthly budget for a category · monthly report (also saved to file) · AI spending advice · change password · logout.
- **Admin menu:** list users · delete a user (and their data) · list keyword rules · add keyword rule · delete keyword rule · system report for a month (also saved to file) · view AI log · logout.

### 5.2 Transactions

- `Transaction` (abstract) → `Expense`, `Income`, `Transfer` (internal movement such as a reload or GO+, counted in neither spending nor income). Each overrides `getType()`, `signedAmount()` (−amount / +amount / 0) and `describe()` (different one-line display).
- Money is a `long` number of sen (RM12.50 = `1250`). Dates are `yyyy-MM-dd` strings; months are `yyyy-MM`.
- **Categories** (code → label):
  - Expense: `FOOD` Food · `SHOPPING` Shopping & Daily · `TRANSPORT` Transport · `BILLS` Bills · `ENTERTAINMENT` Entertainment · `TRANSFER_OUT` Transfer to People · `OTHER` Other
  - Income: `TRANSFER_IN` Transfer In · `REFUND` Refund/Cashback · `OTHER_INCOME` Other Income
  - `INTERNAL` Internal Transfer

### 5.3 Classification (expense descriptions)

Earlier layers win:
1. **Learned rule** for this user: the merchant (normalised) the user corrected before.
2. **Keyword table** (admin-editable, seeded with Malaysian keywords and chains such as `RESTORAN`, `MAMAK`, `KOPITIAM`, `99 SPEEDMART`, `MYDIN`, `PETRONAS`, `TNB`, `GSC`), matched as whole words.
3. **AI suggestion** through `AIAdvisor.suggestCategory`.
4. **Ask the user** to pick from a numbered list. This happens when the AI fails (with the fallback message), or when the AI reply is not a valid category.

Whatever the user picks, or changes later, is stored as a learned rule. Normalisation: upper-case → drop text in parentheses → drop `.` and `,` → collapse spaces → drop a trailing `SDN BHD` / `(M) SDN BHD` / `BHD` / `PLT`.

### 5.4 Pasted TNG notification

The member pastes the notification text. The parser finds the first `RM` amount and decides the type:
- contains received / 收到 → `INCOME`, `TRANSFER_IN`
- contains refund / cashback / 退款 → `INCOME`, `REFUND`
- contains reload / top up / GO+ / 充值 → `TRANSFER`, `INTERNAL`
- anything else with an amount → `EXPENSE`, classified as in §5.3 using the merchant name found after "to" / "at" / 给 / 向

Text without an amount → `InvalidInputException` and a clear message. **The exact keywords must be checked against real TNG notifications from the team's phones before the demo** (see plan Task 4).

### 5.5 Budgets and reports

- A budget is a monthly limit for one expense category, for one user, and the same limit applies every month.
- After every expense, if the category has used ≥80% of its budget this month, a warning is shown: `Warning: Food RM320.00 of RM300.00 used (107%)`.
- The monthly report shows totals, a per-category list with ASCII bars (`#`, at most 20) and budget usage. It is saved to `data/reports/<username>_<yyyy-MM>.txt`.
- The system report (admin) shows user count, transaction count and spending by category across all users for a month. It is saved to `data/reports/system_<yyyy-MM>.txt`.
- **All console output is ASCII-safe**, except data the user typed. Windows consoles often garble Unicode bars and emoji.

### 5.6 AI

- `config.txt` (git-ignored; `config.example.txt` is committed):
  ```
  api_format=openai        # openai (OpenAI-compatible chat completions, e.g. ILMU if compatible) or anthropic
  api_url=https://...
  api_key=...
  model=...
  ```
- `AIHelper.ask(prompt)` sends one user message and returns the reply text. Timeouts are 20 s. A missing file, missing key, IO error, non-2xx status or unparsable reply → `AIServiceException` with a readable message.
- `AIAdvisor.suggestCategory` asks for exactly one category code. `AIAdvisor.monthlyAdvice` sends the month summary and asks for 3–5 short, practical tips in plain English.
- Every reply shown to the user is appended to `data/ai_log.txt`.
- Fallback messages: `AI is unavailable right now (<reason>). Please choose a category yourself.` and `AI advice is unavailable right now (<reason>). Your report above still shows where your money went.`

### 5.7 Data files (all in `data/`, UTF-8, one record per line, `|`-separated)

| File | Line format |
|---|---|
| `users.txt` | `username\|sha256PasswordHex\|ADMIN or MEMBER` |
| `transactions.txt` | `id\|username\|EXPENSE/INCOME/TRANSFER\|yyyy-MM-dd\|amountSen\|CATEGORY\|description\|MANUAL or TNG` |
| `budgets.txt` | `username\|CATEGORY\|limitSen` |
| `keywords.txt` | `KEYWORD\|CATEGORY` |
| `merchant_rules.txt` | `username\|MERCHANT_NORM\|CATEGORY` |
| `ai_log.txt` | `yyyy-MM-dd HH:mm:ss\|username\|feature\|reply with newlines written as \n` |

- `|` and line breaks inside user text are replaced with `/` and a space when saving.
- Lines that cannot be read are skipped, and the program prints how many were skipped.
- A missing file means empty data. A missing `keywords.txt` is seeded with the Malaysian table.
- Arrays start at 100 slots and double (copied in a loop) when full.

Added 2026-12-06: `profiles.txt` = `username|monthlyIncomeSen` (optional income). The transaction `source` field is a `PaymentApp` code: `MANUAL`, `TNG`, `SHOPEEPAY`, `GRABPAY`, `BOOST`, `MAE`, `CIMB`, `OTHER_BANK`. `inbox.txt` holds notifications to import, separated by blank lines.

### 5.9 Multi-app notifications, income and advice (added 2026-12-06)

- `NotificationParser` (abstract) → `TngNotificationParser`, `ShopeePayParser`, `GrabPayParser`, `BankParser` (MAE, CIMB and other DuitNow banks). Each overrides `getApp()`, `canParse(text)` and `parse(text)`. `NotificationReader` keeps them in a `NotificationParser[]` array and uses the first parser whose `canParse` is true; none → `InvalidInputException("Unknown app …")`.
- Each parsed notification carries its app; the transaction's `source` records it.
- **Double counting:** moving money between the user's own accounts (a bank transfer to TNG, a reload, "transfer to own account") is `TRANSFER` / `INTERNAL` on both sides, so it is never counted as spending twice.
- **Import:** the member menu imports every notification in `data/inbox.txt`, shows a one-line result for each (or why it was skipped), then empties the file so nothing is imported twice.
- **Spending by app:** the monthly report adds a "Spending by app" section with `#` bars.
- **Income (optional):** asked at registration (blank = skip) and changeable from the member menu.
- **Advice:** with an income, AI advice also covers the savings rate and general investment education (emergency fund, EPF, ASB, fixed deposits) — never specific products — and ends with "This is general information, not financial advice." When the AI is unavailable, `AdviceRules.basicAdvice` gives rule-based tips (50/30/20 split, emergency fund) instead of only an error message.
- **Exact notification wording must come from real phones** of the team; the parsers are written against those samples.

### 5.8 Error handling

- `InvalidInputException` (custom, checked) for bad money, dates, notification text and file lines.
- `AIServiceException` (custom, checked) for all AI failures.
- `InputHelper` re-prompts until valid. No user input can end the program except choosing Exit.

## 6. Left to the builder

Exact prompt wording; console layout details; the test runner's output format; order of fields inside `describe()`.

## 7. Open before the demo

- Which AI provider and endpoint the team uses (ILMU or another); the URL and format go in `config.txt`.
- Real TNG notification samples, to confirm §5.4.
- Team members' names and roles, for the README.
- The brief mentions "all four items" for submission — check the project instructions for what they are.
