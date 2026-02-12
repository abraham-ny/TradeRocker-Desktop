package com.vitalsoft.traderocker;
import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.text.NumberFormat;
import java.util.*;
import java.util.List;

public class TokenListPanel extends JPanel {
    private MainPanel mainPanel;
    private JTable tokenTable;
    private TokenTableModel tableModel;
    private JTextField searchField;
    private JLabel statusLabel;
    private List<CryptoData> allTokens;
    
    public TokenListPanel(MainPanel mainPanel) {
        this.mainPanel = mainPanel;
        this.allTokens = new ArrayList<>();
        
        setLayout(new BorderLayout());
        setupUI();
    }
    
    private void setupUI() {
        // Search panel
        JPanel searchPanel = new JPanel(new BorderLayout(5, 5));
        searchPanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 5, 0));
        
        JLabel searchLabel = new JLabel("Search:");
        searchField = new JTextField();
        searchField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                filterTokens(searchField.getText());
            }
        });
        
        searchPanel.add(searchLabel, BorderLayout.WEST);
        searchPanel.add(searchField, BorderLayout.CENTER);
        
        // Token table
        tableModel = new TokenTableModel();
        tokenTable = new JTable(tableModel);
        tokenTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tokenTable.setRowHeight(30);
        tokenTable.getTableHeader().setReorderingAllowed(false);
        
        // Set column widths
        tokenTable.getColumnModel().getColumn(0).setPreferredWidth(60);  // Symbol
        tokenTable.getColumnModel().getColumn(1).setPreferredWidth(100); // Price
        tokenTable.getColumnModel().getColumn(2).setPreferredWidth(80);  // Change
        
        // Custom renderer for colored percentage
        tokenTable.getColumnModel().getColumn(2).setCellRenderer(new PercentageRenderer());
        tokenTable.getColumnModel().getColumn(1).setCellRenderer(new PriceRenderer());
        
        tokenTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int selectedRow = tokenTable.getSelectedRow();
                if (selectedRow >= 0) {
                    int modelRow = tokenTable.convertRowIndexToModel(selectedRow);
                    CryptoData crypto = tableModel.getCryptoAt(modelRow);
                    mainPanel.selectCrypto(crypto);
                }
            }
        });
        
        JScrollPane scrollPane = new JScrollPane(tokenTable);
        
        // Status label
        statusLabel = new JLabel(" ");
        statusLabel.setHorizontalAlignment(SwingConstants.CENTER);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(5, 0, 0, 0));
        
        // Add components
        add(searchPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);
    }
    
    public void updateTokenList(List<CryptoData> tokens) {
        this.allTokens = new ArrayList<>(tokens);
        tableModel.setTokens(tokens);
        statusLabel.setText(tokens.size() + " tokens");
        
        if (!tokens.isEmpty() && tokenTable.getSelectedRow() < 0) {
            tokenTable.setRowSelectionInterval(0, 0);
        }
    }
    
    public void filterTokens(String filter) {
        if (filter == null || filter.trim().isEmpty()) {
            tableModel.setTokens(allTokens);
            statusLabel.setText(allTokens.size() + " tokens");
            return;
        }
        
        String lowerFilter = filter.toLowerCase();
        List<CryptoData> filtered = new ArrayList<>();
        
        for (CryptoData crypto : allTokens) {
            if (crypto.getSymbol().toLowerCase().contains(lowerFilter) ||
                crypto.getName().toLowerCase().contains(lowerFilter)) {
                filtered.add(crypto);
            }
        }
        
        tableModel.setTokens(filtered);
        statusLabel.setText(filtered.size() + " of " + allTokens.size() + " tokens");
    }
    
    public void showLoadingMessage(String message) {
        statusLabel.setText(message);
        tableModel.clear();
    }
    
    public void showErrorMessage(String message) {
        statusLabel.setText("Error");
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }
    
    public List<CryptoData> getAllTokens() {
        return allTokens;
    }
    
    // Table Model
    private static class TokenTableModel extends AbstractTableModel {
        private final String[] columnNames = {"Symbol", "Price", "24h %"};
        private List<CryptoData> tokens;
        
        public TokenTableModel() {
            this.tokens = new ArrayList<>();
        }
        
        public void setTokens(List<CryptoData> tokens) {
            this.tokens = new ArrayList<>(tokens);
            fireTableDataChanged();
        }
        
        public void clear() {
            this.tokens.clear();
            fireTableDataChanged();
        }
        
        public CryptoData getCryptoAt(int row) {
            return tokens.get(row);
        }
        
        @Override
        public int getRowCount() {
            return tokens.size();
        }
        
        @Override
        public int getColumnCount() {
            return columnNames.length;
        }
        
        @Override
        public String getColumnName(int column) {
            return columnNames[column];
        }
        
        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            CryptoData crypto = tokens.get(rowIndex);
            switch (columnIndex) {
                case 0: return crypto.getSymbol();
                case 1: return crypto.getCurrentPrice();
                case 2: return crypto.getPriceChangePercentage24h();
                default: return null;
            }
        }
        
        @Override
        public Class<?> getColumnClass(int columnIndex) {
            switch (columnIndex) {
                case 0: return String.class;
                case 1: return Double.class;
                case 2: return Double.class;
                default: return Object.class;
            }
        }
    }
    
    // Custom renderer for percentage with colors
    private static class PercentageRenderer extends DefaultTableCellRenderer {
        private NumberFormat percentFormat;
        
        public PercentageRenderer() {
            percentFormat = NumberFormat.getInstance();
            percentFormat.setMinimumFractionDigits(2);
            percentFormat.setMaximumFractionDigits(2);
            setHorizontalAlignment(SwingConstants.RIGHT);
        }
        
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            
            if (value instanceof Double) {
                double percent = (Double) value;
                setText(percentFormat.format(percent) + "%");
                
                if (!isSelected) {
                    if (percent >= 0) {
                        setForeground(new Color(0, 150, 0));
                    } else {
                        setForeground(new Color(200, 0, 0));
                    }
                }
            }
            
            return this;
        }
    }
    
    // Custom renderer for price
    private static class PriceRenderer extends DefaultTableCellRenderer {
        private NumberFormat priceFormat;
        
        public PriceRenderer() {
            priceFormat = NumberFormat.getCurrencyInstance(Locale.US);
            setHorizontalAlignment(SwingConstants.RIGHT);
        }
        
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            
            if (value instanceof Double) {
                double price = (Double) value;
                if (price < 0.01) {
                    priceFormat.setMinimumFractionDigits(6);
                    priceFormat.setMaximumFractionDigits(6);
                } else if (price < 1) {
                    priceFormat.setMinimumFractionDigits(4);
                    priceFormat.setMaximumFractionDigits(4);
                } else {
                    priceFormat.setMinimumFractionDigits(2);
                    priceFormat.setMaximumFractionDigits(2);
                }
                setText(priceFormat.format(price));
            }
            
            return this;
        }
    }
}
