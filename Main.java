import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Path dataDir = Paths.get("data");
        LocalDate activeDate = LocalDate.now();
        Library library;
        try {
            library = Storage.loadLibraryState(dataDir);
        } catch (IOException ex) {
            System.err.println("Failed to load library data: " + ex.getMessage());
            return;
        }
        System.out.println("Loaded books: " + library.getAllBooks().size());
    }
}
