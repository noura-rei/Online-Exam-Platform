package com.examplatform.gateway.proxy;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class GatewayHealthController {
    @GetMapping("/health")
    public String health() {
        return "gateway-service ok";
    }
}
