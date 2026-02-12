package com.vitalsoft.traderocker;
import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.text.NumberFormat;
import java.util.*;
import java.util.List;

public class PositionsDialog extends JDialog {
    private Account account;
    private AccountManager accountManager;
    private CryptoAPI cryptoAPI;
    private JTable positionsTable;
    private PositionTableModel tableModel;
    
    private NumberFormat currencyFormat;
    private NumberFormat percentFormat;
    
    public PositionsDialog(JFrame parent, Account account, AccountManager accountManager, CryptoAPI cryptoAPI) {
        super(parent, "Open Positions - " + account.getName(), true);
        
        this.account = account;
        this.accountManager = accountManager;
        this.cryptoAPI = cryptoAPI;
        this.currencyFormat = NumberFormat.getCurrencyInstance(Locale.US);
        this.percentFormat = NumberFormat.getInstance();
        percentFormat.setMinimumFractionDigits(2);
        percentFormat.setMaximumFractionDigits(2);
        
        setSize(800, 400);
        setLocationRelativeTo(parent);
        setupUI();
        loadPositions();
    }
    
    private void setupUI() {
        setLayout(new BorderLayout(10, 10));
        
        // Title
        JLabel titleLabel = new JLabel("Open Positions", SwingConstants.CENTER);
        titleLabel.setFont(new Font(titleLabel.getFont().getName(), Font.BOLD, 18));
        titleLabel.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0));
        add(titleLabel, BorderLayout.NORTH);
        
        // Table
        tableModel = new PositionTableModel();
        positionsTable = new JTable(tableModel);
        positionsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        positionsTable.setRowHeight(30);
        positionsTable.getTableHeader().setReorderingAllowed(false);
        
        // Set column widths
        positionsTable.getColumnModel().getColumn(0).setPreferredWidth(80);  // Symbol
        positionsTable.getColumnModel().getColumn(1).setPreferredWidth(100); // Quantity
        positionsTable.getColumnModel().getColumn(2).setPreferredWidth(100); // Entry Price
        positionsTable.getColumnModel().getColumn(3).setPreferredWidth(100); // Current Price
        positionsTable.getColumnModel().getColumn(4).setPreferredWidth(100); // Value
        positionsTable.getColumnModel().getColumn(5).setPreferredWidth(120); // P&L
        positionsTable.getColumnModel().getColumn(6).setPreferredWidth(100); // P&L %
        
        // Custom renderers
        positionsTable.getColumnModel().getColumn(2).setCellRenderer(new CurrencyRenderer());
        positionsTable.getColumnModel().getColumn(3).setCellRenderer(new CurrencyRenderer());
        positionsTable.getColumnModel().getColumn(4).setCellRenderer(new CurrencyRenderer());
        positionsTable.getColumnModel().getColumn(5).setCellRenderer(new PnLRenderer());
        positionsTable.getColumnModel().getColumn(6).setCellRenderer(new PercentRenderer());
        
        JScrollPane scrollPane = new JScrollPane(positionsTable);
        add(scrollPane, BorderLayout.CENTER);
        
        // Buttons
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        
        JButton refreshButton = new JButton("Refresh Prices");
        refreshButton.addActionListener(e -> refreshPrices());
        
        JButton closeButton = new JButton("Close Position");
        closeButton.addActionListener(e -> closePosition());
        
        JButton doneButton = new JButton("Done");
        doneButton.addActionListener(e -> dispose());
        
        buttonPanel.add(refreshButton);
        buttonPanel.add(closeButton);
        buttonPanel.add(doneButton);
        
        add(buttonPanel, BorderLayout.SOUTH);
    }
    
    private void loadPositions() {
        List<Position> positions = account.getPositions();
        tableModel.setPositions(positions);
    }
    
    private void refreshPrices() {
        JProgressBar progressBar = new JProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setString("Updating prices...");
        progressBar.setStringPainted(true);
        
        JDialog progressDialog = new JDialog(this, "Refreshing", true);
        progressDialog.add(progressBar);
        progressDialog.setSize(300, 80);
        progressDialog.setLocationRelativeTo(this);
        
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                // Update each position with current price
                for (Position position : account.getPositions()) {
                    try {
                        // Convert symbol to coin ID (simplified - in real app would need proper mapping)
                        String coinId = position.getSymbol().toLowerCase();
                        if (coinId.equals("btc")) coinId = "bitcoin";
                        else if (coinId.equals("eth")) coinId = "ethereum";
                        else if (coinId.equals("bnb")) coinId = "binancecoin";
                        
                        double currentPrice = cryptoAPI.fetchCurrentPrice(coinId);
                        position.setCurrentPrice(currentPrice);
                    } catch (Exception e) {
                        // Skip if price fetch fails
                        System.err.println("Failed to fetch price for " + position.getSymbol());
                    }
                }
                
                account.addPnLSnapshot();
                accountManager.saveAccount(account);
                return null;
            }
            
            @Override
            protected void done() {
                progressDialog.dispose();
                loadPositions();
                JOptionPane.showMessageDialog(
                    PositionsDialog.this,
                    "Prices updated successfully",
                    "Success",
                    JOptionPane.INFORMATION_MESSAGE
                );
            }
        };
        
        worker.execute();
        progressDialog.setVisible(true);
    }
    
    private void closePosition() {
        int selectedRow = positionsTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select a position to close");
            return;
        }
        
        Position position = tableModel.getPositionAt(selectedRow);
        
        int confirm = JOptionPane.showConfirmDialog(this,
            String.format("Close position: %s (%.6f @ %s)?",
                position.getSymbol(),
                position.getQuantity(),
                currencyFormat.format(position.getCurrentPrice())),
            "Confirm Close",
            JOptionPane.YES_NO_OPTION);
        
        if (confirm == JOptionPane.YES_OPTION) {
            boolean success = account.closePosition(position, position.getCurrentPrice());
            if (success) {
                accountManager.saveAccount(account);
                loadPositions();
                
                double pnl = position.getPnL();
                String message = String.format(
                    "Position closed!\nP&L: %s (%.2f%%)",
                    (pnl >= 0 ? "+" : "") + currencyFormat.format(pnl),
                    position.getPnLPercentage()
                );
                JOptionPane.showMessageDialog(this, message, "Success", 
                    JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this, "Failed to close position", 
                    "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    // Table Model
    private class PositionTableModel extends AbstractTableModel {
        private final String[] columnNames = {
            "Symbol", "Quantity", "Entry Price", "Current Price", "Value", "P&L", "P&L %"
        };
        private List<Position> positions;
        
        public PositionTableModel() {
            this.positions = new ArrayList<>();
        }
        
        public void setPositions(List<Position> positions) {
            this.positions = new ArrayList<>(positions);
            fireTableDataChanged();
        }
        
        public Position getPositionAt(int row) {
            return positions.get(row);
        }
        
        @Override
        public int getRowCount() {
            return positions.size();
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
            Position position = positions.get(rowIndex);
            switch (columnIndex) {
                case 0: return position.getSymbol();
                case 1: return position.getQuantity();
                case 2: return position.getEntryPrice();
                case 3: return position.getCurrentPrice();
                case 4: return position.getCurrentValue();
                case 5: return position.getPnL();
                case 6: return position.getPnLPercentage();
                default: return null;
            }
        }
    }
    
    // Currency Renderer
    private class CurrencyRenderer extends DefaultTableCellRenderer {
        public CurrencyRenderer() {
            setHorizontalAlignment(SwingConstants.RIGHT);
        }
        
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            
            if (value instanceof Double) {
                setText(currencyFormat.format((Double) value));
            }
            
            return this;
        }
    }
    
    // P&L Renderer
    private class PnLRenderer extends DefaultTableCellRenderer {
        public PnLRenderer() {
            setHorizontalAlignment(SwingConstants.RIGHT);
        }
        
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            
            if (value instanceof Double) {
                double pnl = (Double) value;
                setText((pnl >= 0 ? "+" : "") + currencyFormat.format(pnl));
                
                if (!isSelected) {
                    setForeground(pnl >= 0 ? new Color(0, 150, 0) : new Color(200, 0, 0));
                }
            }
            
            return this;
        }
    }
    
    // Percent Renderer
    private class PercentRenderer extends DefaultTableCellRenderer {
        public PercentRenderer() {
            setHorizontalAlignment(SwingConstants.RIGHT);
        }
        
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            
            if (value instanceof Double) {
                double percent = (Double) value;
                setText((percent >= 0 ? "+" : "") + percentFormat.format(percent) + "%");
                
                if (!isSelected) {
                    setForeground(percent >= 0 ? new Color(0, 150, 0) : new Color(200, 0, 0));
                }
            }
            
            return this;
        }
    }
}
