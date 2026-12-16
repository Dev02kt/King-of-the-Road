package com.badlogic.drop.map;

import com.badlogic.gdx.math.MathUtils;

// this class is in charge of determining the progress of the player travling through the track
// should prevent players from making a u-turn and beating the race in seconds

public class TrackProgress {

    public static final int MAX_LAPS = 3;

    private int startIndex;
    private int nextIndex;
    private int completedSegments;
    private int totalSegments;
    private int completedLaps;

    private float startX;
    private float startY;

    private float directionX;
    private float directionY;

    private float previousDistance;

    public void reset(GameMap map, int spawnIndex)
    {
        totalSegments = map.getRoads().size();

        startIndex = spawnIndex;
        nextIndex = (startIndex + 1) % totalSegments;

        completedSegments = 0;
        completedLaps = 0;

        RoadSegment start = map.getRoads().get(startIndex);
        RoadSegment next = map.getRoads().get(nextIndex);

        float squareSize = map.getSquareSize();

        startX = (start.getX() + 0.5f) * squareSize;
        startY = (start.getY() + 0.5f) * squareSize;

        directionX = next.getX() - start.getX();
        directionY = next.getY() - start.getY();

        previousDistance = 0f;
    }

    public void update(GameMap map, float x, float y, boolean onRoad)
    {
        if (isFinished() || totalSegments == 0) return;

        float distance =
            (x - startX) * directionX +
            (y - startY) * directionY;

        int squareSize = map.getSquareSize();

        int tileX = MathUtils.floor(x / squareSize);
        int tileY = MathUtils.floor(y / squareSize);

        if (onRoad && completedSegments < totalSegments)
        {
            RoadSegment nextSegment = map.getRoads().get(nextIndex);

            if (tileX == nextSegment.getX() &&
                tileY == nextSegment.getY())
            {
                completedSegments++;
                nextIndex = (nextIndex + 1) % totalSegments;
            }
        }

        RoadSegment start = map.getRoads().get(startIndex);

        boolean crossedLine =
            previousDistance < 0f && distance >= 0f;

        if (onRoad &&
            completedSegments >= totalSegments &&
            tileX == start.getX() &&
            tileY == start.getY() &&
            crossedLine)
        {
            completedLaps++;
            completedSegments = 0;
            nextIndex = (startIndex + 1) % totalSegments;
        }

        previousDistance = distance;
    }

    public int getCompletedLaps()
    {
        return completedLaps;
    }

    public int getCurrentLap()
    {
        return Math.min(completedLaps + 1, MAX_LAPS);
    }

    public int getMaxLaps()
    {
        return MAX_LAPS;
    }

    public float getStartX()
    {
        return startX;
    }

    public float getStartY()
    {
        return startY;
    }

    public float getStartAngle()
    {
        return MathUtils.atan2(directionY, directionX)
            * MathUtils.radiansToDegrees;
    }

    public float getPercentage()
    {
        if (totalSegments == 0) return 0f;
        if (isFinished()) return 100f;

        return (completedLaps +
            (float) completedSegments / totalSegments)
            / MAX_LAPS * 100f;
    }

    public boolean isFinished()
    {
        return completedLaps >= MAX_LAPS;
    }
}
