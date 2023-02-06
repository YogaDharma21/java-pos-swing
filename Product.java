import java.util.Objects;

public class Product {
    private final String sku;
    private final String name;
    private final String category;
    private final long unitPriceCents;
    private int stockQty;

    public Product(String sku, String name, String category, long unitPriceCents, int stockQty) {
        if (sku == null || sku.trim().isEmpty()) {
            throw new IllegalArgumentException("SKU must not be blank");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Product name must not be blank");
        }
        if (unitPriceCents <= 0) {
            throw new IllegalArgumentException("Unit price must be positive");
        }
        if (category == null || category.trim().isEmpty()) {
            throw new IllegalArgumentException("Category must not be blank");
        }
        if (stockQty < 0) {
            throw new IllegalArgumentException("Stock quantity cannot be negative");
        }
        this.sku = sku.trim().toUpperCase();
        this.name = name.trim();
        this.category = category.trim();
        this.unitPriceCents = unitPriceCents;
        this.stockQty = stockQty;
    }

    public String getSku() {
        return sku;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public long getUnitPriceCents() {
        return unitPriceCents;
    }

    public int getStockQty() {
        return stockQty;
    }

    public boolean hasStock(int qty) {
        return qty > 0 && stockQty >= qty;
    }

    public void deductStock(int qty) {
        if (qty <= 0) {
            throw new IllegalArgumentException("Deduct quantity must be positive");
        }
        if (qty > stockQty) {
            throw new IllegalStateException("Insufficient stock for " + sku);
        }
        stockQty -= qty;
    }

    public void restock(int qty) {
        if (qty <= 0) {
            throw new IllegalArgumentException("Restock quantity must be positive");
        }
        stockQty += qty;
    }

    @Override
    public int hashCode() {
        return Objects.hash(sku);
    }
}
