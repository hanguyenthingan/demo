package com.example.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class ControllerSecurityFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {

        SanitizingHttpServletRequestWrapper sanitizedRequest =
            new SanitizingHttpServletRequestWrapper(request);
        ContentCachingResponseWrapper cachedResponse =
            new ContentCachingResponseWrapper(response);

        filterChain.doFilter(sanitizedRequest, cachedResponse);

        encodeResponseIfNeeded(cachedResponse);
        cachedResponse.copyBodyToResponse();
    }

    private void encodeResponseIfNeeded(ContentCachingResponseWrapper response) throws IOException {
        byte[] body = response.getContentAsByteArray();
        if (body.length == 0 || !shouldEncodeResponse(response.getContentType())) {
            return;
        }

        Charset charset = resolveCharset(response.getCharacterEncoding());
        String payload = new String(body, charset);
        String encoded = HtmlEscapeUtil.encode(payload);
        byte[] encodedBytes = encoded.getBytes(charset);

        response.resetBuffer();
        response.getOutputStream().write(encodedBytes);
        response.setContentLength(encodedBytes.length);
    }

    private boolean shouldEncodeResponse(String contentType) {
        if (contentType == null) {
            return false;
        }

        String normalized = contentType.toLowerCase();
        return normalized.contains("text/html") || normalized.contains("text/plain");
    }

    private Charset resolveCharset(String characterEncoding) {
        if (characterEncoding == null || characterEncoding.isBlank()) {
            return StandardCharsets.UTF_8;
        }

        try {
            return Charset.forName(characterEncoding);
        } catch (Exception ex) {
            return StandardCharsets.UTF_8;
        }
    }
}
