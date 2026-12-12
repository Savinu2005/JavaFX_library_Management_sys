# BookNest – Library Management System with Hibernate ORM

Java 21 • JavaFX 21 • Maven • MySQL 8 • Hibernate ORM 6.6 • DTO-based layered architecture

## Features

- Librarian login and logout (coursework demo account).
- Dashboard: book titles, registered members, active loans and overdue loans.
- Book catalog: add, list, search, edit and delete books.
- Member administration: register, search, edit and delete members.
- Issue/return books: stock checks, date validation and transactional updates.
- Filter/search borrowing history; preserve historical relationships.
- Clear validation messages and confirmation before deletion.

## Run in IntelliJ IDEA (Windows)

1. Install JDK 21, MySQL Server 8 and MySQL Workbench. Start MySQL Server.
2. In Workbench, open and execute the entire `database/library_db.sql` script. It creates the schema and demo records without dropping existing tables.
3. Copy `db.local.properties.example` to `db.local.properties` **beside pom.xml**, not inside src. Replace the username/password with your local MySQL credentials. Do not commit this file.

   ```properties
   db.url=jdbc:mysql://localhost:3306/library_management?serverTimezone=Asia/Colombo
   db.username=root
   db.password=YOUR_MYSQL_PASSWORD
   ```

4. Open this **LibraryManagementSystem folder** (the one containing pom.xml) in IntelliJ IDEA. Choose JDK 21 under Project Structure. Allow Maven to import dependencies.
5. Open the Maven tool window, expand Plugins → javafx → double-click **javafx:run**. This works with IntelliJ's bundled Maven without requiring the mvn command in PowerShell. First import requires internet access.
6. Sign in with demo username **admin**, password **admin123**. These are application login details, not MySQL credentials.

Alternatively, with Maven installed, run:

```bash
mvn clean test
mvn javafx:run
```

Environment overrides: LIBRARY_DB_URL, LIBRARY_DB_USER, LIBRARY_DB_PASSWORD. Never publish real passwords. The seeded librarian password is a simple demo credential; this is a classroom application, not production authentication.

## Architecture

```text
View (FXML, CSS, JavaFX controls)
          ↓
Controller (LoginController, DashboardController)
          ↕ DTOs (book, member, borrowing, dashboard and requests)
Service (AuthService, LibraryService: validation/business rules; DtoMapper)
          ↕ Model objects / validated values
DAO (AuthDAO, LibraryDAO: sessions, HQL and transactions)
          ↓
HibernateUtil → JPA entities → MySQL
```

DAO model classes Book, Member and Borrowing stay behind the service boundary. The controller exclusively uses immutable read DTOs and request DTOs for library operations. Hibernate HQL binds query parameters; issuing and returning books use transactions and pessimistic row locks. Stock edits preserve checked-out quantity. Books/members with borrowing history cannot be deleted; history stays intact.

## DTO classes

The `com.library.dto` package contains Java 21 records, which supply immutable components and accessor methods.

| DTO | Purpose |
| --- | --- |
| BookDTO | Catalog row and available stock |
| MemberDTO | Registered member row |
| BorrowingDTO | Loan/history row including calculated display status |
| DashboardDTO | Four dashboard totals |
| BookRequestDTO | Book create/edit payload (no editable available stock) |
| MemberRequestDTO | Member registration/edit payload |
| IssueRequestDTO | Member ID, book ID, issue and due dates |
| ReturnRequestDTO | Loan ID and return date |

Example flow: the JavaFX Add Book controller constructs a `BookRequestDTO`; `LibraryService.addBook` validates the request and calls the DAO. When the catalog is displayed, `LibraryService.books` maps database model objects into `BookDTO` instances using `DtoMapper`. The DAO now uses Hibernate-managed entities and HQL. The SQL schema and JavaFX screen layout are unchanged.

## Hibernate ORM

- `BookEntity`, `MemberEntity`, `BorrowingEntity` and `LibrarianEntity` use Jakarta Persistence annotations for the existing tables.
- `BorrowingEntity` has two lazy many-to-one relationships via the existing book and member foreign keys. Loan history uses HQL join fetch to map records before closing the session.
- `hibernate.cfg.xml` registers mappings and disables automatic schema changes. `HibernateUtil` loads the same local database credentials, opens a session and transaction for each DAO operation, commits on success and rolls back on failure.
- `persist`, managed entity dirty checking, `remove`, typed HQL selection queries, and pessimistic locks replace direct JDBC CRUD. The DB utility retains a JDBC connection helper only for setting up isolated test schemas.
- Keep `db.local.properties` and execute the supplied SQL script for a fresh install. Hibernate does not drop or recreate the existing schema.
- The built-in connection pool is suitable for this standalone coursework demonstration, not a production server.

## Test coverage

`mvn clean test` runs eight JUnit tests on an isolated H2 database in MySQL compatibility mode. The actual MySQL server is never modified by these tests. They cover login, dashboard, book CRUD/search, member CRUD, date/input validation, stock changes, overdue status, returning and duplicate return rejection, DTO mapping and immutable snapshots, Hibernate mappings, rollback after a flushed insert, and concurrent stock locking.

Manual MySQL verification before submitting:

1. Start the application and sign in.
2. Add a new book; search it, update quantity, then delete an unused book.
3. Register a member, edit member details, delete an unused member.
4. Issue a book and verify available stock is reduced by one.
5. Create a past-due loan and verify the dashboard and history status.
6. Return it; verify stock and loan counts recover and a second return is rejected.
7. Close and reopen the application to verify persisted data.

## GitHub and assignment submission

The archive preserves your existing Git repository and adds real commits for this work. Open the outer repository folder (the parent of this Maven project) in a terminal:

```bash
git status
git log --oneline -8
git remote -v
```

The original remote is preserved. Before pushing, rotate any MySQL password previously stored in the old Git history: removing a password from the latest commit does not erase past commits. Never commit the local config file. Do not force-push or rewrite history without reviewing the existing repository. Confirm the remote and branch, reconcile any remote changes, then push the appropriate branch.

For the submission PDF, include the student name/ID, project title, public GitHub link, real commit history screenshot, and screenshots from your running MySQL-backed application (login, dashboard, book management, member management, issue, return, borrowing history).
