package lk.apiguard.server.common;

import java.io.IOException;
import java.util.UUID;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Gives every request its own ID. It is in the error answer and in our log, so we can find what happened.
 * It runs first, because the login check can already end with an error.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestIdFilter extends OncePerRequestFilter {

    private static final String NAME = "requestId";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain next)
            throws ServletException, IOException {
        String id = UUID.randomUUID().toString();
        request.setAttribute(NAME, id);
        MDC.put(NAME, id);
        try {
            next.doFilter(request, response);
        } finally {
            // Tomcat uses the same thread again for another request.
            MDC.remove(NAME);
        }
    }

    static String idOf(HttpServletRequest request) {
        return (String) request.getAttribute(NAME);
    }
}
