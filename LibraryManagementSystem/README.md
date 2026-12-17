# BookNest – Library Management System: Layered Architecture + Hibernate

Java 21 • JavaFX 21 • Maven • MySQL 8 • Hibernate ORM 6.6 • BO/DAO layered architecture with DTOs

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

## Layered architecture

```text
View (FXML, CSS, JavaFX)
         ↓
Controller (LoginController, DashboardController)
         ↕ immutable request/read DTOs
BOFactory → BO interfaces → BO implementations
         ↕ detached model snapshots / validated values
DAOFactory → DAO interfaces (CrudDAO<T> for catalog records)
         ↓
Hibernate DAO implementations → HibernateUtil
         ↓
JPA entities / HQL / transactions → MySQL
```

The controller depends on business interfaces, not SQL, Hibernate sessions, entities, or concrete DAO implementations. BO implementations receive DAO interfaces through constructor injection; a fake DAO can run business tests without a database. BOFactory is the composition root for business objects and DAOFactory supplies persistence implementations. Both factories are stateless singleton entry points; each call creates a stateless implementation, not a new SessionFactory.

| Package | Responsibility |
| --- | --- |
| `controller` | Display JavaFX screens and handle events |
| `dto` | Eight immutable Java record request/read DTOs |
| `bo.custom` | Book, Member, Borrowing, Dashboard and Auth BO interfaces |
| `bo.impl` | Business validation, DTO mapping, orchestration |
| `dao.custom` | Book, Member, Borrowing and Auth persistence interfaces |
| `dao.impl` | Hibernate ORM, typed HQL, mappings and atomic mutations |
| `dao.CrudDAO<T>` | findAll, findById, save, update, deleteById, count |
| `model` | Detached snapshots exchanged between BO and DAO |
| `entity` | Four Hibernate/Jakarta Persistence table mappings |
| `util` | SessionFactory, transaction lifecycle, DB settings and UI dialogs |

BookDAO and MemberDAO extend the shared generic CrudDAO contract. Loan history has a specialized BorrowingDAO instead of unrestricted CRUD; it atomically issues/returns books while updating stock and preserving historical records. The BO layer validates input and dates before DAO calls. The DAO checks stock and historical constraints inside the same locked transaction so concurrent operations cannot invalidate checks. No managed entities or Hibernate sessions leak past the DAO boundary.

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

Example flow: the JavaFX Add Book controller constructs a `BookRequestDTO`; `BookBO.addBook` delegates to `BookBOImpl`, which validates the request and calls `BookDAO.save`. When the catalog is displayed, `BookBOImpl.books` maps detached model objects into `BookDTO` instances using `DtoMapper`. The DAO now uses Hibernate-managed entities and HQL. The SQL schema and JavaFX screen layout are unchanged.

## Hibernate ORM

- `BookEntity`, `MemberEntity`, `BorrowingEntity` and `LibrarianEntity` use Jakarta Persistence annotations for the existing tables.
- `BorrowingEntity` has two lazy many-to-one relationships via the existing book and member foreign keys. Loan history uses HQL join fetch to map records before closing the session.
- `hibernate.cfg.xml` registers mappings and disables automatic schema changes. `HibernateUtil` loads the same local database credentials, opens a session and transaction for each DAO operation, commits on success and rolls back on failure.
- `persist`, managed entity dirty checking, `remove`, typed HQL selection queries, and pessimistic locks replace direct JDBC CRUD. The DB utility retains a JDBC connection helper only for setting up isolated test schemas.
- Keep `db.local.properties` and execute the supplied SQL script for a fresh install. Hibernate does not drop or recreate the existing schema.
- The built-in connection pool is suitable for this standalone coursework demonstration, not a production server.

## Test coverage

`mvn clean test` runs eleven JUnit tests: nine Hibernate integration tests on isolated H2 databases in MySQL compatibility mode, and two layer-contract tests (one injects a fake DAO without Hibernate). Coverage includes login, dashboard, book and member CRUD/search, input/date validation, stock changes, overdue status, return/duplicate return, DTO snapshots, entity mappings, rollback, concurrent loan locking, generic CRUD interfaces, factory composition, and BO validation/DTO mapping without a database. The actual MySQL server is never modified by the tests. Live MySQL must be verified on the target computer.

Manual MySQL verification before submitting:

1. Start the application and sign in.
2. Add a new book; search it, update quantity, then delete an unused book.
3. Register a member, edit member details, delete an unused member.
4. Issue a book and verify available stock is reduced by one.
5. Create a past-due loan and verify the dashboard and history status.
6. Return it; verify stock and loan counts recover and a second return is rejected.
7. Close and reopen the application to verify persisted data.

## GitHub and assignment submission

The public repository retains the preceding JDBC, DTO and Hibernate development history. This stage adds descriptive commits for DAO contracts, BO interfaces and controller refactoring, tests and documentation. The source ZIP is a snapshot of tracked source files; clone the public repository to obtain the full Git history. Never commit the local database config or force-push. If any secret was previously committed, rotate it.

For the submission PDF, include the student name/ID, project title, public GitHub link, real commit history screenshot, and screenshots from your running MySQL-backed application (login, dashboard, book management, member management, issue, return, borrowing history).
