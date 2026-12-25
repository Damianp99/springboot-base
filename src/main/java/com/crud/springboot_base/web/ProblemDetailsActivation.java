package com.crud.springboot_base.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.context.support.WebApplicationContextUtils;

/**
 * Detects whether {@link CrudProblemDetailExceptionHandler} is active for the
 * current request. Direct controller calls without a request context stay inactive,
 * which preserves the historical empty {@code 404} response.
 */
public final class ProblemDetailsActivation {

    private ProblemDetailsActivation() {
    }

    public static boolean isActive() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (!(attributes instanceof ServletRequestAttributes servletRequestAttributes)) {
            return false;
        }
        HttpServletRequest request = servletRequestAttributes.getRequest();
        if (request.getServletContext() == null) {
            return false;
        }
        WebApplicationContext context =
                WebApplicationContextUtils.getWebApplicationContext(request.getServletContext());
        if (context == null) {
            return false;
        }
        return context.getBeanNamesForType(CrudProblemDetailExceptionHandler.class, false, false).length > 0;
    }
}
