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
        if (dueDate.isBefore(borrowDate)) {
            throw new IllegalArgumentException("dueDate cannot be before borrowDate");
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

    public String toRecordLine() {
        String ret = returnDate == null ? "" : returnDate.toString();
        return String.join("|",
                loanId,
                isbn,
                memberId,
                borrowDate.toString(),
                dueDate.toString(),
                ret,
                Long.toString(dailyFineCents));
    }

    public static LoanRecord fromRecordLine(String line) {
        if (line == null || line.trim().isEmpty()) {
            throw new IllegalArgumentException("Loan record line must not be blank");
        }
        String[] parts = line.split("\\|", -1);
        if (parts.length != 7) {
            throw new IllegalArgumentException("Expected 7 pipe fields in loan record: " + line);
        }
        LocalDate borrowed = LocalDate.parse(parts[3].trim());
        LocalDate due = LocalDate.parse(parts[4].trim());
        LocalDate returned = parts[5].trim().isEmpty() ? null : LocalDate.parse(parts[5].trim());
        long rate = Long.parseLong(parts[6].trim());
        return new LoanRecord(parts[0], parts[1], parts[2], borrowed, due, returned, rate);
    }

    public String formatSummary(LocalDate asOfDate) {
        String status = isReturned() ? "RETURNED " + returnDate : (isOverdue(asOfDate) ? "OVERDUE " + overdueDays(asOfDate) + "d" : "ACTIVE");
        long fee = calculateOverdueFeeCents(asOfDate);
        String feeText = "$" + (fee / 100L) + "." + ((fee % 100L) < 10 ? "0" : "") + (fee % 100L);
        return String.format("%-8s | %-14s | %-8s | due %s | %-14s | fee %s",
                loanId, isbn, memberId, dueDate, status, feeText);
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
