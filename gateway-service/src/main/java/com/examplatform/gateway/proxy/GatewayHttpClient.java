package com.examplatform.gateway.proxy;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;

import java.net.URI;

public interface GatewayHttpClient {
    ResponseEntity<byte[]> forward(
            URI destination,
            HttpMethod method,
            HttpHeaders headers,
            byte[] body);
}
