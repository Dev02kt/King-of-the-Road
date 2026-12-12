package com.mygame.backend.generation;

import java.util.ArrayList;
import java.util.Random;

public class GameMapGenerator {
    private static final int SQUARE_SIZE = 125; // previouslly set to 50
    private final Random random = new Random();

    public GameMap generateMap(){
        TrackGenerator trackGenerator = new TrackGenerator(random.nextInt(8) + 8, random.nextInt(8) + 8);
        ObstacleGenerator obstacle = new ObstacleGenerator(trackGenerator, SQUARE_SIZE);
        ArrayList<RoadSegment> segments = new ArrayList<RoadSegment>();

        for(int i = 0; i < trackGenerator.getPoints().size(); i++){
            RoadSegment currentSegment = new RoadSegment(trackGenerator.classifyRoadSegment(i), trackGenerator.accessIndex(i).getX(), trackGenerator.accessIndex(i).getY());
            segments.add(currentSegment);
        }

        return new GameMap(segments, obstacle.getObstacles(), SQUARE_SIZE);
    }
}
