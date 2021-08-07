import java.util.Objects;

public class Book {
    private final String isbn;
    private final String title;
    private final String author;
    private final String category;
    private final int publicationYear;
    private int totalCopies;
    private int availableCopies;

    public Book(
            String isbn,
            String title,
            String author,
            String category,
            int publicationYear,
            int totalCopies,
            int availableCopies) {
        this.isbn = isbn.trim().toUpperCase();
        this.title = title.trim();
        this.author = author.trim();
        this.category = category.trim();
        this.publicationYear = publicationYear;
        this.totalCopies = totalCopies;
        this.availableCopies = availableCopies;
    }

    public Book(String isbn, String title, String author, String category, int publicationYear, int totalCopies) {
        this(isbn, title, author, category, publicationYear, totalCopies, totalCopies);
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

    public String getCategory() {
        return category;
    }

    public int getPublicationYear() {
        return publicationYear;
    }

    public int getTotalCopies() {
        return totalCopies;
    }

    public int getAvailableCopies() {
        return availableCopies;
    }

    public boolean isAvailable() {
        return availableCopies > 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(isbn);
    }
}
