package com.example.borrowbuddy;

import android.graphics.Color;
import android.graphics.Paint;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class BorrowAdapter extends RecyclerView.Adapter<BorrowAdapter.ViewHolder> {

    public interface OnItemActionListener {
        void onToggleReturn(BorrowItem item);
        void onEdit(BorrowItem item);
        void onDelete(BorrowItem item);
    }

    private final List<BorrowItem> itemList;
    private final OnItemActionListener listener;

    public BorrowAdapter(List<BorrowItem> itemList, OnItemActionListener listener) {
        this.itemList = itemList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_borrow, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        BorrowItem item = itemList.get(position);

        holder.tvItemName.setText(item.getItemName());
        holder.tvDueDate.setText("Due: " + item.getDueDate());

        if (!TextUtils.isEmpty(item.getNotes())) {
            holder.tvNotes.setVisibility(View.VISIBLE);
            holder.tvNotes.setText("Note: " + item.getNotes());
        } else {
            holder.tvNotes.setVisibility(View.GONE);
        }

        if ("LENT".equals(item.getType())) {
            holder.tvItemType.setText("LENT");
            holder.tvItemType.setBackgroundColor(Color.parseColor("#E3F2FD"));
            holder.tvItemType.setTextColor(Color.parseColor("#1565C0"));
            holder.tvPersonName.setText("To: " + item.getPersonName());
        } else {
            holder.tvItemType.setText("BORROWED");
            holder.tvItemType.setBackgroundColor(Color.parseColor("#FFF3E0"));
            holder.tvItemType.setTextColor(Color.parseColor("#E65100"));
            holder.tvPersonName.setText("From: " + item.getPersonName());
        }

        boolean isReturned = "RETURNED".equals(item.getStatus());
        holder.tvItemStatus.setText(item.getStatus());
        holder.tvItemStatus.setTextColor(isReturned ? Color.parseColor("#2E7D32") : Color.parseColor("#C62828"));
        holder.btnToggleReturn.setText(isReturned ? "Undo" : "Return");

        if (isReturned) {
            holder.tvItemName.setPaintFlags(holder.tvItemName.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            holder.itemView.setAlpha(0.65f);
        } else {
            holder.tvItemName.setPaintFlags(holder.tvItemName.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
            holder.itemView.setAlpha(1.0f);
        }

        holder.btnToggleReturn.setOnClickListener(v -> listener.onToggleReturn(item));
        holder.btnEditItem.setOnClickListener(v -> listener.onEdit(item));
        holder.btnDeleteItem.setOnClickListener(v -> listener.onDelete(item));
        holder.itemView.setOnClickListener(v -> listener.onEdit(item));
    }

    @Override
    public int getItemCount() {
        return itemList.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvItemType, tvItemStatus, tvItemName, tvPersonName, tvDueDate, tvNotes;
        Button btnToggleReturn;
        ImageButton btnEditItem, btnDeleteItem;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvItemType = itemView.findViewById(R.id.tvItemType);
            tvItemStatus = itemView.findViewById(R.id.tvItemStatus);
            tvItemName = itemView.findViewById(R.id.tvItemName);
            tvPersonName = itemView.findViewById(R.id.tvPersonName);
            tvDueDate = itemView.findViewById(R.id.tvDueDate);
            tvNotes = itemView.findViewById(R.id.tvNotes);
            btnToggleReturn = itemView.findViewById(R.id.btnToggleReturn);
            btnEditItem = itemView.findViewById(R.id.btnEditItem);
            btnDeleteItem = itemView.findViewById(R.id.btnDeleteItem);
        }
    }
}
