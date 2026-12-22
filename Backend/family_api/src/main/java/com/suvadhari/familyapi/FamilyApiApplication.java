package com.suvadhari.familyapi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
public class FamilyApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(FamilyApiApplication.class, args);
    }
}
