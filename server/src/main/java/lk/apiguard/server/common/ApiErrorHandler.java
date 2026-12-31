package lk.apiguard.server.common;

import java.util.Comparator;
import java.util.List;

import lk.apiguard.server.common.ErrorResponse.FieldProblem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Turns every error into the one format of the contract. It never repeats what the user sent. */
@RestControllerAdvice
public class ApiErrorHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiErrorHandler.class);

    @ExceptionHandler
    ResponseEntity<Object> handleOurOwnError(ApiException error, ServletWebRequest request) {
        return ErrorResponse.create(error.code(), error.fieldErrors(), request.getRequest(), new HttpHeaders());
    }

    @ExceptionHandler
    ResponseEntity<Object> handleTooManyRequests(TooManyRequestsException error, ServletWebRequest request) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.RETRY_AFTER, String.valueOf(error.secondsToWait()));
        return ErrorResponse.create(error.code(), request.getRequest(), headers);
    }

    /** SecurityConfig sends a request without a good token here. */
    @ExceptionHandler
    ResponseEntity<Object> handleMissingLogin(AuthenticationException error, ServletWebRequest request) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        return ErrorResponse.create(ErrorCode.UNAUTHENTICATED, request.getRequest(), headers);
    }

    /** Our mistake. The details are only in our log, never in the answer. */
    @ExceptionHandler
    ResponseEntity<Object> handleOurMistake(Exception error, ServletWebRequest request) {
        log.error("Unexpected error", error);
        return ErrorResponse.create(ErrorCode.INTERNAL_ERROR, request.getRequest(), new HttpHeaders());
    }

    /** A request record has a wrong or missing field. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException error,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldProblem> fieldErrors = error.getBindingResult().getFieldErrors().stream()
                .map(problem -> new FieldProblem(problem.getField(), problem.getDefaultMessage()))
                .sorted(Comparator.comparing(FieldProblem::field))
                .toList();
        return ErrorResponse.create(ErrorCode.VALIDATION_FAILED, fieldErrors,
                ((ServletWebRequest) request).getRequest(), headers);
    }

    /** All other errors that Spring finds, for example broken JSON or an unknown path. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception error, Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        if (status.is5xxServerError()) {
            log.error("Unexpected error", error);
        }
        return ErrorResponse.create(ErrorCode.forStatus(status.value()), ((ServletWebRequest) request).getRequest(),
                headers);
    }
}
