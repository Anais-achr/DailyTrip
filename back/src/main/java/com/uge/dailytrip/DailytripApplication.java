package com.uge.dailytrip;

import com.uge.dailytrip.util.EnvironmentSetup;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.io.IOException;

@SpringBootApplication
public class DailytripApplication {

    public static void main(String[] args) {
        try {
            System.out.println("\n=== Initialisation de l'environnement ===");
            EnvironmentSetup.setupAll();
            System.out.println("=== Initialisation terminée ===\n");
        } catch (IOException e) {
            System.err.println("ÉCHEC CRITIQUE DE L'INITIALISATION : " + e.getMessage());
            return;
        }
        SpringApplication.run(DailytripApplication.class, args);
    }
}

