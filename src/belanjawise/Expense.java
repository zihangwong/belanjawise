package belanjawise;

/** Money the user spent. Reduces the balance. */
public class Expense extends Transaction {

    /** See Transaction for the meaning of each argument. */
    public Expense(int id, String username, String date, long amountSen,
                   String category, String description, String source) {
        super(id, username, date, amountSen, category, description, source);
    }

    @Override
    public String getType() {
        return "EXPENSE";
    }

    @Override
    public long signedAmount() {
        return -getAmountSen();
    }

    @Override
    public String describe() {
        return describeWithSign("-");
    }
}
