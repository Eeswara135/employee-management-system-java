package com.ems.util;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.BufferedReader;
import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * HTTP request/response helpers for reading URL-encoded bodies across POST/PUT/DELETE
 * and sending standard JSON responses with no-cache headers.
 */
public final class RequestUtil {

    private RequestUtil() {
    }

    /**
     * Parses application/x-www-form-urlencoded body parameters for methods like PUT where
     * Servlet containers do not automatically populate request.getParameterMap().
     */
    public static Map<String, String> parseFormParams(HttpServletRequest request) throws IOException {
        Map<String, String> params = new HashMap<>();

        // Include query string / container-parsed parameters first
        request.getParameterMap().forEach((k, v) -> {
            if (v != null && v.length > 0) {
                params.put(k, v[0]);
            }
        });

        String contentType = request.getContentType();
        if (contentType != null && contentType.toLowerCase().contains("application/x-www-form-urlencoded")) {
            StringBuilder body = new StringBuilder();
            try (BufferedReader reader = request.getReader()) {
                String line;
                while ((line = reader.readLine()) != null) {
                    body.append(line);
                }
            }
            if (body.length() > 0) {
                for (String pair : body.toString().split("&")) {
                    if (pair.isEmpty()) {
                        continue;
                    }
                    int idx = pair.indexOf('=');
                    String key = idx > 0 ? decode(pair.substring(0, idx)) : decode(pair);
                    String val = idx > 0 && idx + 1 < pair.length() ? decode(pair.substring(idx + 1)) : "";
                    params.put(key, val);
                }
            }
        }
        return params;
    }

    private static String decode(String s) {
        return URLDecoder.decode(s, StandardCharsets.UTF_8);
    }

    public static void writeJson(HttpServletResponse response, int statusCode, String jsonBody) throws IOException {
        response.setStatus(statusCode);
        response.setContentType("application/json;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
        response.setHeader("Pragma", "no-cache");
        response.getWriter().write(jsonBody);
    }
}
