package com.examplatform.gateway.proxy;

import com.examplatform.gateway.security.GatewayAuthInterceptor;
import com.examplatform.gateway.security.VerifiedIdentity;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.Enumeration;
import java.util.Locale;
import java.util.Set;

@RestController
@RequestMapping("/api/**")
public class GatewayController {
    private static final Set<String> HOP_BY_HOP_HEADERS = Set.of(
            "connection", "keep-alive", "proxy-authenticate", "proxy-authorization",
            "te", "trailer", "transfer-encoding", "upgrade", "host", "content-length");

    private final GatewayHttpClient httpClient;
    private final String userServiceUrl;
    private final String questionServiceUrl;
    private final String examServiceUrl;
    private final String gradingServiceUrl;
    private final boolean stripApiPrefix;

    public GatewayController(
            GatewayHttpClient httpClient,
            @Value("${gateway.services.user}") String userServiceUrl,
            @Value("${gateway.services.question}") String questionServiceUrl,
            @Value("${gateway.services.exam}") String examServiceUrl,
            @Value("${gateway.services.grading}") String gradingServiceUrl,
            @Value("${gateway.strip-api-prefix:true}") boolean stripApiPrefix) {
        this.httpClient = httpClient;
        this.userServiceUrl = userServiceUrl;
        this.questionServiceUrl = questionServiceUrl;
        this.examServiceUrl = examServiceUrl;
        this.gradingServiceUrl = gradingServiceUrl;
        this.stripApiPrefix = stripApiPrefix;
    }

    @RequestMapping
    public ResponseEntity<byte[]> forward(
            HttpServletRequest request,
            @RequestBody(required = false) byte[] body) {
        String path = request.getRequestURI();
        Route route = route(path);
        if (route == null) {
            return ResponseEntity.notFound().build();
        }

        URI destination = UriComponentsBuilder.fromUriString(route.serviceUrl())
                .path(route.path())
                .query(request.getQueryString())
                .build(true)
                .toUri();
        HttpHeaders headers = forwardedHeaders(request);
        VerifiedIdentity identity = (VerifiedIdentity) request.getAttribute(
                GatewayAuthInterceptor.IDENTITY_ATTRIBUTE);
        if (identity != null) {
            headers.set("X-User-Id", identity.userId());
            headers.set("X-User-Role", identity.role());
        }

        ResponseEntity<byte[]> downstream = httpClient.forward(
                destination, HttpMethod.valueOf(request.getMethod()), headers, body);
        HttpHeaders responseHeaders = new HttpHeaders();
        downstream.getHeaders().forEach((name, values) -> {
            if (!isHopByHop(name)) {
                responseHeaders.put(name, values);
            }
        });
        return ResponseEntity.status(downstream.getStatusCode())
                .headers(responseHeaders)
                .body(downstream.getBody());
    }

    private Route route(String path) {
        if (path.equals("/api/users") || path.startsWith("/api/users/")) {
            return new Route(userServiceUrl, path);
        }
        if (path.equals("/api/questions") || path.startsWith("/api/questions/")) {
            return new Route(questionServiceUrl, path);
        }
        if (path.equals("/api/exams") || path.startsWith("/api/exams/")) {
            String downstreamPath = path;
            if (stripApiPrefix) {
                if (path.equals("/api/exams/sessions")
                        || path.startsWith("/api/exams/sessions/")) {
                    downstreamPath = path.substring("/api/exams".length());
                } else {
                    downstreamPath = path.substring("/api".length());
                }
            }
            return new Route(examServiceUrl, downstreamPath);
        }
        if (path.equals("/api/results") || path.startsWith("/api/results/")) {
            String downstreamPath = stripApiPrefix
                    ? path.substring("/api".length())
                    : path;
            return new Route(gradingServiceUrl, downstreamPath);
        }
        return null;
    }

    private HttpHeaders forwardedHeaders(HttpServletRequest request) {
        HttpHeaders headers = new HttpHeaders();
        Enumeration<String> names = request.getHeaderNames();
        while (names != null && names.hasMoreElements()) {
            String name = names.nextElement();
            String normalizedName = name.toLowerCase(Locale.ROOT);
            if (HOP_BY_HOP_HEADERS.contains(normalizedName)
                    || "authorization".equals(normalizedName)
                    || "x-user-id".equals(normalizedName)
                    || "x-user-role".equals(normalizedName)) {
                continue;
            }
            Enumeration<String> values = request.getHeaders(name);
            while (values.hasMoreElements()) {
                headers.add(name, values.nextElement());
            }
        }
        return headers;
    }

    private boolean isHopByHop(String name) {
        return HOP_BY_HOP_HEADERS.contains(name.toLowerCase(Locale.ROOT));
    }

    private record Route(String serviceUrl, String path) {
    }
}
