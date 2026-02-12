package com.vitalsoft.traderocker;
import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class AccountsDialog extends JDialog {
    private AccountManager accountManager;
    private MainPanel mainPanel;
    private JTable accountTable;
    private AccountTableModel tableModel;
    
    private NumberFormat currencyFormat;
    
    public AccountsDialog(JFrame parent, AccountManager accountManager, MainPanel mainPanel) {
        super(parent, "Account Manager", true);
        this.accountManager = accountManager;
        this.mainPanel = mainPanel;
        this.currencyFormat = NumberFormat.getCurrencyInstance(Locale.US);
        
        setSize(700, 400);
        setLocationRelativeTo(parent);
        setupUI();
        loadAccounts();
    }
    
    private void setupUI() {
        setLayout(new BorderLayout(10, 10));
        
        // Title
        JLabel titleLabel = new JLabel("All Accounts", SwingConstants.CENTER);
        titleLabel.setFont(new Font(titleLabel.getFont().getName(), Font.BOLD, 18));
        titleLabel.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0));
        add(titleLabel, BorderLayout.NORTH);
        
        // Table
        tableModel = new AccountTableModel();
        accountTable = new JTable(tableModel);
        accountTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        accountTable.setRowHeight(35);
        accountTable.getTableHeader().setReorderingAllowed(false);
        
        // Set column widths
        accountTable.getColumnModel().getColumn(0).setPreferredWidth(200); // Name
        accountTable.getColumnModel().getColumn(1).setPreferredWidth(80);  // Type
        accountTable.getColumnModel().getColumn(2).setPreferredWidth(120); // Balance
        accountTable.getColumnModel().getColumn(3).setPreferredWidth(120); // Total Value
        accountTable.getColumnModel().getColumn(4).setPreferredWidth(150); // P&L
        
        // Custom renderers
        accountTable.getColumnModel().getColumn(2).setCellRenderer(new CurrencyRenderer());
        accountTable.getColumnModel().getColumn(3).setCellRenderer(new CurrencyRenderer());
        accountTable.getColumnModel().getColumn(4).setCellRenderer(new PnLRenderer());
        
        JScrollPane scrollPane = new JScrollPane(accountTable);
        add(scrollPane, BorderLayout.CENTER);
        
        // Buttons
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        
        JButton switchButton = new JButton("Switch to Account");
        switchButton.addActionListener(e -> switchAccount());
        
        JButton deleteButton = new JButton("Delete Account");
        deleteButton.addActionListener(e -> deleteAccount());
        
        JButton closeButton = new JButton("Close");
        closeButton.addActionListener(e -> dispose());
        
        buttonPanel.add(switchButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(closeButton);
        
        add(buttonPanel, BorderLayout.SOUTH);
    }
    
    private void loadAccounts() {
        List<Account> accounts = accountManager.getAccounts();
        tableModel.setAccounts(accounts);
        
        // Highlight current account
        Account current = accountManager.getCurrentAccount();
        if (current != null) {
            for (int i = 0; i < accounts.size(); i++) {
                if (accounts.get(i).getId().equals(current.getId())) {
                    accountTable.setRowSelectionInterval(i, i);
                    break;
                }
            }
        }
    }
    
    private void switchAccount() {
        int selectedRow = accountTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select an account");
            return;
        }
        
        Account account = tableModel.getAccountAt(selectedRow);
        accountManager.setCurrentAccount(account);
        mainPanel.refreshAccountInfo();
        
        JOptionPane.showMessageDialog(this, 
            "Switched to: " + account.getName(),
            "Success",
            JOptionPane.INFORMATION_MESSAGE);
        
        dispose();
    }
    
    private void deleteAccount() {
        int selectedRow = accountTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select an account");
            return;
        }
        
        Account account = tableModel.getAccountAt(selectedRow);
        Account current = accountManager.getCurrentAccount();
        
        if (current != null && current.getId().equals(account.getId())) {
            JOptionPane.showMessageDialog(this, 
                "Cannot delete the currently active account");
            return;
        }
        
        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to delete account: " + account.getName() + "?",
            "Confirm Delete",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE);
        
        if (confirm == JOptionPane.YES_OPTION) {
            accountManager.deleteAccount(account);
            loadAccounts();
        }
    }
    
    // Table Model
    private class AccountTableModel extends AbstractTableModel {
        private final String[] columnNames = {"Name", "Type", "Balance", "Total Value", "Total P&L"};
        private List<Account> accounts;
        
        public void setAccounts(List<Account> accounts) {
            this.accounts = accounts;
            fireTableDataChanged();
        }
        
        public Account getAccountAt(int row) {
            return accounts.get(row);
        }
        
        @Override
        public int getRowCount() {
            return accounts == null ? 0 : accounts.size();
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
            Account account = accounts.get(rowIndex);
            switch (columnIndex) {
                case 0: return account.getName();
                case 1: return account.isDemo() ? "Demo" : "Live";
                case 2: return account.getBalance();
                case 3: return account.calculateTotalValue();
                case 4: return account.calculateTotalPnL();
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
    
    // P&L Renderer with color
    private class PnLRenderer extends DefaultTableCellRenderer {
        private NumberFormat percentFormat;
        
        public PnLRenderer() {
            setHorizontalAlignment(SwingConstants.RIGHT);
            percentFormat = NumberFormat.getInstance();
            percentFormat.setMinimumFractionDigits(2);
            percentFormat.setMaximumFractionDigits(2);
        }
        
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            
            if (value instanceof Double) {
                double pnl = (Double) value;
                Account account = tableModel.getAccountAt(row);
                double pnlPercent = (pnl / account.getInitialBalance()) * 100;
                
                String text = (pnl >= 0 ? "+" : "") + currencyFormat.format(pnl);
                text += String.format(" (%.2f%%)", pnlPercent);
                setText(text);
                
                if (!isSelected) {
                    setForeground(pnl >= 0 ? new Color(0, 150, 0) : new Color(200, 0, 0));
                }
            }
            
            return this;
        }
    }
}
