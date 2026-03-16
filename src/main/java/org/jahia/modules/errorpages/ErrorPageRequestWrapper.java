package org.jahia.modules.errorpages;

import java.util.Collections;
import java.util.Enumeration;
import java.util.Map;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletRequestWrapper;

/**
 * Wraps the incoming request and hides all parameters so that the re-rendered
 * error page does not accidentally receive the original request's form data,
 * preventing parameter injection into the error page rendering context.
 */
public class ErrorPageRequestWrapper extends HttpServletRequestWrapper {

    public ErrorPageRequestWrapper(HttpServletRequest request) {
        super(request);
    }

    @Override
    public Map<String, String[]> getParameterMap() {
        return Collections.emptyMap();
    }

    @Override
    public String getParameter(String name) {
        return null;
    }

    @Override
    public Enumeration<String> getParameterNames() {
        return Collections.emptyEnumeration();
    }

    @Override
    public String[] getParameterValues(String name) {
        return null;
    }
}
