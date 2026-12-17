package com.badlogic.drop.ui;

import com.badlogic.drop.car.Car;
import com.badlogic.drop.map.GameMap;
import com.badlogic.drop.map.MapRenderer;
import com.badlogic.drop.map.Obstacle;
import com.badlogic.drop.map.RoadSegment;
import com.badlogic.drop.multiplayer.RemoteCar;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;

public class MiniMap {

    private static final float SIZE = 300f;
    private static final float MARGIN = 12f;
    private static final float PADDING = 10f;

    private final Texture dot;
    private final Texture pixel;

    private final Color previousColor = new Color();

    private GameMap cachedMap;

    private float minX;
    private float minY;
    private float worldWidth;
    private float worldHeight;

    public MiniMap() {

        Pixmap pixmap = new Pixmap(32, 32, Pixmap.Format.RGBA8888);

        pixmap.setColor(Color.CLEAR);
        pixmap.fill();

        pixmap.setColor(Color.WHITE);
        pixmap.fillCircle(16, 16, 15);

        dot = new Texture(pixmap);

        dot.setFilter(
            Texture.TextureFilter.Linear,
            Texture.TextureFilter.Linear
        );

        pixmap.dispose();

        pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);

        pixmap.setColor(Color.WHITE);
        pixmap.fill();

        pixel = new Texture(pixmap);

        pixmap.dispose();
    }

    private void updateBounds(GameMap map) {

        if (cachedMap == map) return;

        cachedMap = map;

        int lowX = Integer.MAX_VALUE;
        int lowY = Integer.MAX_VALUE;

        int highX = Integer.MIN_VALUE;
        int highY = Integer.MIN_VALUE;

        for (RoadSegment road : map.getRoads()) {

            lowX = Math.min(lowX, road.getX());
            lowY = Math.min(lowY, road.getY());

            highX = Math.max(highX, road.getX());
            highY = Math.max(highY, road.getY());
        }

        float tile = map.getSquareSize();

        minX = lowX * tile;
        minY = lowY * tile;

        worldWidth = (highX - lowX + 1) * tile;
        worldHeight = (highY - lowY + 1) * tile;
    }

    public void draw(
        SpriteBatch batch,
        MapRenderer renderer,
        GameMap map,
        Car player,
        Iterable<RemoteCar> remotes,
        float screenWidth,
        float screenHeight
    ) {

        if (map == null ||
            map.getRoads().isEmpty() ||
            map.getSquareSize() <= 0) return;

        updateBounds(map);

        float size = Math.min(
            SIZE,
            Math.min(screenWidth * 0.35f, screenHeight * 0.35f)
        );

        if (size <= PADDING * 2f) return;

        float scale = (size - PADDING * 2f) /
            Math.max(worldWidth, worldHeight);

        float offsetX = MARGIN +
            (size - worldWidth * scale) / 2f -
            minX * scale;

        float offsetY = MARGIN +
            (size - worldHeight * scale) / 2f -
            minY * scale;

        previousColor.set(batch.getColor());

        // Background

        batch.setColor(0f, 0f, 0f, 0.78f);

        batch.draw(pixel, MARGIN, MARGIN, size, size);

        // Roads

        batch.setColor(Color.WHITE);

        renderer.renderRoads(
            batch,
            map,
            offsetX,
            offsetY,
            scale
        );

        // Obstacles

        batch.setColor(Color.RED);

        for (Obstacle obstacle : map.getObstacles()) {

            if (obstacle.isActive()) {

                drawDot(
                    batch,
                    offsetX + obstacle.getX() * scale,
                    offsetY + obstacle.getY() * scale,
                    3f,
                    size
                );
            }
        }

        // Remote players

        batch.setColor(Color.WHITE);

        for (RemoteCar remote : remotes) {

            if (!remote.isDestroyed()) {

                drawDot(
                    batch,
                    offsetX + remote.getCenterX() * scale,
                    offsetY + remote.getCenterY() * scale,
                    4f,
                    size
                );
            }
        }

        // Local player

        if (!player.isDestroyed()) {

            batch.setColor(Color.GREEN);

            drawDot(
                batch,
                offsetX + player.getCenterX() * scale,
                offsetY + player.getCenterY() * scale,
                5f,
                size
            );
        }

        batch.setColor(previousColor);
    }

    private void drawDot(
        SpriteBatch batch,
        float x,
        float y,
        float radius,
        float size
    ) {

        x = MathUtils.clamp(
            x,
            MARGIN + radius,
            MARGIN + size - radius
        );

        y = MathUtils.clamp(
            y,
            MARGIN + radius,
            MARGIN + size - radius
        );

        batch.draw(
            dot,
            x - radius,
            y - radius,
            radius * 2f,
            radius * 2f
        );
    }

    public void dispose() {
        dot.dispose();
        pixel.dispose();
    }
}
