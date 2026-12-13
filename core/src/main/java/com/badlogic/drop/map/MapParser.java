package com.badlogic.drop.map;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import java.util.ArrayList;

public class MapParser {
    public GameMap parseMap(String response){
        return parseMap(new JsonReader().parse(response));
    }

    // For a map that arrives inside a bigger message (RACE_STARTED)
    public GameMap parseMap(JsonValue value){
        JsonValue roadArray = value.get("roads");
        JsonValue obstacleArray = value.get("obstacles");

        int squareSize = value.getInt("squareSize");

        ArrayList<RoadSegment> roads = new ArrayList<RoadSegment>();
        ArrayList<Obstacle> obstacles = new ArrayList<Obstacle>();

        for(JsonValue road : roadArray) {
            int x = road.getInt("x");
            int y = road.getInt("y");

            RoadType type = RoadType.valueOf(road.getString("type"));

            roads.add(new RoadSegment(type, x, y));
        }

        for(JsonValue obstacle : obstacleArray){
            float x = obstacle.getFloat("x");
            float y = obstacle.getFloat("y");

            ObstacleType type = ObstacleType.valueOf(obstacle.getString("type"));

            obstacles.add(new Obstacle(type, x, y));
        }

        return new GameMap(roads, obstacles, squareSize);
    }
}
