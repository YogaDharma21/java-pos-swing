import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

public class PosTest {
    private static int assertionsPassed = 0;

    public static void main(String[] args) throws Exception {
        testProductValidationAndStock();
        testCartItemValidation();
        testCartAddMergeAndTotals();
        testNegativeQuantityGuards();
        testStockCeilingGuard();
        testZeroQuantityRemovesLine();
        testBasicDiscountsAndRounding();
        testDiscountThresholds();
        testDiscountCapAndTaxOnDiscountedSubtotal();
        testTenderChangeAndCheckoutStockDeduction();
        testReceiptFormatting();
        testCatalogAndReceiptFileRoundTrip();
        testSeededCatalogFixture();
        testEmptyCheckoutAndInvalidPromoGuards();
        testCustomTaxRateAndValidation();
        testCatalogLineParsingErrors();
        System.out.println("PosTest: " + assertionsPassed + " assertions passed.");
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
        assertionsPassed++;
    }

    private static void assertEquals(Object expected, Object actual, String message) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(message + " (expected=" + expected + ", actual=" + actual + ")");
        }
        assertionsPassed++;
    }

    private static void assertThrows(Class<? extends Throwable> expectedType, Runnable action, String message) {
        try {
            action.run();
        } catch (Throwable ex) {
            if (expectedType.isInstance(ex)) {
                assertionsPassed++;
                return;
            }
            throw new AssertionError(message + " (wrong exception: " + ex.getClass().getName() + ")");
        }
        throw new AssertionError(message + " (expected exception " + expectedType.getSimpleName() + ")");
    }

    private static void deleteTree(Path dir) throws IOException {
        if (dir == null || !Files.exists(dir)) {
            return;
        }
        try (var stream = Files.walk(dir)) {
            List<Path> paths = stream.sorted(Comparator.reverseOrder()).toList();
            for (Path p : paths) {
                Files.deleteIfExists(p);
            }
        }
    }

    private static void testProductValidationAndStock() {
        Product coffee = new Product("sku-101", "Cold Brew", "Beverage", 450L, 10);
        assertEquals("SKU-101", coffee.getSku(), "SKU normalized uppercase");
        assertEquals("$4.50", coffee.formatPrice(), "Formatted price");
        coffee.deductStock(3);
        assertEquals(7, coffee.getStockQty(), "Stock deducted");
        coffee.restock(2);
        assertEquals(9, coffee.getStockQty(), "Stock restocked");
        assertThrows(IllegalArgumentException.class, () -> new Product("", "Name", "Cat", 100L, 1), "Blank SKU rejected");
        assertThrows(IllegalArgumentException.class, () -> new Product("SKU-1", "Name", "Cat", 0L, 1), "Zero price rejected");
        assertThrows(IllegalArgumentException.class, () -> new Product("SKU-1", "Name", "Cat", 100L, -1), "Negative stock rejected");
        assertThrows(IllegalStateException.class, () -> coffee.deductStock(20), "Over-deduction rejected");
    }

    private static void testCartItemValidation() {
        Product bread = new Product("SKU-103", "Sourdough", "Bakery", 600L, 5);
        CartItem item = new CartItem(bread, 2);
        assertEquals(1200L, item.lineSubtotalCents(), "Line subtotal math");
        assertEquals("$12.00", item.formatLineTotal(), "Formatted line total");
        assertThrows(IllegalArgumentException.class, () -> new CartItem(null, 1), "Null product rejected");
        assertThrows(IllegalArgumentException.class, () -> new CartItem(bread, 0), "Zero quantity rejected");
        assertThrows(IllegalArgumentException.class, () -> new CartItem(bread, -2), "Negative quantity rejected");
    }

    private static void testCartAddMergeAndTotals() {
        PosCart cart = new PosCart();
        Product coffee = new Product("SKU-101", "Cold Brew", "Beverage", 450L, 10);
        Product pastry = new Product("SKU-104", "Croissant", "Bakery", 375L, 10);
        cart.addItem(coffee, 2);
        cart.addItem(coffee, 1);
        cart.addItem(pastry, 2);
        assertEquals(2, cart.getLineCount(), "Merged distinct line count");
        assertEquals(5, cart.getItemCount(), "Total unit count");
        assertEquals(2100L, cart.getSubtotalCents(), "Subtotal 3*450 + 2*375 = 2100");
        assertEquals(168L, cart.getTaxCents(), "8% tax on 2100 = 168");
        assertEquals(2268L, cart.getGrandTotalCents(), "Grand total 2268");
    }

    private static void testNegativeQuantityGuards() {
        PosCart cart = new PosCart();
        Product tea = new Product("SKU-109", "Green Tea", "Pantry", 560L, 10);
        assertThrows(IllegalArgumentException.class, () -> cart.addItem(tea, -3), "Negative addItem quantity rejected");
        assertThrows(IllegalArgumentException.class, () -> cart.addItem(tea, 0), "Zero addItem quantity rejected");
        cart.addItem(tea, 2);
        assertThrows(IllegalArgumentException.class, () -> cart.updateQuantity("SKU-109", -1), "Negative updateQuantity rejected");
        assertThrows(IllegalArgumentException.class, () -> cart.lookupItem("SKU-109").setQuantity(-4), "Negative CartItem.setQuantity rejected");
        assertEquals(2, cart.lookupItem("SKU-109").getQuantity(), "Quantity unchanged after rejected negative edits");
    }

    private static void testStockCeilingGuard() {
        PosCart cart = new PosCart();
        Product mug = new Product("SKU-113", "Pour Over Mug", "Merchandise", 1800L, 3);
        cart.addItem(mug, 2);
        assertThrows(IllegalStateException.class, () -> cart.addItem(mug, 2), "Merged add exceeding stock rejected");
        assertThrows(IllegalStateException.class, () -> cart.updateQuantity("SKU-113", 4), "Update exceeding stock rejected");
    }

    private static void testZeroQuantityRemovesLine() {
        PosCart cart = new PosCart();
        Product water = new Product("SKU-107", "Mineral Water", "Beverage", 220L, 20);
        cart.addItem(water, 3);
        cart.updateQuantity("SKU-107", 0);
        assertTrue(cart.isEmpty(), "Zero quantity update removes item from cart");
    }

    private static void testBasicDiscountsAndRounding() {
        PosCart cart = new PosCart();
        Product snack = new Product("SKU-105", "Almonds", "Snacks", 750L, 10);
        cart.addItem(snack, 1);
        cart.applyDiscountCode("NONE");
        assertEquals(0L, cart.getDiscountCents(), "NONE discount is 0");
        cart.applyDiscountCode("MEMBER5");
        assertEquals(38L, cart.getDiscountCents(), "5% of 750 = 37.5 -> rounded half-up to 38");
    }

    private static void testDiscountThresholds() {
        PosCart cart = new PosCart();
        Product item = new Product("SKU-199", "Gift Box", "Merchandise", 1000L, 10);
        cart.addItem(item, 1);
        cart.applyDiscountCode("BULK10");
        assertEquals(0L, cart.getDiscountCents(), "BULK10 does not apply under $20.00");
        cart.addItem(item, 1);
        assertEquals(200L, cart.getDiscountCents(), "BULK10 applies 10% at $20.00");
        cart.applyDiscountCode("WELCOME5");
        assertEquals(0L, cart.getDiscountCents(), "WELCOME5 does not apply under $25.00");
        cart.addItem(item, 1);
        assertEquals(500L, cart.getDiscountCents(), "WELCOME5 applies $5.00 off at $30.00");
    }

    private static void testDiscountCapAndTaxOnDiscountedSubtotal() {
        DiscountRule bigFixed = new DiscountRule("BIG", 0, 5000L, 0L);
        assertEquals(1200L, bigFixed.calculateDiscountCents(1200L), "Discount capped at subtotal");
        PosCart cart = new PosCart(8);
        Product bag = new Product("SKU-112", "Tote Bag", "Merchandise", 2000L, 5);
        cart.addItem(bag, 1);
        cart.setDiscountRule(DiscountRule.BULK_10);
        assertEquals(1800L, cart.getTaxableSubtotalCents(), "Taxable subtotal after 10% off 2000");
        assertEquals(144L, cart.getTaxCents(), "8% tax on discounted 1800 = 144");
        assertEquals(1944L, cart.getGrandTotalCents(), "Grand total after discount and tax");
    }

    private static void testTenderChangeAndCheckoutStockDeduction() {
        PosCart cart = new PosCart(8);
        Product coffee = new Product("SKU-101", "Cold Brew", "Beverage", 500L, 6);
        cart.addItem(coffee, 2);
        assertEquals(1080L, cart.getGrandTotalCents(), "Total with 8% tax");
        assertThrows(IllegalArgumentException.class, () -> cart.calculateChangeCents(1000L), "Underpayment rejected");
        long change = cart.checkout(1500L);
        assertEquals(420L, change, "Change computed accurately");
        assertEquals(4, coffee.getStockQty(), "Product stock deducted after checkout");
    }

    private static void testReceiptFormatting() {
        PosCart cart = new PosCart(8);
        Product loaf = new Product("SKU-103", "Artisanal Country Sourdough Bread Loaf", "Bakery", 1000L, 5);
        cart.addItem(loaf, 2);
        cart.applyDiscountCode("BULK10");
        LocalDateTime ts = LocalDateTime.of(2023, 6, 15, 14, 30, 0);
        String receipt = ReceiptWriter.formatReceipt(cart, 2500L, "Rina", ts);
        assertTrue(receipt.contains("CORNER MART POS"), "Receipt header present");
        assertTrue(receipt.contains("Cashier: Rina"), "Cashier name present");
        assertTrue(receipt.contains("2x Artisanal Country"), "Truncated line item present");
        assertTrue(receipt.contains("Discount (BULK10)"), "Discount line present");
        assertTrue(receipt.contains("-$2.00"), "Discount value present");
        assertTrue(receipt.contains("Tax (8%)"), "Tax line present");
        assertTrue(receipt.contains("TOTAL"), "Total line present");
        assertTrue(receipt.contains("$19.44"), "Grand total present");
        assertTrue(receipt.contains("$25.00"), "Tendered cash present");
        assertTrue(receipt.contains("$5.56"), "Change due present");
    }

    private static void testCatalogAndReceiptFileRoundTrip() throws IOException {
        Path tmpDir = Files.createTempDirectory("java-pos-test-");
        try {
            Path catFile = tmpDir.resolve("catalog.txt");
            Product p1 = new Product("SKU-201", "Espresso", "Beverage", 350L, 12);
            Product p2 = new Product("SKU-202", "Bagel", "Bakery", 280L, 8);
            ReceiptWriter.saveCatalog(catFile, List.of(p1, p2));
            List<Product> loaded = ReceiptWriter.loadCatalog(catFile);
            assertEquals(2, loaded.size(), "Loaded catalog size");
            assertEquals("SKU-201", loaded.get(0).getSku(), "First SKU preserved");
            assertEquals(8, loaded.get(1).getStockQty(), "Stock qty preserved");

            PosCart cart = new PosCart(8);
            cart.addItem(loaded.get(0), 2);
            LocalDateTime ts = LocalDateTime.of(2023, 7, 1, 9, 15, 0);
            String receipt = ReceiptWriter.formatReceipt(cart, 1000L, "Budi", ts);
            Path recFile = tmpDir.resolve("receipts").resolve(ReceiptWriter.defaultReceiptFileName(ts));
            ReceiptWriter.writeReceiptToFile(recFile, receipt);
            String readBack = Files.readString(recFile, StandardCharsets.UTF_8);
            assertEquals(receipt, readBack, "Receipt file round-trip matches");
        } finally {
            deleteTree(tmpDir);
        }
    }

    private static void testSeededCatalogFixture() throws IOException {
        Path fixture = Paths.get("data", "catalog.txt");
        if (!Files.exists(fixture)) {
            return;
        }
        List<Product> catalog = ReceiptWriter.loadCatalog(fixture);
        assertTrue(catalog.size() >= 12, "Seeded data/catalog.txt loads at least 12 items");
    }

    private static void testEmptyCheckoutAndInvalidPromoGuards() {
        PosCart empty = new PosCart();
        assertThrows(IllegalStateException.class, () -> empty.checkout(1000L), "Empty cart checkout rejected");
        assertThrows(IllegalStateException.class, () -> empty.calculateChangeCents(1000L), "Empty cart change math rejected");
        assertThrows(IllegalArgumentException.class, () -> empty.applyDiscountCode("BADCODE"), "Invalid promo code rejected");
        assertThrows(IllegalArgumentException.class, () -> empty.setDiscountRule(null), "Null DiscountRule rejected");
    }

    private static void testCustomTaxRateAndValidation() {
        PosCart cart = new PosCart();
        Product item = new Product("SKU-103", "Sourdough", "Bakery", 1000L, 5);
        cart.addItem(item, 1);
        cart.setTaxRatePercent(10);
        assertEquals(100L, cart.getTaxCents(), "Updated 10% tax applied");
        assertEquals(1100L, cart.getGrandTotalCents(), "Grand total reflects updated tax");
        assertThrows(IllegalArgumentException.class, () -> cart.setTaxRatePercent(-1), "Negative tax rate rejected");
        assertThrows(IllegalArgumentException.class, () -> cart.setTaxRatePercent(35), "Excessive tax rate rejected");
    }

    private static void testCatalogLineParsingErrors() {
        assertThrows(IllegalArgumentException.class, () -> Product.fromCatalogLine("SKU-1|OnlyTwo"), "Malformed field count rejected");
        assertThrows(IllegalArgumentException.class, () -> Product.fromCatalogLine("SKU-1|Coffee|Bev|abc|5"), "Non-numeric price rejected");
        assertThrows(IllegalArgumentException.class, () -> Product.fromCatalogLine("SKU-1|Coffee|Bev|450|-2"), "Negative stock line rejected");
    }
}
