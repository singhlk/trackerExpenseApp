package com.expensetracker;

import android.animation.ObjectAnimator;
import android.os.Bundle;
import android.view.View;
import android.view.Menu;
import android.view.MenuItem;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import java.util.List;
import java.util.ArrayList;
import android.widget.Toast;

public class ExpenseListActivity extends AppCompatActivity {
    private ListView expenseListView;
    private TextView totalText, emptyText;
    private ImageButton backBtn, deleteAllBtn;
    private ProgressBar loadingBar;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_expense_list);
        
        initViews();
        setupListeners();
        loadExpenses();
    }
    
    private void initViews() {
        expenseListView = findViewById(R.id.expenseListView);
        totalText = findViewById(R.id.totalText);
        emptyText = findViewById(R.id.emptyText);
        backBtn = findViewById(R.id.backBtn);
        deleteAllBtn = findViewById(R.id.deleteAllBtn);
        loadingBar = findViewById(R.id.loadingBar);
    }
    
    private void setupListeners() {
        backBtn.setOnClickListener(v -> finish());
        deleteAllBtn.setOnClickListener(v -> showDeleteAllDialog());
        
        // Remove long press listener as we now use delete buttons
    }
    
    private void showDeleteDialog(Expense expense) {
        new androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("🗑️ Delete Expense")
            .setMessage("Delete '" + expense.getTitle() + "'?")
            .setPositiveButton("Delete", (dialog, which) -> {
                loadingBar.setVisibility(View.VISIBLE);
                
                ExpenseManager.deleteExpense(expense.getId(), new GoogleSheetsService.DataCallback() {
                    @Override
                    public void onSuccess(java.util.List<Expense> expenses) {
                        runOnUiThread(() -> {
                            loadingBar.setVisibility(View.GONE);
                            loadExpenses();
                            Toast.makeText(ExpenseListActivity.this, "Expense deleted", Toast.LENGTH_SHORT).show();
                        });
                    }
                    
                    @Override
                    public void onError(String error) {
                        runOnUiThread(() -> {
                            loadingBar.setVisibility(View.GONE);
                            loadExpenses();
                            Toast.makeText(ExpenseListActivity.this, "Delete failed: " + error, Toast.LENGTH_SHORT).show();
                        });
                    }
                });
            })
            .setNegativeButton("Cancel", null)
            .show();
    }
    
    private void loadExpenses() {
        loadingBar.setVisibility(View.VISIBLE);
        
        ExpenseManager.loadExpenses(new GoogleSheetsService.DataCallback() {
            @Override
            public void onSuccess(List<Expense> expenses) {
                runOnUiThread(() -> {
                    loadingBar.setVisibility(View.GONE);
                    updateUI(expenses);
                });
            }
            
            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    loadingBar.setVisibility(View.GONE);
                    updateUI(ExpenseManager.getAllExpenses());
                });
            }
        });
    }
    
    private void updateUI(List<Expense> expenses) {
        if (expenses.isEmpty()) {
            totalText.setText("₹0.00");
            expenseListView.setVisibility(View.GONE);
            emptyText.setVisibility(View.VISIBLE);
            animateView(emptyText);
        } else {
            emptyText.setVisibility(View.GONE);
            expenseListView.setVisibility(View.VISIBLE);
            
            double total = ExpenseManager.getTotalExpenses();
            totalText.setText("₹" + String.format("%.2f", total));
            
            ExpenseAdapter adapter = new ExpenseAdapter(this, expenses);
            adapter.setOnDeleteClickListener(expense -> showDeleteDialog(expense));
            expenseListView.setAdapter(adapter);
            
            animateView(totalText);
            animateView(expenseListView);
        }
    }
    
    private void animateView(View view) {
        view.setAlpha(0f);
        view.animate()
            .alpha(1f)
            .setDuration(500)
            .setInterpolator(new AccelerateDecelerateInterpolator())
            .start();
    }
    

    private void showDeleteAllDialog() {
        new androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("🗑️ Delete All Expenses")
            .setMessage("Are you sure you want to delete ALL expenses? This cannot be undone.")
            .setPositiveButton("Delete All", (dialog, which) -> {
                loadingBar.setVisibility(View.VISIBLE);
                deleteAllBtn.setEnabled(false);
                
                ExpenseManager.deleteAllExpenses(new GoogleSheetsService.DataCallback() {
                    @Override
                    public void onSuccess(java.util.List<Expense> expenses) {
                        runOnUiThread(() -> {
                            loadingBar.setVisibility(View.GONE);
                            deleteAllBtn.setEnabled(true);
                            updateUI(new ArrayList<>());
                            Toast.makeText(ExpenseListActivity.this, "All expenses deleted", Toast.LENGTH_SHORT).show();
                        });
                    }
                    
                    @Override
                    public void onError(String error) {
                        runOnUiThread(() -> {
                            loadingBar.setVisibility(View.GONE);
                            deleteAllBtn.setEnabled(true);
                            updateUI(ExpenseManager.getAllExpenses());
                            Toast.makeText(ExpenseListActivity.this, "Delete all completed", Toast.LENGTH_SHORT).show();
                        });
                    }
                });
            })
            .setNegativeButton("Cancel", null)
            .show();
    }
}