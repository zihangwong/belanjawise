package belanjawise;

/**
 * Cash in the user's wallet. No app sends notifications for cash, so its balance follows the
 * payments the user adds by hand (payment app "Manual entry"). Money moved to cash (an ATM
 * withdrawal) comes in.
 */
public class CashAccount extends MoneyAccount {

    /** Cash; see MoneyAccount for the parameters. The app is always Manual entry. */
    public CashAccount(int id, String username, String name, long confirmedSen, String confirmedDate, int confirmedAfterTx) {
        super(id, username, name, PaymentApp.MANUAL, confirmedSen, confirmedDate, confirmedAfterTx);
    }

    /** {@inheritDoc} */
    @Override
    public String getKind() {
        return CASH;
    }

    /** {@inheritDoc} */
    @Override
    public boolean transfersUsuallyComeIn() {
        return true;
    }
}
