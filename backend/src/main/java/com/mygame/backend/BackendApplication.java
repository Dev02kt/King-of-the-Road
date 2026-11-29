package com.mygame.backend;

 // imports the functionalities and classes for Spring
import org.springframework.boot.SpringApplication;
 // imports the annotation
import org.springframework.boot.autoconfigure.SpringBootApplication;

 // this annotation marks the main class of the Spring Boot App
@SpringBootApplication
public class BackendApplication {

    public static void main(String[] args) {

        // run() is what actually starts the Spring Boot
        // it manages objects for you in the background
        SpringApplication.run(BackendApplication.class, args);

        // You pass the class to run() so SpringApplication can understand the primary
        // Spring component
    }
}

