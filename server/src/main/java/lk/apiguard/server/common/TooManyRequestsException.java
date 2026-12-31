package lk.apiguard.server.common;

import java.time.Duration;

public class TooManyRequestsException extends ApiException {

    private final Duration waitTime;

    public TooManyRequestsException(Duration waitTime) {
        super(ErrorCode.TOO_MANY_REQUESTS);
        this.waitTime = waitTime;
    }

    /** Rounded up, so nobody comes back too early. */
    public long secondsToWait() {
        return waitTime.toSeconds() + 1;
    }
}
