import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Path dataDir = Paths.get("data");
        LocalDate activeDate = LocalDate.now();
        boolean reportOnly = false;
        for (int i = 0; i < args.length; i++) {
            if ("--data-dir".equals(args[i]) && i + 1 < args.length) {
                dataDir = Paths.get(args[++i]);
            } else if ("--date".equals(args[i]) && i + 1 < args.length) {
                try {
                    activeDate = LocalDate.parse(args[++i]);
                } catch (DateTimeParseException ex) {
                    System.err.println("Invalid --date value (expected YYYY-MM-DD): " + ex.getMessage());
                    System.exit(1);
                }
            } else if ("--report".equals(args[i])) {
                reportOnly = true;
            }
        }
        Library library;
        try {
            library = Storage.loadLibraryState(dataDir);
        } catch (IOException ex) {
            System.err.println("Failed to load library data: " + ex.getMessage());
            return;
        }
        if (reportOnly) {
            System.out.println(library.buildReport(activeDate));
            return;
        }
        try (Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8)) {
            boolean running = true;
            while (running) {
                printMenu(activeDate);
                System.out.print("Choose option: ");
                int choice = parseMenuInt(scanner.nextLine());
                try {
                    switch (choice) {
                        case 1:
                            listBooks(library);
                            break;
                        case 2:
                            searchBooks(scanner, library);
                            break;
                        case 3:
                            addNewBook(scanner, library);
                            break;
                        case 4:
                            restockBook(scanner, library);
                            break;
                        case 5:
                            registerMember(scanner, library);
                            break;
                        case 6:
                            listMembers(library);
                            break;
                        case 7:
                            borrowBook(scanner, library, activeDate);
                            break;
                        case 8:
                            returnBook(scanner, library, activeDate);
                            break;
                        case 9:
                            renewLoan(scanner, library, activeDate);
                            break;
                        case 10:
                            viewLoans(library, activeDate);
                            break;
                        case 11:
                            payFine(scanner, library);
                            break;
                        case 12:
                            System.out.println(library.buildReport(activeDate));
                            Storage.exportOverdueReport(dataDir.resolve("overdue-report.txt"), library, activeDate);
                            System.out.println("Exported overdue report to " + dataDir.resolve("overdue-report.txt"));
                            break;
                        case 13:
                            Storage.saveLibraryState(dataDir, library);
                            System.out.println("Saved library state to " + dataDir);
                            break;
                        case 0:
                            Storage.saveLibraryState(dataDir, library);
                            running = false;
                            System.out.println("Saved and exiting.");
                            break;
                        default:
                            System.out.println("Invalid option.");
                            break;
                    }
                } catch (Exception ex) {
                    System.out.println("Error: " + ex.getMessage());
                }
            }
        }
    }

    private static void printMenu(LocalDate activeDate) {
        System.out.println();
        System.out.println("=== Library Console (" + activeDate + ") ===");
        System.out.println("1. List all books");
        System.out.println("2. Search books");
        System.out.println("3. Add new book");
        System.out.println("4. Restock book copies");
        System.out.println("5. Register member");
        System.out.println("6. List members");
        System.out.println("7. Borrow book");
        System.out.println("8. Return book");
        System.out.println("9. Renew loan");
        System.out.println("10. View active and overdue loans");
        System.out.println("11. Pay member fine");
        System.out.println("12. Summary & export overdue report");
        System.out.println("13. Save state now");
        System.out.println("0. Exit");
    }

    private static int parseMenuInt(String raw) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            return -1;
        }
    }

    private static void listBooks(Library library) {
        List<Book> books = library.listBooksSortedByTitle();
        if (books.isEmpty()) {
            System.out.println("Catalog is empty.");
            return;
        }
        for (Book book : books) {
            System.out.println(book.formatRow());
        }
    }

    private static void searchBooks(Scanner scanner, Library library) {
        System.out.print("Keyword: "); String query = scanner.nextLine().trim();
        List<Book> matches = library.searchBooks(query);
        if (matches.isEmpty()) {
            System.out.println("No matching books found.");
            return;
        }
        for (Book book : matches) {
            System.out.println(book.formatRow());
        }
    }

    private static void addNewBook(Scanner scanner, Library library) {
        System.out.print("ISBN: "); String isbn = scanner.nextLine().trim();
        System.out.print("Title: "); String title = scanner.nextLine().trim();
        System.out.print("Author: "); String author = scanner.nextLine().trim();
        System.out.print("Category: "); String category = scanner.nextLine().trim();
        System.out.print("Publication year: "); int year = Integer.parseInt(scanner.nextLine().trim());
        System.out.print("Copies: "); int copies = Integer.parseInt(scanner.nextLine().trim());
        library.addBook(new Book(isbn, title, author, category, year, copies));
        System.out.println("Book added.");
    }

    private static void restockBook(Scanner scanner, Library library) {
        System.out.print("ISBN: "); String isbn = scanner.nextLine().trim();
        System.out.print("Additional copies: "); int delta = Integer.parseInt(scanner.nextLine().trim());
        library.addBookCopies(isbn, delta);
        System.out.println("Copies updated.");
    }

    private static void registerMember(Scanner scanner, Library library) {
        System.out.print("Member ID: "); String id = scanner.nextLine().trim();
        System.out.print("Full name: "); String name = scanner.nextLine().trim();
        System.out.print("Email: "); String email = scanner.nextLine().trim();
        library.registerMember(new Member(id, name, email));
        System.out.println("Member registered.");
    }

    private static void listMembers(Library library) {
        List<Member> members = library.listMembers();
        if (members.isEmpty()) {
            System.out.println("No members registered.");
            return;
        }
        for (Member member : members) {
            System.out.println(member.formatSummary());
        }
    }

    private static void borrowBook(Scanner scanner, Library library, LocalDate defaultDate) {
        System.out.print("Member ID: "); String memberId = scanner.nextLine().trim();
        System.out.print("ISBN: "); String isbn = scanner.nextLine().trim();
        System.out.print("Borrow date (blank for " + defaultDate + "): ");
        String rawDate = scanner.nextLine().trim();
        LocalDate date = rawDate.isEmpty() ? defaultDate : LocalDate.parse(rawDate);
        LoanRecord loan = library.borrowBook(memberId, isbn, date);
        System.out.println("Issued " + loan.getLoanId() + ", due " + loan.getDueDate());
    }

    private static void returnBook(Scanner scanner, Library library, LocalDate defaultDate) {
        System.out.print("Loan ID: "); String loanId = scanner.nextLine().trim();
        System.out.print("Return date (blank for " + defaultDate + "): ");
        String rawDate = scanner.nextLine().trim();
        LocalDate date = rawDate.isEmpty() ? defaultDate : LocalDate.parse(rawDate);
        long fee = library.returnBook(loanId, date);
        System.out.println("Returned " + loanId + ". Overdue fee: " + Library.formatCents(fee));
    }

    private static void renewLoan(Scanner scanner, Library library, LocalDate activeDate) {
        System.out.print("Loan ID: "); String loanId = scanner.nextLine().trim();
        System.out.print("Extra days (1-14): "); int extraDays = Integer.parseInt(scanner.nextLine().trim());
        LocalDate newDue = library.renewLoan(loanId, extraDays, activeDate);
        System.out.println("Renewed " + loanId + " to due date " + newDue);
    }

    private static void viewLoans(Library library, LocalDate activeDate) {
        List<LoanRecord> active = library.listActiveLoans();
        System.out.println("--- Active Loans (" + active.size() + ") ---");
        for (LoanRecord loan : active) {
            System.out.println(loan.formatSummary(activeDate));
        }
        List<LoanRecord> overdue = library.listOverdueLoans(activeDate);
        System.out.println("--- Overdue Loans (" + overdue.size() + ") ---");
        for (LoanRecord loan : overdue) {
            System.out.println(loan.formatSummary(activeDate));
        }
    }

    private static void payFine(Scanner scanner, Library library) {
        System.out.print("Member ID: "); String memberId = scanner.nextLine().trim();
        System.out.print("Payment amount in cents: "); int cents = Integer.parseInt(scanner.nextLine().trim());
        long remaining = library.payMemberFine(memberId, cents);
        System.out.println("Remaining unpaid balance: " + Library.formatCents(remaining));
    }
}
