package com.colorreplace;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class ColorReplaceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ColorReplaceApplication.class, args);
    }
}
