# BelanjaWise

Malaysia's e-payment ecosystem is booming. Besides e-wallets like Touch 'n Go, banks (Maybank MAE, CIMB, RHB and others) compete for QR payments through DuitNow, and even ShopeePay and GrabPay now take QR payments. Each app shows its own spending analysis, but none of them can see the others. A user with five payment apps gets five partial pictures and no complete one.

**BelanjaWise ("spend wisely") reads payment notifications from every app, consolidates them into one ledger, categorises each payment automatically, and gives monthly improvement points. Users can optionally enter their income to receive savings and investment-education guidance.**

**Track 8: Fintech & Personal Finance.** The program logic, data storage, file I/O and exceptions are all Java. The GUI is a web interface (HTML/CSS) served by a Java HTTP server (`com.sun.net.httpserver`): every page is built by the Java backend, and every form posts back to it. The same interface runs in a browser and inside the Android app, a Java WebView app that also reads payment notifications from the phone and sends them to the backend. A member can also paste a notification, or import a file of them (`data/inbox.txt`). BelanjaWise warns when a budget is used too fast or nearly used up, shows how much is safe to spend for the rest of the month, saves monthly reports, and uses AI to classify unfamiliar merchants and give advice. When the AI is unavailable, it falls back to rule-based tips. A console menu (`belanjawise.Main`) uses the same backend classes and data files.

## BelanjaWise 2.0

Version 2.0 turns the ledger into a personal finance assistant. Five sections sit in the side bar on a computer and in the bottom tab bar on a phone; Settings, the theme and the language are under the avatar:

| Section | What it answers |
|---|---|
| **Home** | How much can I still spend? **Safe to Spend** (income minus your savings target, spending so far and bills still due; students without an income set a monthly spending limit instead), today's **daily allowance**, the **total of all your accounts**, the most urgent **smart alerts**, the latest activity and the **spending forecast** for the month with a likely range. |
| **Money** | Where is my money? Every bank account, e-wallet and cash you add, how the total is split, the estimated last 30 days and every balance check (see below). |
| **Activity** | Every payment from every app in one compact list, grouped by day, with live search, category and app filters, records to check (possible duplicates, transfers, refunds), importing (paste, or automatic in the Android app) and adding a cash payment. Spending, money received and moves between your own accounts are always counted apart. |
| **Insights** | What am I not noticing? This month against the last as an interactive trend, **blind spots** (a category far above your usual, small payments that add up, spending spikes, habits getting more expensive), where the money went, the **weekly review**, advice, your **financial memory** and the **monthly report**. |
| **Plan** | **Smart budgets** (when each budget runs out at your pace, a suggested amount from your usual months), the savings target, **goals** you put money aside for, **subscriptions**, and a live **what-if**: what cutting a category by 10-50% would save. |

**Design.** One design system (`Ui.java`) for every page: a bento grid of cards, one large number per page, thin charts with the value on hover or tap, and sheets for quick actions (adding a payment, the row menu, the account menu). There is a **light** and a **dark** theme, each with its own colours checked for contrast and colour blindness. It follows the device by default and can be set to Light or Dark in the account menu.

**Money** shows the balance of every bank account, e-wallet and cash you add. You type the real balance once. BelanjaWise then follows your payment notifications: spending and refunds change the balance, and a reload from your bank to Touch 'n Go moves money between accounts without changing the total. These balances are marked **Estimated** until you confirm the real amount again. BelanjaWise never logs in to a bank.

Rules that hold everywhere:

- **Java does the maths.** Every number is worked out by the program from your own records. The AI only explains them: a line of AI advice with an RM amount that is not in your records is left out.
- **Every alert says why.** Each one shows the data it is based on, what it costs you and one thing you can do.
- **Transfers are never spending.** Money between your own accounts, reloads and top-ups count as neither spending nor income.
- **Your data stays yours.** Settings shows what is stored and what the AI gets (never your username, password, balances or notifications). You can download all your data as a text file, or delete your records or your whole account.

## Team

Group **kmj8**, WIX1002 Fundamentals of Programming, OCC 10. Lecturer: Nurul binti Japar.

| Member | Role | Main work |
|---|---|---|
| Wong Zi Hang | Leader | Project lead and foundation (model classes, test runner, scripts). Data layer: `PasswordUtil`, `UserStore`, `TransactionStore`, `BudgetStore`, `RuleStore`, `ProfileStore`, `FileManager`. Multi-app parsing (`NotificationParser`, `ShopeePayParser`, `BankParser`, `NotificationReader`). Web GUI design (`Html`, `Ui`, `Viz`, `Charts`, `I18n`). Report and submission. |
| Eng Feng Shun | Member | AI (`AIHelper`, `AIAdvisor`, `AdviceRules`). Web server (`WebServer`, `WebLedger`, `WebMain`, `Sessions`, `SupabaseSync`, `BudgetAlerts`). Online deployment. |
| Teo Zhi Heng | Member | Menus and user roles (`InputHelper`, `App`, `Main`, `AdminUser`, `MemberUser`) and their tests (`InputHelperTest`, `AppFlowTest`). |
| Sa Zikang | Member | Smart features (`MerchantClassifier`, `TngNotificationParser`, `ReportGenerator`) and their tests (`ClassifierTest`, `ParserTest`, `ReportTest`). |

