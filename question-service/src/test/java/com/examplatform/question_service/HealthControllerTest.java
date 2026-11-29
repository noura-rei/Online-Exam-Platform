package com.examplatform.question_service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;


public class HealthControllerTest {
    @Test
    void healthReturnsServiceName(){
        HealthController controller = new HealthController();
        assertEquals("question-service ok",controller.health());
    }
}