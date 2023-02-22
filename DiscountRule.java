import java.util.List;

public class DiscountRule {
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
