package com.vitalsoft.traderocker;
import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import java.io.*;
import java.net.*;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import javax.swing.SwingWorker;

public class CryptoAPI {
    private static final String COINGECKO_BASE_URL = "https://api.coingecko.com/api/v3";
    private static final int CACHE_DURATION_MS = 60000; // 1 minute
    
    private HttpClient httpClient;
    private Gson gson;
    private Map<String, CachedData<List<CryptoData>>> marketDataCache;
    private Map<String, CachedData<List<double[]>>> chartDataCache;
    
    public CryptoAPI() {
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
        this.gson = new Gson();
        this.marketDataCache = new ConcurrentHashMap<>();
        this.chartDataCache = new ConcurrentHashMap<>();
    }
    
    public void fetchMarketDataAsync(int limit, MarketDataCallback callback) {
        SwingWorker<List<CryptoData>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<CryptoData> doInBackground() throws Exception {
                return fetchMarketData(limit);
            }
            
            @Override
            protected void done() {
                try {
                    callback.onSuccess(get());
                } catch (Exception e) {
                    callback.onError(e);
                }
            }
        };
        worker.execute();
    }
    
    public List<CryptoData> fetchMarketData(int limit) throws Exception {
        String cacheKey = "market_" + limit;
        
        // Check cache
        CachedData<List<CryptoData>> cached = marketDataCache.get(cacheKey);
        if (cached != null && !cached.isExpired()) {
            return cached.getData();
        }
        
        String url = String.format(
            "%s/coins/markets?vs_currency=usd&order=market_cap_desc&per_page=%d&page=1&sparkline=false&price_change_percentage=24h",
            COINGECKO_BASE_URL, limit
        );
        
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(url))
            .header("Accept", "application/json")
            .GET()
            .build();
        
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        
        if (response.statusCode() != 200) {
            throw new Exception("API request failed with status: " + response.statusCode());
        }
        
        List<CryptoData> data = gson.fromJson(
            response.body(),
            new TypeToken<List<CryptoData>>(){}.getType()
        );
        
        // Normalize data
        for (CryptoData crypto : data) {
            crypto.normalizeFromCoinGecko();
        }
        
        // Cache the result
        marketDataCache.put(cacheKey, new CachedData<>(data, CACHE_DURATION_MS));
        
        return data;
    }
    
    public void fetchChartDataAsync(String coinId, int days, ChartDataCallback callback) {
        SwingWorker<List<double[]>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<double[]> doInBackground() throws Exception {
                return fetchChartData(coinId, days);
            }
            
            @Override
            protected void done() {
                try {
                    callback.onSuccess(get());
                } catch (Exception e) {
                    callback.onError(e);
                }
            }
        };
        worker.execute();
    }
    
    public List<double[]> fetchChartData(String coinId, int days) throws Exception {
        String cacheKey = coinId + "_" + days;
        
        // Check cache
        CachedData<List<double[]>> cached = chartDataCache.get(cacheKey);
        if (cached != null && !cached.isExpired()) {
            return cached.getData();
        }
        
        String url = String.format(
            "%s/coins/%s/market_chart?vs_currency=usd&days=%d",
            COINGECKO_BASE_URL, coinId, days
        );
        
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(url))
            .header("Accept", "application/json")
            .GET()
            .build();
        
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        
        if (response.statusCode() != 200) {
            throw new Exception("API request failed with status: " + response.statusCode());
        }
        
        JsonObject jsonObject = gson.fromJson(response.body(), JsonObject.class);
        JsonArray prices = jsonObject.getAsJsonArray("prices");
        
        List<double[]> chartData = new ArrayList<>();
        for (JsonElement element : prices) {
            JsonArray point = element.getAsJsonArray();
            double[] dataPoint = new double[2];
            dataPoint[0] = point.get(0).getAsDouble(); // timestamp
            dataPoint[1] = point.get(1).getAsDouble(); // price
            chartData.add(dataPoint);
        }
        
        // Cache the result
        chartDataCache.put(cacheKey, new CachedData<>(chartData, CACHE_DURATION_MS));
        
        return chartData;
    }
    
    public void fetchCurrentPriceAsync(String coinId, PriceCallback callback) {
        SwingWorker<Double, Void> worker = new SwingWorker<>() {
            @Override
            protected Double doInBackground() throws Exception {
                return fetchCurrentPrice(coinId);
            }
            
            @Override
            protected void done() {
                try {
                    callback.onSuccess(get());
                } catch (Exception e) {
                    callback.onError(e);
                }
            }
        };
        worker.execute();
    }
    
    public double fetchCurrentPrice(String coinId) throws Exception {
        String url = String.format(
            "%s/simple/price?ids=%s&vs_currencies=usd",
            COINGECKO_BASE_URL, coinId
        );
        
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(url))
            .header("Accept", "application/json")
            .GET()
            .build();
        
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        
        if (response.statusCode() != 200) {
            throw new Exception("API request failed with status: " + response.statusCode());
        }
        
        JsonObject jsonObject = gson.fromJson(response.body(), JsonObject.class);
        return jsonObject.getAsJsonObject(coinId).get("usd").getAsDouble();
    }
    
    public interface MarketDataCallback {
        void onSuccess(List<CryptoData> data);
        void onError(Exception e);
    }
    
    public interface ChartDataCallback {
        void onSuccess(List<double[]> data);
        void onError(Exception e);
    }
    
    public interface PriceCallback {
        void onSuccess(double price);
        void onError(Exception e);
    }
    
    private static class CachedData<T> {
        private final T data;
        private final long timestamp;
        private final long duration;
        
        public CachedData(T data, long duration) {
            this.data = data;
            this.timestamp = System.currentTimeMillis();
            this.duration = duration;
        }
        
        public T getData() {
            return data;
        }
        
        public boolean isExpired() {
            return System.currentTimeMillis() - timestamp > duration;
        }
    }
}
