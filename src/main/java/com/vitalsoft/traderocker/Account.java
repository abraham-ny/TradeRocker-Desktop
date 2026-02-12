package com.vitalsoft.traderocker;

import java.util.*;

public class Account {
    private String id;
    private String name;
    private double balance;
    private double initialBalance;
    private boolean isDemo;
    private List<Position> positions;
    private List<PnLSnapshot> pnlHistory;
    private Set<String> watchlist;
    private long lastUpdated;
    
    public Account(String name, double balance, boolean isDemo) {
        this.id = UUID.randomUUID().toString();
        this.name = name;
        this.balance = balance;
        this.initialBalance = balance;
        this.isDemo = isDemo;
        this.positions = new ArrayList<>();
        this.pnlHistory = new ArrayList<>();
        this.watchlist = new HashSet<>();
        this.lastUpdated = System.currentTimeMillis();
        
        // Add initial PnL snapshot
        addPnLSnapshot();
    }
    
    // For loading from JSON
    public Account() {
        this.positions = new ArrayList<>();
        this.pnlHistory = new ArrayList<>();
        this.watchlist = new HashSet<>();
    }
    
    public void addPnLSnapshot() {
        double totalValue = calculateTotalValue();
        double pnl = totalValue - initialBalance;
        pnlHistory.add(new PnLSnapshot(System.currentTimeMillis(), pnl, totalValue));
        
        // Keep only last 24 hours of snapshots
        long oneDayAgo = System.currentTimeMillis() - (24 * 60 * 60 * 1000);
        pnlHistory.removeIf(snapshot -> snapshot.getTimestamp() < oneDayAgo);
    }
    
    public double calculateTotalValue() {
        double total = balance;
        for (Position position : positions) {
            total += position.getCurrentValue();
        }
        return total;
    }
    
    public double calculate24hPnL() {
        if (pnlHistory.size() < 2) {
            return 0;
        }
        
        double currentValue = calculateTotalValue();
        long oneDayAgo = System.currentTimeMillis() - (24 * 60 * 60 * 1000);
        
        // Find closest snapshot to 24h ago
        PnLSnapshot oldestSnapshot = pnlHistory.stream()
            .filter(s -> s.getTimestamp() >= oneDayAgo)
            .min(Comparator.comparingLong(PnLSnapshot::getTimestamp))
            .orElse(pnlHistory.get(0));
        
        return currentValue - oldestSnapshot.getTotalValue();
    }
    
    public double calculateTotalPnL() {
        return calculateTotalValue() - initialBalance;
    }
    
    public boolean deposit(double amount) {
        if (amount <= 0) return false;
        balance += amount;
        initialBalance += amount;
        lastUpdated = System.currentTimeMillis();
        return true;
    }
    
    public boolean withdraw(double amount) {
        if (amount <= 0 || amount > balance) return false;
        balance -= amount;
        initialBalance -= amount;
        lastUpdated = System.currentTimeMillis();
        return true;
    }
    
    public boolean openPosition(String symbol, double quantity, double entryPrice) {
        double cost = quantity * entryPrice;
        if (cost > balance) return false;
        
        balance -= cost;
        Position position = new Position(symbol, quantity, entryPrice);
        positions.add(position);
        lastUpdated = System.currentTimeMillis();
        return true;
    }
    
    public boolean closePosition(Position position, double exitPrice) {
        if (!positions.contains(position)) return false;
        
        double proceeds = position.getQuantity() * exitPrice;
        balance += proceeds;
        positions.remove(position);
        lastUpdated = System.currentTimeMillis();
        return true;
    }
    
    public void updatePositionPrices(Map<String, Double> currentPrices) {
        for (Position position : positions) {
            Double currentPrice = currentPrices.get(position.getSymbol());
            if (currentPrice != null) {
                position.setCurrentPrice(currentPrice);
            }
        }
        addPnLSnapshot();
        lastUpdated = System.currentTimeMillis();
    }
    
    public void addToWatchlist(String symbol) {
        watchlist.add(symbol);
    }
    
    public void removeFromWatchlist(String symbol) {
        watchlist.remove(symbol);
    }
    
    public boolean isInWatchlist(String symbol) {
        return watchlist.contains(symbol);
    }
    
    // Getters and setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public double getBalance() { return balance; }
    public void setBalance(double balance) { this.balance = balance; }
    
    public double getInitialBalance() { return initialBalance; }
    public void setInitialBalance(double initialBalance) { this.initialBalance = initialBalance; }
    
    public boolean isDemo() { return isDemo; }
    public void setDemo(boolean demo) { isDemo = demo; }
    
    public List<Position> getPositions() { return positions; }
    public void setPositions(List<Position> positions) { this.positions = positions; }
    
    public List<PnLSnapshot> getPnlHistory() { return pnlHistory; }
    public void setPnlHistory(List<PnLSnapshot> pnlHistory) { this.pnlHistory = pnlHistory; }
    
    public Set<String> getWatchlist() { return watchlist; }
    public void setWatchlist(Set<String> watchlist) { this.watchlist = watchlist; }
    
    public long getLastUpdated() { return lastUpdated; }
    public void setLastUpdated(long lastUpdated) { this.lastUpdated = lastUpdated; }
}

class Position {
    private String symbol;
    private double quantity;
    private double entryPrice;
    private double currentPrice;
    private long timestamp;
    
    public Position(String symbol, double quantity, double entryPrice) {
        this.symbol = symbol;
        this.quantity = quantity;
        this.entryPrice = entryPrice;
        this.currentPrice = entryPrice;
        this.timestamp = System.currentTimeMillis();
    }
    
    public Position() {}
    
    public double getCurrentValue() {
        return quantity * currentPrice;
    }
    
    public double getEntryValue() {
        return quantity * entryPrice;
    }
    
    public double getPnL() {
        return getCurrentValue() - getEntryValue();
    }
    
    public double getPnLPercentage() {
        return ((currentPrice - entryPrice) / entryPrice) * 100;
    }
    
    // Getters and setters
    public String getSymbol() { return symbol; }
    public void setSymbol(String symbol) { this.symbol = symbol; }
    
    public double getQuantity() { return quantity; }
    public void setQuantity(double quantity) { this.quantity = quantity; }
    
    public double getEntryPrice() { return entryPrice; }
    public void setEntryPrice(double entryPrice) { this.entryPrice = entryPrice; }
    
    public double getCurrentPrice() { return currentPrice; }
    public void setCurrentPrice(double currentPrice) { this.currentPrice = currentPrice; }
    
    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
}

class PnLSnapshot {
    private long timestamp;
    private double pnl;
    private double totalValue;
    
    public PnLSnapshot(long timestamp, double pnl, double totalValue) {
        this.timestamp = timestamp;
        this.pnl = pnl;
        this.totalValue = totalValue;
    }
    
    public PnLSnapshot() {}
    
    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    
    public double getPnl() { return pnl; }
    public void setPnl(double pnl) { this.pnl = pnl; }
    
    public double getTotalValue() { return totalValue; }
    public void setTotalValue(double totalValue) { this.totalValue = totalValue; }
}
