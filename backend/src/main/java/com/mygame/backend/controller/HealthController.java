package com.mygame.backend.controller;

 // import the annotations
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

 // This annotation makes this class handle incoming HTTP requests and returns responses
@RestController
public class HealthController {

    // this annotation tells Spring that any HTTP request with this path (/api/health)
    // should be retrieved to the health() method
    @GetMapping("/api/health")
    public String health() {
        return "Backend is running!";
    }

     @GetMapping("/")
     public String home() {
         return "King of the Road backend is running\nCI/CD Pipeline is active";
     }

     


 }

