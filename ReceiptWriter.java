import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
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

    public static String formatReceipt(PosCart cart, long tenderedCents, String cashierName, LocalDateTime timestamp) {
        if (cart == null || cart.isEmpty()) {
            throw new IllegalArgumentException("Cannot format receipt for empty cart");
        }
        long changeCents = cart.calculateChangeCents(tenderedCents);
        String cashier = (cashierName == null || cashierName.trim().isEmpty()) ? "Cashier" : cashierName.trim();
        LocalDateTime ts = timestamp != null ? timestamp : LocalDateTime.now();
        String divider = "-".repeat(RECEIPT_WIDTH);
        String dblDivider = "=".repeat(RECEIPT_WIDTH);
        StringBuilder sb = new StringBuilder();
        sb.append("CORNER MART POS").append("\n");
        sb.append("Cashier: ").append(cashier).append("\n");
        sb.append("Date:    ").append(ts.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))).append("\n");
        sb.append(dblDivider).append("\n");
        for (CartItem item : cart.getItems()) {
            String title = item.getQuantity() + "x " + item.getProduct().getName();
            if (title.length() > 28) {
                title = title.substring(0, 25) + "...";
            }
            String linePrice = formatCents(item.lineSubtotalCents());
            sb.append(formatPair(title, linePrice)).append("\n");
        }
        sb.append(divider).append("\n");
        sb.append(formatPair("Subtotal", formatCents(cart.getSubtotalCents()))).append("\n");
        long discountCents = cart.getDiscountCents();
        if (discountCents > 0) {
            String label = "Discount (" + cart.getDiscountRule().getCode() + ")";
            sb.append(formatPair(label, "-" + formatCents(discountCents))).append("\n");
        }
        sb.append(formatPair("Tax (" + cart.getTaxRatePercent() + "%)", formatCents(cart.getTaxCents()))).append("\n");
        sb.append(dblDivider).append("\n");
        sb.append(formatPair("TOTAL", formatCents(cart.getGrandTotalCents()))).append("\n");
        sb.append(formatPair("Cash Tendered", formatCents(tenderedCents))).append("\n");
        sb.append(formatPair("Change Due", formatCents(changeCents))).append("\n");
        sb.append(divider).append("\n");
        sb.append("Thank you for shopping!").append("\n");
        return sb.toString();
    }

    private static String formatPair(String left, String right) {
        int spaces = Math.max(1, RECEIPT_WIDTH - left.length() - right.length());
        return left + " ".repeat(spaces) + right;
    }

    public static void writeReceiptToFile(Path outputFile, String receiptText) throws IOException {
        Path parent = outputFile.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(outputFile, receiptText, StandardCharsets.UTF_8);
    }

    public static String defaultReceiptFileName(LocalDateTime timestamp) {
        LocalDateTime ts = timestamp != null ? timestamp : LocalDateTime.now();
        return "receipt-" + ts.format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".txt";
    }
}
