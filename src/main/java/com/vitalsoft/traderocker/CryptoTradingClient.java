package com.vitalsoft.traderocker;
import javax.swing.*;
import java.awt.*;

public class CryptoTradingClient extends JFrame {
    private static final String APP_TITLE = "Crypto Trading Client";
    private static final int WINDOW_WIDTH = 1400;
    private static final int WINDOW_HEIGHT = 900;
    
    private AccountManager accountManager;
    private MainPanel mainPanel;
    
    public CryptoTradingClient() {
        setTitle(APP_TITLE);
        setSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        
        // Initialize managers
        accountManager = new AccountManager();
        
        // Setup UI
        setupMenuBar();
        setupMainPanel();
        
        // Load or create default account
        if (accountManager.getAccounts().isEmpty()) {
            accountManager.createAccount("Demo Account", 10000.0, true);
        }
        accountManager.setCurrentAccount(accountManager.getAccounts().get(0));
        
        // Add shutdown hook to save state
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            accountManager.saveAllAccounts();
        }));
    }
    
    private void setupMenuBar() {
        JMenuBar menuBar = new JMenuBar();
        
        // Account Menu
        JMenu accountMenu = new JMenu("Account");
        JMenuItem createAccountItem = new JMenuItem("Create Account");
        JMenuItem switchAccountItem = new JMenuItem("Switch Account");
        JMenuItem viewAccountsItem = new JMenuItem("View All Accounts");
        
        createAccountItem.addActionListener(e -> showCreateAccountDialog());
        switchAccountItem.addActionListener(e -> showSwitchAccountDialog());
        viewAccountsItem.addActionListener(e -> showAccountsDialog());
        
        accountMenu.add(createAccountItem);
        accountMenu.add(switchAccountItem);
        accountMenu.add(viewAccountsItem);
        
        // Wallet Menu
        JMenu walletMenu = new JMenu("Wallet");
        JMenuItem depositItem = new JMenuItem("Deposit");
        JMenuItem withdrawItem = new JMenuItem("Withdraw");
        
        depositItem.addActionListener(e -> showDepositDialog());
        withdrawItem.addActionListener(e -> showWithdrawDialog());
        
        walletMenu.add(depositItem);
        walletMenu.add(withdrawItem);
        
        // Trading Menu
        JMenu tradingMenu = new JMenu("Trading");
        JMenuItem watchlistItem = new JMenuItem("Watchlist");
        JMenuItem positionsItem = new JMenuItem("Open Positions");
        
        watchlistItem.addActionListener(e -> showWatchlist());
        positionsItem.addActionListener(e -> showPositions());
        
        tradingMenu.add(watchlistItem);
        tradingMenu.add(positionsItem);
        
        menuBar.add(accountMenu);
        menuBar.add(walletMenu);
        menuBar.add(tradingMenu);
        
        setJMenuBar(menuBar);
    }
    
    private void setupMainPanel() {
        mainPanel = new MainPanel(accountManager);
        add(mainPanel);
    }
    
    private void showCreateAccountDialog() {
        JDialog dialog = new JDialog(this, "Create New Account", true);
        dialog.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        
        JTextField nameField = new JTextField(20);
        JTextField balanceField = new JTextField("10000.00", 20);
        JCheckBox demoCheckBox = new JCheckBox("Demo Account", true);
        
        gbc.gridx = 0; gbc.gridy = 0;
        dialog.add(new JLabel("Account Name:"), gbc);
        gbc.gridx = 1;
        dialog.add(nameField, gbc);
        
        gbc.gridx = 0; gbc.gridy = 1;
        dialog.add(new JLabel("Initial Balance:"), gbc);
        gbc.gridx = 1;
        dialog.add(balanceField, gbc);
        
        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 2;
        dialog.add(demoCheckBox, gbc);
        
        JButton createButton = new JButton("Create");
        createButton.addActionListener(e -> {
            try {
                String name = nameField.getText().trim();
                double balance = Double.parseDouble(balanceField.getText());
                boolean isDemo = demoCheckBox.isSelected();
                
                if (name.isEmpty()) {
                    JOptionPane.showMessageDialog(dialog, "Please enter an account name");
                    return;
                }
                
                Account account = accountManager.createAccount(name, balance, isDemo);
                JOptionPane.showMessageDialog(dialog, "Account created successfully!");
                dialog.dispose();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(dialog, "Invalid balance amount");
            }
        });
        
        gbc.gridy = 3;
        dialog.add(createButton, gbc);
        
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }
    
    private void showSwitchAccountDialog() {
        showAccountsDialog();
    }
    
    private void showAccountsDialog() {
        AccountsDialog dialog = new AccountsDialog(this, accountManager, mainPanel);
        dialog.setVisible(true);
    }
    
    private void showDepositDialog() {
        JDialog dialog = new JDialog(this, "Deposit Funds", true);
        dialog.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        
        JTextField amountField = new JTextField("1000.00", 15);
        
        gbc.gridx = 0; gbc.gridy = 0;
        dialog.add(new JLabel("Amount:"), gbc);
        gbc.gridx = 1;
        dialog.add(amountField, gbc);
        
        JButton depositButton = new JButton("Deposit");
        depositButton.addActionListener(e -> {
            try {
                double amount = Double.parseDouble(amountField.getText());
                Account current = accountManager.getCurrentAccount();
                current.deposit(amount);
                accountManager.saveAccount(current);
                mainPanel.refreshAccountInfo();
                JOptionPane.showMessageDialog(dialog, "Deposit successful!");
                dialog.dispose();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(dialog, "Invalid amount");
            }
        });
        
        gbc.gridx = 0; gbc.gridy = 1; gbc.gridwidth = 2;
        dialog.add(depositButton, gbc);
        
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }
    
    private void showWithdrawDialog() {
        JDialog dialog = new JDialog(this, "Withdraw Funds", true);
        dialog.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        
        JTextField amountField = new JTextField("100.00", 15);
        
        gbc.gridx = 0; gbc.gridy = 0;
        dialog.add(new JLabel("Amount:"), gbc);
        gbc.gridx = 1;
        dialog.add(amountField, gbc);
        
        JButton withdrawButton = new JButton("Withdraw");
        withdrawButton.addActionListener(e -> {
            try {
                double amount = Double.parseDouble(amountField.getText());
                Account current = accountManager.getCurrentAccount();
                if (current.withdraw(amount)) {
                    accountManager.saveAccount(current);
                    mainPanel.refreshAccountInfo();
                    JOptionPane.showMessageDialog(dialog, "Withdrawal successful!");
                    dialog.dispose();
                } else {
                    JOptionPane.showMessageDialog(dialog, "Insufficient balance");
                }
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(dialog, "Invalid amount");
            }
        });
        
        gbc.gridx = 0; gbc.gridy = 1; gbc.gridwidth = 2;
        dialog.add(withdrawButton, gbc);
        
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }
    
    private void showWatchlist() {
        mainPanel.showWatchlistView();
    }
    
    private void showPositions() {
        mainPanel.showPositionsView();
    }
    
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        SwingUtilities.invokeLater(() -> {
            CryptoTradingClient app = new CryptoTradingClient();
            app.setVisible(true);
        });
    }
}
