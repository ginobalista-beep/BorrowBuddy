package com.example.borrowbuddy;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class MainActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private TextView tvUserEmail, tvEmptyState;
    private RecyclerView rvItems;
    private BorrowAdapter adapter;

    private final List<BorrowItem> allItems = new ArrayList<>();
    private final List<BorrowItem> filteredItems = new ArrayList<>();
    private String currentFilter = "ALL"; // "ALL", "LENT", "BORROWED", "HISTORY"

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            goToLogin();
            return;
        }

        tvUserEmail = findViewById(R.id.tvUserEmail);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        rvItems = findViewById(R.id.rvItems);
        Button btnLogout = findViewById(R.id.btnLogout);
        ChipGroup chipGroupFilter = findViewById(R.id.chipGroupFilter);
        FloatingActionButton fabAddItem = findViewById(R.id.fabAddItem);

        tvUserEmail.setText(user.getEmail());

        // Setup RecyclerView
        rvItems.setLayoutManager(new LinearLayoutManager(this));
        adapter = new BorrowAdapter(filteredItems, new BorrowAdapter.OnItemActionListener() {
            @Override
            public void onToggleReturn(BorrowItem item) {
                if ("ACTIVE".equals(item.getStatus())) {
                    item.setStatus("RETURNED");
                    Toast.makeText(MainActivity.this, "Moved to History", Toast.LENGTH_SHORT).show();
                } else {
                    item.setStatus("ACTIVE");
                    Toast.makeText(MainActivity.this, "Restored to Active", Toast.LENGTH_SHORT).show();
                }
                applyFilter();
            }

            @Override
            public void onDelete(BorrowItem item) {
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("Delete Item")
                        .setMessage("Remove \"" + item.getItemName() + "\" from your list?")
                        .setPositiveButton("Delete", (dialog, which) -> {
                            allItems.remove(item);
                            applyFilter();
                            Toast.makeText(MainActivity.this, "Item deleted", Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            }
        });
        rvItems.setAdapter(adapter);

        // Filter Chips
        chipGroupFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.contains(R.id.chipLent)) {
                currentFilter = "LENT";
            } else if (checkedIds.contains(R.id.chipBorrowed)) {
                currentFilter = "BORROWED";
            } else if (checkedIds.contains(R.id.chipHistory)) {
                currentFilter = "HISTORY";
            } else {
                currentFilter = "ALL";
            }
            applyFilter();
        });

        // Add Item Button
        fabAddItem.setOnClickListener(v -> showAddItemDialog());

        // Logout Button
        btnLogout.setOnClickListener(v -> {
            mAuth.signOut();
            goToLogin();
        });

        applyFilter();
    }

    private void showAddItemDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_item, null);

        RadioButton rbLent = dialogView.findViewById(R.id.rbLent);
        TextInputEditText etItemName = dialogView.findViewById(R.id.etItemName);
        TextInputEditText etPersonName = dialogView.findViewById(R.id.etPersonName);
        TextInputEditText etDueDate = dialogView.findViewById(R.id.etDueDate);

        // Date Picker on Due Date field
        Calendar calendar = Calendar.getInstance();
        etDueDate.setOnClickListener(v -> {
            new DatePickerDialog(
                    MainActivity.this,
                    (view, year, month, dayOfMonth) -> {
                        calendar.set(year, month, dayOfMonth);
                        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
                        etDueDate.setText(sdf.format(calendar.getTime()));
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH)
            ).show();
        });

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Track New Item")
                .setView(dialogView)
                .setPositiveButton("Save", null)
                .setNegativeButton("Cancel", null)
                .create();

        dialog.setOnShowListener(d -> {
            Button saveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            saveButton.setOnClickListener(v -> {
                String itemName = etItemName.getText() != null ? etItemName.getText().toString().trim() : "";
                String personName = etPersonName.getText() != null ? etPersonName.getText().toString().trim() : "";
                String dueDate = etDueDate.getText() != null ? etDueDate.getText().toString().trim() : "";
                String type = rbLent.isChecked() ? "LENT" : "BORROWED";

                if (TextUtils.isEmpty(itemName)) {
                    etItemName.setError("Enter item name");
                    return;
                }
                if (TextUtils.isEmpty(personName)) {
                    etPersonName.setError("Enter person's name");
                    return;
                }
                if (TextUtils.isEmpty(dueDate)) {
                    Toast.makeText(MainActivity.this, "Please select a due date", Toast.LENGTH_SHORT).show();
                    return;
                }

                String id = UUID.randomUUID().toString();
                BorrowItem newItem = new BorrowItem(id, itemName, personName, type, dueDate, "ACTIVE");
                allItems.add(0, newItem);
                applyFilter();
                Toast.makeText(MainActivity.this, "Item added!", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            });
        });

        dialog.show();
    }

    private void applyFilter() {
        filteredItems.clear();
        for (BorrowItem item : allItems) {
            boolean isReturned = "RETURNED".equals(item.getStatus());

            if ("HISTORY".equals(currentFilter)) {
                if (isReturned) {
                    filteredItems.add(item);
                }
            } else {
                if (!isReturned && ("ALL".equals(currentFilter) || currentFilter.equals(item.getType()))) {
                    filteredItems.add(item);
                }
            }
        }
        adapter.notifyDataSetChanged();

        if (filteredItems.isEmpty()) {
            tvEmptyState.setText("HISTORY".equals(currentFilter)
                    ? "No returned items in history yet."
                    : "No active items yet.\nTap + below to track an item!");
            tvEmptyState.setVisibility(View.VISIBLE);
            rvItems.setVisibility(View.GONE);
        } else {
            tvEmptyState.setVisibility(View.GONE);
            rvItems.setVisibility(View.VISIBLE);
        }
    }

    private void goToLogin() {
        Intent intent = new Intent(MainActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}