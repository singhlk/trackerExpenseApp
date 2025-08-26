package com.expensetracker;

import android.animation.ObjectAnimator;
import android.os.Bundle;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.snackbar.Snackbar;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class AddExpenseActivity extends AppCompatActivity {
    private EditText titleEdit, amountEdit, descriptionEdit;
    private Spinner categorySpinner;
    private Button saveBtn;
    private ImageButton backBtn;
    private ProgressBar loadingBar;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_expense);
        
        initViews();
        setupSpinner();
        setupListeners();
        setupAnimations();
    }
    
    private void initViews() {
        titleEdit = findViewById(R.id.titleEdit);
        amountEdit = findViewById(R.id.amountEdit);
        descriptionEdit = findViewById(R.id.descriptionEdit);
        categorySpinner = findViewById(R.id.categorySpinner);
        saveBtn = findViewById(R.id.saveBtn);
        backBtn = findViewById(R.id.backBtn);
        loadingBar = findViewById(R.id.loadingBar);
    }
    
    private void setupSpinner() {
        String[] categories = {"🍽️ Food", "🚗 Transport", "🛍️ Shopping", "💵 Bills", "🎬 Entertainment", "🏥 Health", "💼 Other"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, categories);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        categorySpinner.setAdapter(adapter);
    }
    
    private void setupListeners() {
        saveBtn.setOnClickListener(v -> {
            animateButton(v);
            saveExpense();
        });
        backBtn.setOnClickListener(v -> finish());
    }
    
    private void setupAnimations() {
        View[] views = {titleEdit, amountEdit, categorySpinner, descriptionEdit, saveBtn};
        for (int i = 0; i < views.length; i++) {
            View view = views[i];
            view.setAlpha(0f);
            view.setTranslationX(100f);
            view.animate()
                .alpha(1f)
                .translationX(0f)
                .setDuration(500)
                .setStartDelay(i * 100)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();
        }
    }
    
    private void animateButton(View view) {
        ObjectAnimator.ofFloat(view, "rotation", 0f, 360f)
            .setDuration(600)
            .start();
    }
    
    private void saveExpense() {
        String title = titleEdit.getText().toString().trim();
        String amountStr = amountEdit.getText().toString().trim();
        String description = descriptionEdit.getText().toString().trim();
        String category = categorySpinner.getSelectedItem().toString();
        
        if (title.isEmpty() || amountStr.isEmpty()) {
            Snackbar.make(findViewById(android.R.id.content), "Title and amount are required", Snackbar.LENGTH_SHORT).show();
            return;
        }
        
        try {
            double amount = Double.parseDouble(amountStr);
            String date = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date());
            
            loadingBar.setVisibility(View.VISIBLE);
            saveBtn.setEnabled(false);
            
            Expense expense = new Expense(title, amount, category, date, description);
            ExpenseManager.addExpense(expense, new GoogleSheetsService.DataCallback() {
                @Override
                public void onSuccess(java.util.List<Expense> expenses) {
                    runOnUiThread(() -> {
                        loadingBar.setVisibility(View.GONE);
                        Snackbar.make(findViewById(android.R.id.content), "✨ Expense saved successfully!", Snackbar.LENGTH_SHORT).show();
                        finish();
                    });
                }
                
                @Override
                public void onError(String error) {
                    runOnUiThread(() -> {
                        loadingBar.setVisibility(View.GONE);
                        saveBtn.setEnabled(true);
                        Snackbar.make(findViewById(android.R.id.content), "Error saving expense", Snackbar.LENGTH_SHORT).show();
                    });
                }
            });
        } catch (NumberFormatException e) {
            Snackbar.make(findViewById(android.R.id.content), "Please enter a valid amount", Snackbar.LENGTH_SHORT).show();
        }
    }
}