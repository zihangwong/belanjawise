package belanjawise;

/**
 * Money moved between the user's own accounts, such as a TNG reload or GO+.
 * It is counted as neither spending nor income.
 */
public class Transfer extends Transaction {

    /** See Transaction for the meaning of each argument. */
    public Transfer(int id, String username, String date, long amountSen,
                    String category, String description, String source) {
        super(id, username, date, amountSen, category, description, source);
    }

    @Override
    public String getType() {
        return "TRANSFER";
    }

    @Override
    public long signedAmount() {
        return 0;
    }

    @Override
    public String describe() {
        return describeWithSign("~");
    }
}
