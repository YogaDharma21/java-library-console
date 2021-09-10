import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

public class LoanRecord {
    public static final long DEFAULT_DAILY_FINE_CENTS = 50L;
    public static final int MAX_RENEW_DAYS = 14;

    private final String loanId;
    private final String isbn;
    private final String memberId;
    private final LocalDate borrowDate;
    private LocalDate dueDate;
    private LocalDate returnDate;
    private final long dailyFineCents;

    public LoanRecord(
            String loanId,
            String isbn,
            String memberId,
            LocalDate borrowDate,
            LocalDate dueDate,
            LocalDate returnDate,
            long dailyFineCents) {
        if (loanId == null || loanId.trim().isEmpty()) {
            throw new IllegalArgumentException("loanId must not be blank");
        }
        if (isbn == null || isbn.trim().isEmpty()) {
            throw new IllegalArgumentException("isbn must not be blank");
        }
        if (memberId == null || memberId.trim().isEmpty()) {
            throw new IllegalArgumentException("memberId must not be blank");
        }
        if (borrowDate == null || dueDate == null) {
            throw new IllegalArgumentException("borrowDate and dueDate are required");
        }
        if (returnDate != null && returnDate.isBefore(borrowDate)) {
            throw new IllegalArgumentException("returnDate cannot be before borrowDate");
        }
        if (dailyFineCents < 0) {
            throw new IllegalArgumentException("dailyFineCents cannot be negative");
        }
        this.loanId = loanId.trim().toUpperCase();
        this.isbn = Book.normalizeIsbn(isbn);
        this.memberId = Member.normalizeId(memberId);
        this.borrowDate = borrowDate;
        this.dueDate = dueDate;
        this.returnDate = returnDate;
        this.dailyFineCents = dailyFineCents;
    }

    public LoanRecord(String loanId, String isbn, String memberId, LocalDate borrowDate, LocalDate dueDate) {
        this(loanId, isbn, memberId, borrowDate, dueDate, null, DEFAULT_DAILY_FINE_CENTS);
    }

    public LoanRecord(String loanId, String isbn, String memberId, LocalDate borrowDate, LocalDate dueDate, long dailyFineCents) {
        this(loanId, isbn, memberId, borrowDate, dueDate, null, dailyFineCents);
    }

    public String getLoanId() {
        return loanId;
    }

    public String getIsbn() {
        return isbn;
    }

    public String getMemberId() {
        return memberId;
    }

    public LocalDate getBorrowDate() {
        return borrowDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public LocalDate getReturnDate() {
        return returnDate;
    }

    public boolean isReturned() {
        return returnDate != null;
    }

    public long overdueDays(LocalDate asOfDate) {
        LocalDate effective = returnDate != null ? returnDate : asOfDate;
        if (effective == null) {
            throw new IllegalArgumentException("Reference date is required");
        }
        long days = ChronoUnit.DAYS.between(dueDate, effective);
        return Math.max(0L, days);
    }

    public boolean isOverdue(LocalDate asOfDate) {
        return !isReturned() && overdueDays(asOfDate) > 0;
    }

    public long getDailyFineCents() {
        return dailyFineCents;
    }

    public long calculateOverdueFeeCents(LocalDate asOfDate) {
        return overdueDays(asOfDate) * dailyFineCents;
    }

    public long markReturned(LocalDate returnedOn) {
        if (isReturned()) {
            throw new IllegalStateException("Loan " + loanId + " is already returned");
        }
        if (returnedOn == null) {
            throw new IllegalArgumentException("Return date must not be null");
        }
        if (returnedOn.isBefore(borrowDate)) {
            throw new IllegalArgumentException("Return date cannot precede borrow date");
        }
        this.returnDate = returnedOn;
        return calculateOverdueFeeCents(returnedOn);
    }

    public void extendDueDate(int extraDays) {
        if (isReturned()) {
            throw new IllegalStateException("Cannot renew returned loan " + loanId);
        }
        if (extraDays < 1 || extraDays > MAX_RENEW_DAYS) {
            throw new IllegalArgumentException("Renewal days must be between 1 and " + MAX_RENEW_DAYS);
        }
        this.dueDate = this.dueDate.plusDays(extraDays);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof LoanRecord)) {
            return false;
        }
        LoanRecord other = (LoanRecord) obj;
        return Objects.equals(loanId, other.loanId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(loanId);
    }
}
