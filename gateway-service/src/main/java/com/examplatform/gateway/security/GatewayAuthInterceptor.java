package com.examplatform.gateway.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

@Component
public class GatewayAuthInterceptor implements HandlerInterceptor {
    public static final String IDENTITY_ATTRIBUTE = VerifiedIdentity.class.getName();
    private static final Pattern SESSION_RESULT_PATH =
            Pattern.compile("^/api/results/[^/]+$");
    private static final Set<String> STAFF_ROLES =
            Set.of("TEACHER", "INSTRUCTOR", "ADMIN");

    private final JwtTokenVerifier tokenVerifier;

    public GatewayAuthInterceptor(JwtTokenVerifier tokenVerifier) {
        this.tokenVerifier = tokenVerifier;
    }

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler) {
        String path = request.getRequestURI();
        String method = request.getMethod() == null
                ? ""
                : request.getMethod().toUpperCase(Locale.ROOT);

        if ("POST".equals(method) && "/api/users/auth/login".equals(path)) {
            return true;
        }

        String authorization = request.getHeader("Authorization");
        String bearerPrefix = "Bearer ";
        if (authorization == null || authorization.length() <= bearerPrefix.length()
                || !authorization.regionMatches(true, 0, bearerPrefix, 0, bearerPrefix.length())) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return false;
        }

        VerifiedIdentity identity = tokenVerifier.verify(
                authorization.substring(bearerPrefix.length()).trim());
        if (identity == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return false;
        }

        String role = identity.role() == null
                ? ""
                : identity.role().trim().toUpperCase(Locale.ROOT);

        if ("STUDENT".equals(role)) {
            if (!studentMayAccess(method, path)) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                return false;
            }
        } else if (!STAFF_ROLES.contains(role)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            return false;
        }

        // Only an administrator creates accounts.
        if (path.startsWith("/api/users/register") && !"ADMIN".equals(role)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            return false;
        }

        request.setAttribute(IDENTITY_ATTRIBUTE, identity);
        return true;
    }

    private boolean studentMayAccess(String method, String path) {
        if (path.equals("/api/exams/sessions")
                || path.startsWith("/api/exams/sessions/")) {
            return "GET".equals(method) || "POST".equals(method) || "PUT".equals(method);
        }
        if (path.equals("/api/questions") || path.startsWith("/api/questions/")) {
            // Students read questions, never the answer keys.
            return "GET".equals(method) && path.matches("^/api/questions(/\\d+)?$");
        }
        if (path.equals("/api/exams") || path.startsWith("/api/exams/")) {
            return "GET".equals(method);
        }
        if (path.endsWith("/export.csv") || path.startsWith("/api/results/exams/")) {
            return false;
        }
        return "GET".equals(method) && SESSION_RESULT_PATH.matcher(path).matches();
    }
}