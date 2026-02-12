package com.vitalsoft.traderocker;
import com.google.gson.annotations.SerializedName;

public class CryptoData {
    private String id;
    private String symbol;
    private String name;
    private double currentPrice;
    private double marketCap;
    private double totalVolume;
    private double priceChangePercentage24h;
    private double high24h;
    private double low24h;
    private String image;
    
    // For CoinGecko API
    @SerializedName("price_change_percentage_24h")
    private Double priceChange24h;
    
    @SerializedName("current_price")
    private Double price;
    
    @SerializedName("market_cap")
    private Double mCap;
    
    @SerializedName("total_volume")
    private Double volume;
    
    @SerializedName("high_24h")
    private Double high;
    
    @SerializedName("low_24h")
    private Double low;
    
    public CryptoData() {}
    
    public CryptoData(String id, String symbol, String name) {
        this.id = id;
        this.symbol = symbol;
        this.name = name;
    }
    
    public void normalizeFromCoinGecko() {
        if (price != null) this.currentPrice = price;
        if (priceChange24h != null) this.priceChangePercentage24h = priceChange24h;
        if (mCap != null) this.marketCap = mCap;
        if (volume != null) this.totalVolume = volume;
        if (high != null) this.high24h = high;
        if (low != null) this.low24h = low;
    }
    
    // Getters and setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    
    public String getSymbol() { return symbol != null ? symbol.toUpperCase() : ""; }
    public void setSymbol(String symbol) { this.symbol = symbol; }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public double getCurrentPrice() { return currentPrice; }
    public void setCurrentPrice(double currentPrice) { this.currentPrice = currentPrice; }
    
    public double getMarketCap() { return marketCap; }
    public void setMarketCap(double marketCap) { this.marketCap = marketCap; }
    
    public double getTotalVolume() { return totalVolume; }
    public void setTotalVolume(double totalVolume) { this.totalVolume = totalVolume; }
    
    public double getPriceChangePercentage24h() { return priceChangePercentage24h; }
    public void setPriceChangePercentage24h(double priceChangePercentage24h) { 
        this.priceChangePercentage24h = priceChangePercentage24h; 
    }
    
    public double getHigh24h() { return high24h; }
    public void setHigh24h(double high24h) { this.high24h = high24h; }
    
    public double getLow24h() { return low24h; }
    public void setLow24h(double low24h) { this.low24h = low24h; }
    
    public String getImage() { return image; }
    public void setImage(String image) { this.image = image; }
    
    public boolean isPositiveChange() {
        return priceChangePercentage24h >= 0;
    }
}
