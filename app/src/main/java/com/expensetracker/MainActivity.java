package com.expensetracker;

import android.animation.ObjectAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

public class MainActivity extends AppCompatActivity {
    private TextView totalAmount;
    private ProgressBar loadingBar;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        
        ExpenseManager.initialize(this);
        
        CardView addExpenseCard = findViewById(R.id.addExpenseCard);
        CardView viewExpensesCard = findViewById(R.id.viewExpensesCard);
        totalAmount = findViewById(R.id.totalAmount);
        loadingBar = findViewById(R.id.loadingBar);
        
        setupAnimations(addExpenseCard, viewExpensesCard);
        loadData();
        
        addExpenseCard.setOnClickListener(v -> {
            animateClick(v);
            startActivity(new Intent(this, AddExpenseActivity.class));
        });
        
        viewExpensesCard.setOnClickListener(v -> {
            animateClick(v);
            startActivity(new Intent(this, ExpenseListActivity.class));
        });
    }
    
    private void setupAnimations(View... views) {
        for (int i = 0; i < views.length; i++) {
            View view = views[i];
            view.setAlpha(0f);
            view.setTranslationY(100f);
            view.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(600)
                .setStartDelay(i * 150)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();
        }
    }
    
    private void animateClick(View view) {
        view.animate()
            .scaleX(0.95f)
            .scaleY(0.95f)
            .setDuration(100)
            .withEndAction(() -> 
                view.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(100)
                    .start()
            ).start();
    }
    
    private void loadData() {
        loadingBar.setVisibility(View.VISIBLE);
        ExpenseManager.loadExpenses(new GoogleSheetsService.DataCallback() {
            @Override
            public void onSuccess(java.util.List<Expense> expenses) {
                runOnUiThread(() -> {
                    loadingBar.setVisibility(View.GONE);
                    updateTotal();
                });
            }
            
            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    loadingBar.setVisibility(View.GONE);
                    updateTotal();
                });
            }
        });
    }
    
    private void updateTotal() {
        double total = ExpenseManager.getTotalExpenses();
        totalAmount.setText("₹" + String.format("%.2f", total));
        
        ObjectAnimator animator = ObjectAnimator.ofFloat(totalAmount, "alpha", 0f, 1f);
        animator.setDuration(500);
        animator.start();
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        updateTotal();
    }
}