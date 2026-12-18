package ro.mycode.onlinelibrary.books;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import ro.mycode.onlinelibrary.TestcontainersConfiguration;
import ro.mycode.onlinelibrary.books.model.Book;
import ro.mycode.onlinelibrary.books.repository.BookRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class BookIT {

    @TestBean
    private Clock clock;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BookRepository bookRepository;

    static Clock clock() {
        return BookFixtures.FIXED_CLOCK;
    }

    @BeforeEach
    void cleanDatabase() {
        bookRepository.deleteAll();
    }

    @Test
    void createPersistsBookAndReturns201WithLocation() throws Exception {
        // Act
        MvcResult result = mockMvc.perform(post("/api/books")
                        .contentType(MediaType.APPLICATION_JSON).content(BookFixtures.DUNE_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.availableCopies").value(3))
                .andExpect(jsonPath("$.createdAt").value("2026-06-15T10:00:00Z"))
                .andReturn();

        // Assert
        String location = result.getResponse().getHeader("Location");
        mockMvc.perform(get(location))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isbn").value(BookFixtures.DUNE_ISBN));
        Book saved = bookRepository.findAll().getFirst();
        assertThat(saved.getIsbn()).isEqualTo(BookFixtures.DUNE_ISBN);
        assertThat(saved.getTitle()).isEqualTo(BookFixtures.DUNE_TITLE);
        assertThat(saved.getPublishedYear()).isEqualTo(1965);
        assertThat(saved.getTotalCopies()).isEqualTo(3);
        assertThat(saved.getCreatedAt()).isEqualTo(BookFixtures.NOW);
        assertThat(location).isEqualTo("/api/books/" + saved.getId());
    }

    @Test
    void createReturns409WhenIsbnAlreadyExists() throws Exception {
        // Arrange
        bookRepository.save(BookFixtures.dune(null));

        // Act + Assert
        mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content(BookFixtures.DUNE_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Book with ISBN '9780441172719' already exists"));
        assertThat(bookRepository.count()).isEqualTo(1);
    }

    @Test
    void createAllowsSameTitleWithDifferentIsbn() throws Exception {
        // Arrange
        bookRepository.save(BookFixtures.dune(null));

        // Act + Assert
        mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON)
                        .content(BookFixtures.json("9780441013593", BookFixtures.DUNE_TITLE, 2005, 1)))
                .andExpect(status().isCreated());
        assertThat(bookRepository.count()).isEqualTo(2);
    }

    @Test
    void createReturns400WhenIsbnIsNotThirteenDigits() throws Exception {
        // Act + Assert
        mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON)
                        .content(BookFixtures.json("123", "Dune", 1965, 3)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.isbn").value("must have exactly 13 digits"));
        assertThat(bookRepository.count()).isZero();
    }

    @Test
    void createReturns400WhenPublishedYearIsAfterCurrentYearOfClock() throws Exception {
        // Act + Assert
        mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON)
                        .content(BookFixtures.json(BookFixtures.DUNE_ISBN, "Dune", BookFixtures.CURRENT_YEAR + 1, 3)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.publishedYear").exists());
        assertThat(bookRepository.count()).isZero();
    }

    @Test
    void createAcceptsCurrentYearOfClock() throws Exception {
        // Act + Assert
        mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON)
                        .content(BookFixtures.json(BookFixtures.DUNE_ISBN, "Dune", BookFixtures.CURRENT_YEAR, 3)))
                .andExpect(status().isCreated());
    }

    @Test
    void databaseRejectsDuplicateIsbn() {
        // Arrange
        bookRepository.saveAndFlush(BookFixtures.dune(null));

        // Act + Assert
        assertThatThrownBy(() -> bookRepository.saveAndFlush(BookFixtures.dune(null)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void findAllReturnsBooksSortedByTitle() throws Exception {
        // Arrange
        bookRepository.save(BookFixtures.hobbit(null));
        bookRepository.save(BookFixtures.dune(null));

        // Act + Assert
        mockMvc.perform(get("/api/books"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].title").value(BookFixtures.DUNE_TITLE))
                .andExpect(jsonPath("$[1].title").value(BookFixtures.HOBBIT_TITLE));
    }

    @Test
    void findByIdReturns404WhenBookIsMissing() throws Exception {
        // Act + Assert
        mockMvc.perform(get("/api/books/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Book with id 999999 was not found"));
    }

    @Test
    void updateChangesStoredBookAndKeepsCreatedAt() throws Exception {
        // Arrange
        Book dune = bookRepository.save(BookFixtures.dune(null));

        // Act
        mockMvc.perform(put("/api/books/" + dune.getId()).contentType(MediaType.APPLICATION_JSON)
                        .content(BookFixtures.json(BookFixtures.DUNE_ISBN, "Dune Messiah", 1969, 5)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableCopies").value(5));

        // Assert
        Book updated = bookRepository.findById(dune.getId()).orElseThrow();
        assertThat(updated.getTitle()).isEqualTo("Dune Messiah");
        assertThat(updated.getPublishedYear()).isEqualTo(1969);
        assertThat(updated.getTotalCopies()).isEqualTo(5);
        assertThat(updated.getCreatedAt()).isEqualTo(BookFixtures.NOW);
    }

    @Test
    void updateReturns409WhenIsbnBelongsToAnotherBook() throws Exception {
        // Arrange
        bookRepository.save(BookFixtures.dune(null));
        Book hobbit = bookRepository.save(BookFixtures.hobbit(null));

        // Act + Assert
        mockMvc.perform(put("/api/books/" + hobbit.getId())
                        .contentType(MediaType.APPLICATION_JSON).content(BookFixtures.DUNE_JSON))
                .andExpect(status().isConflict());
        assertThat(bookRepository.findById(hobbit.getId()).orElseThrow().getIsbn())
                .isEqualTo(BookFixtures.HOBBIT_ISBN);
    }

    @Test
    void deleteRemovesBookAndSecondDeleteReturns404() throws Exception {
        // Arrange
        Book dune = bookRepository.save(BookFixtures.dune(null));

        // Act + Assert
        mockMvc.perform(delete("/api/books/" + dune.getId()))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/books/" + dune.getId()))
                .andExpect(status().isNotFound());
        assertThat(bookRepository.count()).isZero();
    }
}
