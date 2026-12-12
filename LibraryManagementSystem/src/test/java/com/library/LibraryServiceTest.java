package com.library;

import com.library.dto.*;
import com.library.service.AuthService;
import com.library.service.LibraryService;
import com.library.util.DB;
import com.library.util.HibernateUtil;
import org.junit.jupiter.api.*;
import java.sql.Statement;
import java.time.LocalDate;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class LibraryServiceTest {
    private final LibraryService service = new LibraryService();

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
        assertTrue(new AuthService().login("admin", "admin123"));
        assertFalse(new AuthService().login("admin", "wrong"));
        assertEquals(2, service.dashboard().books());
        assertEquals(1, service.dashboard().members());
        assertEquals(0, service.dashboard().borrowed());
    }

    @Test void bookCrudAndSearch() throws Exception {
        service.addBook(new BookRequestDTO("TEST-1", "Algorithms", "Author", "CS", 2020, 3));
        BookDTO b = service.books("algorithms").getFirst();
        assertEquals(3, b.available());
        service.updateBook(b.id(), new BookRequestDTO(b.isbn(), "Algorithms 2", b.author(), b.category(), 2021, 4));
        BookDTO edited = service.books("Algorithms 2").getFirst();
        assertEquals(4, edited.quantity());
        assertEquals(4, edited.available());
        service.deleteBook(b.id());
        assertTrue(service.books("TEST-1").isEmpty());
    }

    @Test void memberCrudAndValidation() throws Exception {
        service.addMember(new MemberRequestDTO("TEST-M", "Test Member", "test@example.org", "0771234567", "Kandy"));
        MemberDTO m = service.members("TEST-M").getFirst();
        service.updateMember(m.id(), new MemberRequestDTO(m.code(), "Edited Name", m.email(), m.phone(), m.address()));
        assertEquals("Edited Name", service.members("TEST-M").getFirst().name());
        assertThrows(IllegalArgumentException.class,
                () -> service.updateMember(m.id(), new MemberRequestDTO(m.code(), m.name(), "wrong", m.phone(), m.address())));
        service.deleteMember(m.id());
        assertTrue(service.members("TEST-M").isEmpty());
    }

    @Test void borrowingStockAndReturn() throws Exception {
        service.addBook(new BookRequestDTO("LOAN-1", "Loan Test", "A", "CS", 2020, 1));
        BookDTO b = service.books("LOAN-1").getFirst();
        MemberDTO m = service.members("").getFirst();
        LocalDate yesterday = LocalDate.now().minusDays(1);
        LocalDate today = LocalDate.now();
        service.issue(new IssueRequestDTO(m.id(), b.id(), yesterday.minusDays(2), yesterday));
        assertEquals(0, service.books("LOAN-1").getFirst().available());
        assertEquals(1, service.dashboard().borrowed());
        assertEquals(1, service.dashboard().overdue());
        assertThrows(Exception.class, () -> service.issue(new IssueRequestDTO(m.id(), b.id(), today, today.plusDays(1))));
        assertThrows(Exception.class, () -> service.deleteBook(b.id()));
        assertThrows(Exception.class, () -> service.deleteMember(m.id()));
        service.updateBook(b.id(), new BookRequestDTO(b.isbn(), b.title(), b.author(), b.category(), b.year(), 2));
        assertEquals(1, service.books("LOAN-1").getFirst().available());
        BorrowingDTO loan = service.borrowings().getFirst();
        assertEquals("OVERDUE", loan.displayStatus());
        assertThrows(Exception.class, () -> service.returnBook(new ReturnRequestDTO(loan.id(), yesterday.minusDays(3))));
        service.returnBook(new ReturnRequestDTO(loan.id(), today));
        assertThrows(Exception.class, () -> service.returnBook(new ReturnRequestDTO(loan.id(), today)));
        assertEquals(2, service.books("LOAN-1").getFirst().available());
        assertEquals(0, service.dashboard().borrowed());
        assertEquals(0, service.dashboard().overdue());
        assertEquals("RETURNED", service.borrowings().getFirst().displayStatus());
    }

    @Test void dtoMappingPreservesValuesAndSnapshots() throws Exception {
        BookRequestDTO request = new BookRequestDTO("DTO-1", "DTO Book", "Demo Author", "CS", 2024, 3);
        service.addBook(request);
        BookDTO original = service.books("DTO-1").getFirst();
        assertEquals(request.isbn(), original.isbn());
        assertEquals(request.title(), original.title());
        assertEquals(request.author(), original.author());
        assertEquals(request.category(), original.category());
        assertEquals(request.year(), original.year());
        assertEquals(request.quantity(), original.quantity());
        assertEquals(3, original.available());
        assertTrue(original.getClass().isRecord());

        MemberDTO member = service.members("M001").getFirst();
        assertEquals("M001", member.code());
        LocalDate today = LocalDate.now();
        service.issue(new IssueRequestDTO(member.id(), original.id(), today, today.plusDays(14)));
        BookDTO after = service.books("DTO-1").getFirst();
        assertEquals(2, after.available());
        assertEquals(3, original.available());  // The earlier read DTO is unchanged.
        BorrowingDTO loan = service.borrowings().getFirst();
        assertEquals(original.id(), loan.bookId());
        assertEquals(member.id(), loan.memberId());
        assertEquals(member.name(), loan.memberName());
        assertEquals(original.title(), loan.title());
        assertEquals(today, loan.issueDate());
        assertEquals(today.plusDays(14), loan.dueDate());
        assertEquals("BORROWED", loan.displayStatus());
        assertNull(loan.returnDate());
        DashboardDTO counts = service.dashboard();
        assertEquals(1, counts.borrowed());
        service.returnBook(new ReturnRequestDTO(loan.id(), today));
        assertEquals("RETURNED", service.borrowings().getFirst().displayStatus());
        assertEquals(3, service.books("DTO-1").getFirst().available());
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
        assertTrue(service.books("ROLLBACK-1").isEmpty());
        service.addBook(new BookRequestDTO("ROLLBACK-1", "Retry", "Author", "CS", 2024, 2));
        assertEquals(2, service.books("ROLLBACK-1").getFirst().available());
    }

    @Test void locksPreventConcurrentOverIssue() throws Exception {
        service.addBook(new BookRequestDTO("LOCK-1", "Lock Test", "Author", "CS", 2024, 1));
        service.addMember(new MemberRequestDTO("LOCK-M", "Lock Member", "lock@example.org", "0771234567", "Kandy"));
        int book = service.books("LOCK-1").getFirst().id();
        int first = service.members("M001").getFirst().id();
        int second = service.members("LOCK-M").getFirst().id();
        LocalDate today = LocalDate.now();
        var barrier = new java.util.concurrent.CyclicBarrier(2);
        try (var pool = java.util.concurrent.Executors.newFixedThreadPool(2)) {
            java.util.function.IntFunction<java.util.concurrent.Callable<Boolean>> attempt = member -> () -> {
                barrier.await(10, java.util.concurrent.TimeUnit.SECONDS);
                try {
                    service.issue(new IssueRequestDTO(member, book, today, today.plusDays(14)));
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
        assertEquals(0, service.books("LOCK-1").getFirst().available());
        assertEquals(1, service.borrowings().size());
    }

    @Test void invalidInputsDoNotReachDatabase() {
        assertThrows(IllegalArgumentException.class,
                () -> service.addBook(new BookRequestDTO("X", "Title", "Author", "CS", 2020, 0)));
        assertThrows(IllegalArgumentException.class,
                () -> service.issue(new IssueRequestDTO(1, 1, LocalDate.now().plusDays(1), LocalDate.now().plusDays(2))));
        assertThrows(IllegalArgumentException.class,
                () -> service.returnBook(new ReturnRequestDTO(1, LocalDate.now().plusDays(1))));
    }
}
