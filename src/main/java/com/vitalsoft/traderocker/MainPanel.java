package com.vitalsoft.traderocker;
import javax.swing.*;
import java.awt.*;
import java.util.*;
import java.util.List;

public class MainPanel extends JPanel {
    private AccountManager accountManager;
    private CryptoAPI cryptoAPI;
    
    private JPanel leftPanel;
    private JPanel centerPanel;
    private JPanel rightPanel;
    
    private TokenListPanel tokenListPanel;
    private ChartPanel chartPanel;
    private CryptoInfoPanel cryptoInfoPanel;
    private AccountInfoPanel accountInfoPanel;
    
    private CryptoData selectedCrypto;
    
    public MainPanel(AccountManager accountManager) {
        this.accountManager = accountManager;
        this.cryptoAPI = new CryptoAPI();
        
        setLayout(new BorderLayout());
        setupUI();
        loadInitialData();
    }
    
    private void setupUI() {
        // Left panel - Token list
        leftPanel = new JPanel(new BorderLayout());
        leftPanel.setPreferredSize(new Dimension(300, 0));
        leftPanel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        
        tokenListPanel = new TokenListPanel(this);
        leftPanel.add(tokenListPanel, BorderLayout.CENTER);
        
        // Center panel - Chart
        centerPanel = new JPanel(new BorderLayout());
        centerPanel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        
        chartPanel = new ChartPanel();
        centerPanel.add(chartPanel, BorderLayout.CENTER);
        
        // Right panel - Crypto info and account info
        rightPanel = new JPanel(new BorderLayout());
        rightPanel.setPreferredSize(new Dimension(320, 0));
        rightPanel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        
        // Split right panel into crypto info (top) and account info (bottom)
        JPanel topRightPanel = new JPanel(new BorderLayout());
        cryptoInfoPanel = new CryptoInfoPanel(this, accountManager);
        topRightPanel.add(cryptoInfoPanel, BorderLayout.CENTER);
        
        JPanel bottomRightPanel = new JPanel(new BorderLayout());
        accountInfoPanel = new AccountInfoPanel(accountManager);
        bottomRightPanel.add(accountInfoPanel, BorderLayout.CENTER);
        
        JSplitPane rightSplitPane = new JSplitPane(
            JSplitPane.VERTICAL_SPLIT,
            topRightPanel,
            bottomRightPanel
        );
        rightSplitPane.setResizeWeight(0.5);
        rightSplitPane.setDividerLocation(350);
        
        rightPanel.add(rightSplitPane, BorderLayout.CENTER);
        
        // Add all panels to main panel
        add(leftPanel, BorderLayout.WEST);
        add(centerPanel, BorderLayout.CENTER);
        add(rightPanel, BorderLayout.EAST);
    }
    
    private void loadInitialData() {
        tokenListPanel.showLoadingMessage("Loading market data...");
        
        cryptoAPI.fetchMarketDataAsync(100, new CryptoAPI.MarketDataCallback() {
            @Override
            public void onSuccess(List<CryptoData> data) {
                SwingUtilities.invokeLater(() -> {
                    tokenListPanel.updateTokenList(data);
                    if (!data.isEmpty()) {
                        selectCrypto(data.get(0));
                    }
                });
            }
            
            @Override
            public void onError(Exception e) {
                SwingUtilities.invokeLater(() -> {
                    tokenListPanel.showErrorMessage("Failed to load market data: " + e.getMessage());
                });
            }
        });
        
        accountInfoPanel.refresh();
    }
    
    public void selectCrypto(CryptoData crypto) {
        this.selectedCrypto = crypto;
        cryptoInfoPanel.updateCryptoInfo(crypto);
        loadChartData(crypto);
    }
    
    private void loadChartData(CryptoData crypto) {
        chartPanel.showLoadingMessage("Loading chart for " + crypto.getSymbol() + "...");
        
        cryptoAPI.fetchChartDataAsync(crypto.getId(), 7, new CryptoAPI.ChartDataCallback() {
            @Override
            public void onSuccess(List<double[]> data) {
                SwingUtilities.invokeLater(() -> {
                    chartPanel.updateChart(crypto, data);
                });
            }
            
            @Override
            public void onError(Exception e) {
                SwingUtilities.invokeLater(() -> {
                    chartPanel.showErrorMessage("Failed to load chart data: " + e.getMessage());
                });
            }
        });
    }
    
    public void refreshData() {
        loadInitialData();
    }
    
    public void refreshAccountInfo() {
        accountInfoPanel.refresh();
    }
    
    public CryptoData getSelectedCrypto() {
        return selectedCrypto;
    }
    
    public CryptoAPI getCryptoAPI() {
        return cryptoAPI;
    }
    
    public void showWatchlistView() {
        Account account = accountManager.getCurrentAccount();
        if (account == null) return;
        
        Set<String> watchlistIds = account.getWatchlist();
        List<CryptoData> allTokens = tokenListPanel.getAllTokens();
        List<CryptoData> watchlistTokens = new ArrayList<>();
        
        for (CryptoData crypto : allTokens) {
            if (watchlistIds.contains(crypto.getId())) {
                watchlistTokens.add(crypto);
            }
        }
        
        if (watchlistTokens.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Your watchlist is empty");
            return;
        }
        
        tokenListPanel.updateTokenList(watchlistTokens);
    }
    
    public void showPositionsView() {
        Account account = accountManager.getCurrentAccount();
        if (account == null) return;
        
        List<Position> positions = account.getPositions();
        if (positions.isEmpty()) {
            JOptionPane.showMessageDialog(this, "You have no open positions");
            return;
        }
        
        PositionsDialog dialog = new PositionsDialog(
            (JFrame) SwingUtilities.getWindowAncestor(this),
            account,
            accountManager,
            cryptoAPI
        );
        dialog.setVisible(true);
        
        // Refresh after dialog closes
        refreshAccountInfo();
    }
}
