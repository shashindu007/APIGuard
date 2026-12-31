package lk.apiguard.server.auth;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import lk.apiguard.server.common.TooManyRequestsException;

/**
 * Allows a number of attempts for each key. The time starts with the first attempt.
 * The counters are in memory, because we run only one server. A restart clears them.
 */
class AttemptLimiter {

    private record Window(Instant end, int used) {
    }

    private final int maxAttempts;
    private final Duration length;
    private final Clock clock;
    private final Map<String, Window> windows = new HashMap<>();

    AttemptLimiter(int maxAttempts, Duration length, Clock clock) {
        this.maxAttempts = maxAttempts;
        this.length = length;
        this.clock = clock;
    }

    /**
     * Call this before the work, not after it. Otherwise 100 requests at the same moment would all see a free counter.
     * "synchronized" lets only one request at a time read and change the counters.
     */
    synchronized void take(String key) {
        Instant now = clock.instant();
        // Old counters go away here, so the memory does not fill up.
        windows.values().removeIf(window -> !now.isBefore(window.end()));

        Window window = windows.getOrDefault(key, new Window(now.plus(length), 0));
        if (window.used() >= maxAttempts) {
            throw new TooManyRequestsException(Duration.between(now, window.end()));
        }
        windows.put(key, new Window(window.end(), window.used() + 1));
    }

    /** The attempt does not count after all, for example because the password was right. */
    synchronized void giveBack(String key) {
        windows.computeIfPresent(key, (sameKey, window) ->
                window.used() > 1 ? new Window(window.end(), window.used() - 1) : null);
    }
}
