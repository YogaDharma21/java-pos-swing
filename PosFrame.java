import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

public class PosFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    private final transient Path catalogPath;
    private final transient Path receiptsDir;
    private final transient PosCart cart;
    private final transient List<Product> allProducts = new ArrayList<>();
    private final transient List<Product> filteredProducts = new ArrayList<>();

    public PosFrame(Path catalogPath, Path receiptsDir) {
        super("Corner Mart POS");
        this.catalogPath = catalogPath;
        this.receiptsDir = receiptsDir;
        this.cart = new PosCart();
        loadCatalogFromDisk();
        initComponents();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setPreferredSize(new Dimension(1120, 680));
        pack();
        setLocationRelativeTo(null);
    }

    private void loadCatalogFromDisk() {
        allProducts.clear();
        try {
            allProducts.addAll(ReceiptWriter.loadCatalog(catalogPath));
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Failed to load catalog: " + ex.getMessage(), "Catalog Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void initComponents() {
        setLayout(new BorderLayout(10, 10));
    }

    private void setStatus(String message) {
        setTitle("Corner Mart POS - " + message);
    }
}
