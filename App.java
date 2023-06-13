import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import javax.swing.SwingUtilities;

public class App {
    public static void main(String[] args) {
        Path catalogPath = Paths.get("data", "catalog.txt");
        Path receiptsDir = Paths.get("receipts");
        boolean verifyOnly = false;
        for (int i = 0; i < args.length; i++) {
            if ("--catalog".equals(args[i]) && i + 1 < args.length) {
                catalogPath = Paths.get(args[++i]);
            } else if ("--verify-catalog".equals(args[i])) {
                verifyOnly = true;
            }
        }
        if (verifyOnly) {
            try {
                if (!Files.exists(catalogPath)) {
                    System.out.println("Catalog file not found: " + catalogPath);
                    return;
                }
                List<Product> products = ReceiptWriter.loadCatalog(catalogPath);
                System.out.println("Catalog verified: " + products.size() + " products loaded from " + catalogPath);
            } catch (IOException ex) {
                System.err.println("Catalog verification failed: " + ex.getMessage());
                System.exit(1);
            }
            return;
        }
        final Path effectiveCatalog = catalogPath;
        final Path effectiveReceipts = receiptsDir;
        SwingUtilities.invokeLater(() -> {
            PosFrame frame = new PosFrame(effectiveCatalog, effectiveReceipts);
            frame.setVisible(true);
        });
    }
}
