public class CartItem {
    private final Product product;
    private int quantity;

    public CartItem(Product product, int quantity) {
        if (product == null) {
            throw new IllegalArgumentException("Product must not be null");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero");
        }
        this.product = product;
        this.quantity = quantity;
    }

    public Product getProduct() {
        return product;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero");
        }
        this.quantity = quantity;
    }

    public void addQuantity(int delta) {
        if (delta <= 0) {
            throw new IllegalArgumentException("Quantity increment must be positive");
        }
        this.quantity += delta;
    }

    public long lineSubtotalCents() {
        return product.getUnitPriceCents() * quantity;
    }

    public String formatLineTotal() {
        return Product.formatCents(lineSubtotalCents());
    }
}
