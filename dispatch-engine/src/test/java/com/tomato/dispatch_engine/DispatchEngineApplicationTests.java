package com.tomato.dispatch_engine;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class DispatchEngineApplicationTests {

	@Test
	void contextLoads() {
	}

}
