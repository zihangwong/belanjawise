# BelanjaWise: context for whoever continues

Last updated 9 Dec 2026. Read this first, then `README.md`. The submission is due **10 Dec 2026**.

## What it is

UM FOP hackathon project, **Track 8 Fintech & Personal Finance**, team of 4. BelanjaWise reads payment
notifications from every Malaysian payment app (TNG, ShopeePay, GrabPay, Boost, MAE, CIMB, other banks),
puts them in one ledger, sorts them into categories (rules first, then AI), and gives budgets, forecasts
and advice.

- `src/belanjawise/`: the Java backend (models, stores, parsers, file I/O, AI). Also a console menu (`belanjawise.Main`).
- `web/src/belanjawise/web/`: the GUI. A Java HTTP server (`com.sun.net.httpserver`) builds every
  HTML page in Java (`WebServer`, `Html`, `Viz`, `Glass`, `I18n` for English / 中文 / Melayu).
- `android/`: a Java WebView app that shows the site and forwards payment notifications to it.
  `.github/workflows/android.yml` builds `BelanjaWise.apk` on GitHub and puts it on the Releases page
  (no Android SDK needed locally). Bump `versionCode` / `versionName` in `android/app/build.gradle` for a new release.
- `demo-data/`: made-up data (`demo1` / `demo123`, `admin` / `admin123`). The run scripts copy it to
  `data/` on the first run. `data/` and `config.txt` (the AI key) are git-ignored: never commit them.
- Pushing to `main` redeploys both Render sites automatically (`render.yaml`, `web/Dockerfile`).

Run: `./web/run.ps1` (or `.sh`), open http://localhost:8080. Tests: `./scripts/test.ps1` and
`./web/test.ps1` (or `.sh`): both must print `FAILED 0`.

## FOP rules the code must keep (checked 9 Dec, all met)

- Backend logic is Java only. The GUI is required (console-only is not accepted).
- **No Java Collections** (no ArrayList, HashMap, List, Map, Set, streams, `java.util.Arrays`).
  Plain arrays plus an `int count` (see `TransactionStore`, `UserStore`, `BudgetStore`, `ProfileStore`).
- Inheritance: `Transaction` → `Expense` / `Income` / `Transfer`; `User` → `AdminUser` / `MemberUser`;
  `NotificationParser` → TNG / ShopeePay / GrabPay / Boost / Bank parsers.
- Custom exceptions: `InvalidInputException`, `AIServiceException` (thrown and caught).
- All data in `.txt` files in `data/` (formats in README), reloaded on restart.
- AI feature: `MerchantClassifier` (classifies unknown merchants) and `AIAdvisor` (advice); rule-based fallback without a key.

## Done recently

- UI redesign: one design system in `Ui.java` (bento cards, light and dark themes that follow the
  device, a Light/Dark/Auto switch in the account menu kept in the `bw_theme` cookie). Five sections:
  Home, Money, Activity, Insights, Plan; Settings sits under the avatar. The website and the Android
  app share the same pages; `inApp` (the `BelanjaWiseApp/` User-Agent, or `BELANJAWISE_APP_PREVIEW=1`)
  only swaps the install card for automatic import and turns off the service worker.
- **Budget pace**: a warning when a category uses its budget faster than the month passes (from day 7),
  plus the 80% and over-budget warnings. A mark on each budget bar shows today.
- App 1.2 released on GitHub Releases (`app-v1.2`).
- README now leads with the GUI; `demo-data/` was added; no `java.util.Arrays` / `Enumeration` is left.
- Gotcha: all page CSS is joined at run time (`Html.STYLE`), because one constant passed the 64 KB class-file limit.

## Still to do for the submission (see the FOP template PDF)

1. **Report** (FOP template, .docx or .pdf): team names, matric numbers and lecturer go in by hand.
   Needs: a UML class diagram, class table, data-file table, a custom-exception table, a screenshot
   per feature (including an exception message and data reloading after a restart), the requirements
   checklist, challenges, and individual contribution.
2. **Video**, 5 to 7 minutes: every member presents their own part. Show the code (inheritance, arrays
   with counters, exceptions, file I/O), a live demo, invalid input causing each custom exception,
   and a restart showing the data reloads.
3. **Zip** of the whole project including the `demo-data` .txt files, named `GroupNo_T8_BelanjaWise.zip`
   (for example `G05_T8_BelanjaWise.zip`). Leave out `config.txt`, `data/`, `out/` and `.impeccable/`.
4. README `## Team` section: done.

## Ideas not done (from a product review, optional)

Subscription price-change alerts, flagging small repeated purchases (RM7 a day = RM2,555 a year),
savings goals, a what-if simulator, a "delete all my data" button with a privacy note.

## How we work

- Commit messages in English, ending with a `Co-Authored-By` line for Claude when Claude wrote the change.
- Run both test suites before pushing. Never commit `config.txt` or any API key.
- The public demo must hold no real personal data.
