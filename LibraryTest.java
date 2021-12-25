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
}
