package com.library.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TransactionTest {
    @Test
    void fineIsFivePerOverdueDayAndZeroWhenReturnedOnTime() {
        LocalDate due = LocalDate.of(2026, 1, 10);
        assertEquals(0.0, Transaction.calculateFine(due, due));
        assertEquals(0.0, Transaction.calculateFine(due, due.minusDays(1)));
        assertEquals(15.0, Transaction.calculateFine(due, due.plusDays(3)));
    }
}
