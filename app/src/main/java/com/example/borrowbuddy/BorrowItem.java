package com.example.borrowbuddy;

public class BorrowItem {
    private String id;
    private String itemName;
    private String personName;
    private String type;       // "LENT" or "BORROWED"
    private String dueDate;
    private String notes;
    private String status;     // "ACTIVE" or "RETURNED"

    public BorrowItem() {
    }

    public BorrowItem(String id, String itemName, String personName, String type, String dueDate, String notes, String status) {
        this.id = id;
        this.itemName = itemName;
        this.personName = personName;
        this.type = type;
        this.dueDate = dueDate;
        this.notes = notes;
        this.status = status;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public String getPersonName() { return personName; }
    public void setPersonName(String personName) { this.personName = personName; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getDueDate() { return dueDate; }
    public void setDueDate(String dueDate) { this.dueDate = dueDate; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
