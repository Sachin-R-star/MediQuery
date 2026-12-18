package com.mediqueue;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:mediqueue_test;DB_CLOSE_DELAY=-1")
class MediqueueBackendApplicationTests {

	@Test
	void contextLoads() {
	}

}
