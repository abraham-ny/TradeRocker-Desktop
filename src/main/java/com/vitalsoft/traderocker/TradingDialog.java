package com.vitalsoft.traderocker;
import javax.swing.*;
import java.awt.*;
import java.text.NumberFormat;
import java.util.Locale;

public class TradingDialog extends JDialog {
    private CryptoData crypto;
    private Account account;
    private AccountManager accountManager;
    private boolean isBuy;
    
    private JLabel priceLabel;
    private JTextField quantityField;
    private JLabel totalLabel;
    private JLabel balanceLabel;
    private JProgressBar progressBar;
    
    private NumberFormat currencyFormat;
    
    public TradingDialog(JFrame parent, CryptoData crypto, Account account, 
                         AccountManager accountManager, boolean isBuy) {
        super(parent, isBuy ? "Buy " + crypto.getSymbol() : "Sell " + crypto.getSymbol(), true);
        
        this.crypto = crypto;
        this.account = account;
        this.accountManager = accountManager;
        this.isBuy = isBuy;
        this.currencyFormat = NumberFormat.getCurrencyInstance(Locale.US);
        
        setSize(400, 300);
        setLocationRelativeTo(parent);
        setupUI();
    }
    
    private void setupUI() {
        setLayout(new BorderLayout(10, 10));
        
        JPanel contentPanel = new JPanel(new GridBagLayout());
        contentPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        
        // Crypto name
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        JLabel cryptoLabel = new JLabel(crypto.getName() + " (" + crypto.getSymbol() + ")");
        cryptoLabel.setFont(new Font(cryptoLabel.getFont().getName(), Font.BOLD, 16));
        contentPanel.add(cryptoLabel, gbc);
        
        // Price
        gbc.gridx = 0; gbc.gridy = 1; gbc.gridwidth = 1;
        contentPanel.add(new JLabel("Current Price:"), gbc);
        gbc.gridx = 1;
        priceLabel = new JLabel(currencyFormat.format(crypto.getCurrentPrice()));
        priceLabel.setFont(new Font(priceLabel.getFont().getName(), Font.BOLD, 14));
        contentPanel.add(priceLabel, gbc);
        
        // Available balance
        gbc.gridx = 0; gbc.gridy = 2;
        String balanceText = isBuy ? "Available Balance:" : "Available Quantity:";
        contentPanel.add(new JLabel(balanceText), gbc);
        gbc.gridx = 1;
        
        if (isBuy) {
            balanceLabel = new JLabel(currencyFormat.format(account.getBalance()));
        } else {
            // Find position quantity
            double quantity = 0;
            for (Position pos : account.getPositions()) {
                if (pos.getSymbol().equalsIgnoreCase(crypto.getSymbol())) {
                    quantity = pos.getQuantity();
                    break;
                }
            }
            balanceLabel = new JLabel(String.format("%.6f %s", quantity, crypto.getSymbol()));
        }
        balanceLabel.setFont(new Font(balanceLabel.getFont().getName(), Font.BOLD, 14));
        contentPanel.add(balanceLabel, gbc);
        
        // Quantity input
        gbc.gridx = 0; gbc.gridy = 3;
        contentPanel.add(new JLabel("Quantity:"), gbc);
        gbc.gridx = 1;
        quantityField = new JTextField("0.0");
        quantityField.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                updateTotal();
            }
        });
        contentPanel.add(quantityField, gbc);
        
        // Total
        gbc.gridx = 0; gbc.gridy = 4;
        contentPanel.add(new JLabel("Total:"), gbc);
        gbc.gridx = 1;
        totalLabel = new JLabel(currencyFormat.format(0.0));
        totalLabel.setFont(new Font(totalLabel.getFont().getName(), Font.BOLD, 16));
        totalLabel.setForeground(isBuy ? new Color(200, 0, 0) : new Color(0, 150, 0));
        contentPanel.add(totalLabel, gbc);
        
        // Progress bar (initially hidden)
        gbc.gridx = 0; gbc.gridy = 5; gbc.gridwidth = 2;
        progressBar = new JProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setVisible(false);
        contentPanel.add(progressBar, gbc);
        
        add(contentPanel, BorderLayout.CENTER);
        
        // Buttons
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        
        JButton executeButton = new JButton(isBuy ? "Buy" : "Sell");
        executeButton.setBackground(isBuy ? new Color(0, 150, 0) : new Color(200, 0, 0));
        executeButton.setForeground(Color.WHITE);
        executeButton.setFocusPainted(false);
        executeButton.addActionListener(e -> executeTrade());
        
        JButton cancelButton = new JButton("Cancel");
        cancelButton.addActionListener(e -> dispose());
        
        buttonPanel.add(executeButton);
        buttonPanel.add(cancelButton);
        
        add(buttonPanel, BorderLayout.SOUTH);
    }
    
    private void updateTotal() {
        try {
            double quantity = Double.parseDouble(quantityField.getText());
            double total = quantity * crypto.getCurrentPrice();
            totalLabel.setText(currencyFormat.format(total));
        } catch (NumberFormatException e) {
            totalLabel.setText(currencyFormat.format(0.0));
        }
    }
    
    private void executeTrade() {
        try {
            double quantity = Double.parseDouble(quantityField.getText());
            
            if (quantity <= 0) {
                JOptionPane.showMessageDialog(this, "Please enter a valid quantity");
                return;
            }
            
            progressBar.setVisible(true);
            
            // Simulate network delay
            SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
                @Override
                protected Boolean doInBackground() throws Exception {
                    Thread.sleep(500); // Simulate API call
                    
                    if (isBuy) {
                        return account.openPosition(
                            crypto.getSymbol(),
                            quantity,
                            crypto.getCurrentPrice()
                        );
                    } else {
                        // Find and close position
                        Position position = null;
                        for (Position pos : account.getPositions()) {
                            if (pos.getSymbol().equalsIgnoreCase(crypto.getSymbol())) {
                                position = pos;
                                break;
                            }
                        }
                        
                        if (position != null && quantity <= position.getQuantity()) {
                            if (quantity == position.getQuantity()) {
                                return account.closePosition(position, crypto.getCurrentPrice());
                            } else {
                                // Partial close: reduce quantity
                                double closeAmount = quantity * crypto.getCurrentPrice();
                                account.setBalance(account.getBalance() + closeAmount);
                                position.setQuantity(position.getQuantity() - quantity);
                                return true;
                            }
                        }
                        return false;
                    }
                }
                
                @Override
                protected void done() {
                    progressBar.setVisible(false);
                    try {
                        boolean success = get();
                        if (success) {
                            accountManager.saveAccount(account);
                            String message = String.format(
                                "%s %.6f %s at %s",
                                isBuy ? "Bought" : "Sold",
                                quantity,
                                crypto.getSymbol(),
                                currencyFormat.format(crypto.getCurrentPrice())
                            );
                            JOptionPane.showMessageDialog(
                                TradingDialog.this,
                                message,
                                "Success",
                                JOptionPane.INFORMATION_MESSAGE
                            );
                            dispose();
                        } else {
                            JOptionPane.showMessageDialog(
                                TradingDialog.this,
                                isBuy ? "Insufficient balance" : "Insufficient quantity",
                                "Error",
                                JOptionPane.ERROR_MESSAGE
                            );
                        }
                    } catch (Exception e) {
                        JOptionPane.showMessageDialog(
                            TradingDialog.this,
                            "Trade failed: " + e.getMessage(),
                            "Error",
                            JOptionPane.ERROR_MESSAGE
                        );
                    }
                }
            };
            worker.execute();
            
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Please enter a valid quantity");
        }
    }
}
