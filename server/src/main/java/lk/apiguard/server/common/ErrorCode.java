package lk.apiguard.server.common;

import org.springframework.http.HttpStatus;

/** The error codes of docs/API-CONTRACT.md. The web app decides by the code, not by the text. */
public enum ErrorCode {

    VALIDATION_FAILED(HttpStatus.BAD_REQUEST, "Validation failed", "The request is not valid."),
    UNAUTHENTICATED(HttpStatus.UNAUTHORIZED, "Login needed", "The token is missing, wrong or expired."),
    BAD_CREDENTIALS(HttpStatus.UNAUTHORIZED, "Login failed", "Wrong email or password."),
    NOT_FOUND(HttpStatus.NOT_FOUND, "Not found", "It does not exist, or it is not yours."),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "Method not allowed", "This path does not support this method."),
    EMAIL_TAKEN(HttpStatus.CONFLICT, "Email taken", "This email already has an account."),
    UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Wrong format", "This path does not accept this format."),
    TOO_MANY_REQUESTS(HttpStatus.TOO_MANY_REQUESTS, "Too many tries", "Too many tries. Please wait and try again."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Internal error", "Something went wrong on our side.");

    private final HttpStatus status;
    private final String title;
    private final String detail;

    ErrorCode(HttpStatus status, String title, String detail) {
        this.status = status;
        this.title = title;
        this.detail = detail;
    }

    public HttpStatus status() {
        return status;
    }

    public String title() {
        return title;
    }

    public String detail() {
        return detail;
    }

    /** For errors that Spring or Tomcat finds before our own code runs. */
    static ErrorCode forStatus(int status) {
        return switch (status) {
            case 401 -> UNAUTHENTICATED;
            case 404 -> NOT_FOUND;
            case 405 -> METHOD_NOT_ALLOWED;
            case 415 -> UNSUPPORTED_MEDIA_TYPE;
            default -> status >= 400 && status < 500 ? VALIDATION_FAILED : INTERNAL_ERROR;
        };
    }
}
