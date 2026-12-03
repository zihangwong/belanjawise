package belanjawise;

/** Money the user received (a transfer in, a refund, other income). Increases the balance. */
public class Income extends Transaction {

    /** See Transaction for the meaning of each argument. */
    public Income(int id, String username, String date, long amountSen,
                  String category, String description, String source) {
        super(id, username, date, amountSen, category, description, source);
    }

    @Override
    public String getType() {
        return "INCOME";
    }

    @Override
    public long signedAmount() {
        return getAmountSen();
    }

    @Override
    public String describe() {
        return describeWithSign("+");
    }
}
