package com.pnu.quitvape;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class QuitVapeApplication {

    public static void main(String[] args) {
        SpringApplication.run(QuitVapeApplication.class, args);
    }
}
