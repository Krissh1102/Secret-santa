package com.secretsanta;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SecretSantaApplication {
    public static void main(String[] args) { SpringApplication.run(SecretSantaApplication.class, args); }
}
