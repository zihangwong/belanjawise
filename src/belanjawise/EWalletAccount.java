package belanjawise;

/**
 * An e-wallet (Touch 'n Go, ShopeePay, GrabPay, Boost...). Its balance follows the wallet app's
 * notifications. An own-account transfer whose notification does not say the direction is taken as
 * a reload (money coming in), the usual case for a wallet.
 */
public class EWalletAccount extends MoneyAccount {

    /** An e-wallet; see MoneyAccount for the parameters. */
    public EWalletAccount(int id, String username, String name, String app, long confirmedSen, String confirmedDate,
                          int confirmedAfterTx) {
        super(id, username, name, app, confirmedSen, confirmedDate, confirmedAfterTx);
    }

    /** {@inheritDoc} */
    @Override
    public String getKind() {
        return EWALLET;
    }

    /** {@inheritDoc} */
    @Override
    public boolean transfersUsuallyComeIn() {
        return true;
    }
}
