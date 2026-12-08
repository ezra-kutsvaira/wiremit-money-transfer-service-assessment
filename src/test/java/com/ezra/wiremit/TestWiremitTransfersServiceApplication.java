package com.ezra.wiremit;

import org.springframework.boot.SpringApplication;

public class TestWiremitTransfersServiceApplication {

	public static void main(String[] args) {
		SpringApplication.from(WiremitTransfersServiceApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
