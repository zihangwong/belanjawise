package belanjawise;

/**
 * Regression corpus for reading payment notifications: real-format alerts in English, Malay and
 * Chinese from e-wallets and banks, each with the app, type, amount, merchant and category it must
 * give. It covers the cases that used to be read wrongly: a payment that mentions cashback, a phone
 * prepaid reload, shops whose names contain "Boost" or "top up", paying off a credit card, an order
 * "received" by a shop, a balance before the amount, and "for Netflix" as the merchant.
 */
public class NotificationCorpusTest {

    /** {text, app, type, amount in sen, merchant ("" = not checked), fixed category ("-" = not checked)}. */
    private static final String[][] CASES = {
        // e-wallets, English
        {"Touch 'n Go eWallet\nPayment of RM20.00 at KFC successful. You earned RM0.50 cashback.",
            "TNG", "EXPENSE", "2000", "KFC", null},
        {"Touch 'n Go eWallet\nReload Hotlink RM10.00 successful", "TNG", "EXPENSE", "1000", "Hotlink reload", "BILLS"},
        {"Touch 'n Go eWallet\nYou have paid RM15.00 to Boost Juice Bars", "TNG", "EXPENSE", "1500", "Boost Juice Bars", null},
        {"Touch 'n Go eWallet\nTop up RM30.00 for Digi prepaid successful", "TNG", "EXPENSE", "3000", "Digi prepaid", "BILLS"},
        {"Touch 'n Go eWallet\nYou have paid RM3.50 to TOP UP CAFE", "TNG", "EXPENSE", "350", "TOP UP CAFE", null},
        {"Touch 'n Go eWallet\nYour eWallet has been reloaded with RM50.00 via Maybank", "TNG", "TRANSFER", "5000", "",
            "INTERNAL"},
        {"Touch 'n Go eWallet: You have transferred RM40.00 to TAN AH KOW", "TNG", "EXPENSE", "4000", "TAN AH KOW", "TRANSFER_OUT"},
        {"Touch 'n Go eWallet: You have received RM25.00 from SITI AMINAH", "TNG", "INCOME", "2500", "SITI AMINAH",
            "TRANSFER_IN"},
        {"Touch 'n Go eWallet: RM2.50 paid at PLUS TOLL SG BULOH", "TNG", "EXPENSE", "250", "PLUS TOLL SG BULOH", null},
        {"Touch 'n Go eWallet: Payment of RM1,250.00 to SUNWAY UNIVERSITY successful", "TNG", "EXPENSE", "125000",
            "SUNWAY UNIVERSITY", null},
        {"Touch 'n Go eWallet: Payment of RM5.00 at TOP UP CAFE successful. Balance RM45.00", "TNG", "EXPENSE", "500",
            "TOP UP CAFE", null},
        {"Touch 'n Go eWallet: Reload RM20.00 to Celcom prepaid 0123456789 successful", "TNG", "EXPENSE", "2000",
            "Celcom prepaid ***6789", "BILLS"},
        {"Touch 'n Go eWallet: GO+ cash out of RM100.00 to eWallet balance", "TNG", "TRANSFER", "10000", "", "INTERNAL"},
        {"ShopeePay\nRefund of RM30.00 to your ShopeePay wallet is successful", "SHOPEEPAY", "INCOME", "3000", "", "REFUND"},
        {"ShopeePay: You received RM1.20 cashback", "SHOPEEPAY", "INCOME", "120", "", "REFUND"},
        {"ShopeePay: Payment of RM20.00 successful. Cashback RM2.00 has been credited", "SHOPEEPAY", "EXPENSE", "2000", "",
            null},
        {"ShopeePay: Payment of RM30.00 to 99 Speedmart successful", "SHOPEEPAY", "EXPENSE", "3000", "99 Speedmart", null},
        {"GrabPay\nYou paid RM12.00 to Grab. Your order has been received by the merchant.", "GRABPAY", "EXPENSE", "1200",
            "Grab", null},
        {"GrabPay: Top up of RM50.00 successful", "GRABPAY", "TRANSFER", "5000", "", "INTERNAL"},
        {"GrabPay: You paid RM23.40 to Grab Food. You earned 46 GrabRewards points", "GRABPAY", "EXPENSE", "2340",
            "Grab Food", null},
        {"Boost: Payment of RM6.50 to Kedai Kopi Hainan successful. Balance: RM43.50", "BOOST", "EXPENSE", "650",
            "Kedai Kopi Hainan", null},

        // banks, English
        {"Maybank MAE\nYour payment of RM100.00 to MAYBANK CREDIT CARD has been received", "MAE", "TRANSFER", "10000", "",
            "INTERNAL"},
        {"Maybank MAE\nAvailable balance RM120.30. You paid RM8.50 to MAMAK CORNER", "MAE", "EXPENSE", "850",
            "MAMAK CORNER", null},
        {"CIMB OCTO\nAuto-debit RM54.90 for Netflix successful", "CIMB", "EXPENSE", "5490", "Netflix", null},
        {"Maybank2u: You have received RM500.00 from PTPTN", "MAE", "INCOME", "50000", "PTPTN", "TRANSFER_IN"},
        {"RHB: FPX payment of RM120.00 to TNB was successful", "OTHER_BANK", "EXPENSE", "12000", "TNB", null},
        {"CIMB: Your card ending 1234 was charged RM45.00 at SHELL KL", "CIMB", "EXPENSE", "4500", "SHELL KL", null},
        {"Public Bank: RM1,250.00 debited from your account for SUNWAY UNIVERSITY. Available bal RM2,310.55",
            "OTHER_BANK", "EXPENSE", "125000", "SUNWAY UNIVERSITY", null},
        {"HLB Connect: Transfer of RM200.00 to own account successful", "OTHER_BANK", "TRANSFER", "20000", "", "INTERNAL"},
        {"AmBank: Your payment of RM42.00 to KEDAI MAJU was successful", "OTHER_BANK", "EXPENSE", "4200", "KEDAI MAJU", null},
        {"Bank Islam: MYR 20.00 has been credited to your account from FATIMAH", "OTHER_BANK", "INCOME", "2000", "FATIMAH",
            "TRANSFER_IN"},
        {"CIMB: You have transferred RM100.00 to Touch 'n Go eWallet", "CIMB", "TRANSFER", "10000", "", "INTERNAL"},
        {"Maybank: Payment of RM65.00 to MAXIS BROADBAND successful", "MAE", "EXPENSE", "6500", "MAXIS BROADBAND", null},
        {"GXBank: You spent RM9.90 at FAMILYMART", "OTHER_BANK", "EXPENSE", "990", "FAMILYMART", null},
        {"Maybank: You have transferred RM300.00 to CIMB BANK BERHAD", "MAE", "TRANSFER", "30000", "", "INTERNAL"},
        {"RHB: Self transfer of RM50.00 successful", "OTHER_BANK", "TRANSFER", "5000", "", "INTERNAL"},
        {"Maybank: RM80.00 dipindahkan ke akaun saya", "MAE", "TRANSFER", "8000", "", "INTERNAL"},
        {"Maybank MAE: You have transferred RM300.00 to own account", "MAE", "TRANSFER", "30000", "", "INTERNAL"},
        {"CIMB: Refund of RM45.00 from LAZADA has been credited to your account", "CIMB", "INCOME", "4500", "LAZADA",
            "REFUND"},
        {"CIMB OCTO: DuitNow transfer of RM200.00 received from LIM WEI JIE", "CIMB", "INCOME", "20000", "LIM WEI JIE",
            "TRANSFER_IN"},

        // Malay
        {"Touch 'n Go eWallet: Bayaran RM12.00 kepada KEDAI ALI berjaya", "TNG", "EXPENSE", "1200", "KEDAI ALI", null},
        {"Maybank MAE: Anda telah menerima RM50.00 daripada AHMAD", "MAE", "INCOME", "5000", "AHMAD", "TRANSFER_IN"},
        {"CIMB: Pembayaran RM88.00 kepada TNB telah berjaya", "CIMB", "EXPENSE", "8800", "TNB", null},
        {"Touch 'n Go eWallet: Tambah nilai RM30.00 berjaya", "TNG", "TRANSFER", "3000", "", "INTERNAL"},
        {"Bank Rakyat: Akaun anda didebitkan RM15.00", "OTHER_BANK", "EXPENSE", "1500", "", null},
        {"ShopeePay: Bayaran balik RM9.90 daripada Shopee telah dikreditkan", "SHOPEEPAY", "INCOME", "990", "Shopee",
            "REFUND"},

        // Chinese
        {"Touch 'n Go eWallet: 您已向 KEDAI MAJU 支付 RM12.00", "TNG", "EXPENSE", "1200", "KEDAI MAJU", null},
        {"Touch 'n Go eWallet: 您已收到 RM50.00", "TNG", "INCOME", "5000", "", "TRANSFER_IN"},
        {"ShopeePay: 退款 RM15.90 已退回您的钱包", "SHOPEEPAY", "INCOME", "1590", "", "REFUND"},
        {"Touch 'n Go eWallet: 充值 RM50.00 成功", "TNG", "TRANSFER", "5000", "", "INTERNAL"},
    };

