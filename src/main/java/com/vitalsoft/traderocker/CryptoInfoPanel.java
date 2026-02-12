package com.vitalsoft.traderocker;
import javax.swing.*;
import java.awt.*;
import java.text.NumberFormat;
import java.util.Locale;

public class CryptoInfoPanel extends JPanel {
    private MainPanel mainPanel;
    private AccountManager accountManager;
    private CryptoData currentCrypto;
    
    private JLabel nameLabel;
    private JLabel priceLabel;
    private JLabel changeLabel;
    private JLabel marketCapLabel;
    private JLabel volumeLabel;
    private JLabel high24hLabel;
    private JLabel low24hLabel;
    private JButton buyButton;
    private JButton sellButton;
    private JButton watchlistButton;
    
    private NumberFormat currencyFormat;
    private NumberFormat compactFormat;
    private NumberFormat percentFormat;
    
    public CryptoInfoPanel(MainPanel mainPanel, AccountManager accountManager) {
        this.mainPanel = mainPanel;
        this.accountManager = accountManager;
        
        this.currencyFormat = NumberFormat.getCurrencyInstance(Locale.US);
        this.compactFormat = NumberFormat.getCompactNumberInstance(Locale.US, NumberFormat.Style.SHORT);
        this.percentFormat = NumberFormat.getInstance();
        percentFormat.setMinimumFractionDigits(2);
        percentFormat.setMaximumFractionDigits(2);
        
        setLayout(new BorderLayout());
        setupUI();
    }
    
    private void setupUI() {
        JPanel infoPanel = new JPanel();
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
        infoPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        // Name and symbol
        nameLabel = new JLabel("Select a token");
        nameLabel.setFont(new Font(nameLabel.getFont().getName(), Font.BOLD, 18));
        nameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        infoPanel.add(nameLabel);
        infoPanel.add(Box.createRigidArea(new Dimension(0, 15)));
        
        // Price
        JPanel pricePanel = createInfoRow("Price:", "");
        priceLabel = (JLabel) pricePanel.getComponent(1);
        priceLabel.setFont(new Font(priceLabel.getFont().getName(), Font.BOLD, 16));
        infoPanel.add(pricePanel);
        infoPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        
        // 24h Change
        JPanel changePanel = createInfoRow("24h Change:", "");
        changeLabel = (JLabel) changePanel.getComponent(1);
        changeLabel.setFont(new Font(changeLabel.getFont().getName(), Font.BOLD, 14));
        infoPanel.add(changePanel);
        infoPanel.add(Box.createRigidArea(new Dimension(0, 15)));
        
        // Market Cap
        JPanel marketCapPanel = createInfoRow("Market Cap:", "");
        marketCapLabel = (JLabel) marketCapPanel.getComponent(1);
        infoPanel.add(marketCapPanel);
        infoPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        
        // Volume
        JPanel volumePanel = createInfoRow("24h Volume:", "");
        volumeLabel = (JLabel) volumePanel.getComponent(1);
        infoPanel.add(volumePanel);
        infoPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        
        // High 24h
        JPanel high24hPanel = createInfoRow("24h High:", "");
        high24hLabel = (JLabel) high24hPanel.getComponent(1);
        infoPanel.add(high24hPanel);
        infoPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        
        // Low 24h
        JPanel low24hPanel = createInfoRow("24h Low:", "");
        low24hLabel = (JLabel) low24hPanel.getComponent(1);
        infoPanel.add(low24hPanel);
        infoPanel.add(Box.createRigidArea(new Dimension(0, 20)));
        
        // Trading buttons
        JPanel buttonPanel = new JPanel(new GridLayout(2, 2, 10, 10));
        buttonPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        buttonPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        buyButton = new JButton("Buy");
        buyButton.setBackground(new Color(0, 150, 0));
        buyButton.setForeground(Color.WHITE);
        buyButton.setFocusPainted(false);
        buyButton.setFont(new Font(buyButton.getFont().getName(), Font.BOLD, 14));
        buyButton.addActionListener(e -> showBuyDialog());
        
        sellButton = new JButton("Sell");
        sellButton.setBackground(new Color(200, 0, 0));
        sellButton.setForeground(Color.WHITE);
        sellButton.setFocusPainted(false);
        sellButton.setFont(new Font(sellButton.getFont().getName(), Font.BOLD, 14));
        sellButton.addActionListener(e -> showSellDialog());
        
        watchlistButton = new JButton("★ Watch");
        watchlistButton.setFocusPainted(false);
        watchlistButton.addActionListener(e -> toggleWatchlist());
        
        JButton refreshButton = new JButton("Refresh");
        refreshButton.setFocusPainted(false);
        refreshButton.addActionListener(e -> mainPanel.refreshData());
        
        buttonPanel.add(buyButton);
        buttonPanel.add(sellButton);
        buttonPanel.add(watchlistButton);
        buttonPanel.add(refreshButton);
        
        infoPanel.add(buttonPanel);
        
        add(new JScrollPane(infoPanel), BorderLayout.CENTER);
    }
    
