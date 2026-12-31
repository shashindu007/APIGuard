package lk.apiguard.server.common;

import java.util.List;

import lk.apiguard.server.common.ErrorResponse.FieldProblem;

/** Our services throw this. ApiErrorHandler turns it into an error answer. */
public class ApiException extends RuntimeException {

    private final ErrorCode code;
    private final List<FieldProblem> fieldErrors;

    public ApiException(ErrorCode code) {
        this(code, null);
    }

    private ApiException(ErrorCode code, List<FieldProblem> fieldErrors) {
        super(code.detail());
        this.code = code;
        this.fieldErrors = fieldErrors;
    }

    /** For a rule that an annotation on the request record cannot check. Never put the value in the message. */
    public static ApiException wrongField(String field, String message) {
        return new ApiException(ErrorCode.VALIDATION_FAILED, List.of(new FieldProblem(field, message)));
    }

    public ErrorCode code() {
        return code;
    }

    /** Null when the error is not about a field. */
    List<FieldProblem> fieldErrors() {
        return fieldErrors;
    }
}