Video presentation: https://drive.google.com/file/d/1wHiR_HnYkVJkZtRiAuaLrqO7fOjQPpPx/view

## SDG

BelanjaWise supports two United Nations Sustainable Development Goal targets.

**SDG 8, target 8.10: access to financial services.** Many students and B40 households pay for almost everything with e-wallets and bank QR, spread over several apps, and have no simple way to see where the money goes. BelanjaWise is free and runs on any laptop. It combines every payment app into one ledger, sorts Malaysian merchants automatically, and explains spending and saving in plain language. Users who enter their income also get general savings and investment education (emergency fund, EPF, ASB, fixed deposits).

> *User story:* Aisyah is a first-year student. She pays at the cafeteria with Touch 'n Go, orders food with ShopeePay and pays her phone bill from MAE. She imports all her notifications into BelanjaWise. For the first time she sees one complete picture: RM180 of her RM600 allowance went to food delivery, split across two apps that each showed only part of it. The advice section tells her to build a small emergency fund before anything else.

**SDG 12, target 12.8: awareness for sustainable lifestyles.** Because all apps are combined, category breakdowns, "spending by app" bars and budget warnings show the user's real total consumption, not one app's share of it. Over-consumption becomes visible while there is still time to change it.

> *User story:* Wei Jie shops online with both ShopeePay and GrabPay. Each app on its own looked harmless. He sets a RM150 monthly budget for Shopping & Daily in BelanjaWise, which counts both. In the third week it prints `Warning: Shopping & Daily RM126.00 of RM150.00 used (84%)`. He skips the next impulse purchase and buys only what he needs for the rest of the month.

## Setup

These steps are for the evaluator. Nothing needs to be installed except a JDK.

1. Install **JDK 17 or newer** (for example Eclipse Temurin 17). Check with `java -version` and `javac -version`.
2. Get the project folder (unzip it, or `git clone` the repository).
3. **AI key (optional):** in the project folder, copy `config.example.txt` to `config.txt` and fill in your API details (see *AI configuration* below). Without `config.txt` the program still works: the AI features show a fallback message, you choose the category yourself, and monthly advice shows rule-based tips instead.
4. Start the GUI from the project folder:
   - **PowerShell:** `./web/run.ps1`
   - **Git Bash / macOS / Linux:** `./web/run.sh`

   Then open http://localhost:8080 in a browser. A phone on the same Wi-Fi can open the address the program prints. See [web/README.md](web/README.md).
5. Log in with the demo member **`demo1` / `demo123`** (four months of made-up payments, an income and budgets), or the admin **`admin` / `admin123`**, or register a new member.
6. Android app (optional): install `BelanjaWise.apk` from the repository's Releases page. See [android/README.md](android/README.md).
7. Console menu (optional, same backend and data files): `./scripts/run.ps1` or `./scripts/run.sh`, or in NetBeans run `belanjawise.Main` with the project folder as the working directory.
8. Optional: run the automated tests with `./scripts/test.ps1` and `./web/test.ps1` (or the `.sh` versions). They must print `FAILED 0`. The tests never call the real AI.

All data is saved as `.txt` files in the `data/` folder and loaded again when the program starts. On the first run the run scripts copy the made-up data in `demo-data/` to `data/` (see [demo-data/README.md](demo-data/README.md)). Delete `data/` to start again from the demo data.

## AI configuration

Every AI request goes through `AIHelper.ask(String prompt)`, which sends one HTTPS request with `java.net.HttpURLConnection`. The JSON is built and read with plain `String` methods, with no JSON library. The settings are read from `config.txt` in the project folder. It is git-ignored and must **never** be committed. `config.example.txt` is the committed template.

`config.txt` holds one `key=value` per line. Lines starting with `#` are ignored.

| Key | Meaning |
|---|---|
| `api_format` | `openai` or `anthropic` (see below) |
| `api_url` | the full endpoint URL |
| `api_key` | your secret API key |
| `model` | the model name your provider expects |
| `anthropic_version` | optional, `anthropic` format only. Default `2026-10-21`. |

**`api_format=openai`**: any OpenAI-compatible *chat completions* endpoint (for example ILMU, if its endpoint is OpenAI-compatible).

```
api_format=openai
api_url=https://YOUR-PROVIDER/v1/chat/completions
api_key=YOUR-KEY
model=YOUR-MODEL-NAME
```