    private JPanel createInfoRow(String label, String value) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        JLabel labelComp = new JLabel(label);
        JLabel valueComp = new JLabel(value);
        valueComp.setHorizontalAlignment(SwingConstants.RIGHT);
        
        panel.add(labelComp, BorderLayout.WEST);
        panel.add(valueComp, BorderLayout.EAST);
        
        return panel;
    }
    
    public void updateCryptoInfo(CryptoData crypto) {
        this.currentCrypto = crypto;
        
        nameLabel.setText(crypto.getName() + " (" + crypto.getSymbol() + ")");
        
        // Price
        if (crypto.getCurrentPrice() < 0.01) {
            currencyFormat.setMinimumFractionDigits(6);
            currencyFormat.setMaximumFractionDigits(6);
        } else {
            currencyFormat.setMinimumFractionDigits(2);
            currencyFormat.setMaximumFractionDigits(2);
        }
        priceLabel.setText(currencyFormat.format(crypto.getCurrentPrice()));
        
        // 24h Change
        double change = crypto.getPriceChangePercentage24h();
        String changeText = (change >= 0 ? "+" : "") + percentFormat.format(change) + "%";
        changeLabel.setText(changeText);
        changeLabel.setForeground(change >= 0 ? new Color(0, 150, 0) : new Color(200, 0, 0));
        
        // Market Cap
        marketCapLabel.setText("$" + compactFormat.format(crypto.getMarketCap()));
        
        // Volume
        volumeLabel.setText("$" + compactFormat.format(crypto.getTotalVolume()));
        
        // High/Low
        high24hLabel.setText(currencyFormat.format(crypto.getHigh24h()));
        low24hLabel.setText(currencyFormat.format(crypto.getLow24h()));
        
        // Update watchlist button
        Account account = accountManager.getCurrentAccount();
        if (account != null && account.isInWatchlist(crypto.getId())) {
            watchlistButton.setText("★ Watching");
            watchlistButton.setForeground(new Color(255, 165, 0));
        } else {
            watchlistButton.setText("☆ Watch");
            watchlistButton.setForeground(Color.BLACK);
        }
    }
    
    private void showBuyDialog() {
        if (currentCrypto == null) return;
        Account account = accountManager.getCurrentAccount();
        if (account == null) {
            JOptionPane.showMessageDialog(this, "Please select an account first");
            return;
        }
        
        TradingDialog dialog = new TradingDialog(
            (JFrame) SwingUtilities.getWindowAncestor(this),
            currentCrypto,
            account,
            accountManager,
            true
        );
        dialog.setVisible(true);
        
        mainPanel.refreshAccountInfo();
    }
    
    private void showSellDialog() {
        if (currentCrypto == null) return;
        Account account = accountManager.getCurrentAccount();
        if (account == null) {
            JOptionPane.showMessageDialog(this, "Please select an account first");
            return;
        }
        
        // Check if user has a position in this crypto
        Position position = null;
        for (Position pos : account.getPositions()) {
            if (pos.getSymbol().equalsIgnoreCase(currentCrypto.getSymbol())) {
                position = pos;
                break;
            }
        }
        
        if (position == null) {
            JOptionPane.showMessageDialog(this, 
                "You don't have any " + currentCrypto.getSymbol() + " to sell");
            return;
        }
        
        TradingDialog dialog = new TradingDialog(
            (JFrame) SwingUtilities.getWindowAncestor(this),
            currentCrypto,
            account,
            accountManager,
            false
        );
        dialog.setVisible(true);
        
        mainPanel.refreshAccountInfo();
    }
    
    private void toggleWatchlist() {
        if (currentCrypto == null) return;
        Account account = accountManager.getCurrentAccount();
        if (account == null) {
            JOptionPane.showMessageDialog(this, "Please select an account first");
            return;
        }
        
        if (account.isInWatchlist(currentCrypto.getId())) {
            account.removeFromWatchlist(currentCrypto.getId());
            watchlistButton.setText("☆ Watch");
            watchlistButton.setForeground(Color.BLACK);
        } else {
            account.addToWatchlist(currentCrypto.getId());
            watchlistButton.setText("★ Watching");
            watchlistButton.setForeground(new Color(255, 165, 0));
        }
        
        accountManager.saveAccount(account);
    }
}
