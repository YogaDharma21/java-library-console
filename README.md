# java-library-console

Object-oriented Java console application for managing a small library catalog, member accounts, and borrow/return ledgers.

## Domain Models
- `Book`: Tracks ISBN, title, author, category, publication year, total copies, and available copies.
- `Member`: Tracks member ID, full name, email, active loans, max loan cap (default 3), and unpaid fines.
- `LoanRecord`: Tracks loan ID, borrow date, due date (default 14 days), return date, and overdue fine calculation.

## Borrowing Rules and Fines
- Default loan term is 14 days with a daily overdue fine of $0.50 (`50` cents/day).
- Members cannot borrow when at their loan limit, holding an active loan for the same ISBN, or owing $10.00+ in fines.
- Overdue loans cannot be renewed until returned.

## Plain-Text Persistence
- `data/books.txt`: Pipe-delimited catalog (`isbn|title|author|category|year|total|available`).
- `data/members.txt` and `data/loans.txt`: Saved on exit or manual save via `Storage`.

## CLI Flags
- `--data-dir <path>`: Load and save catalog/ledger files from a custom directory (default `data`).
- `--date <YYYY-MM-DD>`: Override inspection date for overdue and fine checks.
- `--report`: Print library summary report and exit without entering interactive menu.

## Build and Test
```bash
mkdir -p out
javac -Xlint:all -d out *.java
java -cp out LibraryTest
java -cp out Main --report
```
