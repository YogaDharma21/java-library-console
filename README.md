# java-library-console

Object-oriented Java console application for managing a small library catalog, member accounts, and borrow/return ledgers.

## Domain Models
- `Book`: Tracks ISBN, title, author, category, publication year, total copies, and available copies.
- `Member`: Tracks member ID, full name, email, active loans, max loan cap (default 3), and unpaid fines.
- `LoanRecord`: Tracks loan ID, borrow date, due date (default 14 days), return date, and overdue fine calculation.
