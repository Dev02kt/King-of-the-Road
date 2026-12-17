package com.badlogic.drop.multiplayer;

import com.badlogic.drop.car.Car;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.Sprite;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.drop.WorldScale;

// Another player's car. It only shows where the server last said that car was:
// it has no physics, collisions or sounds of its own.
public class RemoteCar {

    // Positions arrive about 20 times a second; gliding toward the newest one hides the gaps
    private static final float SMOOTHING = 12f;

    // The car PNGs point down, but a heading of 0 means right (same offset as Car)
    private static final float SPRITE_ROTATION_OFFSET = 90f;

    private final Sprite sprite;
    private final Animation<TextureRegion> explosion;

    private float x, y, heading;                        // where it is drawn now
    private float targetX, targetY, targetHeading;      // the newest position from the server

    private boolean exploding = false;   // true once the server says this car blew up
    private float explosionTimer = 0f;

    private float trackPercentage = 0f;
    private final int playerIndex;
    private final String playerLabel;
    private final GlyphLayout textLayout = new GlyphLayout();

    public float getTrackPercentage() {
        return trackPercentage;
    }

    public void setTrackPercentage(float percentage) {
        this.trackPercentage = percentage;
    }

    public int getPlayerIndex() {
        return playerIndex;
    }

    public float getCenterX() {
        return x;
    }

    public float getCenterY() {
        return y;
    }

    public boolean isDestroyed() {
        return exploding;
    }

    public RemoteCar(Texture texture, Animation<TextureRegion> explosion, float x, float y, float heading, int playerIndex)
    {
        this.explosion = explosion;
        sprite = new Sprite(texture);
        float longest = Math.max(texture.getWidth(), texture.getHeight());   // keep the image's proportions
        sprite.setSize(Car.SIZE * texture.getWidth() / longest, Car.SIZE * texture.getHeight() / longest);
        sprite.setOriginCenter();   // rotate around the middle of the car

        this.x = x;
        this.y = y;
        this.heading = heading;
        this.playerIndex = playerIndex;
        this.playerLabel = "Player " + playerIndex;
        moveTo(x, y, heading);
    }

    /** Stores the newest position; update() glides the car there. Ignored once the car has exploded. */
    public void moveTo(float x, float y, float heading) {
        if (exploding) return;
        targetX = x;
        targetY = y;
        targetHeading = heading;
    }

    /** This car ran out of gas tanks: stop it where it is, show the wreck and the fireball once. */
    public void explode() {
        if (exploding) return;
        exploding = true;
        explosionTimer = 0f;
        sprite.setColor(Color.DARK_GRAY);   // same wreck color as Car
    }

    public void update(float delta) {
        if (exploding) {
            explosionTimer += delta;
            return;
        }
        float progress = Math.min(1f, delta * SMOOTHING);
        x = MathUtils.lerp(x, targetX, progress);
        y = MathUtils.lerp(y, targetY, progress);
        heading = MathUtils.lerpAngleDeg(heading, targetHeading, progress);   // turns the short way round
    }

    private void drawText(SpriteBatch batch, BitmapFont font, float x_offset, float y_offset, String text)
    {
        textLayout.setText(font, text);
        font.draw(batch, text,this.x + x_offset - textLayout.width / 2f,this.y + y_offset);
    }

    public void draw(SpriteBatch batch, BitmapFont font) {
        if (exploding && explosion.isAnimationFinished(explosionTimer)) {
            return;
        }

        sprite.setCenter(x, y);
        sprite.setRotation(heading + SPRITE_ROTATION_OFFSET);
        sprite.draw(batch);

        if (exploding) {
            TextureRegion frame = explosion.getKeyFrame(explosionTimer, false);
            batch.draw(frame, x - Car.EXPLOSION_SIZE / 2f, y - Car.EXPLOSION_SIZE / 2f, Car.EXPLOSION_SIZE, Car.EXPLOSION_SIZE);
        }
        else {
            font.setColor(Color.WHITE);
            drawText(batch, font, 0f, Car.SIZE * 0.85f, playerLabel);
        }
    }
}
