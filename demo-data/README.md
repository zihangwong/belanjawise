# Demo data

Made-up data for trying BelanjaWise and for the evaluation. No real person's payments are in it.

- `demo1` / `demo123`: a member with four months of payments (September to December 2026) from
  Touch 'n Go, ShopeePay, GrabPay, MAE and CIMB, a monthly income and three budgets.
- `admin` / `admin123`: the admin account.

`web/run.ps1`, `web/run.sh`, `scripts/run.ps1` and `scripts/run.sh` copy this folder to `data/` when
`data/` does not exist yet. To start again from the demo data, delete `data/` and run again. To start
with no data at all, create an empty `data/` folder first.