    /** Texts that must be refused, not saved. */
    private static final String[] REFUSED = {
        "UOB: Card purchase RM150.00 at ZARA PAVILION declined",
        "ShopeePay: Payment of RM30.00 to ABC unsuccessful",
        "Touch 'n Go eWallet: Your OTP is 123456",
        "Maybank: Pembayaran RM20.00 kepada KEDAI gagal",
    };

    /** Runs every check in this class. Called by TestMain. */
    static void run() {
        NotificationReader reader = new NotificationReader();
        for (int i = 0; i < CASES.length; i++) {
            String[] c = CASES[i];
            String name = "corpus " + (i + 1) + " ";
            try {
                ParsedNotification n = reader.read(c[0]);
                Check.equal(name + "app", c[1], n.getApp());
                Check.equal(name + "type", c[2], n.getType());
                Check.equal(name + "amount", Long.parseLong(c[3]), n.getAmountSen());
                if (!c[4].isEmpty()) {
                    Check.equal(name + "merchant", c[4], n.getMerchant());
                }
                if (!"-".equals(c[5])) {
                    Check.equal(name + "category", c[5], n.getFixedCategory());
                }
            } catch (InvalidInputException e) {
                Check.fail(name, "refused: " + e.getMessage() + " <= " + c[0]);
            }
        }
        for (int i = 0; i < REFUSED.length; i++) {
            final String text = REFUSED[i];
            Check.throwsType("refused " + (i + 1), InvalidInputException.class, () -> reader.read(text));
        }
        Check.isTrue("own move: own account", NotificationParser.isOwnAccountMove("Transfer RM500.00 to own account CIMB"));
        Check.isTrue("own move: shop with top up in its name is not",
                !NotificationParser.isOwnAccountMove("You have paid RM3.50 to TOP UP CAFE"));
        Check.isTrue("own move: phone reload is not", !NotificationParser.isOwnAccountMove("Reload Hotlink RM10.00 successful"));
        Check.equal("numbers are masked", "Celcom ***6789", NotificationParser.maskNumbers("Celcom 0123456789"));
    }
}
