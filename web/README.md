# BelanjaWise web app

A browser version of BelanjaWise. It runs the **same Java classes** as the console program (`src/belanjawise`), with a small web server built into the JDK (`com.sun.net.httpserver`). It needs no extra libraries and uses no JSON. It shares the console version's `data/` folder and `config.txt`, so both versions see the same accounts and transactions.

## Run it

From the project folder:

- PowerShell: `./web/run.ps1` (another port: `./web/run.ps1 -Port 9000`)
- Git Bash / macOS / Linux: `./web/run.sh` (another port: `./web/run.sh 9000`)

Then open **http://localhost:8080**. The console also prints an address such as `http://192.168.1.23:8080`. A phone on the **same Wi-Fi** can open that address. The first time, Windows may ask whether Java may use the network: allow it on private networks.

Log in as `admin` / `admin123` for the system report, user list and AI log, or register a member account.

## What a member can do

| Page | What it does |
|---|---|
| Home | This month's spending, income and savings rate, spending-by-category bars, budget warnings, and forms to add an expense, paste notifications, add income and set budgets |
| Add expense | Chooses the category automatically (learned rule, then Malaysian keyword, then AI). When nothing knows the shop, you confirm the AI's suggestion or pick one yourself. The choice is remembered. |
| Paste notifications | Paste one or many notifications from TNG, ShopeePay, GrabPay, Boost or a bank, with a blank line between them. Each one is parsed, classified and saved, or skipped with the reason. |
| Transactions | Any month. Change a category (BelanjaWise learns it) or delete a transaction. |
| Report | The monthly report with `#` bars, also saved to `data/reports/`. |
| Advice | AI advice for the month. With an income, it adds a savings and investing section. When the AI is unavailable, it shows the rule-based tips from `AdviceRules`. |
| Settings | Monthly income, and whether the AI is set up. |

## How it is built

| File | Role |
|---|---|
| `web/src/belanjawise/web/WebMain.java` | Starts the server and prints the addresses |
| `web/src/belanjawise/web/WebServer.java` | One method per page, plain HTML forms, a redirect after every form |
| `web/src/belanjawise/web/WebLedger.java` | Loads and saves the stores with `FileManager`, and wires up the classifier, reports, AI and advice |
| `web/src/belanjawise/web/Sessions.java` | Who is logged in, as random tokens in a cookie (arrays, no collections) |
| `web/src/belanjawise/web/Form.java`, `Html.java` | Form parsing, HTML escaping, the page layout and styles (light and dark) |

Notes:

- Requests are handled one at a time, so two requests never change the stores together. An AI call can take up to 20 seconds, and other requests wait during that time.
- Logins are kept in memory, so everyone has to log in again after the server restarts. Data is saved to `data/` after every change.
- Until the team's `NotificationReader` is finished, pasted notifications are read by the TNG parser and the app is guessed from the text. `WebLedger.parseNotification` switches to `NotificationReader` automatically once it works.
- Don't run the console version and the web version on the same `data/` folder at the same time. Each one saves its own copy of the data and would overwrite the other's changes.
- This is a local demo server using plain HTTP. Use it on your own computer or a trusted Wi-Fi, not on the public internet.
