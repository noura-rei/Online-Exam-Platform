package com.examplatform.gateway.proxy;

import com.examplatform.gateway.config.GatewayConfig;
import com.examplatform.gateway.security.GatewayAuthInterceptor;
import com.examplatform.gateway.security.GatewaySecurityConfiguration;
import com.examplatform.gateway.security.JwtTokenVerifier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GatewayController.class)
@Import({
        GatewaySecurityConfiguration.class,
        GatewayAuthInterceptor.class,
        JwtTokenVerifier.class,
        GatewayConfig.class
})
@org.springframework.test.context.TestPropertySource(properties =
        "gateway.jwt.secret=gateway-test-secret-key-that-is-at-least-thirty-two-bytes")
class GatewayControllerTest {
    private static final String SECRET =
            "gateway-test-secret-key-that-is-at-least-thirty-two-bytes";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GatewayHttpClient httpClient;

    @Test
    void missingBearerTokenReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/questions"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void invalidBearerTokenReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/questions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unknownRoleReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/exams")
                        .header(HttpHeaders.AUTHORIZATION, bearer("GUEST", "99")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void studentCannotCreateExam() throws Exception {
        mockMvc.perform(post("/api/exams")
                        .header(HttpHeaders.AUTHORIZATION, bearer("STUDENT", "17")))
                .andExpect(status().isForbidden());
    }

    @Test
    void studentCannotPublishExam() throws Exception {
        mockMvc.perform(post("/api/exams/4/publish")
                        .header(HttpHeaders.AUTHORIZATION, bearer("STUDENT", "17")))
                .andExpect(status().isForbidden());
    }

    @Test
    void studentCannotExportClassResults() throws Exception {
        mockMvc.perform(get("/api/results/exams/42/export.csv")
                        .header(HttpHeaders.AUTHORIZATION, bearer("STUDENT", "17")))
                .andExpect(status().isForbidden());
    }

    @Test
    void studentCanListExams() throws Exception {
        when(httpClient.forward(any(), eq(HttpMethod.GET), any(), any()))
                .thenReturn(org.springframework.http.ResponseEntity.ok()
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("[]".getBytes(StandardCharsets.UTF_8)));

        mockMvc.perform(get("/api/exams")
                        .header(HttpHeaders.AUTHORIZATION, bearer("STUDENT", "17")))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void studentCanSubmitExamSessionAndGatewayMapsItsPath() throws Exception {
        when(httpClient.forward(any(), eq(HttpMethod.POST), any(), any()))
                .thenReturn(org.springframework.http.ResponseEntity.accepted().build());

        mockMvc.perform(post("/api/exams/sessions/91/submit")
                        .header(HttpHeaders.AUTHORIZATION, bearer("STUDENT", "17")))
                .andExpect(status().isAccepted());

        var uri = org.mockito.ArgumentCaptor.forClass(java.net.URI.class);
        var headers = org.mockito.ArgumentCaptor.forClass(HttpHeaders.class);
        verify(httpClient).forward(uri.capture(), eq(HttpMethod.POST), headers.capture(), any());
        assertEquals("http://exam-service:8082/sessions/91/submit", uri.getValue().toString());
        assertEquals("17", headers.getValue().getFirst("X-User-Id"));
        assertEquals("STUDENT", headers.getValue().getFirst("X-User-Role"));
    }

    @Test
    void loginIsPublicAndUntrustedIdentityHeadersAreNotForwarded() throws Exception {
        when(httpClient.forward(any(), eq(HttpMethod.POST), any(), any()))
                .thenReturn(org.springframework.http.ResponseEntity.ok().build());

        mockMvc.perform(post("/api/users/auth/login")
                        .header("X-User-Id", "spoofed")
                        .header("X-User-Role", "TEACHER"))
                .andExpect(status().isOk());

        var headers = org.mockito.ArgumentCaptor.forClass(HttpHeaders.class);
        verify(httpClient).forward(any(), eq(HttpMethod.POST), headers.capture(), any());
        org.junit.jupiter.api.Assertions.assertNull(headers.getValue().getFirst("X-User-Id"));
        org.junit.jupiter.api.Assertions.assertNull(headers.getValue().getFirst("X-User-Role"));
    }

    @Test
    void teacherRequestIsRoutedWithVerifiedIdentityHeaders() throws Exception {
        when(httpClient.forward(any(), eq(HttpMethod.POST), any(), any()))
                .thenReturn(org.springframework.http.ResponseEntity
                        .status(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"id\":9}".getBytes(StandardCharsets.UTF_8)));

        mockMvc.perform(post("/api/exams?draft=false")
                        .header(HttpHeaders.AUTHORIZATION, bearer("TEACHER", "23"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Midterm\"}"))
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().json("{\"id\":9}"));

        var uri = org.mockito.ArgumentCaptor.forClass(java.net.URI.class);
        var headers = org.mockito.ArgumentCaptor.forClass(HttpHeaders.class);
        var body = org.mockito.ArgumentCaptor.forClass(byte[].class);
        verify(httpClient).forward(uri.capture(), eq(HttpMethod.POST), headers.capture(), body.capture());
        assertEquals("http://exam-service:8082/exams?draft=false", uri.getValue().toString());
        assertEquals("23", headers.getValue().getFirst("X-User-Id"));
        assertEquals("TEACHER", headers.getValue().getFirst("X-User-Role"));
        org.junit.jupiter.api.Assertions.assertTrue(
                headers.getValue().getContentType().isCompatibleWith(MediaType.APPLICATION_JSON));
        assertEquals("{\"title\":\"Midterm\"}", new String(body.getValue(), StandardCharsets.UTF_8));
        org.mockito.Mockito.verify(httpClient, org.mockito.Mockito.never())
                .forward(any(), any(), org.mockito.ArgumentMatchers.argThat(
                        forwarded -> forwarded.getFirst(HttpHeaders.AUTHORIZATION) != null), any());
    }

    @Test
    void csvDownloadStatusAndDispositionArePreserved() throws Exception {
        when(httpClient.forward(any(), eq(HttpMethod.GET), any(), any()))
                .thenReturn(org.springframework.http.ResponseEntity.status(HttpStatus.PARTIAL_CONTENT)
                        .header(HttpHeaders.CONTENT_TYPE, "text/csv")
                        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=results.csv")
                        .body("session_id\n".getBytes(StandardCharsets.UTF_8)));

        mockMvc.perform(get("/api/results/exams/42/export.csv")
                        .header(HttpHeaders.AUTHORIZATION, bearer("TEACHER", "23")))
                .andExpect(status().isPartialContent())
                .andExpect(content().contentType("text/csv"))
                .andExpect(header().string(
                        HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=results.csv"))
                .andExpect(content().string("session_id\n"));
    }

    private static String bearer(String role, String userId) throws Exception {
        String header = encode("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
        String payload = encode("{\"sub\":\"" + userId + "\",\"role\":\"" + role
                + "\",\"exp\":" + (Instant.now().getEpochSecond() + 300) + "}");
        String input = header + "." + payload;
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return "Bearer " + input + "." + Base64.getUrlEncoder().withoutPadding()
                .encodeToString(mac.doFinal(input.getBytes(StandardCharsets.US_ASCII)));
    }

    private static String encode(String json) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }
}