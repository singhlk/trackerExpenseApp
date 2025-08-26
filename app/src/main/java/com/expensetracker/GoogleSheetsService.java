package com.expensetracker;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.concurrent.Executors;
import android.util.Log;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class GoogleSheetsService {
    // Replace with your Apps Script web app URL
    private static final String WEB_APP_URL = "https://script.google.com/macros/s/AKfycbydyDS6nBdxWxKV7K7pAWIQQe1JgmUol5XuJWCVo0gku4xid84mfyS-I2sm0HpjSqHhBA/exec";
    
    private Context context;
    private SharedPreferences prefs;
    private String deviceId;
    
    public GoogleSheetsService(Context context) {
        this.context = context;
        this.prefs = context.getSharedPreferences("expense_prefs", Context.MODE_PRIVATE);
        this.deviceId = getDeviceId();
    }
    
    private String getDeviceId() {
        String id = prefs.getString("device_id", null);
        if (id == null) {
            // Generate unique ID with timestamp for better uniqueness
            id = "USER_" + System.currentTimeMillis() + "_" + 
                java.util.UUID.randomUUID().toString().substring(0, 6).toUpperCase();
            prefs.edit().putString("device_id", id).apply();
            Log.i("GoogleSheetsService", "Generated new device ID: " + id);
        } else {
            Log.i("GoogleSheetsService", "Using existing device ID: " + id);
        }
        return id;
    }
    
    public interface DataCallback {
        void onSuccess(List<Expense> expenses);
        void onError(String error);
    }
    
    public void saveExpense(Expense expense, DataCallback callback) {
        saveExpenseLocally(expense);
        
        Executors.newSingleThreadExecutor().execute(() -> {
            postToAppsScript(expense);
            if (callback != null) {
                callback.onSuccess(getLocalExpenses());
            }
        });
    }
    
    public void loadExpenses(DataCallback callback) {
        List<Expense> localExpenses = getLocalExpenses();
        
        Executors.newSingleThreadExecutor().execute(() -> {
            List<Expense> sheetExpenses = getFromAppsScript();
            if (sheetExpenses != null && !sheetExpenses.isEmpty()) {
                syncExpenses(sheetExpenses);
                if (callback != null) callback.onSuccess(sheetExpenses);
            } else {
                if (callback != null) callback.onSuccess(localExpenses);
            }
        });
    }
    
    private void saveExpenseLocally(Expense expense) {
        try {
            String existingData = prefs.getString("expenses", "[]");
            JSONArray expensesArray = new JSONArray(existingData);
            
            JSONObject expenseObj = new JSONObject();
            expenseObj.put("id", expense.getId());
            expenseObj.put("title", expense.getTitle());
            expenseObj.put("amount", expense.getAmount());
            expenseObj.put("category", expense.getCategory());
            expenseObj.put("date", expense.getDate());
            expenseObj.put("description", expense.getDescription());
            
            expensesArray.put(expenseObj);
            prefs.edit().putString("expenses", expensesArray.toString()).apply();
        } catch (Exception e) {
            Log.e("GoogleSheetsService", "Error saving expense", e);
        }
    }
    
    private List<Expense> getLocalExpenses() {
        List<Expense> expenses = new ArrayList<>();
        try {
            String data = prefs.getString("expenses", "[]");
            JSONArray expensesArray = new JSONArray(data);
            
            for (int i = 0; i < expensesArray.length(); i++) {
                JSONObject obj = expensesArray.getJSONObject(i);
                Expense expense = new Expense(
                    obj.getString("id"),
                    obj.getString("title"),
                    obj.getDouble("amount"),
                    obj.getString("category"),
                    obj.getString("date"),
                    obj.getString("description")
                );
                expenses.add(expense);
            }
        } catch (Exception e) {
            Log.e("GoogleSheetsService", "Error loading expenses", e);
        }
        return expenses;
    }
    
    public void deleteExpense(String id, DataCallback callback) {
        Log.i("GoogleSheetsService", "Deleting expense with ID: " + id);
        
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                // Delete from local storage
                String existingData = prefs.getString("expenses", "[]");
                JSONArray expensesArray = new JSONArray(existingData);
                JSONArray newArray = new JSONArray();
                
                for (int i = 0; i < expensesArray.length(); i++) {
                    JSONObject obj = expensesArray.getJSONObject(i);
                    if (!obj.getString("id").equals(id)) {
                        newArray.put(obj);
                    }
                }
                
                prefs.edit().putString("expenses", newArray.toString()).apply();
                
                // Delete from Google Sheets
                boolean success = deleteFromAppsScript(id);
                
                if (callback != null) {
                    List<Expense> updatedExpenses = getLocalExpenses();
                    if (success) {
                        callback.onSuccess(updatedExpenses);
                    } else {
                        callback.onError("Failed to delete from server");
                    }
                }
            } catch (Exception e) {
                Log.e("GoogleSheetsService", "Error deleting expense", e);
                if (callback != null) {
                    callback.onError(e.getMessage());
                }
            }
        });
    }
    
    public void deleteAllExpenses(DataCallback callback) {
        Log.i("GoogleSheetsService", "Deleting all expenses");
        
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                // Get current expenses first
                List<Expense> currentExpenses = getLocalExpenses();
                
                // Delete each expense individually from server
                boolean allSuccess = true;
                for (Expense expense : currentExpenses) {
                    boolean success = deleteFromAppsScript(expense.getId());
                    if (!success) {
                        allSuccess = false;
                    }
                }
                
                // Clear local storage
                prefs.edit().putString("expenses", "[]").apply();
                
                if (callback != null) {
                    if (allSuccess) {
                        callback.onSuccess(new ArrayList<>());
                    } else {
                        callback.onError("Some expenses failed to delete from server");
                    }
                }
            } catch (Exception e) {
                Log.e("GoogleSheetsService", "Error deleting all expenses", e);
                if (callback != null) {
                    callback.onError(e.getMessage());
                }
            }
        });
    }
    
    private boolean postToAppsScript(Expense expense) {
        try {
            JSONObject data = new JSONObject();
            data.put("action", "add");
            data.put("deviceId", deviceId);
            data.put("id", expense.getId());
            data.put("title", expense.getTitle());
            data.put("amount", expense.getAmount());
            data.put("category", expense.getCategory());
            data.put("date", expense.getDate());
            data.put("description", expense.getDescription());
            data.put("status", "active");
            
            Log.i("GoogleSheetsService", "Sending expense: " + data.toString());
            return makePostRequest(WEB_APP_URL, data.toString());
        } catch (Exception e) {
            Log.e("GoogleSheetsService", "Error posting to Apps Script", e);
            return false;
        }
    }
    
    private List<Expense> getFromAppsScript() {
        try {
            String response = makeGetRequest(WEB_APP_URL + "?deviceId=" + deviceId);
            if (response != null) {
                return parseAppsScriptResponse(response);
            }
        } catch (Exception e) {
            Log.e("GoogleSheetsService", "Error getting from Apps Script", e);
        }
        return new ArrayList<>();
    }
    
    private boolean deleteFromAppsScript(String expenseId) {
        try {
            JSONObject data = new JSONObject();
            data.put("action", "delete");
            data.put("deviceId", deviceId);
            data.put("id", expenseId);
            
            Log.i("GoogleSheetsService", "Deleting expense: " + data.toString());
            return makePostRequest(WEB_APP_URL, data.toString());
        } catch (Exception e) {
            Log.e("GoogleSheetsService", "Error deleting from Apps Script", e);
            return false;
        }
    }
    
    private boolean deleteAllFromAppsScript() {
        try {
            JSONObject data = new JSONObject();
            data.put("action", "markAllDeleted");
            data.put("deviceId", deviceId);
            data.put("status", "deleted");
            
            Log.i("GoogleSheetsService", "Marking all expenses as deleted: " + data.toString());
            return makePostRequest(WEB_APP_URL, data.toString());
        } catch (Exception e) {
            Log.e("GoogleSheetsService", "Error marking all expenses as deleted", e);
            return false;
        }
    }
    
    private String makeGetRequest(String urlString) {
        try {
            URL url = new URL(urlString);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            
            BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            reader.close();
            return response.toString();
        } catch (Exception e) {
            Log.e("GoogleSheetsService", "GET request failed", e);
            return null;
        }
    }
    
    private boolean makePostRequest(String urlString, String jsonBody) {
        try {
            URL url = new URL(urlString);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setDoOutput(true);
            
            OutputStreamWriter writer = new OutputStreamWriter(conn.getOutputStream());
            writer.write(jsonBody);
            writer.flush();
            writer.close();
            
            int responseCode = conn.getResponseCode();
            Log.i("GoogleSheetsService", "POST response code: " + responseCode);
            return responseCode == 200;
        } catch (Exception e) {
            Log.e("GoogleSheetsService", "POST request failed", e);
            return false;
        }
    }
    
    private List<Expense> parseAppsScriptResponse(String response) {
        List<Expense> expenses = new ArrayList<>();
        try {
            JSONArray jsonArray = new JSONArray(response);
            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject obj = jsonArray.getJSONObject(i);
                
                // Skip deleted records
                if ("deleted".equals(obj.optString("status", "active"))) {
                    continue;
                }
                
                // Handle amount conversion safely
                double amount = 0.0;
                try {
                    if (obj.has("amount")) {
                        Object amountObj = obj.get("amount");
                        if (amountObj instanceof String) {
                            String amountStr = (String) amountObj;
                            if (!amountStr.trim().isEmpty()) {
                                amount = Double.parseDouble(amountStr);
                            }
                        } else {
                            amount = obj.getDouble("amount");
                        }
                    }
                } catch (Exception e) {
                    amount = 0.0;
                }
                
                // Skip zero amounts
                if (amount <= 0) {
                    continue;
                }
                
                Expense expense = new Expense(
                    obj.optString("id", ""),
                    obj.optString("title", ""),
                    amount,
                    obj.optString("category", ""),
                    obj.optString("date", ""),
                    obj.optString("description", "")
                );
                expenses.add(expense);
            }
        } catch (Exception e) {
            Log.e("GoogleSheetsService", "Error parsing Apps Script response", e);
        }
        return expenses;
    }
    
    private void syncExpenses(List<Expense> sheetExpenses) {
        try {
            JSONArray expensesArray = new JSONArray();
            for (Expense expense : sheetExpenses) {
                JSONObject expenseObj = new JSONObject();
                expenseObj.put("id", expense.getId());
                expenseObj.put("title", expense.getTitle());
                expenseObj.put("amount", expense.getAmount());
                expenseObj.put("category", expense.getCategory());
                expenseObj.put("date", expense.getDate());
                expenseObj.put("description", expense.getDescription());
                expensesArray.put(expenseObj);
            }
            prefs.edit().putString("expenses", expensesArray.toString()).apply();
        } catch (Exception e) {
            Log.e("GoogleSheetsService", "Error syncing expenses", e);
        }
    }
}