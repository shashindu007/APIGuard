package lk.apiguard.server.common;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/** The one error format of docs/API-CONTRACT.md, section 2. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
        String type,
        String title,
        int status,
        String detail,
        ErrorCode code,
        String requestId,
        List<FieldProblem> fieldErrors) {

    /** It names the field, but never repeats the value, because that could be a password. */
    public record FieldProblem(String field, String message) {
    }

    static ResponseEntity<Object> create(ErrorCode code, HttpServletRequest request, HttpHeaders headers) {
        return create(code, null, request, headers);
    }

    static ResponseEntity<Object> create(ErrorCode code, List<FieldProblem> fieldErrors, HttpServletRequest request,
            HttpHeaders headers) {
        String detail = fieldErrors == null ? code.detail() : "One or more fields are not valid.";
        ErrorResponse body = new ErrorResponse("about:blank", code.title(), code.status().value(), detail, code,
                RequestIdFilter.idOf(request), fieldErrors);
        return ResponseEntity.status(code.status())
                .headers(headers)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(body);
    }
}
