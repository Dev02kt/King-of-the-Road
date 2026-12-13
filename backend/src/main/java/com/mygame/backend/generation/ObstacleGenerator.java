package com.mygame.backend.generation;

import java.util.ArrayList;
import java.util.Random;

public class ObstacleGenerator {
    private final TrackGenerator track;
    private final Random random = new Random();
    private final ArrayList<Obstacle> obstacles = new ArrayList<>();

    private final int squareSize;
    private static final float OBSTACLE_SIZE = 10f;
    private static final float SPAWN_CHANCE = 2.0f;
    private static final int SAFE_START_SEGMENTS = 3; // the car spawns within these first tiles

    private ObstacleType generateType(){
        /*
            Different Types:
            CONE
            CRATE
            DRUM
            TIRES
            BARRICADE
            OIL_SPILL

         */

        int value = random.nextInt(6);

        switch(value){
            case 0:
                return ObstacleType.CONE;

            case 1:
                return ObstacleType.CRATE;

            case 2:
                return ObstacleType.DRUM;

            case 3:
                return ObstacleType.TIRES;

            case 4:
                return ObstacleType.BARRICADE;

            case 5:
                return ObstacleType.OIL_SPILL;

            default:
                return null;
        }
    }

    private float randomRange(float min, float max){
        return random.nextFloat() * (max - min) + min;
    }

    private void generateObstacles(){
        float roadWidth = squareSize / 2f;
        float roadStart = (squareSize - roadWidth) / 2f;
        float roadEnd = roadStart + roadWidth;
        float halfObstacle = OBSTACLE_SIZE / 2f;

        for(int i = 0; i < track.getPoints().size(); i++){
            // Keeping the first few tiles clear since the car spawns on one of them
            if(i < SAFE_START_SEGMENTS){
                continue;
            }

            RoadType roadType = track.classifyRoadSegment(i);

            // Skipping if it isn't a straight road
            if(roadType != RoadType.VERTICAL && roadType != RoadType.HORIZONTAL){
                continue;
            }

            // A 75% chance of spawning an obstacle
            if(random.nextDouble() >= SPAWN_CHANCE){
                continue;
            }

            ObstacleType currentObstacle = generateType();

            // Here we are about to calculate the x and y values of each individual segment to make sure
            // it spawns only on the road and not the grass
            GridPoint currentPoint = track.accessIndex(i);
            float tileX = currentPoint.getX() * squareSize;
            float tileY = currentPoint.getY() * squareSize;
            float localX;
            float localY;

            if(roadType == RoadType.VERTICAL){
                localX = randomRange(roadStart + halfObstacle, roadEnd - halfObstacle);
                localY = randomRange(halfObstacle, squareSize - halfObstacle);
            }
            else{
                localX = randomRange(halfObstacle, squareSize - halfObstacle);
                localY = randomRange(roadStart + halfObstacle, roadEnd - halfObstacle);
            }

            float obstacleX = tileX + localX;
            float obstacleY = tileY + localY;

            obstacles.add(new Obstacle(currentObstacle, obstacleX, obstacleY));
        }
    }

    public ObstacleGenerator(TrackGenerator track, int squareSize){
        this.track = track;
        this.squareSize = squareSize;
        generateObstacles();
    }

    public ArrayList<Obstacle> getObstacles(){
        return obstacles;
    }

}
