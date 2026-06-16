package com.factory.iot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class IotCoreApplication {

    public static void main(String[] args) {
        SpringApplication.run(IotCoreApplication.class, args);
    }
}
