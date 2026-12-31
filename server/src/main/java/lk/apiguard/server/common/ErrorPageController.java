package lk.apiguard.server.common;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Tomcat sends errors here that happen outside our controllers, for example a forbidden character in the address. */
@RestController
public class ErrorPageController implements ErrorController {

    @RequestMapping("/error")
    ResponseEntity<Object> showError(HttpServletRequest request) {
        Object status = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        // No status: there was no error, and somebody opened this page directly.
        ErrorCode code = status instanceof Integer number ? ErrorCode.forStatus(number) : ErrorCode.NOT_FOUND;
        return ErrorResponse.create(code, request, new HttpHeaders());
    }
}
