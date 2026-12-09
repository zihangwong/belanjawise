package belanjawise;

/**
 * A bank account (Maybank, CIMB, RHB...). Its balance follows the bank app's notifications. An
 * own-account transfer whose notification does not say the direction is taken as money going out
 * (to an e-wallet or another account), the usual case for a bank.
 */
public class BankAccount extends MoneyAccount {

    /** A bank account; see MoneyAccount for the parameters. */
    public BankAccount(int id, String username, String name, String app, long confirmedSen, String confirmedDate,
                       int confirmedAfterTx) {
        super(id, username, name, app, confirmedSen, confirmedDate, confirmedAfterTx);
    }

    /** {@inheritDoc} */
    @Override
    public String getKind() {
        return BANK;
    }

    /** {@inheritDoc} */
    @Override
    public boolean transfersUsuallyComeIn() {
        return false;
    }
}
