package com.entrepanuelo.dance.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerMapping;

import java.util.Arrays;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class DiagnosticLogUtils {

    private static final Pattern EMAIL = Pattern.compile(
            "(?i)[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,}");
    private static final Pattern LONG_NUMBER = Pattern.compile("(?<!\\d)\\d{6,20}(?!\\d)");
    private static final Pattern SECRET_ASSIGNMENT = Pattern.compile(
            "(?i)(password|passwd|token|secret|authorization|dni|documento|correo|email)"
                    + "\\s*[:=]\\s*[^\\s,;)}]+");
    private static final Pattern DATABASE_KEY_VALUE = Pattern.compile(
            "(?i)(key\\s*\\([^)]*\\)\\s*=\\s*\\()[^)]*(\\))");
    private static final Pattern SAFE_PATH_SEGMENT = Pattern.compile(
            "^(?:\\d{6,20}|[A-Za-z0-9_-]{40,}|[^/]+@[^/]+)$");

    private DiagnosticLogUtils() {
    }

    public static String route(HttpServletRequest request) {
        Object pattern = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        if (pattern != null) {
            return pattern.toString();
        }
        return sanitizePath(request.getRequestURI());
    }

    public static String handler(HttpServletRequest request) {
        Object handler = request.getAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE);
        if (handler instanceof HandlerMethod method) {
            return method.getBeanType().getSimpleName() + "#" + method.getMethod().getName();
        }
        return "unmapped";
    }

    public static String sanitizePath(String path) {
        if (path == null) {
            return "/";
        }
        return Arrays.stream(path.split("/", -1))
                .map(segment -> SAFE_PATH_SEGMENT.matcher(segment).matches()
                        ? "{redacted}" : sanitize(segment))
                .collect(Collectors.joining("/"));
    }

    public static String sanitize(String value) {
        if (value == null || value.isBlank()) {
            return value;
        }
        String sanitized = SECRET_ASSIGNMENT.matcher(value).replaceAll("$1=[REDACTED]");
        sanitized = DATABASE_KEY_VALUE.matcher(sanitized).replaceAll("$1[REDACTED]$2");
        sanitized = EMAIL.matcher(sanitized).replaceAll("[REDACTED_EMAIL]");
        sanitized = LONG_NUMBER.matcher(sanitized).replaceAll("[REDACTED_NUMBER]");
        sanitized = sanitized.replace('\r', ' ').replace('\n', ' ').replace('\t', ' ');
        return sanitized.length() <= 500 ? sanitized : sanitized.substring(0, 500) + "...";
    }

    public static String applicationFrames(Throwable throwable) {
        if (throwable == null) {
            return "none";
        }
        return Arrays.stream(throwable.getStackTrace())
                .filter(frame -> frame.getClassName().startsWith("com.entrepanuelo.dance"))
                .limit(8)
                .map(frame -> frame.getClassName() + "#" + frame.getMethodName()
                        + ":" + frame.getLineNumber())
                .collect(Collectors.joining(" <- "));
    }

    public static String causeTypes(Throwable throwable) {
        StringBuilder result = new StringBuilder();
        Throwable current = throwable;
        int depth = 0;
        while (current != null && depth < 8) {
            if (depth > 0) {
                result.append(" <- ");
            }
            result.append(current.getClass().getSimpleName());
            current = current.getCause();
            depth++;
        }
        return result.toString();
    }
}
