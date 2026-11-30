package com.alexwebcoder.pcshop;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

// No login in this stage, so no in-memory user and no generated password in the log.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
public class PcShopApplication {

    public static void main(String[] args) {
        SpringApplication.run(PcShopApplication.class, args);
    }
}
