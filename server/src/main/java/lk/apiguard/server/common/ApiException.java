package lk.apiguard.server.common;

/** Our services throw this. ApiErrorHandler turns it into an error answer. */
public class ApiException extends RuntimeException {

    private final ErrorCode code;

    public ApiException(ErrorCode code) {
        super(code.detail());
        this.code = code;
    }

    public ErrorCode code() {
        return code;
    }
}
