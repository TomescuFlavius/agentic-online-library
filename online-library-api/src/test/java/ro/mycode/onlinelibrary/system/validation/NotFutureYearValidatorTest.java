package ro.mycode.onlinelibrary.system.validation;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class NotFutureYearValidatorTest {

    private final NotFutureYearValidator validator =
            new NotFutureYearValidator(Clock.fixed(Instant.parse("2026-12-31T22:00:00Z"), ZoneOffset.UTC));

    @Test
    void acceptsCurrentYear() {
        // Act + Assert
        assertThat(validator.isValid(2026, null)).isTrue();
    }

    @Test
    void acceptsPastYear() {
        // Act + Assert
        assertThat(validator.isValid(1450, null)).isTrue();
    }

    @Test
    void rejectsNextYear() {
        // Act + Assert
        assertThat(validator.isValid(2027, null)).isFalse();
    }

    @Test
    void leavesNullToNotNull() {
        // Act + Assert
        assertThat(validator.isValid(null, null)).isTrue();
    }

    @Test
    void usesTheZoneOfTheClock() {
        // Arrange
        NotFutureYearValidator bucharest = new NotFutureYearValidator(
                Clock.fixed(Instant.parse("2026-12-31T22:00:00Z"), ZoneOffset.ofHours(2)));

        // Act + Assert
        assertThat(bucharest.isValid(2027, null)).isTrue();
    }
}
