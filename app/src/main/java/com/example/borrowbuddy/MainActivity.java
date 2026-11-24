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

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class MainActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private CollectionReference itemsRef;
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

        // Cloud Firestore path: users/{userId}/items
        itemsRef = FirebaseFirestore.getInstance()
                .collection("users")
                .document(user.getUid())
                .collection("items");

        tvUserEmail = findViewById(R.id.tvUserEmail);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        rvItems = findViewById(R.id.rvItems);
        Button btnLogout = findViewById(R.id.btnLogout);
        ChipGroup chipGroupFilter = findViewById(R.id.chipGroupFilter);
        FloatingActionButton fabAddItem = findViewById(R.id.fabAddItem);

        tvUserEmail.setText(user.getEmail());

        rvItems.setLayoutManager(new LinearLayoutManager(this));
        adapter = new BorrowAdapter(filteredItems, new BorrowAdapter.OnItemActionListener() {
            @Override
            public void onToggleReturn(BorrowItem item) {
                String newStatus = "ACTIVE".equals(item.getStatus()) ? "RETURNED" : "ACTIVE";
                itemsRef.document(item.getId()).update("status", newStatus);
                String msg = "RETURNED".equals(newStatus) ? "Moved to History" : "Restored to Active";
                Toast.makeText(MainActivity.this, msg, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onEdit(BorrowItem item) {
                showItemDialog(item);
            }

            @Override
            public void onDelete(BorrowItem item) {
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("Delete Item")
                        .setMessage("Remove \"" + item.getItemName() + "\" from your list?")
                        .setPositiveButton("Delete", (dialog, which) -> {
                            itemsRef.document(item.getId()).delete();
                            Toast.makeText(MainActivity.this, "Item deleted", Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            }
        });
        rvItems.setAdapter(adapter);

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

        fabAddItem.setOnClickListener(v -> showItemDialog(null));

        btnLogout.setOnClickListener(v -> {
            mAuth.signOut();
            goToLogin();
        });

        listenForItems();
    }

    private void listenForItems() {
        itemsRef.addSnapshotListener((value, error) -> {
            if (error != null) {
                Toast.makeText(MainActivity.this, "Firestore error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                return;
            }
            if (value != null) {
                allItems.clear();
                for (QueryDocumentSnapshot doc : value) {
                    BorrowItem item = doc.toObject(BorrowItem.class);
                    allItems.add(item);
                }
                applyFilter();
            }
        });
    }

    private void showItemDialog(@Nullable BorrowItem existingItem) {
        boolean isEditMode = (existingItem != null);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_item, null);

        RadioButton rbLent = dialogView.findViewById(R.id.rbLent);
        RadioButton rbBorrowed = dialogView.findViewById(R.id.rbBorrowed);
        TextInputEditText etItemName = dialogView.findViewById(R.id.etItemName);
        TextInputEditText etPersonName = dialogView.findViewById(R.id.etPersonName);
        TextInputEditText etDueDate = dialogView.findViewById(R.id.etDueDate);
        TextInputEditText etNotes = dialogView.findViewById(R.id.etNotes);

        if (isEditMode) {
            if ("BORROWED".equals(existingItem.getType())) {
                rbBorrowed.setChecked(true);
            } else {
                rbLent.setChecked(true);
            }
            etItemName.setText(existingItem.getItemName());
            etPersonName.setText(existingItem.getPersonName());
            etDueDate.setText(existingItem.getDueDate());
            etNotes.setText(existingItem.getNotes());
        }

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
                .setTitle(isEditMode ? "Edit Item" : "Track New Item")
                .setView(dialogView)
                .setPositiveButton(isEditMode ? "Update" : "Save", null)
                .setNegativeButton("Cancel", null)
                .create();

        dialog.setOnShowListener(d -> {
            Button saveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            saveButton.setOnClickListener(v -> {
                String itemName = etItemName.getText() != null ? etItemName.getText().toString().trim() : "";
                String personName = etPersonName.getText() != null ? etPersonName.getText().toString().trim() : "";
                String dueDate = etDueDate.getText() != null ? etDueDate.getText().toString().trim() : "";
                String notes = etNotes.getText() != null ? etNotes.getText().toString().trim() : "";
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

                String id = isEditMode ? existingItem.getId() : UUID.randomUUID().toString();
                String status = isEditMode ? existingItem.getStatus() : "ACTIVE";

                BorrowItem itemToSave = new BorrowItem(id, itemName, personName, type, dueDate, notes, status);

                itemsRef.document(id).set(itemToSave)
                        .addOnFailureListener(e ->
                                Toast.makeText(MainActivity.this, "Cloud sync failed: " + e.getMessage(), Toast.LENGTH_LONG).show());

                Toast.makeText(MainActivity.this, isEditMode ? "Item updated!" : "Item added!", Toast.LENGTH_SHORT).show();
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
