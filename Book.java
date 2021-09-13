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
        if (isbn == null || isbn.trim().isEmpty()) {
            throw new IllegalArgumentException("ISBN must not be blank");
        }
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Title must not be blank");
        }
        if (author == null || author.trim().isEmpty()) {
            throw new IllegalArgumentException("Author must not be blank");
        }
        if (category == null || category.trim().isEmpty()) {
            throw new IllegalArgumentException("Category must not be blank");
        }
        if (publicationYear < 1450 || publicationYear > 2100) {
            throw new IllegalArgumentException("Publication year out of range: " + publicationYear);
        }
        if (totalCopies < 1) {
            throw new IllegalArgumentException("Total copies must be at least 1");
        }
        if (availableCopies < 0 || availableCopies > totalCopies) {
            throw new IllegalArgumentException("Available copies must be between 0 and totalCopies");
        }
        this.isbn = normalizeIsbn(isbn);
        this.title = sanitizeField(title);
        this.author = sanitizeField(author);
        this.category = sanitizeField(category);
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

    public static String sanitizeField(String value) {
        return value.replace("|", " ").replace("\r", " ").replace("\n", " ").trim();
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

    public void checkoutCopy() {
        if (availableCopies <= 0) {
            throw new IllegalStateException("No available copies for ISBN " + isbn);
        }
        availableCopies--;
    }

    public void returnCopy() {
        if (availableCopies >= totalCopies) {
            throw new IllegalStateException("All copies already returned for ISBN " + isbn);
        }
        availableCopies++;
    }

    public void addCopies(int delta) {
        if (delta <= 0) {
            throw new IllegalArgumentException("Added copy count must be positive");
        }
        totalCopies += delta;
        availableCopies += delta;
    }

    public boolean matchesQuery(String query) {
        if (query == null || query.trim().isEmpty()) {
            return true;
        }
        String needle = query.trim().toLowerCase();
        return isbn.toLowerCase().contains(needle)
                || title.toLowerCase().contains(needle)
                || author.toLowerCase().contains(needle)
                || category.toLowerCase().contains(needle);
    }

    public String toRecordLine() {
        return String.join("|",
                isbn,
                title,
                author,
                category,
                Integer.toString(publicationYear),
                Integer.toString(totalCopies),
                Integer.toString(availableCopies));
    }

    public static Book fromRecordLine(String line) {
        if (line == null || line.trim().isEmpty()) {
            throw new IllegalArgumentException("Book record line must not be blank");
        }
        String[] parts = line.split("\\|", -1);
        if (parts.length != 7) {
            throw new IllegalArgumentException("Expected 7 pipe fields in book record: " + line);
        }
        int year;
        int total;
        int available;
        try {
            year = Integer.parseInt(parts[4].trim());
            total = Integer.parseInt(parts[5].trim());
            available = Integer.parseInt(parts[6].trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid numeric value in book record: " + line, ex);
        }
        return new Book(parts[0], parts[1], parts[2], parts[3], year, total, available);
    }

    public String formatRow() {
        return String.format("%-14s | %-34s | %-20s | %-18s | %4d | %d/%d",
                isbn,
                truncate(title, 34),
                truncate(author, 20),
                truncate(category, 18),
                publicationYear,
                availableCopies,
                totalCopies);
    }

    private static String truncate(String text, int maxLen) {
        if (text.length() <= maxLen) {
            return text;
        }
        return text.substring(0, maxLen - 3) + "...";
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Book)) {
            return false;
        }
        Book other = (Book) obj;
        return Objects.equals(isbn, other.isbn);
    }

    @Override
    public int hashCode() {
        return Objects.hash(isbn);
    }

    @Override
    public String toString() {
        return isbn + " - " + title + " (" + availableCopies + "/" + totalCopies + ")";
    }
}
