package com.chickenhub;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * ChickenHub B2B Supply Chain System - Main Application Entry Point.
 * Central Kitchen and Franchise Store Management Modular Monolith.
 */
@SpringBootApplication(scanBasePackages = "com.chickenhub")
public class ChickenHubApplication {

    public static void main(String[] args) {
        SpringApplication.run(ChickenHubApplication.class, args);
    }
}
