import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class PosCart {
    public static final int DEFAULT_TAX_RATE_PERCENT = 8;

    private final Map<String, CartItem> items = new LinkedHashMap<>();
    private DiscountRule discountRule = DiscountRule.NONE;
    private int taxRatePercent;

    public PosCart() {
        this(DEFAULT_TAX_RATE_PERCENT);
    }

    public PosCart(int taxRatePercent) {
        this.taxRatePercent = taxRatePercent;
    }

    public List<CartItem> getItems() {
        return Collections.unmodifiableList(new ArrayList<>(items.values()));
    }

    public DiscountRule getDiscountRule() {
        return discountRule;
    }

    public void setDiscountRule(DiscountRule discountRule) {
        this.discountRule = discountRule == null ? DiscountRule.NONE : discountRule;
    }
}
