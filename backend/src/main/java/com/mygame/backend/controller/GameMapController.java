package com.mygame.backend.controller;

import com.mygame.backend.generation.GameMap;
import com.mygame.backend.generation.GameMapGenerator;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class GameMapController {

    private final GameMapGenerator generator = new GameMapGenerator();

    @GetMapping("/api/map")
    public GameMap getMap(){
        return generator.generateMap();
    }
}
