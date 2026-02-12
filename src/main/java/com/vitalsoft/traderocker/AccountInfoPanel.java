package com.vitalsoft.traderocker;

import org.jfree.chart.*;
import org.jfree.chart.axis.*;
import org.jfree.chart.plot.*;
import org.jfree.chart.renderer.xy.*;
import org.jfree.data.time.*;
import org.jfree.data.xy.*;
import javax.swing.*;
import java.awt.*;
import java.text.NumberFormat;
import java.util.*;
import java.util.List;

public class AccountInfoPanel extends JPanel {
    private AccountManager accountManager;
    private JLabel accountNameLabel;
    private JLabel balanceLabel;
    private JLabel totalValueLabel;
    private JLabel pnlLabel;
    private JLabel pnl24hLabel;
    private org.jfree.chart.ChartPanel chartPanel;
    
    private NumberFormat currencyFormat;
    private NumberFormat percentFormat;
    
    public AccountInfoPanel(AccountManager accountManager) {
        this.accountManager = accountManager;
        
        this.currencyFormat = NumberFormat.getCurrencyInstance(Locale.US);
        this.percentFormat = NumberFormat.getInstance();
        percentFormat.setMinimumFractionDigits(2);
        percentFormat.setMaximumFractionDigits(2);
        
        setLayout(new BorderLayout());
        setupUI();
    }
    
