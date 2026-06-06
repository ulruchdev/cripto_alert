package com.example.cryptoalert;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Point d'entrée principal du service crypto-alert.
 * @EnableScheduling active le polling périodique des prix.
 */
@SpringBootApplication
@EnableScheduling
public class LauncherApplication {

    public static void main(String[] args) {
        SpringApplication.run(LauncherApplication.class, args);
    }
}
