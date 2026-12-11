package com.examplatform.gateway.proxy;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.URI;

@Component
public class RestClientGatewayHttpClient implements GatewayHttpClient {
    private final RestClient restClient;

    public RestClientGatewayHttpClient() {
        this.restClient = RestClient.builder().build();
    }

    @Override
    public ResponseEntity<byte[]> forward(
            URI destination,
            HttpMethod method,
            HttpHeaders headers,
            byte[] body) {
        return restClient.method(method)
                .uri(destination)
                .headers(outgoing -> outgoing.addAll(headers))
                .body(body == null ? new byte[0] : body)
                .exchange((request, response) -> {
                    HttpHeaders responseHeaders = new HttpHeaders();
                    response.getHeaders().forEach(responseHeaders::put);
                    try {
                        return ResponseEntity.status(response.getStatusCode())
                                .headers(responseHeaders)
                                .body(response.getBody().readAllBytes());
                    } catch (IOException e) {
                        throw new IllegalStateException("Failed to read downstream response", e);
                    }
                });
    }
}
