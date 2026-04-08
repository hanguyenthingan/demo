package com.example.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import java.util.Arrays;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;

public class SanitizingHttpServletRequestWrapper extends HttpServletRequestWrapper {

    public SanitizingHttpServletRequestWrapper(HttpServletRequest request) {
        super(request);
    }

    @Override
    public String getParameter(String name) {
        return HtmlEscapeUtil.encode(super.getParameter(name));
    }

    @Override
    public String[] getParameterValues(String name) {
        String[] values = super.getParameterValues(name);
        if (values == null) {
            return null;
        }
        return Arrays.stream(values)
            .map(HtmlEscapeUtil::encode)
            .toArray(String[]::new);
    }

    @Override
    public Map<String, String[]> getParameterMap() {
        Map<String, String[]> original = super.getParameterMap();
        Map<String, String[]> sanitized = new HashMap<>(original.size());

        original.forEach((key, values) -> {
            String[] encoded = Arrays.stream(values)
                .map(HtmlEscapeUtil::encode)
                .toArray(String[]::new);
            sanitized.put(key, encoded);
        });

        return Collections.unmodifiableMap(sanitized);
    }

    @Override
    public String getHeader(String name) {
        return HtmlEscapeUtil.encode(super.getHeader(name));
    }

    @Override
    public Enumeration<String> getHeaders(String name) {
        Enumeration<String> headers = super.getHeaders(name);
        if (headers == null) {
            return Collections.emptyEnumeration();
        }

        return Collections.enumeration(Collections.list(headers).stream()
            .map(HtmlEscapeUtil::encode)
            .toList());
    }
}
