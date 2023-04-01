import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class ReceiptWriter {
    private static final int RECEIPT_WIDTH = 42;

    private ReceiptWriter() {
    }

    public static String formatCents(long cents) {
        return Product.formatCents(cents);
    }

    public static List<Product> loadCatalog(Path catalogFile) throws IOException {
        List<Product> products = new ArrayList<>();
        if (!Files.exists(catalogFile)) {
            return products;
        }
        for (String raw : Files.readAllLines(catalogFile, StandardCharsets.UTF_8)) {
            String trimmed = raw.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }
            products.add(Product.fromCatalogLine(trimmed));
        }
        return products;
    }

    public static void saveCatalog(Path catalogFile, Collection<Product> products) throws IOException {
        Path parent = catalogFile.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        try (BufferedWriter writer = Files.newBufferedWriter(catalogFile, StandardCharsets.UTF_8)) {
            writer.write("# sku|name|category|unitPriceCents|stockQty");
            writer.newLine();
            for (Product product : products) {
                writer.write(product.toCatalogLine());
                writer.newLine();
            }
        }
    }
}
