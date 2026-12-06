package com.library.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class Transaction {
    private int id;
    private int memberId;
    private String memberName;
    private int bookId;
    private String bookTitle;
    private LocalDate issueDate;
    private LocalDate dueDate;
    private LocalDate returnDate;
    private double fineAmount;
    private String status;
    private int issuedBy;

    public Transaction() {}

    public int getId()                         { return id; }
    public void setId(int id)                  { this.id = id; }
    public int getMemberId()                   { return memberId; }
    public void setMemberId(int m)             { this.memberId = m; }
    public String getMemberName()              { return memberName; }
    public void setMemberName(String m)        { this.memberName = m; }
    public int getBookId()                     { return bookId; }
    public void setBookId(int b)               { this.bookId = b; }
    public String getBookTitle()               { return bookTitle; }
    public void setBookTitle(String b)         { this.bookTitle = b; }
    public LocalDate getIssueDate()            { return issueDate; }
    public void setIssueDate(LocalDate d)      { this.issueDate = d; }
    public LocalDate getDueDate()              { return dueDate; }
    public void setDueDate(LocalDate d)        { this.dueDate = d; }
    public LocalDate getReturnDate()           { return returnDate; }
    public void setReturnDate(LocalDate d)     { this.returnDate = d; }
    public double getFineAmount()              { return fineAmount; }
    public void setFineAmount(double f)        { this.fineAmount = f; }
    public String getStatus()                  { return status; }
    public void setStatus(String s)            { this.status = s; }
    public int getIssuedBy()                    { return issuedBy; }
    public void setIssuedBy(int userId)         { this.issuedBy = userId; }

    /** Fine rate: Rs 5 per overdue day */
    public static final double FINE_PER_DAY = 5.0;

    public static double calculateFine(LocalDate dueDate, LocalDate returnDate) {
        if (dueDate == null || returnDate == null) {
            throw new IllegalArgumentException("Due and return dates are required.");
        }
        return Math.max(0, ChronoUnit.DAYS.between(dueDate, returnDate)) * FINE_PER_DAY;
    }
}
