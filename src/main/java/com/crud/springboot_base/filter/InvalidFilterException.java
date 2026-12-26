package com.crud.springboot_base.filter;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Raised when a dynamic filter query parameter violates the allowlist, uses an
 * unsupported operator, or carries a value that cannot be converted to the target field type.
 *
 * <p>Annotated with {@link ResponseStatus} ({@code 400 Bad Request}) so clients receive
 * HTTP 400 even when RFC 9457 problem details are disabled. When problem details are
 * active, {@code CrudProblemDetailExceptionHandler} maps this exception to an
 * {@code application/problem+json} response.
 */
@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidFilterException extends RuntimeException {

    private final String parameter;
    private final String reason;

    public InvalidFilterException(String parameter, String reason) {
        this(parameter, reason, null);
    }

    public InvalidFilterException(String parameter, String reason, Throwable cause) {
        super(formatMessage(parameter, reason), cause);
        this.parameter = parameter;
        this.reason = reason;
    }

    /**
     * Returns the offending query parameter name, if applicable.
     *
     * @return query parameter name, or {@code null}
     */
    public String getParameter() {
        return parameter;
    }

    /**
     * Returns the concise validation reason associated with {@link #getParameter()}.
     *
     * @return failure reason
     */
    public String getReason() {
        return reason;
    }

    private static String formatMessage(String parameter, String reason) {
        String safeReason = reason == null || reason.isBlank() ? "Invalid filter parameter" : reason;
        if (parameter == null || parameter.isBlank()) {
            return safeReason;
        }
        return "Invalid filter '" + parameter + "': " + safeReason;
    }
}
