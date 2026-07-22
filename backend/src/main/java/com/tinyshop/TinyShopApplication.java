package com.tinyshop;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class TinyShopApplication {

    public static void main(String[] args) {
        SpringApplication.run(TinyShopApplication.class, args);
    }
}
