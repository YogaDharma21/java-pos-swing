import java.util.Objects;

public class Product {
    private final String sku;
    private final String name;
    private final long unitPriceCents;

    public Product(String sku, String name, long unitPriceCents) {
        this.sku = sku.trim().toUpperCase();
        this.name = name.trim();
        this.unitPriceCents = unitPriceCents;
    }

    public String getSku() {
        return sku;
    }

    public String getName() {
        return name;
    }

    public long getUnitPriceCents() {
        return unitPriceCents;
    }

    @Override
    public int hashCode() {
        return Objects.hash(sku);
    }
}
