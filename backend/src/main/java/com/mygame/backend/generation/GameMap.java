package com.mygame.backend.generation;

import java.util.ArrayList;

// This is the class that is going to be serialized to be sent upstream to the frontend
public class GameMap {
    private final ArrayList<RoadSegment> roads;
    private final ArrayList<Obstacle> obstacles;
    private final int squareSize;

    public GameMap(ArrayList<RoadSegment> roads, ArrayList<Obstacle> obstacles, int squareSize){
        this.roads = roads;
        this.obstacles = obstacles;
        this.squareSize = squareSize;
    }

    public ArrayList<RoadSegment> getRoads(){
        return roads;
    }

    public ArrayList<Obstacle> getObstacles(){
        return obstacles;
    }

    public int getSquareSize(){
        return squareSize;
    }

}
