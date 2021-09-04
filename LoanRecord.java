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

    public LoanRecord(String loanId, String isbn, String memberId, LocalDate borrowDate, LocalDate dueDate) {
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
        this.loanId = loanId.trim().toUpperCase();
        this.isbn = Book.normalizeIsbn(isbn);
        this.memberId = Member.normalizeId(memberId);
        this.borrowDate = borrowDate;
        this.dueDate = dueDate;
        this.returnDate = null;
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

    public void markReturned(LocalDate date) {
        this.returnDate = date;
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
