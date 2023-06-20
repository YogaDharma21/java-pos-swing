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
}
