package com.badlogic.drop.map;

import com.badlogic.gdx.math.MathUtils;

// this class is in charge of determining the progress of the player travling through the track
// should prevent players from making a u-turn and beating the race in seconds

public class TrackProgress {

    private int startIndex;
    private int nextIndex;
    private int completedSegments;
    private int totalSegments;

    public void reset(GameMap map, int spawnIndex)
    {
        // get the collection of road textures used for making the map (count)
        totalSegments = map.getRoads().size();

        startIndex = spawnIndex;
        nextIndex = (startIndex + 1) % totalSegments;

        completedSegments = 0;
    }

    public void update(GameMap map, float x, float y, boolean onRoad)
    {
        if (!onRoad || isFinished() || totalSegments == 0) return;

        int squareSize = map.getSquareSize();

        int tileX = MathUtils.floor(x / squareSize);
        int tileY = MathUtils.floor(y / squareSize);

        RoadSegment nextSegment = map.getRoads().get(nextIndex);

        if (tileX == nextSegment.getX() && tileY == nextSegment.getY())
        {
            completedSegments++;
            nextIndex = (nextIndex + 1) % totalSegments;
        }
    }

    public float getPercentage()
    {
        if (totalSegments == 0) return 0f;
        return (float) completedSegments / totalSegments * 100f;
    }

    public boolean isFinished()
    {
        return totalSegments > 0 && completedSegments >= totalSegments;
    }

}
