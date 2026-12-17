package com.badlogic.drop.map;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import java.util.EnumMap;

public class MapRenderer {

    private static final float OBSTACLE_SIZE = Obstacle.SIZE;

    // Road textures
    private Texture vertical;
    private Texture horizontal;
    private Texture upRight;
    private Texture upLeft;
    private Texture downRight;
    private Texture downLeft;

    // Obstacle textures
    private Texture cone;
    private Texture crate;
    private Texture drum;
    private Texture tires;
    private Texture barricade;
    private Texture oilSpill;
    private Texture finishStartLine;
    private final EnumMap<RoadType, RoadMask> roadMasks = new EnumMap<>(RoadType.class);

    public MapRenderer(){

        // Initialize road textures
        vertical = new Texture("environment/VERTICAL.png");
        horizontal = new Texture("environment/HORIZONTAL.png");
        upRight = new Texture("environment/UP_RIGHT.png");
        upLeft = new Texture("environment/UP_LEFT.png");
        downRight = new Texture("environment/DOWN_RIGHT.png");
        downLeft = new Texture("environment/DOWN_LEFT.png");
        finishStartLine = new Texture("environment/finish_start_line.png");

        for (RoadType type : RoadType.values()) {
            roadMasks.put(
                type,
                new RoadMask("environment/" + type.name() + ".png")
            );
        }

        // Initialize obstacle textures
        cone = new Texture("environment/CONE.png");
        crate = new Texture("environment/CRATE.png");
        drum = new Texture("environment/DRUM.png");
        tires = new Texture("environment/TIRES.png");
        barricade = new Texture("environment/BARRICADE.png");
        oilSpill = new Texture("environment/OIL_SPILL.png");
    }

    public boolean isOnRoad(GameMap map, float x, float y) {

        int squareSize = map.getSquareSize();

        // Find the grid coordinates underneath the car.
        int tileX = MathUtils.floor(x / squareSize);
        int tileY = MathUtils.floor(y / squareSize);

        // Find the car's position within that tile.
        float localX = x - tileX * squareSize;
        float localY = y - tileY * squareSize;

        // Find the road segment underneath the car.
        for (RoadSegment segment : map.getRoads()) {

            if (segment.getX() == tileX &&
                segment.getY() == tileY) {

                RoadMask mask = roadMasks.get(segment.getType());

                if (mask != null &&
                    mask.isOnRoad(localX, localY, squareSize)) {
                    return true;
                }
            }
        }

        // No road underneath the car.
        return false;
    }

    public void drawFinishLine(SpriteBatch batch, GameMap map, TrackProgress progress)
    {
        float width = map.getSquareSize();
        float height = width * finishStartLine.getHeight() / finishStartLine.getWidth();

        batch.draw(
            finishStartLine,
            progress.getStartX() - width / 2f,
            progress.getStartY() - height / 2f,
            width / 2f,
            height / 2f,
            width,
            height,
            1f,
            1f,
            progress.getStartAngle() - 90f,
            0,
            0,
            finishStartLine.getWidth(),
            finishStartLine.getHeight(),
            false,
            false
        );
    }

    public void renderRoads(SpriteBatch spriteBatch, GameMap map, float offsetX, float offsetY, float scale) {
        float squareSize = map.getSquareSize() * scale;

        // Render road segments
        for (int i = 0; i < map.getRoads().size(); i++) {

            RoadSegment currentSegment = map.getRoads().get(i);

            float currentX = offsetX + currentSegment.getX() * squareSize;
            float currentY = offsetY + currentSegment.getY() * squareSize;

            RoadType roadType = currentSegment.getType();

            switch (roadType) {

                case VERTICAL:
                    spriteBatch.draw(vertical, currentX,
                        currentY, squareSize, squareSize);
                    break;

                case HORIZONTAL:
                    spriteBatch.draw(horizontal, currentX,
                        currentY, squareSize, squareSize);
                    break;

                case UP_RIGHT:
                    spriteBatch.draw(upRight, currentX,
                        currentY, squareSize, squareSize);
                    break;

                case UP_LEFT:
                    spriteBatch.draw(upLeft, currentX,
                        currentY, squareSize, squareSize);
                    break;

                case DOWN_RIGHT:
                    spriteBatch.draw(downRight, currentX,
                        currentY, squareSize, squareSize);
                    break;

                case DOWN_LEFT:
                    spriteBatch.draw(downLeft, currentX,
                        currentY, squareSize, squareSize);
                    break;

                default:
                    break;
            }
        }

    }

    public void render(SpriteBatch spriteBatch, GameMap map, TrackProgress progress){

        renderRoads(spriteBatch, map, 0f, 0f, 1f);

        // render finish/start line
        drawFinishLine(spriteBatch, map, progress);

        // Render obstacles
        for(Obstacle obstacle : map.getObstacles()){

            // Skip obstacles a car has already smashed
            if(!obstacle.isActive()){
                continue;
            }

            float obstacleX = obstacle.getX() - OBSTACLE_SIZE / 2f;
            float obstacleY = obstacle.getY() - OBSTACLE_SIZE / 2f;

            switch(obstacle.getType()){

                case CONE:
                    spriteBatch.draw(cone, obstacleX, obstacleY,
                        OBSTACLE_SIZE, OBSTACLE_SIZE);
                    break;

                case CRATE:
                    spriteBatch.draw(crate, obstacleX, obstacleY,
                        OBSTACLE_SIZE, OBSTACLE_SIZE);
                    break;

                case DRUM:
                    spriteBatch.draw(drum, obstacleX, obstacleY,
                        OBSTACLE_SIZE, OBSTACLE_SIZE);
                    break;

                case TIRES:
                    spriteBatch.draw(tires, obstacleX, obstacleY,
                        OBSTACLE_SIZE, OBSTACLE_SIZE);
                    break;

                case BARRICADE:
                    spriteBatch.draw(barricade, obstacleX, obstacleY,
                        OBSTACLE_SIZE, OBSTACLE_SIZE);
                    break;

                case OIL_SPILL:
                    spriteBatch.draw(oilSpill, obstacleX, obstacleY,
                        OBSTACLE_SIZE, OBSTACLE_SIZE);
                    break;

                default:
                    break;
            }
        }
    }

    public void dispose(){

        // Dispose road textures
        vertical.dispose();
        horizontal.dispose();
        upRight.dispose();
        upLeft.dispose();
        downRight.dispose();
        downLeft.dispose();
        finishStartLine.dispose();

        // Dispose obstacle textures
        cone.dispose();
        crate.dispose();
        drum.dispose();
        tires.dispose();
        barricade.dispose();
        oilSpill.dispose();

        for (RoadMask mask : roadMasks.values()) {
            mask.dispose();
        }
        roadMasks.clear();

    }
}
