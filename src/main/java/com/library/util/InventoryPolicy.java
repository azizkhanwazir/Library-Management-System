package com.library.util;

public final class InventoryPolicy {
    private InventoryPolicy() {}

    public static boolean isValid(int totalCopies, int availableCopies) {
        return totalCopies > 0 && availableCopies >= 0 && availableCopies <= totalCopies;
    }

    public static int availableAfterTotalChange(int oldTotal, int oldAvailable, int newTotal) {
        if (!isValid(oldTotal, oldAvailable) || newTotal <= 0) {
            throw new IllegalArgumentException("Inventory quantities are invalid.");
        }
        int currentlyIssued = oldTotal - oldAvailable;
        if (newTotal < currentlyIssued) {
            throw new IllegalArgumentException("Total copies cannot be lower than the number currently issued.");
        }
        return newTotal - currentlyIssued;
    }
}
