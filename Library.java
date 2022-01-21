import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Library {
    public static final int DEFAULT_LOAN_TERM_DAYS = 14;
    public static final long MAX_UNPAID_FINE_CENTS = 1000L;

    private final Map<String, Book> booksByIsbn = new LinkedHashMap<>();
    private final Map<String, Member> membersById = new LinkedHashMap<>();
    private final List<LoanRecord> loans = new ArrayList<>();
    private int nextLoanSeq = 1;
    private int loanTermDays;
    private long dailyFineCents;

    public Library() {
        this(DEFAULT_LOAN_TERM_DAYS, LoanRecord.DEFAULT_DAILY_FINE_CENTS);
    }

    public Library(int loanTermDays, long dailyFineCents) {
        if (loanTermDays < 1 || loanTermDays > 60) {
            throw new IllegalArgumentException("loanTermDays must be between 1 and 60");
        }
        if (dailyFineCents < 0) {
            throw new IllegalArgumentException("dailyFineCents cannot be negative");
        }
        this.loanTermDays = loanTermDays;
        this.dailyFineCents = dailyFineCents;
    }

    public int getLoanTermDays() {
        return loanTermDays;
    }

    public long getDailyFineCents() {
        return dailyFineCents;
    }

    public static String formatCents(long cents) {
        boolean negative = cents < 0;
        long abs = Math.abs(cents);
        long dollars = abs / 100L;
        long rem = abs % 100L;
        return (negative ? "-$" : "$") + dollars + "." + (rem < 10 ? "0" : "") + rem;
    }

    public void addBook(Book book) {
        if (book == null) {
            throw new IllegalArgumentException("Book must not be null");
        }
        if (booksByIsbn.containsKey(book.getIsbn())) {
            throw new IllegalArgumentException("Duplicate ISBN in catalog: " + book.getIsbn());
        }
        booksByIsbn.put(book.getIsbn(), book);
    }

    public Book findBook(String isbn) {
        return booksByIsbn.get(Book.normalizeIsbn(isbn));
    }

    public Collection<Book> getAllBooks() {
        return Collections.unmodifiableCollection(booksByIsbn.values());
    }

    public void addBookCopies(String isbn, int delta) {
        Book book = requireBook(isbn);
        book.addCopies(delta);
    }

    public int countActiveLoansForIsbn(String isbn) {
        String norm = Book.normalizeIsbn(isbn);
        int count = 0;
        for (LoanRecord loan : loans) {
            if (!loan.isReturned() && loan.getIsbn().equals(norm)) {
                count++;
            }
        }
        return count;
    }

    public boolean removeBook(String isbn) {
        String norm = Book.normalizeIsbn(isbn);
        Book existing = booksByIsbn.get(norm);
        if (existing == null) {
            return false;
        }
        for (LoanRecord loan : loans) {
            if (!loan.isReturned() && loan.getIsbn().equals(norm)) {
                throw new IllegalStateException("Cannot remove book with active loans: " + norm);
            }
        }
        booksByIsbn.remove(norm);
        return true;
    }

    public List<Book> listBooksSortedByTitle() {
        List<Book> sorted = new ArrayList<>(booksByIsbn.values());
        sorted.sort(Comparator.comparing(Book::getTitle, String.CASE_INSENSITIVE_ORDER));
        return sorted;
    }

    public List<Book> searchBooks(String query) {
        List<Book> matches = new ArrayList<>();
        for (Book book : listBooksSortedByTitle()) {
            if (book.matchesQuery(query)) {
                matches.add(book);
            }
        }
        return matches;
    }

    public List<Book> listAvailableBooks() {
        List<Book> available = new ArrayList<>();
        for (Book book : listBooksSortedByTitle()) {
            if (book.isAvailable()) {
                available.add(book);
            }
        }
        return available;
    }

    public void registerMember(Member member) {
        if (member == null) {
            throw new IllegalArgumentException("Member must not be null");
        }
        if (membersById.containsKey(member.getMemberId())) {
            throw new IllegalArgumentException("Duplicate member ID: " + member.getMemberId());
        }
        membersById.put(member.getMemberId(), member);
    }

    public Member findMember(String memberId) {
        return membersById.get(Member.normalizeId(memberId));
    }

    public List<Member> listMembers() {
        return new ArrayList<>(membersById.values());
    }

    public LoanRecord borrowBook(String memberId, String isbn, LocalDate borrowDate) {
        if (borrowDate == null) {
            throw new IllegalArgumentException("Borrow date is required");
        }
        Member member = requireMember(memberId);
        Book book = requireBook(isbn);
        if (member.getUnpaidFeesCents() >= MAX_UNPAID_FINE_CENTS) {
            throw new IllegalStateException("Borrowing blocked due to unpaid fines: " + member.getMemberId());
        }
        if (!member.canBorrow()) {
            throw new IllegalStateException("Member reached active loan limit: " + member.getMemberId());
        }
        if (!book.isAvailable()) {
            throw new IllegalStateException("No copies available for ISBN: " + book.getIsbn());
        }
        for (LoanRecord existing : loans) {
            if (!existing.isReturned()
                    && existing.getMemberId().equals(member.getMemberId())
                    && existing.getIsbn().equals(book.getIsbn())) {
                throw new IllegalStateException("Member already has an active loan for ISBN " + book.getIsbn());
            }
        }
        String loanId = String.format("LN-%04d", nextLoanSeq++);
        LocalDate dueDate = borrowDate.plusDays(loanTermDays);
        LoanRecord record = new LoanRecord(loanId, book.getIsbn(), member.getMemberId(), borrowDate, dueDate, dailyFineCents);
        book.checkoutCopy();
        member.incrementLoans();
        loans.add(record);
        return record;
    }

    public long returnBook(String loanId, LocalDate returnDate) {
        LoanRecord loan = findLoanById(loanId);
        if (loan == null) {
            throw new IllegalArgumentException("Loan not found: " + loanId);
        }
        if (loan.isReturned()) {
            throw new IllegalStateException("Loan already returned: " + loan.getLoanId());
        }
        long feeCents = loan.markReturned(returnDate);
        Book book = requireBook(loan.getIsbn());
        Member member = requireMember(loan.getMemberId());
        book.returnCopy();
        member.decrementLoans();
        if (feeCents > 0) {
            member.addFineCents(feeCents);
        }
        return feeCents;
    }

    public long returnBookByMemberAndIsbn(String memberId, String isbn, LocalDate returnDate) {
        String normMember = Member.normalizeId(memberId);
        String normIsbn = Book.normalizeIsbn(isbn);
        for (LoanRecord loan : loans) {
            if (!loan.isReturned()
                    && loan.getMemberId().equals(normMember)
                    && loan.getIsbn().equals(normIsbn)) {
                return returnBook(loan.getLoanId(), returnDate);
            }
        }
        throw new IllegalArgumentException("No active loan found for member " + normMember + " and ISBN " + normIsbn);
    }

    public LocalDate renewLoan(String loanId, int extraDays, LocalDate asOfDate) {
        LoanRecord loan = findLoanById(loanId);
        if (loan == null) {
            throw new IllegalArgumentException("Loan not found: " + loanId);
        }
        if (loan.isOverdue(asOfDate)) {
            throw new IllegalStateException("Cannot renew overdue loan: " + loan.getLoanId());
        }
        loan.extendDueDate(extraDays);
        return loan.getDueDate();
    }

    public List<LoanRecord> getLoans() {
        return Collections.unmodifiableList(loans);
    }

    public LoanRecord findLoanById(String loanId) {
        if (loanId == null) {
            return null;
        }
        String target = loanId.trim().toUpperCase();
        for (LoanRecord loan : loans) {
            if (loan.getLoanId().equals(target)) {
                return loan;
            }
        }
        return null;
    }

    public List<LoanRecord> listActiveLoans() {
        List<LoanRecord> active = new ArrayList<>();
        for (LoanRecord loan : loans) {
            if (!loan.isReturned()) {
                active.add(loan);
            }
        }
        return active;
    }

    public List<LoanRecord> listOverdueLoans(LocalDate asOfDate) {
        List<LoanRecord> overdue = new ArrayList<>();
        for (LoanRecord loan : loans) {
            if (loan.isOverdue(asOfDate)) {
                overdue.add(loan);
            }
        }
        return overdue;
    }

    public List<LoanRecord> listLoansForMember(String memberId) {
        String norm = Member.normalizeId(memberId);
        List<LoanRecord> matched = new ArrayList<>();
        for (LoanRecord loan : loans) {
            if (loan.getMemberId().equals(norm)) {
                matched.add(loan);
            }
        }
        return matched;
    }

    public long payMemberFine(String memberId, long paymentCents) {
        Member member = requireMember(memberId);
        return member.payFineCents(paymentCents);
    }

    public void restoreLoan(LoanRecord loan) {
        if (loan == null) {
            throw new IllegalArgumentException("Loan must not be null");
        }
        if (!booksByIsbn.containsKey(loan.getIsbn())) {
            throw new IllegalStateException("Restored loan references unknown ISBN: " + loan.getIsbn());
        }
        if (!membersById.containsKey(loan.getMemberId())) {
            throw new IllegalStateException("Restored loan references unknown member: " + loan.getMemberId());
        }
        loans.add(loan);
        syncNextLoanSequence();
    }

    public void syncNextLoanSequence() {
        int maxNum = 0;
        for (LoanRecord loan : loans) {
            String id = loan.getLoanId();
            if (id.startsWith("LN-")) {
                try {
                    int parsed = Integer.parseInt(id.substring(3));
                    if (parsed > maxNum) {
                        maxNum = parsed;
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        if (nextLoanSeq <= maxNum) {
            nextLoanSeq = maxNum + 1;
        }
    }

    public String buildReport(LocalDate asOfDate) {
        int totalCopies = 0;
        int availableCopies = 0;
        for (Book book : booksByIsbn.values()) {
            totalCopies += book.getTotalCopies();
            availableCopies += book.getAvailableCopies();
        }
        long totalUnpaidFines = 0L;
        for (Member member : membersById.values()) {
            totalUnpaidFines += member.getUnpaidFeesCents();
        }
        int activeCount = listActiveLoans().size();
        int overdueCount = listOverdueLoans(asOfDate).size();
        StringBuilder sb = new StringBuilder();
        sb.append("Library Report (as of ").append(asOfDate).append(")\n");
        sb.append("Titles: ").append(booksByIsbn.size()).append("\n");
        sb.append("Copies: ").append(availableCopies).append("/").append(totalCopies).append(" available\n");
        sb.append("Members: ").append(membersById.size()).append("\n");
        sb.append("Active loans: ").append(activeCount).append("\n");
        sb.append("Overdue loans: ").append(overdueCount).append("\n");
        sb.append("Unpaid fines: ").append(formatCents(totalUnpaidFines));
        return sb.toString();
    }

    private Book requireBook(String isbn) {
        Book book = findBook(isbn);
        if (book == null) {
            throw new IllegalArgumentException("Book not found: " + isbn);
        }
        return book;
    }

    private Member requireMember(String memberId) {
        Member member = findMember(memberId);
        if (member == null) {
            throw new IllegalArgumentException("Member not found: " + memberId);
        }
        return member;
    }
}
