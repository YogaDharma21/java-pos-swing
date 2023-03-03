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
        if (code == null || code.trim().isEmpty()) {
            throw new IllegalArgumentException("Discount code must not be blank");
        }
        if (percentOff < 0 || percentOff > 50) {
            throw new IllegalArgumentException("Percent discount must be between 0 and 50");
        }
        if (minSubtotalCents < 0) {
            throw new IllegalArgumentException("Minimum subtotal cannot be negative");
        }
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
        if (!isApplicable(subtotalCents)) {
            return 0L;
        }
        long raw = (subtotalCents * percentOff + 50L) / 100L;
        return Math.min(subtotalCents, Math.max(0L, raw));
    }

    public static List<DiscountRule> availableRules() {
        return List.of(NONE, MEMBER_5, BULK_10, WELCOME_500);
    }

    public static DiscountRule fromCode(String code) {
        if (code == null || code.trim().isEmpty()) {
            return NONE;
        }
        String norm = code.trim().toUpperCase();
        for (DiscountRule rule : List.of(NONE, MEMBER_5, BULK_10, WELCOME_500)) {
            if (rule.getCode().equals(norm)) {
                return rule;
            }
        }
        return NONE;
    }

    public String describe() {
        return code + " (" + percentOff + "% off)";
    }
}
