package com.library;

import com.library.bo.BOFactory;
import com.library.bo.custom.*;
import com.library.bo.impl.BookBOImpl;
import com.library.dao.DAOFactory;
import com.library.dao.CrudDAO;
import com.library.dao.custom.BookDAO;
import com.library.dto.BookRequestDTO;
import com.library.model.Book;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class LayeredArchitectureTest {
    @Test void factoriesExposeLayerContracts() {
        var bo = BOFactory.getInstance();
        var dao = DAOFactory.getInstance();
        assertSame(bo, BOFactory.getInstance());
        assertSame(dao, DAOFactory.getInstance());
        assertInstanceOf(BookBO.class, bo.bookBO());
        assertInstanceOf(MemberBO.class, bo.memberBO());
        assertInstanceOf(BorrowingBO.class, bo.borrowingBO());
        assertInstanceOf(DashboardBO.class, bo.dashboardBO());
        assertInstanceOf(AuthBO.class, bo.authBO());
        assertInstanceOf(CrudDAO.class, dao.bookDAO());
        assertInstanceOf(CrudDAO.class, dao.memberDAO());
    }

    @Test void businessValidationAndDtoMappingWithoutHibernate() throws Exception {
        // A fake DAO proves the BO layer works with no database or Hibernate session.
        class MemoryBookDAO implements BookDAO {
            Book stored;
            int writes;
            public List<Book> findAll() { return stored == null ? List.of() : List.of(stored); }
            public Optional<Book> findById(int id) { return Optional.ofNullable(stored).filter(b -> b.id == id); }
            public void save(Book record) {
                writes++;
                stored = new Book(42, record.isbn, record.title, record.author, record.category,
                    record.year, record.quantity, record.quantity);
            }
            public void update(Book record) { throw new UnsupportedOperationException(); }
            public void deleteById(int id) { stored = null; }
            public int count() { return stored == null ? 0 : 1; }
        }
        var fake = new MemoryBookDAO();
        BookBO bo = new BookBOImpl(fake);
        assertThrows(IllegalArgumentException.class, () ->
                bo.addBook(new BookRequestDTO("X", "Title", "A", "CS", 2024, 0)));
        assertEquals(0, fake.writes);
        bo.addBook(new BookRequestDTO(" TEST ", " Algorithms ", "Author", "CS", 2024, 3));
        assertEquals(1, fake.writes);
        var dto = bo.books("algorithms").getFirst();
        assertEquals(42, dto.id());
        assertEquals("TEST", dto.isbn());
        assertEquals("Algorithms", dto.title());
        assertEquals(3, dto.available());
        bo.deleteBook(42);
        assertTrue(bo.books().isEmpty());
    }
}
