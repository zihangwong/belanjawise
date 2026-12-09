# Product

<!-- impeccable:product-schema 1 -->

## Platform

web

## Users

Primary audience for the web version: hackathon judges watching a live demo (university Java hackathon, December 2026). They need to understand within seconds what BelanjaWise does and believe it works.

The product's real users are Malaysian students and young workers (including B40 households) who pay with several apps at once: Touch 'n Go eWallet, ShopeePay, GrabPay, Boost and bank apps (Maybank MAE, CIMB OCTO, RHB and others over DuitNow QR). Each app shows only its own slice of their spending.

## Product Purpose

BelanjaWise ("spend wisely") reads payment notifications from every app, merges them into one ledger, sorts each payment into a category (the user's earlier choices first, then Malaysian merchant keywords, then AI), and gives monthly reports and improvement tips. Users who enter their income also get their savings rate and general savings / investment education.

Success at the demo: a judge sees one complete picture of spending across apps that no single app can show.

## Positioning

The only view that combines every Malaysian payment app into one ledger. Each wallet's own analysis sees one app; BelanjaWise sees all of them and does not count reloads between the user's own accounts as spending.

## Operating Context

- Notifications are pasted (one or many, blank line between) or imported from a file; on a phone they would be forwarded automatically in future.
- Web app is a companion to the Java console program; both share `data/` and `config.txt`.
- Public demo runs on Render (free tier, sleeps after ~15 min idle). Demo data can be loaded from Settings.
- Shown on a laptop projector and on phones.

## Capabilities and Constraints

- Server-rendered HTML built from Java strings (`web/src/belanjawise/web/`), JDK `com.sun.net.httpserver`, no frameworks, no external libraries, no build tools beyond `javac`.
- Pages: login/register, dashboard, add (expense, paste notifications, income, budgets), transactions, subscriptions, report, advice, settings, admin.
- Charts are hand-built SVG (`Charts.java`).
- Money is in RM, stored as sen.
- Categories: Food & Drinks, Shopping & Daily, Transport, Bills, Entertainment, Transfer out, Other; income categories separate.
- Must keep working on phones (mobile first) and in light and dark system themes.

## Brand Commitments

- Name: BelanjaWise. Tagline idea in use: "Spend wisely".
- English UI copy, plain and short; Malaysian context (RM, mamak, kedai runcit, DuitNow).
- Payment app names are shown as text; no third-party logos are bundled.

## Evidence on Hand

- Synthetic demo data (`DemoData.java`) and synthetic notification samples (`docs/samples/inbox.txt`).
- No real users, testimonials, customer counts or benchmarks exist; none may be invented.

## Product Principles

1. One picture across all apps beats any single app's view.
2. Every number must be explainable in one sentence.
3. Honest about limits: student project, data stays local or in the team's own Supabase.
4. Works for someone on a cheap phone, not only on a laptop.

## Accessibility & Inclusion

Readable on small phones; WCAG AA text contrast; usable without colour alone for up/down meaning.
