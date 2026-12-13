package com.badlogic.drop.multiplayer;

import com.badlogic.drop.car.Car;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Sprite;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;

// Another player's car. It only shows where the server last said that car was:
// it has no physics, collisions or sounds of its own.
public class RemoteCar {

    // Positions arrive about 20 times a second; gliding toward the newest one hides the gaps
    private static final float SMOOTHING = 12f;

    // The car PNGs point up, but a heading of 0 means right (same offset as Car)
    private static final float SPRITE_ROTATION_OFFSET = -90f;

    private final Sprite sprite;

    private float x, y, heading;                        // where it is drawn now
    private float targetX, targetY, targetHeading;      // the newest position from the server

    public RemoteCar(Texture texture, float x, float y, float heading) {
        sprite = new Sprite(texture);
        sprite.setSize(Car.SIZE, Car.SIZE);
        sprite.setOriginCenter();   // rotate around the middle of the car

        this.x = x;
        this.y = y;
        this.heading = heading;
        moveTo(x, y, heading);
    }

    /** Stores the newest position; update() glides the car there. */
    public void moveTo(float x, float y, float heading) {
        targetX = x;
        targetY = y;
        targetHeading = heading;
    }

    public void update(float delta) {
        float progress = Math.min(1f, delta * SMOOTHING);
        x = MathUtils.lerp(x, targetX, progress);
        y = MathUtils.lerp(y, targetY, progress);
        heading = MathUtils.lerpAngleDeg(heading, targetHeading, progress);   // turns the short way round
    }

    public void draw(SpriteBatch batch) {
        sprite.setCenter(x, y);
        sprite.setRotation(heading + SPRITE_ROTATION_OFFSET);
        sprite.draw(batch);
    }
}
