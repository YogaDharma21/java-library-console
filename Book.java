import java.util.Objects;

public class Book {
    private final String isbn;
    private final String title;
    private final String author;

    public Book(String isbn, String title, String author) {
        this.isbn = isbn.trim().toUpperCase();
        this.title = title.trim();
        this.author = author.trim();
    }

    public static String normalizeIsbn(String rawIsbn) {
        return rawIsbn == null ? "" : rawIsbn.trim().toUpperCase();
    }

    public String getIsbn() {
        return isbn;
    }

    public String getTitle() {
        return title;
    }

    public String getAuthor() {
        return author;
    }

    @Override
    public int hashCode() {
        return Objects.hash(isbn);
    }
}
