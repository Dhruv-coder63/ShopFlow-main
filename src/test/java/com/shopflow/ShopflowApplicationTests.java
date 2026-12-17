package com.shopflow;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"jwt.secret=01234567890123456789012345678901",
		"spring.ai.google.genai.api-key=test-api-key",
		"razorpay.key-id=test-key-id",
		"razorpay.key-secret=test-key-secret",
		"razorpay.webhook-secret=test-webhook-secret"
})
class ShopflowApplicationTests {

	@Test
	void contextLoads() {
	}

}
