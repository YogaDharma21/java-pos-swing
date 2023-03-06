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
        this.sku = normalizeSku(sku);
        this.name = sanitizeField(name);
        this.category = sanitizeField(category);
        this.unitPriceCents = unitPriceCents;
        this.stockQty = stockQty;
    }

    public static String normalizeSku(String rawSku) {
        return rawSku == null ? "" : rawSku.trim().toUpperCase();
    }

    public static String sanitizeField(String value) {
        return value.replace("|", " ").replace("\r", " ").replace("\n", " ").trim();
    }

    public static String formatCents(long cents) {
        boolean negative = cents < 0;
        long abs = Math.abs(cents);
        long dollars = abs / 100L;
        long rem = abs % 100L;
        return (negative ? "-$" : "$") + dollars + "." + (rem < 10 ? "0" : "") + rem;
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

    public boolean matchesQuery(String query) {
        if (query == null || query.trim().isEmpty()) {
            return true;
        }
        String needle = query.trim().toLowerCase();
        return sku.toLowerCase().contains(needle)
                || name.toLowerCase().contains(needle)
                || category.toLowerCase().contains(needle);
    }

    public String toCatalogLine() {
        return String.join("|",
                sku,
                name,
                category,
                Long.toString(unitPriceCents),
                Integer.toString(stockQty));
    }

    public static Product fromCatalogLine(String line) {
        if (line == null || line.trim().isEmpty()) {
            throw new IllegalArgumentException("Catalog line must not be blank");
        }
        String[] parts = line.split("\\|", -1);
        if (parts.length != 5) {
            throw new IllegalArgumentException("Expected 5 pipe fields in catalog line: " + line);
        }
        long priceCents;
        int stock;
        try {
            priceCents = Long.parseLong(parts[3].trim());
            stock = Integer.parseInt(parts[4].trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid numeric field in catalog line: " + line, ex);
        }
        return new Product(normalizeSku(parts[0]), parts[1], parts[2], priceCents, stock);
    }

    public String formatPrice() {
        return formatCents(unitPriceCents);
    }

    @Override
    public String toString() {
        return sku + " - " + name + " (" + formatPrice() + ") [" + stockQty + "]";
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Product)) {
            return false;
        }
        Product other = (Product) obj;
        return Objects.equals(sku, other.sku);
    }

    @Override
    public int hashCode() {
        return Objects.hash(sku);
    }
}
