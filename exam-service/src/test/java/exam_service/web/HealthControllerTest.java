package exam_service.web;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;


public class HealthControllerTest {
    @Test
    void healthReturnsServiceName(){
        HealthController controller = new HealthController();
        assertEquals("exam-service ok",controller.health());
    }
}