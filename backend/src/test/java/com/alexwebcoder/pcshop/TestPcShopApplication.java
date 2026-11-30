package com.alexwebcoder.pcshop;

import org.springframework.boot.SpringApplication;

/** Runs the backend against a throwaway Testcontainers database, no Docker Compose needed. */
public class TestPcShopApplication {

    public static void main(String[] args) {
        SpringApplication.from(PcShopApplication::main).with(TestcontainersConfiguration.class).run(args);
    }
}
