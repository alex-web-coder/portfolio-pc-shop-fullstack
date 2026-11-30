package com.alexwebcoder.pcshop.common;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

/**
 * Rejects request bodies over 64 KB before anything reads them. A real order is a
 * few KB, so this only stops clients that try to make the server parse huge JSON.
 */
@Component
class RequestSizeLimitFilter extends OncePerRequestFilter {

    static final long MAX_BODY_BYTES = 64 * 1024;

    private final JsonMapper jsonMapper;

    RequestSizeLimitFilter(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long contentLength = request.getContentLengthLong();
        if (contentLength > MAX_BODY_BYTES) {
            reject(response, HttpStatus.CONTENT_TOO_LARGE, "The request body is larger than 64 KB.");
            return;
        }
        // Without a Content-Length (a chunked body) the size is unknown up front. Browsers
        // always send one for JSON, so requiring it keeps every accepted body bounded.
        if (contentLength < 0 && request.getHeader(HttpHeaders.TRANSFER_ENCODING) != null) {
            reject(response, HttpStatus.LENGTH_REQUIRED, "Request bodies need a Content-Length header.");
            return;
        }
        chain.doFilter(request, response);
    }

    private void reject(HttpServletResponse response, HttpStatus status, String detail) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        jsonMapper.writeValue(response.getOutputStream(), ProblemDetail.forStatusAndDetail(status, detail));
    }
}
