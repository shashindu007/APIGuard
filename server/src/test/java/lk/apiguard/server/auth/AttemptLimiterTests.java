package lk.apiguard.server.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNoException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import lk.apiguard.server.common.TooManyRequestsException;
import org.junit.jupiter.api.Test;

/** Unit tests with our own clock, so nobody has to wait 15 minutes. */
class AttemptLimiterTests {

    private final TestClock clock = new TestClock();
    private final AttemptLimiter limiter = new AttemptLimiter(2, Duration.ofMinutes(15), clock);

    @Test
    void refusesTheNextAttemptAndSaysHowLongToWait() {
        limiter.take("a");
        clock.now = clock.now.plus(Duration.ofMinutes(5));
        limiter.take("a");

        assertThatExceptionOfType(TooManyRequestsException.class).isThrownBy(() -> limiter.take("a"))
                .satisfies(error -> assertThat(error.secondsToWait()).isEqualTo(10 * 60 + 1));
        assertThatNoException().isThrownBy(() -> limiter.take("b"));
    }

    @Test
    void worksAgainWhenTheTimeIsOver() {
        limiter.take("a");
        limiter.take("a");

        clock.now = clock.now.plus(Duration.ofMinutes(15));

        assertThatNoException().isThrownBy(() -> limiter.take("a"));
    }

    @Test
    void anAttemptThatIsGivenBackDoesNotCount() {
        for (int i = 0; i < 10; i++) {
            limiter.take("a");
            limiter.giveBack("a");
        }
        limiter.take("a");
        limiter.take("a");

        assertThatExceptionOfType(TooManyRequestsException.class).isThrownBy(() -> limiter.take("a"));
    }

    private static class TestClock extends Clock {

        private Instant now = Instant.parse("2027-01-15T08:30:00Z");

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }
}
