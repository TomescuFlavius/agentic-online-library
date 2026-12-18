package ro.mycode.onlinelibrary.books.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ro.mycode.onlinelibrary.books.BookFixtures;
import ro.mycode.onlinelibrary.books.dto.BookRequest;
import ro.mycode.onlinelibrary.books.exceptions.BookAlreadyExistsException;
import ro.mycode.onlinelibrary.books.exceptions.BookNotFoundException;
import ro.mycode.onlinelibrary.books.service.BookCommandService;
import ro.mycode.onlinelibrary.books.service.BookQueryService;

@WebMvcTest(BookController.class)
@Import(BookControllerTest.FixedClockConfig.class)
class BookControllerTest {

    @TestConfiguration(proxyBeanMethods = false)
    static class FixedClockConfig {

        @Bean
        Clock clock() {
            return BookFixtures.FIXED_CLOCK;
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookQueryService bookQueryService;

    @MockitoBean
    private BookCommandService bookCommandService;

    @Test
    void findAllReturns200WithBooks() throws Exception {
        // Arrange
        when(bookQueryService.findAll()).thenReturn(List.of(BookFixtures.duneResponse(1L)));

        // Act + Assert
        mockMvc.perform(get("/api/books"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].isbn").value(BookFixtures.DUNE_ISBN));
    }

    @Test
    void findByIdReturns200WithAllFields() throws Exception {
        // Arrange
        when(bookQueryService.findById(1L)).thenReturn(BookFixtures.duneResponse(1L));

        // Act + Assert
        mockMvc.perform(get("/api/books/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.isbn").value(BookFixtures.DUNE_ISBN))
                .andExpect(jsonPath("$.title").value(BookFixtures.DUNE_TITLE))
                .andExpect(jsonPath("$.publishedYear").value(1965))
                .andExpect(jsonPath("$.totalCopies").value(3))
                .andExpect(jsonPath("$.availableCopies").value(3))
                .andExpect(jsonPath("$.createdAt").value("2026-06-15T10:00:00Z"));
    }

    @Test
    void findByIdReturns404WhenBookIsMissing() throws Exception {
        // Arrange
        when(bookQueryService.findById(99L)).thenThrow(new BookNotFoundException(99L));

        // Act + Assert
        mockMvc.perform(get("/api/books/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Book with id 99 was not found"));
    }

    @Test
    void createReturns201WithLocation() throws Exception {
        // Arrange
        when(bookCommandService.create(any(BookRequest.class))).thenReturn(BookFixtures.duneResponse(1L));

        // Act + Assert
        mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content(BookFixtures.DUNE_JSON))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/books/1"))
                .andExpect(jsonPath("$.id").value(1));
        verify(bookCommandService).create(BookFixtures.duneRequest());
    }

    @Test
    void createAcceptsCurrentYear() throws Exception {
        // Arrange
        when(bookCommandService.create(any(BookRequest.class))).thenReturn(BookFixtures.duneResponse(1L));

        // Act + Assert
        mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON)
                        .content(BookFixtures.json(BookFixtures.DUNE_ISBN, "Dune", BookFixtures.CURRENT_YEAR, 1)))
                .andExpect(status().isCreated());
    }

    @Test
    void createReturns409WhenIsbnIsTaken() throws Exception {
        // Arrange
        when(bookCommandService.create(any(BookRequest.class)))
                .thenThrow(new BookAlreadyExistsException(BookFixtures.DUNE_ISBN));

        // Act + Assert
        mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content(BookFixtures.DUNE_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Book with ISBN '9780441172719' already exists"));
    }

    static Stream<Arguments> invalidRequests() {
        return Stream.of(
                Arguments.of(BookFixtures.json("123", "Dune", 1965, 3), "isbn"),
                Arguments.of(BookFixtures.json("97804411727190", "Dune", 1965, 3), "isbn"),
                Arguments.of(BookFixtures.json("978044117271X", "Dune", 1965, 3), "isbn"),
                Arguments.of(BookFixtures.json(null, "Dune", 1965, 3), "isbn"),
                Arguments.of(BookFixtures.json(BookFixtures.DUNE_ISBN, " ", 1965, 3), "title"),
                Arguments.of(BookFixtures.json(BookFixtures.DUNE_ISBN, "a".repeat(201), 1965, 3), "title"),
                Arguments.of(BookFixtures.json(BookFixtures.DUNE_ISBN, "Dune", 1449, 3), "publishedYear"),
                Arguments.of(BookFixtures.json(BookFixtures.DUNE_ISBN, "Dune", BookFixtures.CURRENT_YEAR + 1, 3),
                        "publishedYear"),
                Arguments.of(BookFixtures.json(BookFixtures.DUNE_ISBN, "Dune", null, 3), "publishedYear"),
                Arguments.of(BookFixtures.json(BookFixtures.DUNE_ISBN, "Dune", 1965, 0), "totalCopies"),
                Arguments.of(BookFixtures.json(BookFixtures.DUNE_ISBN, "Dune", 1965, null), "totalCopies"));
    }

    @ParameterizedTest
    @MethodSource("invalidRequests")
    void createReturns400WithFieldErrorWhenRequestIsInvalid(String body, String field) throws Exception {
        // Act + Assert
        mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Request validation failed"))
                .andExpect(jsonPath("$.errors." + field).exists());
        verifyNoInteractions(bookCommandService);
    }

    @Test
    void createReturnsIsbnMessageFromContract() throws Exception {
        // Act + Assert
        mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON)
                        .content(BookFixtures.json("123", "Dune", 1965, 3)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.isbn").value("must have exactly 13 digits"));
    }

    @Test
    void updateReturns200WithUpdatedBook() throws Exception {
        // Arrange
        when(bookCommandService.update(eq(1L), any(BookRequest.class))).thenReturn(BookFixtures.duneResponse(1L));

        // Act + Assert
        mockMvc.perform(put("/api/books/1").contentType(MediaType.APPLICATION_JSON).content(BookFixtures.DUNE_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value(BookFixtures.DUNE_TITLE));
    }

    @Test
    void updateReturns404WhenBookIsMissing() throws Exception {
        // Arrange
        when(bookCommandService.update(eq(99L), any(BookRequest.class))).thenThrow(new BookNotFoundException(99L));

        // Act + Assert
        mockMvc.perform(put("/api/books/99").contentType(MediaType.APPLICATION_JSON).content(BookFixtures.DUNE_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Book with id 99 was not found"));
    }

    @Test
    void updateReturns400WhenRequestIsInvalid() throws Exception {
        // Act + Assert
        mockMvc.perform(put("/api/books/1").contentType(MediaType.APPLICATION_JSON)
                        .content(BookFixtures.json("123", "Dune", 1965, 3)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.isbn").exists());
        verifyNoInteractions(bookCommandService);
    }

    @Test
    void deleteReturns204WhenBookExists() throws Exception {
        // Act + Assert
        mockMvc.perform(delete("/api/books/1"))
                .andExpect(status().isNoContent());
        verify(bookCommandService).delete(1L);
    }

    @Test
    void deleteReturns404WhenBookIsMissing() throws Exception {
        // Arrange
        doThrow(new BookNotFoundException(99L)).when(bookCommandService).delete(99L);

        // Act + Assert
        mockMvc.perform(delete("/api/books/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Book with id 99 was not found"));
    }
}
