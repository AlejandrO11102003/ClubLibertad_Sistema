package com.entrepanuelo.dance.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.slf4j.MDC;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

@Component
@Slf4j
public class RequestLoggingFilter extends OncePerRequestFilter {

    private static final Pattern REQUEST_ID = Pattern.compile("[A-Za-z0-9._-]{1,64}");

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {

        String requestId = requestId(request.getHeader("X-Request-Id"));
        response.setHeader("X-Request-Id", requestId);
        MDC.put("requestId", requestId);
        long inicio = System.nanoTime();
        log.info("HTTP_IN requestId={} method={} path={} queryKeys={} source={} "
                        + "contentType={} contentLength={}",
                requestId,
                request.getMethod(),
                DiagnosticLogUtils.sanitizePath(request.getRequestURI()),
                queryKeys(request),
                request.getRemoteAddr(),
                request.getContentType() == null ? "-" : request.getContentType(),
                request.getContentLengthLong());

        try {
            filterChain.doFilter(request, response);
        } finally {
            Authentication authentication =
                    SecurityContextHolder.getContext().getAuthentication();
            String usuario = authentication != null && authentication.isAuthenticated()
                    ? enmascararIdentidad(authentication.getName())
                    : "anonimo";
            long duracionMs = (System.nanoTime() - inicio) / 1_000_000;
            String ruta = DiagnosticLogUtils.route(request);
            String destino = DiagnosticLogUtils.handler(request);
            String resumen = "HTTP_OUT requestId=" + requestId
                    + " method=" + request.getMethod()
                    + " route=" + ruta
                    + " handler=" + destino
                    + " status=" + response.getStatus()
                    + " durationMs=" + duracionMs
                    + " responseType=" + (response.getContentType() == null
                        ? "-" : response.getContentType())
                    + " responseLength=" + headerOrDash(response, "Content-Length")
                    + " user=" + usuario;

            if (response.getStatus() >= 500) {
                log.error(resumen);
            } else if (response.getStatus() >= 400) {
                log.warn(resumen);
            } else {
                log.info(resumen);
            }
            MDC.remove("requestId");
        }
    }

    private String requestId(String incoming) {
        if (incoming != null && REQUEST_ID.matcher(incoming).matches()) {
            return incoming;
        }
        return UUID.randomUUID().toString();
    }

    private List<String> queryKeys(HttpServletRequest request) {
        List<String> keys = new ArrayList<>();
        Enumeration<String> names = request.getParameterNames();
        while (names.hasMoreElements()) {
            String name = names.nextElement();
            keys.add(name.replaceAll("[^A-Za-z0-9_.-]", "_"));
        }
        return keys;
    }

    private String headerOrDash(HttpServletResponse response, String name) {
        String value = response.getHeader(name);
        return value == null ? "-" : value;
    }

    private String enmascararIdentidad(String identidad) {
        if (identidad == null || identidad.length() <= 4) {
            return "autenticado";
        }
        return identidad.substring(0, 2)
                + "***"
                + identidad.substring(identidad.length() - 2);
    }
}
