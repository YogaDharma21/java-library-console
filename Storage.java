import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class Storage {
    public static final String BOOKS_FILE = "books.txt";
    public static final String MEMBERS_FILE = "members.txt";
    public static final String LOANS_FILE = "loans.txt";

    private Storage() {
    }

    private static List<String> readRecordLines(Path file) throws IOException {
        List<String> lines = new ArrayList<>();
        if (!Files.exists(file)) {
            return lines;
        }
        for (String raw : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            String cleaned = raw.replace("\r", "");
            if (cleaned.trim().isEmpty() || cleaned.trim().startsWith("#")) {
                continue;
            }
            lines.add(cleaned);
        }
        return lines;
    }

    public static List<Book> loadCatalog(Path booksFile) throws IOException {
        List<Book> books = new ArrayList<>();
        for (String line : readRecordLines(booksFile)) {
            books.add(Book.fromRecordLine(line));
        }
        return books;
    }

    public static void saveCatalog(Path booksFile, Collection<Book> books) throws IOException {
        Path parent = booksFile.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        try (BufferedWriter writer = Files.newBufferedWriter(booksFile, StandardCharsets.UTF_8)) {
            writer.write("# isbn|title|author|category|year|totalCopies|availableCopies");
            writer.newLine();
            for (Book book : books) {
                writer.write(book.toRecordLine());
                writer.newLine();
            }
        }
    }

    public static List<Member> loadMembers(Path membersFile) throws IOException {
        List<Member> members = new ArrayList<>();
        for (String line : readRecordLines(membersFile)) {
            members.add(Member.fromRecordLine(line));
        }
        return members;
    }

    public static void saveMembers(Path membersFile, Collection<Member> members) throws IOException {
        Path parent = membersFile.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        try (BufferedWriter writer = Files.newBufferedWriter(membersFile, StandardCharsets.UTF_8)) {
            writer.write("# memberId|fullName|email|maxLoans|activeLoanCount|unpaidFeesCents");
            writer.newLine();
            for (Member member : members) {
                writer.write(member.toRecordLine());
                writer.newLine();
            }
        }
    }

    public static List<LoanRecord> loadLoans(Path loansFile) throws IOException {
        List<LoanRecord> loans = new ArrayList<>();
        for (String line : readRecordLines(loansFile)) {
            loans.add(LoanRecord.fromRecordLine(line));
        }
        return loans;
    }

    public static void saveLoans(Path loansFile, Collection<LoanRecord> loans) throws IOException {
        Path parent = loansFile.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        try (BufferedWriter writer = Files.newBufferedWriter(loansFile, StandardCharsets.UTF_8)) {
            writer.write("# loanId|isbn|memberId|borrowDate|dueDate|returnDate|dailyFineCents");
            writer.newLine();
            for (LoanRecord loan : loans) {
                writer.write(loan.toRecordLine());
                writer.newLine();
            }
        }
    }

    public static void saveLibraryState(Path dataDir, Library library) throws IOException {
        Files.createDirectories(dataDir);
        saveCatalog(dataDir.resolve(BOOKS_FILE), library.getAllBooks());
        saveMembers(dataDir.resolve(MEMBERS_FILE), library.listMembers());
        saveLoans(dataDir.resolve(LOANS_FILE), library.getLoans());
    }

    public static Library loadLibraryState(Path dataDir) throws IOException {
        Library library = new Library();
        for (Book book : loadCatalog(dataDir.resolve(BOOKS_FILE))) {
            library.addBook(book);
        }
        for (Member member : loadMembers(dataDir.resolve(MEMBERS_FILE))) {
            library.registerMember(member);
        }
        for (LoanRecord loan : loadLoans(dataDir.resolve(LOANS_FILE))) {
            if (library.findBook(loan.getIsbn()) == null || library.findMember(loan.getMemberId()) == null) {
                throw new IllegalStateException("Corrupt loan reference in storage: " + loan.getLoanId());
            }
            library.restoreLoan(loan);
        }
        library.syncNextLoanSequence();
        return library;
    }

    public static void exportOverdueReport(Path outputFile, Library library, LocalDate asOfDate) throws IOException {
        Path parent = outputFile.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        List<LoanRecord> overdue = library.listOverdueLoans(asOfDate);
        try (BufferedWriter writer = Files.newBufferedWriter(outputFile, StandardCharsets.UTF_8)) {
            writer.write("Overdue Report as of " + asOfDate);
            writer.newLine();
            writer.write("----------------------------------------");
            writer.newLine();
            if (overdue.isEmpty()) {
                writer.write("No overdue loans.");
                writer.newLine();
            } else {
                for (LoanRecord loan : overdue) {
                    writer.write(loan.formatSummary(asOfDate));
                    writer.newLine();
                }
            }
        }
    }
}
