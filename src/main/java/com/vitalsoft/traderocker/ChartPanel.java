package com.vitalsoft.traderocker;
import org.jfree.chart.*;
import org.jfree.chart.axis.*;
import org.jfree.chart.plot.*;
import org.jfree.chart.renderer.xy.*;
import org.jfree.data.time.*;
import org.jfree.data.xy.*;
import javax.swing.*;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;

public class ChartPanel extends JPanel {
    private JFreeChart chart;
    private org.jfree.chart.ChartPanel chartPanel;
    private JLabel statusLabel;
    private CryptoData currentCrypto;
    
    public ChartPanel() {
        setLayout(new BorderLayout());
        setupUI();
    }
    
    private void setupUI() {
        // Create initial empty chart
        TimeSeriesCollection dataset = new TimeSeriesCollection();
        chart = createChart(dataset, "Select a token");
        
        chartPanel = new org.jfree.chart.ChartPanel(chart);
        chartPanel.setPreferredSize(new Dimension(800, 600));
        chartPanel.setMouseWheelEnabled(true);
        
        statusLabel = new JLabel("No data loaded", SwingConstants.CENTER);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(5, 0, 0, 0));
        
        add(chartPanel, BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);
    }
    
    private JFreeChart createChart(XYDataset dataset, String title) {
        JFreeChart chart = ChartFactory.createTimeSeriesChart(
            title,
            "Time",
            "Price (USD)",
            dataset,
            false,
            true,
            false
        );
        
        chart.setBackgroundPaint(Color.WHITE);
        
        XYPlot plot = chart.getXYPlot();
        plot.setBackgroundPaint(new Color(245, 245, 245));
        plot.setDomainGridlinePaint(Color.LIGHT_GRAY);
        plot.setRangeGridlinePaint(Color.LIGHT_GRAY);
        
        XYLineAndShapeRenderer renderer = new XYLineAndShapeRenderer();
        renderer.setSeriesPaint(0, new Color(0, 120, 215));
        renderer.setSeriesStroke(0, new BasicStroke(2.0f));
        renderer.setSeriesShapesVisible(0, false);
        plot.setRenderer(renderer);
        
        DateAxis axis = (DateAxis) plot.getDomainAxis();
        axis.setDateFormatOverride(new SimpleDateFormat("MMM dd"));
        
        NumberAxis rangeAxis = (NumberAxis) plot.getRangeAxis();
        rangeAxis.setAutoRangeIncludesZero(false);
        rangeAxis.setNumberFormatOverride(new java.text.DecimalFormat("$#,##0.00"));
        
        return chart;
    }
    
    public void updateChart(CryptoData crypto, List<double[]> chartData) {
        this.currentCrypto = crypto;
        
        if (chartData == null || chartData.isEmpty()) {
            showErrorMessage("No chart data available");
            return;
        }
        
        TimeSeries series = new TimeSeries("Price");
        
        for (double[] point : chartData) {
            long timestamp = (long) point[0];
            double price = point[1];
            series.add(new Millisecond(new Date(timestamp)), price);
        }
        
        TimeSeriesCollection dataset = new TimeSeriesCollection(series);
        
        // Determine if price went up or down
        double firstPrice = chartData.get(0)[1];
        double lastPrice = chartData.get(chartData.size() - 1)[1];
        boolean isPositive = lastPrice >= firstPrice;
        
        // Update chart
        String title = String.format("%s (%s) - 7 Day Price Chart", 
            crypto.getName(), crypto.getSymbol());
        chart = createChart(dataset, title);
        
        // Color based on trend
        XYPlot plot = chart.getXYPlot();
        XYLineAndShapeRenderer renderer = new XYLineAndShapeRenderer();
        renderer.setSeriesPaint(0, isPositive ? new Color(0, 150, 0) : new Color(200, 0, 0));
        renderer.setSeriesStroke(0, new BasicStroke(2.0f));
        renderer.setSeriesShapesVisible(0, false);
        plot.setRenderer(renderer);
        
        chartPanel.setChart(chart);
        
        statusLabel.setText(String.format("Showing %s price for last 7 days (%d data points)", 
            crypto.getSymbol(), chartData.size()));
    }
    
    public void showLoadingMessage(String message) {
        statusLabel.setText(message);
    }
    
    public void showErrorMessage(String message) {
        statusLabel.setText("Error loading chart");
        JOptionPane.showMessageDialog(this, message, "Chart Error", JOptionPane.ERROR_MESSAGE);
    }
    
    public CryptoData getCurrentCrypto() {
        return currentCrypto;
    }
}
