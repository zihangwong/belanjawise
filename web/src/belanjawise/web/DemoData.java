package belanjawise.web;

import java.time.LocalDate;
import java.util.Random;

import belanjawise.Category;
import belanjawise.Expense;
import belanjawise.Income;
import belanjawise.PaymentApp;
import belanjawise.Transaction;
import belanjawise.Transfer;

/**
 * Realistic demo transactions for one user: about four months of Malaysian spending across TNG,
 * ShopeePay, GrabPay, MAE and CIMB, with subscriptions, bills, reloads between own accounts, income,
 * and food spending that rises this month. Always the same for the same day (fixed random seed).
 */
public final class DemoData {

    private DemoData() {
    }

    private static final String[] MEALS = {
        "Restoran Nasi Kandar Pelita", "Mamak Corner", "Kopitiam Ah Seng", "McDonald's", "ZUS Coffee",
        "Restoran Ayam Penyet", "Starbucks", "Tealive", "Sushi King", "Kedai Makan Hjh Siti",
    };

    /**
     * @param firstId the id for the first transaction; the rest follow in order
     * @return transactions from the 1st of the month three months ago up to today
     */
    public static Transaction[] generate(String user, LocalDate today, int firstId) {
        Random rnd = new Random(20261210L);
        Transaction[] out = new Transaction[2000]; // at most ~12 a day over ~125 days
        int n = 0;
        int id = firstId;
        LocalDate start = today.withDayOfMonth(1).minusMonths(3);
        for (LocalDate d = start; !d.isAfter(today); d = d.plusDays(1)) {
            String date = d.toString();
            int dom = d.getDayOfMonth();
            int dow = d.getDayOfWeek().getValue();
            boolean thisMonth = d.getMonth() == today.getMonth() && d.getYear() == today.getYear();
            int monthsAgo = (today.getYear() - d.getYear()) * 12 + today.getMonthValue() - d.getMonthValue();

            // income and fixed monthly payments
            if (dom == 1) {
                out[n++] = new Income(id++, user, date, 350000, Category.OTHER_INCOME, "Salary", PaymentApp.MAE);
                out[n++] = new Expense(id++, user, date, 9900, Category.OTHER, "Anytime Fitness", PaymentApp.MAE);
            }
            if (dom == 3) {
                out[n++] = new Expense(id++, user, date, 5500, Category.ENTERTAINMENT, "Netflix.com", PaymentApp.CIMB);
            }
            if (dom == 5) {
                out[n++] = new Expense(id++, user, date, 8000 + rnd.nextInt(4000), Category.BILLS, "TNB", PaymentApp.MAE);
            }
            if (dom == 7) {
                out[n++] = new Expense(id++, user, date, 1590, Category.ENTERTAINMENT, "Spotify AB", PaymentApp.CIMB);
            }
            if (dom == 8) {
                out[n++] = new Expense(id++, user, date, 12900, Category.BILLS, "Unifi", PaymentApp.CIMB);
            }
            if (dom == 10 && monthsAgo >= 2) {
                out[n++] = new Expense(id++, user, date, 2990, Category.ENTERTAINMENT, "Disney+ Hotstar", PaymentApp.CIMB);
            }
            if (dom == 12) {
                out[n++] = new Expense(id++, user, date, 4800, Category.BILLS, "Maxis Postpaid", PaymentApp.MAE);
            }
            if (dom == 15) {
                out[n++] = new Expense(id++, user, date, 490, Category.OTHER, "Apple.com iCloud", PaymentApp.CIMB);
            }
            if (dom == 20 && monthsAgo <= 1) {
                out[n++] = new Expense(id++, user, date, 9500, Category.OTHER, "ChatGPT Plus OpenAI", PaymentApp.CIMB);
            }

            // food every day, more this month
            int meals = 1 + rnd.nextInt(3);
            for (int m = 0; m < meals; m++) {
                long amount = 700 + rnd.nextInt(2300);
                if (thisMonth) {
                    amount = amount * 17 / 10;
                }
                int pick = rnd.nextInt(10);
                if (pick < 2) {
                    out[n++] = new Expense(id++, user, date, amount + 800, Category.FOOD, "GrabFood", PaymentApp.GRABPAY);
                } else if (pick < 4) {
                    out[n++] = new Expense(id++, user, date, amount, Category.FOOD, MEALS[rnd.nextInt(MEALS.length)],
                            PaymentApp.SHOPEEPAY);
                } else {
                    out[n++] = new Expense(id++, user, date, amount, Category.FOOD, MEALS[rnd.nextInt(MEALS.length)],
                            PaymentApp.TNG);
                }
            }

            // a new habit this month: food delivery almost every day
            if (thisMonth && dow != 7) {
                out[n++] = new Expense(id++, user, date, 1800 + rnd.nextInt(1700), Category.FOOD, "GrabFood",
                        PaymentApp.GRABPAY);
            }

            // transport
            if (dow == 1 || dow == 3 || dow == 5) {
                out[n++] = new Expense(id++, user, date, 800 + rnd.nextInt(1700), Category.TRANSPORT, "Grab", PaymentApp.GRABPAY);
            }
            if (dow == 6) {
                out[n++] = new Expense(id++, user, date, 5000 + rnd.nextInt(1500), Category.TRANSPORT, "Petronas",
                        PaymentApp.TNG);
            }
            if (dow == 2 || dow == 4) {
                out[n++] = new Expense(id++, user, date, 300 + rnd.nextInt(600), Category.TRANSPORT, "PLUS Toll", PaymentApp.TNG);
            }

            // shopping
            if (dow == 7) {
                out[n++] = new Expense(id++, user, date, 2000 + rnd.nextInt(4000), Category.SHOPPING, "99 Speedmart",
                        PaymentApp.TNG);
                // weekly reload from the bank to the e-wallet: own money, not spending
                out[n++] = new Transfer(id++, user, date, 15000, Category.INTERNAL, "Reload from MAE", PaymentApp.TNG);
            }
            if (dom % 9 == 4) {
                out[n++] = new Expense(id++, user, date, 3000 + rnd.nextInt(9000), Category.SHOPPING, "Shopee order",
                        PaymentApp.SHOPEEPAY);
            }
            if (dom == 18) {
                out[n++] = new Expense(id++, user, date, 2500 + rnd.nextInt(3000), Category.SHOPPING, "Watsons", PaymentApp.TNG);
            }

            // fun and people
            if (dow == 6 && rnd.nextInt(3) == 0) {
                out[n++] = new Expense(id++, user, date, 2800, Category.ENTERTAINMENT, "GSC Cinemas", PaymentApp.TNG);
            }
            if (dom == 25) {
                out[n++] = new Expense(id++, user, date, 5000, Category.TRANSFER_OUT, "Transfer to Mak", PaymentApp.MAE);
            }
            if (dom == 14 && rnd.nextBoolean()) {
                out[n++] = new Income(id++, user, date, 2000 + rnd.nextInt(3000), Category.TRANSFER_IN, "Received from LIM",
                        PaymentApp.TNG);
            }
            if (dom == 22) {
                out[n++] = new Income(id++, user, date, 300 + rnd.nextInt(700), Category.REFUND, "ShopeePay cashback",
                        PaymentApp.SHOPEEPAY);
            }
        }
        Transaction[] result = new Transaction[n];
        for (int i = 0; i < n; i++) {
            result[i] = out[i];
        }
        return result;
    }
}
