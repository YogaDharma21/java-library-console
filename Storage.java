import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class Storage {
    public static final String BOOKS_FILE = "books.txt";
    public static final String MEMBERS_FILE = "members.txt";
    public static final String LOANS_FILE = "loans.txt";

    private Storage() {
    }

    public static List<Book> loadCatalog(Path booksFile) throws IOException {
        List<Book> books = new ArrayList<>();
        if (!Files.exists(booksFile)) {
            return books;
        }
        for (String raw : Files.readAllLines(booksFile, StandardCharsets.UTF_8)) {
            String trimmed = raw.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }
            books.add(Book.fromRecordLine(trimmed));
        }
        return books;
    }

    public static void saveCatalog(Path booksFile, Collection<Book> books) throws IOException {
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
        if (!Files.exists(membersFile)) {
            return members;
        }
        for (String raw : Files.readAllLines(membersFile, StandardCharsets.UTF_8)) {
            String trimmed = raw.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }
            members.add(Member.fromRecordLine(trimmed));
        }
        return members;
    }

    public static void saveMembers(Path membersFile, Collection<Member> members) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(membersFile, StandardCharsets.UTF_8)) {
            writer.write("# memberId|fullName|email|maxLoans|activeLoanCount|unpaidFeesCents");
            writer.newLine();
            for (Member member : members) {
                writer.write(member.toRecordLine());
                writer.newLine();
            }
        }
    }
}