    private void setupUI() {
        JPanel infoPanel = new JPanel();
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
        infoPanel.setBorder(BorderFactory.createTitledBorder("Account Information"));
        infoPanel.setPreferredSize(new Dimension(300, 200));
        
        // Account name
        accountNameLabel = new JLabel("No account selected");
        accountNameLabel.setFont(new Font(accountNameLabel.getFont().getName(), Font.BOLD, 16));
        accountNameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        infoPanel.add(accountNameLabel);
        infoPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        
        // Balance
        JPanel balancePanel = createInfoRow("Available Balance:", "");
        balanceLabel = (JLabel) balancePanel.getComponent(1);
        balanceLabel.setFont(new Font(balanceLabel.getFont().getName(), Font.BOLD, 14));
        infoPanel.add(balancePanel);
        infoPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        
        // Total Value
        JPanel totalValuePanel = createInfoRow("Total Value:", "");
        totalValueLabel = (JLabel) totalValuePanel.getComponent(1);
        totalValueLabel.setFont(new Font(totalValueLabel.getFont().getName(), Font.BOLD, 14));
        infoPanel.add(totalValuePanel);
        infoPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        
        // Total PnL
        JPanel pnlPanel = createInfoRow("Total P&L:", "");
        pnlLabel = (JLabel) pnlPanel.getComponent(1);
        pnlLabel.setFont(new Font(pnlLabel.getFont().getName(), Font.BOLD, 14));
        infoPanel.add(pnlPanel);
        infoPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        
        // 24h PnL
        JPanel pnl24hPanel = createInfoRow("24h P&L:", "");
        pnl24hLabel = (JLabel) pnl24hPanel.getComponent(1);
        pnl24hLabel.setFont(new Font(pnl24hLabel.getFont().getName(), Font.BOLD, 14));
        infoPanel.add(pnl24hPanel);
        
        // PnL Chart
        JPanel chartContainerPanel = new JPanel(new BorderLayout());
        chartContainerPanel.setBorder(BorderFactory.createTitledBorder("24h P&L Chart"));
        
        JFreeChart chart = createPnLChart(new TimeSeriesCollection());
        chartPanel = new org.jfree.chart.ChartPanel(chart);
        chartPanel.setPreferredSize(new Dimension(300, 200));
        chartPanel.setMouseWheelEnabled(false);
        chartPanel.setDomainZoomable(false);
        chartPanel.setRangeZoomable(false);
        
        chartContainerPanel.add(chartPanel, BorderLayout.CENTER);
        
        add(infoPanel, BorderLayout.NORTH);
        add(chartContainerPanel, BorderLayout.CENTER);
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
    
    private JFreeChart createPnLChart(XYDataset dataset) {
        JFreeChart chart = ChartFactory.createTimeSeriesChart(
            null,
            null,
            "P&L",
            dataset,
            false,
            false,
            false
        );
        
        chart.setBackgroundPaint(Color.WHITE);
        
        XYPlot plot = chart.getXYPlot();
        plot.setBackgroundPaint(new Color(245, 245, 245));
        plot.setDomainGridlinePaint(Color.LIGHT_GRAY);
        plot.setRangeGridlinePaint(Color.LIGHT_GRAY);
        
        // Hide domain axis labels but keep the axis
        DateAxis axis = (DateAxis) plot.getDomainAxis();
        axis.setVisible(false);
        
        NumberAxis rangeAxis = (NumberAxis) plot.getRangeAxis();
        rangeAxis.setAutoRangeIncludesZero(true);
        rangeAxis.setNumberFormatOverride(new java.text.DecimalFormat("$#,##0"));
        
        XYLineAndShapeRenderer renderer = new XYLineAndShapeRenderer();
        renderer.setSeriesStroke(0, new BasicStroke(2.0f));
        renderer.setSeriesShapesVisible(0, false);
        plot.setRenderer(renderer);
        
        return chart;
    }
    
    public void refresh() {
        Account account = accountManager.getCurrentAccount();
        if (account == null) {
            accountNameLabel.setText("No account selected");
            balanceLabel.setText("-");
            totalValueLabel.setText("-");
            pnlLabel.setText("-");
            pnl24hLabel.setText("-");
            return;
        }
        
        // Update labels
        String accountType = account.isDemo() ? " (Demo)" : " (Live)";
        accountNameLabel.setText(account.getName() + accountType);
        
        balanceLabel.setText(currencyFormat.format(account.getBalance()));
        
        double totalValue = account.calculateTotalValue();
        totalValueLabel.setText(currencyFormat.format(totalValue));
        
        double totalPnL = account.calculateTotalPnL();
        String pnlText = (totalPnL >= 0 ? "+" : "") + currencyFormat.format(totalPnL);
        double pnlPercent = (totalPnL / account.getInitialBalance()) * 100;
        pnlText += String.format(" (%.2f%%)", pnlPercent);
        pnlLabel.setText(pnlText);
        pnlLabel.setForeground(totalPnL >= 0 ? new Color(0, 150, 0) : new Color(200, 0, 0));
        
        double pnl24h = account.calculate24hPnL();
        String pnl24hText = (pnl24h >= 0 ? "+" : "") + currencyFormat.format(pnl24h);
        pnl24hLabel.setText(pnl24hText);
        pnl24hLabel.setForeground(pnl24h >= 0 ? new Color(0, 150, 0) : new Color(200, 0, 0));
        
        // Update chart
        updatePnLChart(account);
    }
    
    private void updatePnLChart(Account account) {
        List<PnLSnapshot> history = account.getPnlHistory();
        
        if (history.isEmpty()) {
            return;
        }
        
        TimeSeries series = new TimeSeries("P&L");
        
        for (PnLSnapshot snapshot : history) {
            series.add(new Millisecond(new Date(snapshot.getTimestamp())), snapshot.getPnl());
        }
        
        TimeSeriesCollection dataset = new TimeSeriesCollection(series);
        
        // Determine color based on overall trend
        boolean isPositive = account.calculateTotalPnL() >= 0;
        
        JFreeChart chart = createPnLChart(dataset);
        XYPlot plot = chart.getXYPlot();
        XYLineAndShapeRenderer renderer = new XYLineAndShapeRenderer();
        renderer.setSeriesPaint(0, isPositive ? new Color(0, 150, 0) : new Color(200, 0, 0));
        renderer.setSeriesStroke(0, new BasicStroke(2.0f));
        renderer.setSeriesShapesVisible(0, false);
        plot.setRenderer(renderer);
        
        chartPanel.setChart(chart);
    }
}
