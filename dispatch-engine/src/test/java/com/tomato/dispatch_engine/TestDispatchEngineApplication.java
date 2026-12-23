package com.tomato.dispatch_engine;

import org.springframework.boot.SpringApplication;

public class TestDispatchEngineApplication {

	public static void main(String[] args) {
		SpringApplication.from(DispatchEngineApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
