package grading_service;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles("inmemory")
@SpringBootTest(properties="spring.rabbitmq.listener.simple.auto-startup=false")
class GradingServiceApplicationTests {

	@Test
	void contextLoads() {
	}

}
