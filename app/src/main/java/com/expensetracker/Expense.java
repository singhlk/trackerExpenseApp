package com.expensetracker;

public class Expense {
    private String id;
    private String title;
    private double amount;
    private String category;
    private String date;
    private String description;
    
    public Expense(String title, double amount, String category, String date, String description) {
        this.id = java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        this.title = title;
        this.amount = amount;
        this.category = category;
        this.date = date;
        this.description = description;
    }
    
    public Expense(String id, String title, double amount, String category, String date, String description) {
        this.id = id;
        this.title = title;
        this.amount = amount;
        this.category = category;
        this.date = date;
        this.description = description;
    }
    
    public String getId() { return id; }
    public String getTitle() { return title; }
    public double getAmount() { return amount; }
    public String getCategory() { return category; }
    public String getDate() { return date; }
    public String getDescription() { return description; }
}