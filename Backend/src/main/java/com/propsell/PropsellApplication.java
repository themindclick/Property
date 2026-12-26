package com.propsell;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class PropsellApplication {

    public static void main(String[] args) {
        SpringApplication.run(PropsellApplication.class, args);
    }
}
