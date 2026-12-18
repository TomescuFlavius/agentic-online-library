package ro.mycode.onlinelibrary.books.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ro.mycode.onlinelibrary.books.BookFixtures;
import ro.mycode.onlinelibrary.books.dto.BookRequest;
import ro.mycode.onlinelibrary.books.dto.BookResponse;
import ro.mycode.onlinelibrary.books.exceptions.BookAlreadyExistsException;
import ro.mycode.onlinelibrary.books.exceptions.BookNotFoundException;
import ro.mycode.onlinelibrary.books.model.Book;
import ro.mycode.onlinelibrary.books.repository.BookRepository;

@ExtendWith(MockitoExtension.class)
class BookCommandServiceTest {

    @Mock
    private BookRepository bookRepository;

    private BookCommandServiceImpl bookCommandService;

    @BeforeEach
    void setUp() {
        bookCommandService = new BookCommandServiceImpl(bookRepository, BookFixtures.FIXED_CLOCK);
    }

    @Test
    void createSavesBookWhenIsbnIsFree() {
        // Arrange
        when(bookRepository.existsByIsbn(BookFixtures.DUNE_ISBN)).thenReturn(false);
        when(bookRepository.save(any(Book.class))).thenReturn(BookFixtures.dune(1L));

        // Act
        BookResponse created = bookCommandService.create(BookFixtures.duneRequest());

        // Assert
        assertThat(created).isEqualTo(BookFixtures.duneResponse(1L));
    }

    @Test
    void createTakesCreatedAtFromClock() {
        // Arrange
        when(bookRepository.existsByIsbn(BookFixtures.DUNE_ISBN)).thenReturn(false);
        when(bookRepository.save(any(Book.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        bookCommandService.create(BookFixtures.duneRequest());

        // Assert
        ArgumentCaptor<Book> saved = ArgumentCaptor.forClass(Book.class);
        verify(bookRepository).save(saved.capture());
        assertThat(saved.getValue().getCreatedAt()).isEqualTo(BookFixtures.NOW);
        assertThat(saved.getValue().getIsbn()).isEqualTo(BookFixtures.DUNE_ISBN);
        assertThat(saved.getValue().getTitle()).isEqualTo(BookFixtures.DUNE_TITLE);
        assertThat(saved.getValue().getPublishedYear()).isEqualTo(1965);
        assertThat(saved.getValue().getTotalCopies()).isEqualTo(3);
    }

    @Test
    void createThrowsWhenIsbnIsTaken() {
        // Arrange
        when(bookRepository.existsByIsbn(BookFixtures.DUNE_ISBN)).thenReturn(true);

        // Act + Assert
        assertThatThrownBy(() -> bookCommandService.create(BookFixtures.duneRequest()))
                .isInstanceOf(BookAlreadyExistsException.class)
                .hasMessage("Book with ISBN '9780441172719' already exists");
        verify(bookRepository, never()).save(any(Book.class));
    }

    @Test
    void updateCopiesRequestFieldsOntoExistingBook() {
        // Arrange
        BookRequest request = new BookRequest("9780441013593", "Dune (anniversary)", 2005, 5);
        when(bookRepository.findById(1L)).thenReturn(Optional.of(BookFixtures.dune(1L)));
        when(bookRepository.existsByIsbnAndIdNot("9780441013593", 1L)).thenReturn(false);
        when(bookRepository.save(any(Book.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        BookResponse updated = bookCommandService.update(1L, request);

        // Assert
        ArgumentCaptor<Book> saved = ArgumentCaptor.forClass(Book.class);
        verify(bookRepository).save(saved.capture());
        assertThat(saved.getValue().getIsbn()).isEqualTo("9780441013593");
        assertThat(saved.getValue().getTitle()).isEqualTo("Dune (anniversary)");
        assertThat(saved.getValue().getPublishedYear()).isEqualTo(2005);
        assertThat(saved.getValue().getTotalCopies()).isEqualTo(5);
        assertThat(saved.getValue().getCreatedAt()).isEqualTo(BookFixtures.NOW);
        assertThat(updated.availableCopies()).isEqualTo(5);
    }

    @Test
    void updateThrowsWhenBookIsMissing() {
        // Arrange
        when(bookRepository.findById(99L)).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> bookCommandService.update(99L, BookFixtures.duneRequest()))
                .isInstanceOf(BookNotFoundException.class)
                .hasMessage("Book with id 99 was not found");
        verify(bookRepository, never()).save(any(Book.class));
    }

    @Test
    void updateThrowsWhenIsbnBelongsToAnotherBook() {
        // Arrange
        when(bookRepository.findById(2L)).thenReturn(Optional.of(BookFixtures.hobbit(2L)));
        when(bookRepository.existsByIsbnAndIdNot(BookFixtures.DUNE_ISBN, 2L)).thenReturn(true);

        // Act + Assert
        assertThatThrownBy(() -> bookCommandService.update(2L, BookFixtures.duneRequest()))
                .isInstanceOf(BookAlreadyExistsException.class);
        verify(bookRepository, never()).save(any(Book.class));
    }

    @Test
    void deleteRemovesExistingBook() {
        // Arrange
        Book dune = BookFixtures.dune(1L);
        when(bookRepository.findById(1L)).thenReturn(Optional.of(dune));

        // Act
        bookCommandService.delete(1L);

        // Assert
        verify(bookRepository).delete(dune);
    }

    @Test
    void deleteThrowsWhenBookIsMissing() {
        // Arrange
        when(bookRepository.findById(99L)).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> bookCommandService.delete(99L))
                .isInstanceOf(BookNotFoundException.class);
        verify(bookRepository, never()).delete(any(Book.class));
    }
}
