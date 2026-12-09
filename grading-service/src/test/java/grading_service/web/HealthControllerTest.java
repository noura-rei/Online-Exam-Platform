package grading_service.web;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HealthControllerTest {
    @Test
    void healthReturnsServiceName() {
        assertEquals("grading-service ok", new HealthController().health());
    }
}