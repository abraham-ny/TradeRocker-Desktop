package com.vitalsoft.traderocker;

import com.google.gson.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public class AccountManager {
    private static final String ACCOUNTS_DIR = "accounts";
    private List<Account> accounts;
    private Account currentAccount;
    private Gson gson;
    
    public AccountManager() {
        this.accounts = new ArrayList<>();
        this.gson = new GsonBuilder()
            .setPrettyPrinting()
            .create();
        
        // Create accounts directory if it doesn't exist
        try {
            Files.createDirectories(Paths.get(ACCOUNTS_DIR));
        } catch (IOException e) {
            e.printStackTrace();
        }
        
        loadAllAccounts();
    }
    
    public Account createAccount(String name, double balance, boolean isDemo) {
        Account account = new Account(name, balance, isDemo);
        accounts.add(account);
        saveAccount(account);
        return account;
    }
    
    public void saveAccount(Account account) {
        try {
            String filename = ACCOUNTS_DIR + "/" + account.getId() + ".json";
            String json = gson.toJson(account);
            Files.write(Paths.get(filename), json.getBytes());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    
    public void saveAllAccounts() {
        for (Account account : accounts) {
            saveAccount(account);
        }
    }
    
    public void loadAllAccounts() {
        accounts.clear();
        
        File accountsDir = new File(ACCOUNTS_DIR);
        if (!accountsDir.exists()) {
            return;
        }
        
        File[] files = accountsDir.listFiles((dir, name) -> name.endsWith(".json"));
        if (files == null) {
            return;
        }
        
        for (File file : files) {
            try {
                String json = new String(Files.readAllBytes(file.toPath()));
                Account account = gson.fromJson(json, Account.class);
                accounts.add(account);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }
    
    public void deleteAccount(Account account) {
        accounts.remove(account);
        try {
            String filename = ACCOUNTS_DIR + "/" + account.getId() + ".json";
            Files.deleteIfExists(Paths.get(filename));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    
    public List<Account> getAccounts() {
        return accounts;
    }
    
    public Account getCurrentAccount() {
        return currentAccount;
    }
    
    public void setCurrentAccount(Account account) {
        this.currentAccount = account;
    }
}
