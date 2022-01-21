import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

public class LibraryTest {
    private static int assertionsPassed = 0;

    public static void main(String[] args) throws Exception {
        testBookValidationAndCopies();
        testMemberValidationAndCap();
        testDuplicateGuards();
        testBorrowAndReturnLifecycle();
        testOverdueDaysAndFees();
        testRenewalGuards();
        testFinePaymentAndBlockThreshold();
        testStorageRoundTrip();
        testSeededCatalogFixture();
        testOverdueReportExport();
        testReturnByMemberIsbnAndRemoveGuard();
        System.out.println("LibraryTest: " + assertionsPassed + " assertions passed.");
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
        assertionsPassed++;
    }

    private static void assertEquals(Object expected, Object actual, String message) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(message + " (expected=" + expected + ", actual=" + actual + ")");
        }
        assertionsPassed++;
    }

    private static void assertThrows(Class<? extends Throwable> expectedType, Runnable action, String message) {
        try {
            action.run();
        } catch (Throwable ex) {
            if (expectedType.isInstance(ex)) {
                assertionsPassed++;
                return;
            }
            throw new AssertionError(message + " (wrong exception: " + ex.getClass().getName() + ")");
        }
        throw new AssertionError(message + " (expected exception " + expectedType.getSimpleName() + ")");
    }

    private static void deleteTree(Path dir) throws IOException {
        if (dir == null || !Files.exists(dir)) {
            return;
        }
        try (var stream = Files.walk(dir)) {
            List<Path> paths = stream.sorted(Comparator.reverseOrder()).toList();
            for (Path p : paths) {
                Files.deleteIfExists(p);
            }
        }
    }

    private static void testBookValidationAndCopies() {
        Book book = new Book("978-0134685991", "Effective Java", "Joshua Bloch", "Programming", 2018, 2);
        assertEquals(2, book.getAvailableCopies(), "Initial available copies");
        book.checkoutCopy();
        assertEquals(1, book.getAvailableCopies(), "Available copies after checkout");
        book.returnCopy();
        assertEquals(2, book.getAvailableCopies(), "Available copies after return");
        assertThrows(IllegalStateException.class, book::returnCopy, "Cannot return past totalCopies");
        assertThrows(IllegalArgumentException.class, () -> new Book("", "Title", "Author", "Tech", 2020, 1), "Blank ISBN rejected");
        assertThrows(IllegalArgumentException.class, () -> new Book("123", "Title", "Author", "Tech", 2020, 0), "Zero copies rejected");
    }

    private static void testMemberValidationAndCap() {
        Member member = new Member("M-101", "Alya Putri", "alya@example.com", 2, 0, 0L);
        assertTrue(member.canBorrow(), "Member starts eligible to borrow");
        member.incrementLoans();
        member.incrementLoans();
        assertTrue(!member.canBorrow(), "Member reaches max loan limit at 2");
        assertThrows(IllegalStateException.class, member::incrementLoans, "Exceeding maxLoans rejected");
        assertThrows(IllegalArgumentException.class, () -> new Member("M-102", "No Email", "invalid"), "Invalid email rejected");
    }

    private static void testDuplicateGuards() {
        Library lib = new Library();
        lib.addBook(new Book("978-0132350884", "Clean Code", "Robert C. Martin", "SE", 2008, 3));
        assertThrows(IllegalArgumentException.class, () -> lib.addBook(new Book("978-0132350884", "Clean Code", "Robert C. Martin", "SE", 2008, 1)), "Duplicate ISBN rejected");
        lib.registerMember(new Member("M-101", "Alya Putri", "alya@example.com"));
        assertThrows(IllegalArgumentException.class, () -> lib.registerMember(new Member("m-101", "Duplicate", "dup@example.com")), "Duplicate member ID rejected");
        LocalDate day = LocalDate.of(2021, 10, 1);
        lib.borrowBook("M-101", "978-0132350884", day);
        assertThrows(IllegalStateException.class, () -> lib.borrowBook("M-101", "978-0132350884", day), "Duplicate active borrow of same ISBN rejected");
    }

    private static void testBorrowAndReturnLifecycle() {
        Library lib = new Library();
        lib.addBook(new Book("978-0134685991", "Effective Java", "Joshua Bloch", "Programming", 2018, 2));
        lib.registerMember(new Member("M-201", "Bima Pratama", "bima@example.com"));
        LocalDate borrowDay = LocalDate.of(2021, 11, 1);
        LoanRecord loan = lib.borrowBook("M-201", "978-0134685991", borrowDay);
        assertEquals("LN-0001", loan.getLoanId(), "Sequential loan ID");
        assertEquals(LocalDate.of(2021, 11, 15), loan.getDueDate(), "14-day due date");
        assertEquals(1, lib.findBook("978-0134685991").getAvailableCopies(), "Copy deducted on borrow");
        assertEquals(1, lib.findMember("M-201").getActiveLoanCount(), "Active loan incremented");
        long fee = lib.returnBook("LN-0001", LocalDate.of(2021, 11, 10));
        assertEquals(0L, fee, "On-time return has zero fee");
        assertEquals(2, lib.findBook("978-0134685991").getAvailableCopies(), "Copy restored on return");
        assertEquals(0, lib.findMember("M-201").getActiveLoanCount(), "Active loan decremented");
        assertThrows(IllegalStateException.class, () -> lib.returnBook("LN-0001", LocalDate.of(2021, 11, 11)), "Double return rejected");
    }

    private static void testOverdueDaysAndFees() {
        Library lib = new Library();
        lib.addBook(new Book("978-0201633610", "Design Patterns", "Erich Gamma", "Architecture", 1994, 1));
        lib.registerMember(new Member("M-301", "Citra Sari", "citra@example.com"));
        LocalDate borrowDay = LocalDate.of(2021, 11, 1);
        LoanRecord loan = lib.borrowBook("M-301", "978-0201633610", borrowDay);
        LocalDate fiveDaysLate = LocalDate.of(2021, 11, 20);
        assertEquals(5L, loan.overdueDays(fiveDaysLate), "Overdue day calculation");
        assertTrue(loan.isOverdue(fiveDaysLate), "Loan flagged overdue");
        assertEquals(250L, loan.calculateOverdueFeeCents(fiveDaysLate), "5 days * $0.50 = 250 cents");
        long assessed = lib.returnBook(loan.getLoanId(), fiveDaysLate);
        assertEquals(250L, assessed, "Assessed overdue fee on return");
        assertEquals(250L, lib.findMember("M-301").getUnpaidFeesCents(), "Member balance updated");
        assertEquals(5L, loan.overdueDays(LocalDate.of(2021, 12, 30)), "Returned loan overdue days stays frozen at return date");
    }

    private static void testRenewalGuards() {
        Library lib = new Library();
        lib.addBook(new Book("978-0135957059", "The Pragmatic Programmer", "David Thomas", "SE", 2019, 1));
        lib.registerMember(new Member("M-401", "Dodi Wijaya", "dodi@example.com"));
        LocalDate borrowDay = LocalDate.of(2021, 12, 1);
        LoanRecord loan = lib.borrowBook("M-401", "978-0135957059", borrowDay);
        LocalDate renewedDue = lib.renewLoan(loan.getLoanId(), 7, LocalDate.of(2021, 12, 10));
        assertEquals(LocalDate.of(2021, 12, 22), renewedDue, "On-time renewal extends due date");
        assertThrows(IllegalStateException.class, () -> lib.renewLoan(loan.getLoanId(), 7, LocalDate.of(2021, 12, 25)), "Overdue loan renewal blocked");
    }

    private static void testFinePaymentAndBlockThreshold() {
        Library lib = new Library();
        lib.addBook(new Book("978-0134685991", "Effective Java", "Joshua Bloch", "Programming", 2018, 2));
        lib.addBook(new Book("978-0132350884", "Clean Code", "Robert C. Martin", "SE", 2008, 2));
        Member member = new Member("M-501", "Eka Kusuma", "eka@example.com");
        lib.registerMember(member);
        member.addFineCents(1200L);
        assertThrows(IllegalStateException.class, () -> lib.borrowBook("M-501", "978-0134685991", LocalDate.of(2022, 1, 5)), "Borrowing blocked above fine threshold");
        assertThrows(IllegalArgumentException.class, () -> lib.payMemberFine("M-501", -50L), "Negative fine payment rejected");
        assertThrows(IllegalArgumentException.class, () -> lib.payMemberFine("M-501", 2000L), "Overpayment rejected");
        long left = lib.payMemberFine("M-501", 500L);
        assertEquals(700L, left, "Partial fine payment updates balance");
        LoanRecord ok = lib.borrowBook("M-501", "978-0134685991", LocalDate.of(2022, 1, 5));
        assertEquals("LN-0001", ok.getLoanId(), "Borrow allowed once balance drops below threshold");
    }

    private static void testStorageRoundTrip() throws IOException {
        Path tmpDir = Files.createTempDirectory("java-library-test-");
        try {
            Library original = new Library();
            original.addBook(new Book("978-0134685991", "Effective Java", "Joshua Bloch", "Programming", 2018, 3));
            original.addBook(new Book("978-0132350884", "Clean Code", "Robert C. Martin", "SE", 2008, 2));
            original.registerMember(new Member("M-601", "Farah Nabila", "farah@example.com"));
            LoanRecord l1 = original.borrowBook("M-601", "978-0134685991", LocalDate.of(2021, 12, 1));
            original.borrowBook("M-601", "978-0132350884", LocalDate.of(2021, 12, 5));
            original.returnBook(l1.getLoanId(), LocalDate.of(2021, 12, 18));

            Storage.saveLibraryState(tmpDir, original);
            Library reloaded = Storage.loadLibraryState(tmpDir);

            assertEquals(2, reloaded.getAllBooks().size(), "Reloaded book count");
            assertEquals(3, reloaded.findBook("978-0134685991").getAvailableCopies(), "Returned copy persisted");
            assertEquals(1, reloaded.findBook("978-0132350884").getAvailableCopies(), "Borrowed copy persisted");
            assertEquals(150L, reloaded.findMember("M-601").getUnpaidFeesCents(), "Overdue fine balance persisted");
            assertEquals(1, reloaded.listActiveLoans().size(), "Active loans count persisted");
            assertEquals(2, reloaded.getLoans().size(), "Total loan history persisted");
            LoanRecord next = reloaded.borrowBook("M-601", "978-0134685991", LocalDate.of(2021, 12, 20));
            assertEquals("LN-0003", next.getLoanId(), "Sequential loan ID continues cleanly after reload");
        } finally {
            deleteTree(tmpDir);
        }
    }

    private static void testSeededCatalogFixture() throws IOException {
        Path fixture = Paths.get("data", "books.txt");
        if (!Files.exists(fixture)) {
            return;
        }
        List<Book> catalog = Storage.loadCatalog(fixture);
        assertTrue(catalog.size() >= 10, "Seeded data/books.txt loads at least 10 books");
    }

    private static void testOverdueReportExport() throws IOException {
        Path tmpDir = Files.createTempDirectory("java-library-report-");
        try {
            Library lib = new Library();
            lib.addBook(new Book("978-0201633610", "Design Patterns", "Erich Gamma", "Architecture", 1994, 1));
            lib.registerMember(new Member("M-701", "Gilang Ramadhan", "gilang@example.com"));
            lib.borrowBook("M-701", "978-0201633610", LocalDate.of(2021, 11, 1));
            Path reportFile = tmpDir.resolve("overdue.txt");
            Storage.exportOverdueReport(reportFile, lib, LocalDate.of(2021, 11, 20));
            String text = Files.readString(reportFile, StandardCharsets.UTF_8);
            assertTrue(text.contains("LN-0001") && text.contains("OVERDUE 5d"), "Report lists overdue loan and day count");
        } finally {
            deleteTree(tmpDir);
        }
    }

    private static void testReturnByMemberIsbnAndRemoveGuard() {
        Library lib = new Library();
        lib.addBook(new Book("978-0131103627", "The C Programming Language", "Brian W. Kernighan", "Programming", 1988, 1));
        lib.registerMember(new Member("M-801", "Hana Lestari", "hana@example.com"));
        lib.borrowBook("M-801", "978-0131103627", LocalDate.of(2022, 1, 2));
        assertThrows(IllegalStateException.class, () -> lib.removeBook("978-0131103627"), "Cannot remove book with active loan");
        long fee = lib.returnBookByMemberAndIsbn("M-801", "978-0131103627", LocalDate.of(2022, 1, 18));
        assertEquals(100L, fee, "2 days overdue = 100 cents");
        assertTrue(lib.removeBook("978-0131103627"), "Book removed once loan returned");
    }
}
