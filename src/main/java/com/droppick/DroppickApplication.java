package com.droppick;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching
public class DroppickApplication {

    public static void main(String[] args) {
        SpringApplication.run(DroppickApplication.class, args);
    }
}