It sends `Authorization: Bearer <key>` and the body `{"model":"...","max_tokens":1024,"messages":[{"role":"user","content":"..."}]}`, and reads the reply from `choices[0].message.content`.

**`api_format=anthropic`**: the Anthropic Messages API.

```
api_format=anthropic
api_url=https://api.anthropic.com/v1/messages
api_key=YOUR-ANTHROPIC-KEY
model=claude-haiku-5-5
```

It sends the headers `x-api-key: <key>`, `anthropic-version: 2026-10-21` and `content-type: application/json` with the same body shape, and reads the reply from the first `text` inside `content`.

Timeouts are 20 seconds for connecting and 20 seconds for reading. When anything goes wrong (no `config.txt`, a blank key or URL, an unknown `api_format`, no internet, an HTTP status outside 200-299, or a reply with no text), `AIHelper` throws `AIServiceException` with a short reason, such as `HTTP 401: invalid x-api-key`. The program then shows a fallback message and keeps working. Every AI reply shown to a user is first appended to `data/ai_log.txt`.

**Troubleshooting `PKIX path building failed`:** some antivirus programs (for example Norton Web/Mail Shield) scan HTTPS traffic with their own certificate. Windows trusts that certificate, but Java does not. Either turn off the antivirus's SSL/TLS scanning, or tell Java to use the Windows certificate store, for example `java -Djavax.net.ssl.trustStoreType=Windows-ROOT -cp out/classes belanjawise.Main` (in NetBeans: Project Properties > Run > VM Options).

## File formats

All files are in `data/`, UTF-8, one record per line, with fields separated by `|`.

| File | Line format |
|---|---|
| `users.txt` | `username\|passwordHash\|ADMIN or MEMBER` (the hash is `pbkdf2$iterations$saltHex$hashHex`; older SHA-256 hashes are upgraded at the next login) |
| `transactions.txt` | `id\|username\|EXPENSE/INCOME/TRANSFER\|yyyy-MM-dd\|amountSen\|CATEGORY\|description\|source` |
| `budgets.txt` | `username\|CATEGORY\|limitSen` |
| `keywords.txt` | `KEYWORD\|CATEGORY` |
| `merchant_rules.txt` | `username\|MERCHANT_NORM\|CATEGORY` |
| `profiles.txt` | `username\|monthlyIncomeSen[\|savingsTargetSen[\|spendingLimitSen]]` (optional income, monthly savings target (-1 = not set) and monthly spending limit) |
| `ai_log.txt` | `yyyy-MM-dd HH:mm:ss\|username\|feature\|reply with newlines written as \n` |
| `goals.txt` | `id\|username\|name\|targetSen\|savedSen\|deadline\|savedMonth\|savedThisMonthSen` |
| `accounts.txt` | `id\|username\|BANK/EWALLET/CASH\|app\|name\|confirmedSen\|confirmedDate\|confirmedAfterTx` (the balance you last confirmed) |
| `balance_log.txt` | `id\|username\|accountId\|yyyy-MM-dd HH:mm\|OPENED/RECONCILED\|estimatedSen\|actualSen\|accountName` |
| `money_moves.txt` | `txId\|username\|IN/OUT/CARD\|counterpart app` (which way a transfer went) |
| `inbox.txt` | notifications to import, as pasted from the phone, separated by blank lines. It is emptied after each import. |

- Amounts are whole sen (RM12.50 is stored as `1250`).
- `source` is the payment app: `MANUAL`, `TNG`, `SHOPEEPAY`, `GRABPAY`, `BOOST`, `MAE`, `CIMB` or `OTHER_BANK`.
- Money moved between the user's own accounts (a reload, a bank transfer to TNG) is stored as `TRANSFER` / `INTERNAL`, so it is never counted as spending twice.
- `|` and line breaks inside user text are replaced with `/` and a space when saving.
- Lines that cannot be read are skipped, and the program prints how many were skipped.
- A missing file means empty data. A missing `keywords.txt` is seeded with the Malaysian keyword table.
- Reports are saved to `data/reports/<username>_<yyyy-MM>.txt` and `data/reports/system_<yyyy-MM>.txt`.

## For developers

- Source: `src/belanjawise/`, tests: `test/belanjawise/`
- Run all tests: `./scripts/test.sh` (Git Bash, macOS, Linux) or `./scripts/test.ps1` (PowerShell). It must print `FAILED 0`.
- GUI: `./web/run.ps1` or `./web/run.sh`. Console menu: `./scripts/run.ps1` or `./scripts/run.sh`
- Web pages: `web/src/belanjawise/web/`, web tests: `web/test/belanjawise/web/`
- Plan and task owners: `docs/superpowers/plans/2026-12-03-belanjawise.md`
