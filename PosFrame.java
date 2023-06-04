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

public final class PosFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    private final transient Path catalogPath;
    private final transient Path receiptsDir;
    private final transient PosCart cart;
    private final transient List<Product> allProducts = new ArrayList<>();
    private final transient List<Product> filteredProducts = new ArrayList<>();
    private final DefaultListModel<String> catalogModel = new DefaultListModel<>();
    private final JList<String> catalogList = new JList<>(catalogModel);
    private final JTextField searchField = new JTextField();
    private final JSpinner qtySpinner = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
    private final JButton addButton = new JButton("Add to Cart");
    private final DefaultTableModel cartTableModel;
    private final JTable cartTable;
    private final JComboBox<String> promoCombo = new JComboBox<>();
    private final JLabel subtotalLabel = new JLabel("$0.00");
    private final JLabel discountLabel = new JLabel("$0.00");
    private final JLabel taxLabel = new JLabel("$0.00");
    private final JLabel totalLabel = new JLabel("$0.00");
    private final JTextField cashierField = new JTextField("Cashier", 10);
    private final JTextField tenderedField = new JTextField("20.00", 8);
    private final JButton checkoutButton = new JButton("Checkout");
    private final JTextArea receiptArea = new JTextArea(14, 42);
    private final JButton saveReceiptButton = new JButton("Save Receipt");
    private String lastReceiptText = "";
    private boolean syncingTable = false;
    private final JLabel statusLabel = new JLabel("Ready");

    public PosFrame(Path catalogPath, Path receiptsDir) {
        super("Corner Mart POS");
        this.catalogPath = catalogPath;
        this.receiptsDir = receiptsDir;
        this.cart = new PosCart();
        String[] cols = {"SKU", "Item", "Unit Price", "Qty", "Line Total"};
        this.cartTableModel = new DefaultTableModel(cols, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 3;
            }
        };
        this.cartTable = new JTable(cartTableModel);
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
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(18, 19, 22));
        header.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        JLabel title = new JLabel("CORNER MART POS CASHIER");
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        title.setForeground(new Color(244, 244, 242));
        header.add(title, BorderLayout.WEST);
        add(header, BorderLayout.NORTH);
        JPanel leftPanel = new JPanel(new BorderLayout(6, 6));
        leftPanel.setBorder(BorderFactory.createTitledBorder("Catalog"));
        leftPanel.setPreferredSize(new Dimension(320, 0));
        JPanel searchRow = new JPanel(new BorderLayout(4, 4));
        searchRow.add(new JLabel("Search:"), BorderLayout.WEST);
        searchRow.add(searchField, BorderLayout.CENTER);
        leftPanel.add(searchRow, BorderLayout.NORTH);
        catalogList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        leftPanel.add(new JScrollPane(catalogList), BorderLayout.CENTER);
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { refreshCatalogList(); }
            @Override public void removeUpdate(DocumentEvent e) { refreshCatalogList(); }
            @Override public void changedUpdate(DocumentEvent e) { refreshCatalogList(); }
        });
        JPanel addRow = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        addRow.add(new JLabel("Qty:"));
        addRow.add(qtySpinner);
        addRow.add(addButton);
        addButton.addActionListener(e -> handleAddSelected());
        leftPanel.add(addRow, BorderLayout.SOUTH);
        add(leftPanel, BorderLayout.WEST);
        refreshCatalogList();
        JPanel centerPanel = new JPanel(new BorderLayout(6, 6));
        centerPanel.setBorder(BorderFactory.createTitledBorder("Active Cart"));
        cartTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        cartTable.setRowHeight(24);
        DefaultTableCellRenderer rightAlign = new DefaultTableCellRenderer();
        rightAlign.setHorizontalAlignment(SwingConstants.RIGHT);
        cartTable.getColumnModel().getColumn(2).setCellRenderer(rightAlign);
        cartTable.getColumnModel().getColumn(3).setCellRenderer(rightAlign);
        cartTable.getColumnModel().getColumn(4).setCellRenderer(rightAlign);
        cartTableModel.addTableModelListener(e -> {
            if (syncingTable) { return; }
            int row = e.getFirstRow();
            int col = e.getColumn();
            if (row >= 0 && col == 3) {
                handleInlineQtyEdit(row);
            }
        });
        centerPanel.add(new JScrollPane(cartTable), BorderLayout.CENTER);
        JPanel cartActions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton plusBtn = new JButton("+1");
        JButton minusBtn = new JButton("-1");
        JButton removeBtn = new JButton("Remove");
        plusBtn.addActionListener(e -> adjustSelectedRow(1));
        minusBtn.addActionListener(e -> adjustSelectedRow(-1));
        removeBtn.addActionListener(e -> removeSelectedRow());
        cartActions.add(plusBtn);
        cartActions.add(minusBtn);
        cartActions.add(removeBtn);
        JButton clearBtn = new JButton("Clear Cart");
        clearBtn.addActionListener(e -> handleClearCart());
        cartActions.add(clearBtn);
        centerPanel.add(cartActions, BorderLayout.SOUTH);
        add(centerPanel, BorderLayout.CENTER);
        JPanel rightPanel = new JPanel(new BorderLayout(8, 8));
        rightPanel.setPreferredSize(new Dimension(380, 0));
        JPanel controlsTop = new JPanel(new BorderLayout(6, 6));
        for (DiscountRule rule : DiscountRule.availableRules()) {
            promoCombo.addItem(rule.getCode());
        }
        promoCombo.addActionListener(e -> {
            Object selected = promoCombo.getSelectedItem();
            if (selected != null) {
                cart.applyDiscountCode(selected.toString());
                refreshTotals();
            }
        });
        JPanel promoRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        promoRow.add(new JLabel("Promo:"));
        promoRow.add(promoCombo);
        controlsTop.add(promoRow, BorderLayout.NORTH);
        JPanel summaryGrid = new JPanel(new GridLayout(4, 2, 6, 4));
        summaryGrid.setBorder(BorderFactory.createTitledBorder("Totals"));
        summaryGrid.add(new JLabel("Subtotal:"));
        summaryGrid.add(subtotalLabel);
        summaryGrid.add(new JLabel("Discount:"));
        summaryGrid.add(discountLabel);
        summaryGrid.add(new JLabel("Tax:"));
        summaryGrid.add(taxLabel);
        summaryGrid.add(new JLabel("Grand Total:"));
        summaryGrid.add(totalLabel);
        controlsTop.add(summaryGrid, BorderLayout.CENTER);
        JPanel payGrid = new JPanel(new FlowLayout(FlowLayout.LEFT));
        payGrid.add(new JLabel("Cashier:"));
        payGrid.add(cashierField);
        payGrid.add(new JLabel("Cash ($):"));
        payGrid.add(tenderedField);
        checkoutButton.addActionListener(e -> handleCheckout());
        payGrid.add(checkoutButton);
        controlsTop.add(payGrid, BorderLayout.SOUTH);
        rightPanel.add(controlsTop, BorderLayout.NORTH);
        receiptArea.setEditable(false);
        receiptArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        rightPanel.add(new JScrollPane(receiptArea), BorderLayout.CENTER);
        JPanel receiptActions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        saveReceiptButton.setEnabled(false);
        saveReceiptButton.addActionListener(e -> handleSaveReceipt());
        receiptActions.add(saveReceiptButton);
        rightPanel.add(receiptActions, BorderLayout.SOUTH);
        add(rightPanel, BorderLayout.EAST);
        JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.setBorder(BorderFactory.createEmptyBorder(4, 10, 6, 10));
        statusBar.add(statusLabel, BorderLayout.WEST);
        add(statusBar, BorderLayout.SOUTH);
    }

    private void refreshCatalogList() {
        String query = searchField.getText();
        filteredProducts.clear();
        catalogModel.clear();
        for (Product product : allProducts) {
            if (product.matchesQuery(query)) {
                filteredProducts.add(product);
                catalogModel.addElement(product.toString());
            }
        }
    }

    private void handleAddSelected() {
        int idx = catalogList.getSelectedIndex();
        if (idx < 0 || idx >= filteredProducts.size()) {
            JOptionPane.showMessageDialog(this, "Select a product first.", "No Selection", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Product product = filteredProducts.get(idx);
        int qty = ((Number) qtySpinner.getValue()).intValue();
        try {
            cart.addItem(product, qty);
            syncCartView();
            setStatus("Added " + qty + "x " + product.getName());
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Cart Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void syncCartView() {
        syncingTable = true;
        try {
            cartTableModel.setRowCount(0);
            for (CartItem item : cart.getItems()) {
                cartTableModel.addRow(new Object[]{
                        item.getProduct().getSku(),
                        item.getProduct().getName(),
                        item.getProduct().formatPrice(),
                        item.getQuantity(),
                        item.formatLineTotal()
                });
            }
        } finally {
            syncingTable = false;
        }
        refreshTotals();
    }

    private void adjustSelectedRow(int delta) {
        int row = cartTable.getSelectedRow();
        if (row < 0) {
            return;
        }
        String sku = cartTableModel.getValueAt(row, 0).toString();
        CartItem item = cart.lookupItem(sku);
        if (item == null) {
            return;
        }
        try {
            cart.updateQuantity(sku, item.getQuantity() + delta);
            syncCartView();
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Quantity Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void removeSelectedRow() {
        int row = cartTable.getSelectedRow();
        if (row < 0) {
            return;
        }
        String sku = cartTableModel.getValueAt(row, 0).toString();
        cart.removeItem(sku);
        syncCartView();
    }

    private void handleInlineQtyEdit(int row) {
        String sku = cartTableModel.getValueAt(row, 0).toString();
        Object raw = cartTableModel.getValueAt(row, 3);
        try {
            int qty = Integer.parseInt(raw.toString().trim());
            cart.updateQuantity(sku, qty);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, "Invalid quantity: " + ex.getMessage(), "Quantity Error", JOptionPane.ERROR_MESSAGE);
        }
        syncCartView();
    }

    private void handleClearCart() {
        if (cart.isEmpty()) {
            setStatus("Cart is already empty.");
            return;
        }
        cart.clear();
        if (promoCombo.getItemCount() > 0) {
            promoCombo.setSelectedIndex(0);
        }
        syncCartView();
        setStatus("Cart cleared.");
    }

    private void refreshTotals() {
        subtotalLabel.setText(ReceiptWriter.formatCents(cart.getSubtotalCents()));
        discountLabel.setText("-" + ReceiptWriter.formatCents(cart.getDiscountCents()));
        taxLabel.setText(ReceiptWriter.formatCents(cart.getTaxCents()));
        totalLabel.setText(ReceiptWriter.formatCents(cart.getGrandTotalCents()));
    }

    private void handleCheckout() {
        if (cart.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Add items before checkout.", "Empty Cart", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        long tenderedCents;
        try {
            double dollars = Double.parseDouble(tenderedField.getText().trim());
            tenderedCents = Math.round(dollars * 100.0);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Enter a valid cash amount (e.g. 25.00).", "Input Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        try {
            LocalDateTime now = LocalDateTime.now();
            String receipt = ReceiptWriter.formatReceipt(cart, tenderedCents, cashierField.getText(), now);
            cart.checkout(tenderedCents);
            receiptArea.setText(receipt);
            lastReceiptText = receipt;
            saveReceiptButton.setEnabled(true);
            try {
                ReceiptWriter.saveCatalog(catalogPath, allProducts);
            } catch (IOException ioEx) {
                JOptionPane.showMessageDialog(this, "Could not save catalog stock: " + ioEx.getMessage(), "Save Warning", JOptionPane.WARNING_MESSAGE);
            }
            cart.clear();
            syncCartView();
            refreshCatalogList();
            setStatus("Checkout completed.");
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Checkout Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleSaveReceipt() {
        if (lastReceiptText.isEmpty()) {
            return;
        }
        Path outFile = receiptsDir.resolve(ReceiptWriter.defaultReceiptFileName(LocalDateTime.now()));
        try {
            ReceiptWriter.writeReceiptToFile(outFile, lastReceiptText);
            setStatus("Saved receipt to " + outFile.getFileName());
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Failed to save receipt: " + ex.getMessage(), "IO Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void setStatus(String message) {
        statusLabel.setText(message + " | Items in cart: " + cart.getItemCount());
    }
}
