package com.expensetracker;

import android.content.Context;
import android.os.Build;

import java.util.ArrayList;
import java.util.List;

public class ExpenseManager {
    private static List<Expense> expenses = new ArrayList<>();
    private static GoogleSheetsService sheetsService;
    
    public static void initialize(Context context) {
        sheetsService = new GoogleSheetsService(context);
    }
    
    public static void addExpense(Expense expense, GoogleSheetsService.DataCallback callback) {
        expenses.add(expense);
        if (sheetsService != null) {
            sheetsService.saveExpense(expense, callback);
        }
    }
    
    public static void loadExpenses(GoogleSheetsService.DataCallback callback) {
        if (sheetsService != null) {
            sheetsService.loadExpenses(new GoogleSheetsService.DataCallback() {
                @Override
                public void onSuccess(List<Expense> loadedExpenses) {
                    expenses.clear();
                    expenses.addAll(loadedExpenses);
                    if (callback != null) callback.onSuccess(loadedExpenses);
                }
                
                @Override
                public void onError(String error) {
                    if (callback != null) callback.onError(error);
                }
            });
        }
    }
    
    public static List<Expense> getAllExpenses() {
        return new ArrayList<>(expenses);
    }
    
    public static double getTotalExpenses() {
        double total = 0;
        for (Expense expense : expenses) {
            total += expense.getAmount();
        }
        return total;
    }
    
    public static void deleteExpense(String id, GoogleSheetsService.DataCallback callback) {
        // Remove from local list
        for (int i = expenses.size() - 1; i >= 0; i--) {
            if (expenses.get(i).getId().equals(id)) {
                expenses.remove(i);
                break;
            }
        }
        
        // Delete from Google Sheets and local storage
        if (sheetsService != null) {
            sheetsService.deleteExpense(id, callback);
        } else if (callback != null) {
            callback.onSuccess(expenses);
        }
    }
    
    public static void deleteAllExpenses(GoogleSheetsService.DataCallback callback) {
        if (sheetsService != null) {
            sheetsService.deleteAllExpenses(new GoogleSheetsService.DataCallback() {
                @Override
                public void onSuccess(List<Expense> deletedExpenses) {
                    expenses.clear();
                    if (callback != null) callback.onSuccess(deletedExpenses);
                }
                
                @Override
                public void onError(String error) {
                    expenses.clear(); // Clear local anyway
                    if (callback != null) callback.onError(error);
                }
            });
        } else {
            expenses.clear();
            if (callback != null) callback.onSuccess(expenses);
        }
    }
}