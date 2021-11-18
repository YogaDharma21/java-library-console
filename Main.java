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
        try (Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8)) {
            boolean running = true;
            while (running) {
                printMenu(activeDate);
                System.out.print("Choose option: ");
                int choice = Integer.parseInt(scanner.nextLine().trim());
                try {
                    switch (choice) {
                        case 0:
                            running = false;
                            System.out.println("Goodbye.");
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
        System.out.println("0. Exit");
    }
}
