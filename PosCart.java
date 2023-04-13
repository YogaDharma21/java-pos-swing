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
        if (taxRatePercent < 0 || taxRatePercent > 30) {
            throw new IllegalArgumentException("Tax rate must be between 0 and 30 percent");
        }
        this.taxRatePercent = taxRatePercent;
    }

    public int getTaxRatePercent() {
        return taxRatePercent;
    }

    public void setTaxRatePercent(int taxRatePercent) {
        if (taxRatePercent < 0 || taxRatePercent > 30) {
            throw new IllegalArgumentException("Tax rate must be between 0 and 30 percent");
        }
        this.taxRatePercent = taxRatePercent;
    }

    public void addItem(Product product, int quantity) {
        if (product == null) {
            throw new IllegalArgumentException("Product must not be null");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero");
        }
        CartItem existing = items.get(product.getSku());
        int newTotal = (existing == null ? 0 : existing.getQuantity()) + quantity;
        if (newTotal > product.getStockQty()) {
            throw new IllegalStateException("Requested quantity exceeds available stock for " + product.getSku());
        }
        if (existing == null) {
            items.put(product.getSku(), new CartItem(product, quantity));
        } else {
            existing.addQuantity(quantity);
        }
    }

    public void updateQuantity(String sku, int newQuantity) {
        String norm = Product.normalizeSku(sku);
        CartItem existing = items.get(norm);
        if (existing == null) {
            throw new IllegalArgumentException("Item not in cart: " + norm);
        }
        if (newQuantity < 0) {
            throw new IllegalArgumentException("Quantity cannot be negative");
        }
        if (newQuantity == 0) {
            items.remove(norm);
            return;
        }
        if (newQuantity > existing.getProduct().getStockQty()) {
            throw new IllegalStateException("Requested quantity exceeds available stock for " + norm);
        }
        existing.setQuantity(newQuantity);
    }

    public boolean removeItem(String sku) {
        return items.remove(Product.normalizeSku(sku)) != null;
    }

    public void clear() {
        items.clear();
        discountRule = DiscountRule.NONE;
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public int getLineCount() {
        return items.size();
    }

    public int getItemCount() {
        int total = 0;
        for (CartItem item : items.values()) {
            total += item.getQuantity();
        }
        return total;
    }

    public List<CartItem> getItems() {
        return Collections.unmodifiableList(new ArrayList<>(items.values()));
    }

    public CartItem lookupItem(String sku) {
        return items.get(Product.normalizeSku(sku));
    }

    public DiscountRule getDiscountRule() {
        return discountRule;
    }

    public void setDiscountRule(DiscountRule discountRule) {
        if (discountRule == null) {
            throw new IllegalArgumentException("DiscountRule must not be null");
        }
        this.discountRule = discountRule;
    }

    public void applyDiscountCode(String code) {
        setDiscountRule(DiscountRule.fromCode(code));
    }

    public long getSubtotalCents() {
        long total = 0L;
        for (CartItem item : items.values()) {
            total += item.lineSubtotalCents();
        }
        return total;
    }

    public long getDiscountCents() {
        return discountRule.calculateDiscountCents(getSubtotalCents());
    }

    public long getTaxableSubtotalCents() {
        return Math.max(0L, getSubtotalCents() - getDiscountCents());
    }

    public long getTaxCents() {
        long taxable = getTaxableSubtotalCents();
        return (taxable * taxRatePercent + 50L) / 100L;
    }

    public long getGrandTotalCents() {
        return getTaxableSubtotalCents() + getTaxCents();
    }

    public long calculateChangeCents(long tenderedCents) {
        if (items.isEmpty()) {
            throw new IllegalStateException("Cannot compute change for an empty cart");
        }
        if (tenderedCents < 0) {
            throw new IllegalArgumentException("Tendered cash cannot be negative");
        }
        long total = getGrandTotalCents();
        if (tenderedCents < total) {
            throw new IllegalArgumentException("Tendered cash is less than grand total");
        }
        return tenderedCents - total;
    }

    public long checkout(long tenderedCents) {
        if (items.isEmpty()) {
            throw new IllegalStateException("Cannot checkout an empty cart");
        }
        for (CartItem item : items.values()) {
            if (!item.getProduct().hasStock(item.getQuantity())) {
                throw new IllegalStateException("Stock shortage during checkout for " + item.getProduct().getSku());
            }
        }
        long change = calculateChangeCents(tenderedCents);
        for (CartItem item : items.values()) {
            item.getProduct().deductStock(item.getQuantity());
        }
        return change;
    }
}
