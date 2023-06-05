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
        final Path effectiveCatalog = catalogPath;
        final Path effectiveReceipts = receiptsDir;
        SwingUtilities.invokeLater(() -> {
            PosFrame frame = new PosFrame(effectiveCatalog, effectiveReceipts);
            frame.setVisible(true);
        });
    }
}
