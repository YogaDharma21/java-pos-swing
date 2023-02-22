import java.util.List;

public class DiscountRule {
    public static final DiscountRule NONE = new DiscountRule("NONE", 0, 0L);
    public static final DiscountRule MEMBER_5 = new DiscountRule("MEMBER5", 5, 0L);
    public static final DiscountRule BULK_10 = new DiscountRule("BULK10", 10, 2000L);
    public static final DiscountRule WELCOME_500 = new DiscountRule("WELCOME5", 15, 2500L);

    private final String code;
    private final int percentOff;
    private final long minSubtotalCents;

    public DiscountRule(String code, int percentOff, long minSubtotalCents) {
        this.code = code.trim().toUpperCase();
        this.percentOff = percentOff;
        this.minSubtotalCents = minSubtotalCents;
    }

    public String getCode() {
        return code;
    }

    public int getPercentOff() {
        return percentOff;
    }

    public long getMinSubtotalCents() {
        return minSubtotalCents;
    }

    public boolean isApplicable(long subtotalCents) {
        return subtotalCents > 0 && subtotalCents >= minSubtotalCents;
    }

    public long calculateDiscountCents(long subtotalCents) {
        return (subtotalCents * percentOff) / 100L;
    }
}
