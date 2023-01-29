import java.util.Objects;

public class Product {
    private final String sku;
    private final String name;
    private final String category;
    private final long unitPriceCents;
    private int stockQty;

    public Product(String sku, String name, String category, long unitPriceCents, int stockQty) {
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

    @Override
    public int hashCode() {
        return Objects.hash(sku);
    }
}
