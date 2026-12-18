package ro.mycode.onlinelibrary.books;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import ro.mycode.onlinelibrary.books.dto.BookRequest;
import ro.mycode.onlinelibrary.books.dto.BookResponse;
import ro.mycode.onlinelibrary.books.model.Book;

public final class BookFixtures {

    public static final Instant NOW = Instant.parse("2026-06-15T10:00:00Z");
    public static final Clock FIXED_CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    public static final int CURRENT_YEAR = 2026;

    public static final String DUNE_ISBN = "9780441172719";
    public static final String DUNE_TITLE = "Dune";
    public static final String HOBBIT_ISBN = "9780547928227";
    public static final String HOBBIT_TITLE = "The Hobbit";

    public static final String DUNE_JSON = """
            {"isbn": "9780441172719", "title": "Dune", "publishedYear": 1965, "totalCopies": 3}
            """;

    private BookFixtures() {
    }

    public static BookRequest duneRequest() {
        return new BookRequest(DUNE_ISBN, DUNE_TITLE, 1965, 3);
    }

    public static Book dune(Long id) {
        return Book.builder()
                .id(id)
                .isbn(DUNE_ISBN)
                .title(DUNE_TITLE)
                .publishedYear(1965)
                .totalCopies(3)
                .createdAt(NOW)
                .build();
    }

    public static Book hobbit(Long id) {
        return Book.builder()
                .id(id)
                .isbn(HOBBIT_ISBN)
                .title(HOBBIT_TITLE)
                .publishedYear(1937)
                .totalCopies(2)
                .createdAt(NOW)
                .build();
    }

    public static BookResponse duneResponse(Long id) {
        return new BookResponse(id, DUNE_ISBN, DUNE_TITLE, 1965, 3, 3, NOW);
    }

    public static String json(String isbn, String title, Integer publishedYear, Integer totalCopies) {
        return """
                {"isbn": %s, "title": %s, "publishedYear": %s, "totalCopies": %s}
                """.formatted(quoted(isbn), quoted(title), publishedYear, totalCopies);
    }

    private static String quoted(String value) {
        return value == null ? "null" : "\"" + value + "\"";
    }
}
