package com.airporttower.airporttower;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Entry point of the web edition. Spring Boot only serves HTTP and JSON; every decision is still made by
 * the hand-written data structures in ds/ and engine/ (no Spring or web classes are used there).
 */
@SpringBootApplication
@EnableScheduling
public class AirportTowerApplication {
    public static void main(String[] args) {
        SpringApplication.run(AirportTowerApplication.class, args);
    }
}
