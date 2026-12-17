package com.library;

import com.library.dto.*;
import com.library.bo.BOFactory;
import com.library.bo.custom.*;
import com.library.util.DB;
import com.library.util.HibernateUtil;
import org.junit.jupiter.api.*;
import java.sql.Statement;
import java.time.LocalDate;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class LibraryBOTest {
    private final BOFactory factory = BOFactory.getInstance();
 private final BookBO books = factory.bookBO();
 private final MemberBO members = factory.memberBO();
 private final BorrowingBO loans = factory.borrowingBO();
 private final DashboardBO dashboard = factory.dashboardBO();

    @BeforeEach void setup() throws Exception {
        // Isolated in-memory database; never touches the user's live MySQL database.
        System.setProperty("library.db.url", "jdbc:h2:mem:test" + System.nanoTime()
                + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
        System.setProperty("library.db.username", "sa");
        System.setProperty("library.db.password", "");
        try (var c = DB.getConnection(); Statement s = c.createStatement()) {
            String script = Files.readString(Path.of("database/library_db.sql"));
            for (String sql : script.split(";")) {
                String q = sql.strip();
                if (q.isEmpty() || q.startsWith("CREATE DATABASE") || q.startsWith("USE ")) continue;
                s.execute(q);
            }
        }
    }
    @AfterEach void cleanup() {
        HibernateUtil.shutdown();
        for (String key : new String[]{"url", "username", "password"})
            System.clearProperty("library.db." + key);
    }

    @Test void loginAndDashboard() throws Exception {
        assertTrue(factory.authBO().login("admin", "admin123"));
        assertFalse(factory.authBO().login("admin", "wrong"));
        assertEquals(2, dashboard.dashboard().books());
        assertEquals(1, dashboard.dashboard().members());
        assertEquals(0, dashboard.dashboard().borrowed());
    }

    @Test void bookCrudAndSearch() throws Exception {
        books.addBook(new BookRequestDTO("TEST-1", "Algorithms", "Author", "CS", 2020, 3));
        BookDTO b = books.books("algorithms").getFirst();
        assertEquals(3, b.available());
        books.updateBook(b.id(), new BookRequestDTO(b.isbn(), "Algorithms 2", b.author(), b.category(), 2021, 4));
        BookDTO edited = books.books("Algorithms 2").getFirst();
        assertEquals(4, edited.quantity());
        assertEquals(4, edited.available());
        books.deleteBook(b.id());
        assertTrue(books.books("TEST-1").isEmpty());
    }

    @Test void memberCrudAndValidation() throws Exception {
        members.addMember(new MemberRequestDTO("TEST-M", "Test Member", "test@example.org", "0771234567", "Kandy"));
        MemberDTO m = members.members("TEST-M").getFirst();
        members.updateMember(m.id(), new MemberRequestDTO(m.code(), "Edited Name", m.email(), m.phone(), m.address()));
        assertEquals("Edited Name", members.members("TEST-M").getFirst().name());
        assertThrows(IllegalArgumentException.class,
                () -> members.updateMember(m.id(), new MemberRequestDTO(m.code(), m.name(), "wrong", m.phone(), m.address())));
        members.deleteMember(m.id());
        assertTrue(members.members("TEST-M").isEmpty());
    }

    @Test void borrowingStockAndReturn() throws Exception {
        books.addBook(new BookRequestDTO("LOAN-1", "Loan Test", "A", "CS", 2020, 1));
        BookDTO b = books.books("LOAN-1").getFirst();
        MemberDTO m = members.members("").getFirst();
        LocalDate yesterday = LocalDate.now().minusDays(1);
        LocalDate today = LocalDate.now();
        loans.issue(new IssueRequestDTO(m.id(), b.id(), yesterday.minusDays(2), yesterday));
        assertEquals(0, books.books("LOAN-1").getFirst().available());
        assertEquals(1, dashboard.dashboard().borrowed());
        assertEquals(1, dashboard.dashboard().overdue());
        assertThrows(Exception.class, () -> loans.issue(new IssueRequestDTO(m.id(), b.id(), today, today.plusDays(1))));
        assertThrows(Exception.class, () -> books.deleteBook(b.id()));
        assertThrows(Exception.class, () -> members.deleteMember(m.id()));
        books.updateBook(b.id(), new BookRequestDTO(b.isbn(), b.title(), b.author(), b.category(), b.year(), 2));
        assertEquals(1, books.books("LOAN-1").getFirst().available());
        BorrowingDTO loan = loans.borrowings().getFirst();
        assertEquals("OVERDUE", loan.displayStatus());
        assertThrows(Exception.class, () -> loans.returnBook(new ReturnRequestDTO(loan.id(), yesterday.minusDays(3))));
        loans.returnBook(new ReturnRequestDTO(loan.id(), today));
        assertThrows(Exception.class, () -> loans.returnBook(new ReturnRequestDTO(loan.id(), today)));
        assertEquals(2, books.books("LOAN-1").getFirst().available());
        assertEquals(0, dashboard.dashboard().borrowed());
        assertEquals(0, dashboard.dashboard().overdue());
        assertEquals("RETURNED", loans.borrowings().getFirst().displayStatus());
    }

    @Test void dtoMappingPreservesValuesAndSnapshots() throws Exception {
        BookRequestDTO request = new BookRequestDTO("DTO-1", "DTO Book", "Demo Author", "CS", 2024, 3);
        books.addBook(request);
        BookDTO original = books.books("DTO-1").getFirst();
        assertEquals(request.isbn(), original.isbn());
        assertEquals(request.title(), original.title());
        assertEquals(request.author(), original.author());
        assertEquals(request.category(), original.category());
        assertEquals(request.year(), original.year());
        assertEquals(request.quantity(), original.quantity());
        assertEquals(3, original.available());
        assertTrue(original.getClass().isRecord());

        MemberDTO member = members.members("M001").getFirst();
        assertEquals("M001", member.code());
        LocalDate today = LocalDate.now();
        loans.issue(new IssueRequestDTO(member.id(), original.id(), today, today.plusDays(14)));
        BookDTO after = books.books("DTO-1").getFirst();
        assertEquals(2, after.available());
        assertEquals(3, original.available());  // The earlier read DTO is unchanged.
        BorrowingDTO loan = loans.borrowings().getFirst();
        assertEquals(original.id(), loan.bookId());
        assertEquals(member.id(), loan.memberId());
        assertEquals(member.name(), loan.memberName());
        assertEquals(original.title(), loan.title());
        assertEquals(today, loan.issueDate());
        assertEquals(today.plusDays(14), loan.dueDate());
        assertEquals("BORROWED", loan.displayStatus());
        assertNull(loan.returnDate());
        DashboardDTO counts = dashboard.dashboard();
        assertEquals(1, counts.borrowed());
        loans.returnBook(new ReturnRequestDTO(loan.id(), today));
        assertEquals("RETURNED", loans.borrowings().getFirst().displayStatus());
        assertEquals(3, books.books("DTO-1").getFirst().available());
        assertEquals(1, counts.borrowed());  // Dashboard snapshots also remain immutable.
    }

    @Test void hibernateEntityMappingsAndTransactionRollback() throws Exception {
        var factory = HibernateUtil.getSessionFactory();
        assertEquals(4, factory.getMetamodel().getEntities().size());
        assertThrows(IllegalStateException.class, () -> HibernateUtil.inTransaction(session -> {
            session.persist(new com.library.entity.BookEntity(
                    "ROLLBACK-1", "Rollback Test", "Author", "CS", 2024, 2));
            session.flush();
            throw new IllegalStateException("Roll back an already flushed insert");
        }));
        assertTrue(books.books("ROLLBACK-1").isEmpty());
        books.addBook(new BookRequestDTO("ROLLBACK-1", "Retry", "Author", "CS", 2024, 2));
        assertEquals(2, books.books("ROLLBACK-1").getFirst().available());
    }

    @Test void locksPreventConcurrentOverIssue() throws Exception {
        books.addBook(new BookRequestDTO("LOCK-1", "Lock Test", "Author", "CS", 2024, 1));
        members.addMember(new MemberRequestDTO("LOCK-M", "Lock Member", "lock@example.org", "0771234567", "Kandy"));
        int book = books.books("LOCK-1").getFirst().id();
        int first = members.members("M001").getFirst().id();
        int second = members.members("LOCK-M").getFirst().id();
        LocalDate today = LocalDate.now();
        var barrier = new java.util.concurrent.CyclicBarrier(2);
        try (var pool = java.util.concurrent.Executors.newFixedThreadPool(2)) {
            java.util.function.IntFunction<java.util.concurrent.Callable<Boolean>> attempt = member -> () -> {
                barrier.await(10, java.util.concurrent.TimeUnit.SECONDS);
                try {
                    loans.issue(new IssueRequestDTO(member, book, today, today.plusDays(14)));
                    return true;
                } catch (IllegalArgumentException noStock) {
                    assertTrue(noStock.getMessage().contains("No available copies"));
                    return false;
                }
            };
            var a = pool.submit(attempt.apply(first));
            var b = pool.submit(attempt.apply(second));
            assertNotEquals(a.get(10, java.util.concurrent.TimeUnit.SECONDS),
                    b.get(10, java.util.concurrent.TimeUnit.SECONDS));
        }
        assertEquals(0, books.books("LOCK-1").getFirst().available());
        assertEquals(1, loans.borrowings().size());
    }

    @Test void invalidInputsDoNotReachDatabase() {
        assertThrows(IllegalArgumentException.class,
                () -> books.addBook(new BookRequestDTO("X", "Title", "Author", "CS", 2020, 0)));
        assertThrows(IllegalArgumentException.class,
                () -> loans.issue(new IssueRequestDTO(1, 1, LocalDate.now().plusDays(1), LocalDate.now().plusDays(2))));
        assertThrows(IllegalArgumentException.class,
                () -> loans.returnBook(new ReturnRequestDTO(1, LocalDate.now().plusDays(1))));
    }
    @Test void genericCrudDAOContractPersistsAndFindsRecords() {
        var factory = com.library.dao.DAOFactory.getInstance();
        com.library.dao.CrudDAO<com.library.model.Book> bookDAO = factory.bookDAO();
        int initial = bookDAO.count();
        bookDAO.save(new com.library.model.Book(0, "GENERIC-1", "Generic CRUD", "Author", "CS", 2024, 2, 2));
        var book = bookDAO.findAll().stream().filter(b -> b.isbn.equals("GENERIC-1")).findFirst().orElseThrow();
        assertEquals(initial + 1, bookDAO.count());
        assertEquals("Generic CRUD", bookDAO.findById(book.id).orElseThrow().title);
        bookDAO.update(new com.library.model.Book(book.id, book.isbn, "Edited", book.author, book.category, 2024, 3, 0));
        assertEquals(3, bookDAO.findById(book.id).orElseThrow().available);
        bookDAO.deleteById(book.id);
        assertTrue(bookDAO.findById(book.id).isEmpty());
        assertEquals(initial, bookDAO.count());

        com.library.dao.CrudDAO<com.library.model.Member> memberDAO = factory.memberDAO();
        int initialMembers = memberDAO.count();
        memberDAO.save(new com.library.model.Member(0, "GENERIC-M", "Generic Member", "generic@example.org", "0771234567", "Kandy"));
        var member = memberDAO.findAll().stream().filter(m -> m.code.equals("GENERIC-M")).findFirst().orElseThrow();
        assertEquals(initialMembers + 1, memberDAO.count());
        memberDAO.update(new com.library.model.Member(member.id, member.code, "Edited Member", member.email, member.phone, member.address));
        assertEquals("Edited Member", memberDAO.findById(member.id).orElseThrow().name);
        memberDAO.deleteById(member.id);
        assertTrue(memberDAO.findById(member.id).isEmpty());
        assertEquals(initialMembers, memberDAO.count());
    }
}
