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
| Dashboard | This month at a glance: spent so far vs last month by the same day, a **forecast** for the whole month at the current pace, **today vs yesterday**, **this week vs last week** by the same weekday, and expected savings. Charts: spending per day (with the daily average), a category donut with a table, spending per **payment app** (which e-wallet or bank you use most, by amount and by count) and the last 8 weeks. "Worth a look" lists **habits getting more expensive** and budget warnings; a box lists the subscriptions still charging. |
| Add | Forms to add an expense, paste notifications, add income and set budgets |
| Add expense | Chooses the category automatically (learned rule, then Malaysian keyword, then AI). When nothing knows the shop, you confirm the AI's suggestion or pick one yourself. The choice is remembered. |
| Paste notifications | Paste one or many notifications from TNG, ShopeePay, GrabPay, Boost or a bank, with a blank line between them. Each one is parsed, classified and saved, or skipped with the reason. |
| Transactions | Any month. Change a category (BelanjaWise learns it), mark a payment as **between my own accounts**, or delete it. |
| Subscriptions | Every service that keeps charging, with its monthly and yearly cost, last and next expected charge, the app it is paid with, and whether it is still charging. |
| Report | The monthly report with `#` bars, also saved to `data/reports/`. |
| Advice | AI advice for the month. With an income, it adds a savings and investing section. When the AI is unavailable, it shows the rule-based tips from `AdviceRules`. |
| Settings | Monthly income, whether the AI is set up, and **Load demo data** (four months of sample payments for an empty account, for presentations). |

## How the numbers are worked out

All of it is in `Insights.java` and tested in `web/test/belanjawise/web/InsightsTest.java` (run `./web/test.sh` or `./web/test.ps1`).

- **Spending** counts expenses only. Income is shown apart, and **transfers between your own accounts** (bank to e-wallet, reloads, top-ups) count as neither. A pasted notification that says "own account", "reload", "top up" or "transferred to Touch 'n Go eWallet" is saved as a transfer automatically; anything else can be marked on the Transactions page.
- **Forecast** = spent so far x days in the month / today's day of the month.
- **Weeks** start on Monday. "This week vs last week" compares Monday-to-today with the same days last week.
- **Subscriptions**: a known service name (Netflix, Spotify, iCloud, ChatGPT, Disney+, a gym...), or the same shop charging once a month, in at least two months, on about the same day (within 5 days) and the same amount (within 15%). Transfers to people never count. It is "still charging" when the last charge was in the last 40 days.
- **Habits getting more expensive**: for each category, this month so far is compared with the same days of up to three earlier months that had spending. It is listed when it is at least 25% **and** RM20 higher.

## How it is built

| File | Role |
|---|---|
| `web/src/belanjawise/web/WebMain.java` | Starts the server and prints the addresses |
| `web/src/belanjawise/web/WebServer.java` | One method per page, plain HTML forms, a redirect after every form |
| `web/src/belanjawise/web/WebLedger.java` | Loads and saves the stores with `FileManager`, and wires up the classifier, reports, AI and advice |
| `web/src/belanjawise/web/Sessions.java` | Who is logged in, as random tokens in a cookie (arrays, no collections) |
| `web/src/belanjawise/web/Insights.java` | Forecast, daily and weekly comparisons, categories, payment apps, subscriptions, rising habits |
| `web/src/belanjawise/web/Charts.java` | The charts, drawn on the server as SVG (no JavaScript); hover a bar or slice for its value |
| `web/src/belanjawise/web/DemoData.java` | The demo data behind "Load demo data" |
| `web/src/belanjawise/web/Form.java`, `Html.java` | Form parsing, HTML escaping, the page layout and styles (light and dark) |

Notes:

- Requests are handled one at a time, so two requests never change the stores together. An AI call can take up to 20 seconds, and other requests wait during that time.
- Logins are kept in memory, so everyone has to log in again after the server restarts. Data is saved to `data/` after every change.
- Until the team's `NotificationReader` is finished, pasted notifications are read by the TNG parser and the app is guessed from the text. `WebLedger.parseNotification` switches to `NotificationReader` automatically once it works.
- Don't run the console version and the web version on the same `data/` folder at the same time. Each one saves its own copy of the data and would overwrite the other's changes.
- This is a local demo server using plain HTTP. Use it on your own computer or a trusted Wi-Fi, not on the public internet.
