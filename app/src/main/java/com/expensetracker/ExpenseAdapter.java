package com.expensetracker;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;
import android.widget.ImageButton;
import java.util.List;

public class ExpenseAdapter extends BaseAdapter {
    private Context context;
    private List<Expense> expenses;
    private LayoutInflater inflater;
    private OnDeleteClickListener deleteListener;

    public interface OnDeleteClickListener {
        void onDeleteClick(Expense expense);
    }

    public ExpenseAdapter(Context context, List<Expense> expenses) {
        this.context = context;
        this.expenses = expenses;
        this.inflater = LayoutInflater.from(context);
    }

    public void setOnDeleteClickListener(OnDeleteClickListener listener) {
        this.deleteListener = listener;
    }

    @Override
    public int getCount() {
        return expenses.size();
    }

    @Override
    public Object getItem(int position) {
        return expenses.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.expense_item, parent, false);
        }

        Expense expense = expenses.get(position);
        
        TextView titleText = convertView.findViewById(R.id.expenseTitle);
        TextView categoryText = convertView.findViewById(R.id.expenseCategory);
        TextView descriptionText = convertView.findViewById(R.id.expenseDescription);
        TextView amountText = convertView.findViewById(R.id.expenseAmount);
        ImageButton deleteBtn = convertView.findViewById(R.id.deleteBtn);

        titleText.setText(expense.getTitle());
        categoryText.setText(expense.getCategory() + " • " + expense.getDate());
        amountText.setText("₹" + String.format("%.2f", expense.getAmount()));
        
        if (expense.getDescription() != null && !expense.getDescription().trim().isEmpty()) {
            descriptionText.setText(expense.getDescription());
            descriptionText.setVisibility(android.view.View.VISIBLE);
        } else {
            descriptionText.setVisibility(android.view.View.GONE);
        }

        deleteBtn.setOnClickListener(v -> {
            if (deleteListener != null) {
                deleteListener.onDeleteClick(expense);
            }
        });
        
        // Add subtle animation
        convertView.setAlpha(0.8f);
        convertView.animate().alpha(1f).setDuration(200).start();

        return convertView;
    }
}