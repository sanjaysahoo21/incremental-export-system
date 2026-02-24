package com.example.incrementalExportSystem;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class IncrementalExportSystemApplication {

	public static void main(String[] args) {
		SpringApplication.run(IncrementalExportSystemApplication.class, args);
	}

}
