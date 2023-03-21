import java.util.List;

public class DiscountRule {
    public static final DiscountRule NONE = new DiscountRule("NONE", 0, 0L, 0L);
    public static final DiscountRule MEMBER_5 = new DiscountRule("MEMBER5", 5, 0L, 0L);
    public static final DiscountRule BULK_10 = new DiscountRule("BULK10", 10, 0L, 2000L);
    public static final DiscountRule WELCOME_500 = new DiscountRule("WELCOME5", 0, 500L, 2500L);

    private final String code;
    private final int percentOff;
    private final long fixedOffCents;
    private final long minSubtotalCents;

    public DiscountRule(String code, int percentOff, long fixedOffCents, long minSubtotalCents) {
        if (code == null || code.trim().isEmpty()) {
            throw new IllegalArgumentException("Discount code must not be blank");
        }
        if (percentOff < 0 || percentOff > 50) {
            throw new IllegalArgumentException("Percent discount must be between 0 and 50");
        }
        if (minSubtotalCents < 0) {
            throw new IllegalArgumentException("Minimum subtotal cannot be negative");
        }
        if (fixedOffCents < 0) {
            throw new IllegalArgumentException("Fixed discount cannot be negative");
        }
        if (percentOff > 0 && fixedOffCents > 0) {
            throw new IllegalArgumentException("DiscountRule cannot combine percent and fixed amount");
        }
        this.code = code.trim().toUpperCase();
        this.percentOff = percentOff;
        this.fixedOffCents = fixedOffCents;
        this.minSubtotalCents = minSubtotalCents;
    }

    public String getCode() {
        return code;
    }

    public int getPercentOff() {
        return percentOff;
    }

    public long getFixedOffCents() {
        return fixedOffCents;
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
        long raw = fixedOffCents > 0 ? fixedOffCents : (subtotalCents * percentOff + 50L) / 100L;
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
        throw new IllegalArgumentException("Unknown discount code: " + code);
    }

    public String describe() {
        if ("NONE".equals(code)) {
            return "NONE (No discount)";
        }
        if (fixedOffCents > 0) {
            return code + " (" + Product.formatCents(fixedOffCents) + " off orders " + Product.formatCents(minSubtotalCents) + "+)";
        }
        if (minSubtotalCents > 0) {
            return code + " (" + percentOff + "% off orders " + Product.formatCents(minSubtotalCents) + "+)";
        }
        return code + " (" + percentOff + "% off)";
    }

    public String effectiveNote(long subtotalCents) {
        long off = calculateDiscountCents(subtotalCents);
        if (off <= 0) {
            return minSubtotalCents > 0 ? code + " requires " + Product.formatCents(minSubtotalCents) + "+" : "No discount";
        }
        return code + " applied";
    }
}
