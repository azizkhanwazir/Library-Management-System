package com.library.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class InventoryPolicyTest {
    @Test
    void inventoryBoundsRequirePositiveTotalAndAvailableWithinTotal() {
        assertTrue(InventoryPolicy.isValid(3, 3));
        assertTrue(InventoryPolicy.isValid(3, 0));
        assertFalse(InventoryPolicy.isValid(0, 0));
        assertFalse(InventoryPolicy.isValid(3, -1));
        assertFalse(InventoryPolicy.isValid(3, 4));
    }

    @Test
    void changingTotalPreservesCopiesAlreadyIssued() {
        assertEquals(2, InventoryPolicy.availableAfterTotalChange(5, 1, 6));
        assertThrows(IllegalArgumentException.class,
                () -> InventoryPolicy.availableAfterTotalChange(5, 1, 3));
        assertThrows(IllegalArgumentException.class,
                () -> InventoryPolicy.availableAfterTotalChange(5, 1, 0));
    }
}
