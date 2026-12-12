package com.badlogic.drop.ui;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;

/**
 * The 3-2-1-GO traffic light shown at the top of the screen before the race starts.
 *
 * Sheet layout (countdown-light.png, 256x128 = 4 columns x 2 rows of 64x64 frames):
 *   grid[0][0] all off   grid[0][1] 1 red   grid[0][2] 2 red   grid[0][3] 3 red
 *   grid[1][0] green     (the other 3 squares are empty)
 */
public class CountdownLight {

    private static final float SECONDS_PER_LIGHT = 1f;   // each red light lasts 1 second
    private static final int RED_LIGHTS = 3;              // 3 red lights = a 3 second countdown
    private static final float GREEN_SHOW_TIME = 1f;      // green stays up 1 second after the race starts

    // Drawn size on screen, in PIXELS (each frame is 64x64, so 256 = 4x bigger).
    private static final float DRAW_SIZE = 512f;

    private final Animation<TextureRegion> lights;
    private float time = 0f;   // seconds since the countdown started

    public CountdownLight(Texture sheet) {
        TextureRegion[][] grid = TextureRegion.split(sheet, 64, 64);

        // Only the 4 frames we need, in the order they should play.
        Array<TextureRegion> frames = new Array<>();
        frames.add(grid[0][1]);   // 1 red   -> "3"
        frames.add(grid[0][2]);   // 2 red   -> "2"
        frames.add(grid[0][3]);   // 3 red   -> "1"
        frames.add(grid[1][0]);   // green   -> "GO"

        // Each frame shows for 1 second. With looping off, the last frame (green) stays after that.
        lights = new Animation<>(SECONDS_PER_LIGHT, frames);
    }

    public void update(float delta) {
        time += delta;
    }

    /** True once the 3 red lights are done: the cars may drive. */
    public boolean isRaceStarted() {
        return time >= RED_LIGHTS * SECONDS_PER_LIGHT;
    }

    /** Start the countdown over (for a new round later). */
    public void reset() {
        time = 0f;
    }

    /** Draws in SCREEN pixels, so call it while the batch is using the HUD camera. */
    public void draw(SpriteBatch batch, float screenWidth, float screenHeight) {
        // Hide the light once green has been up for a moment.
        if (time >= RED_LIGHTS * SECONDS_PER_LIGHT + GREEN_SHOW_TIME) {
            return;
        }

        TextureRegion frame = lights.getKeyFrame(time, false);

        // Centered left-to-right.
        float x = screenWidth / 2f - DRAW_SIZE / 2f;

        // The light only fills the middle strip of its 64x64 square; the top part of the square is empty.
        // Letting that empty part hang off the top of the screen puts the light itself near the top edge.
        float y = screenHeight - DRAW_SIZE * 0.75f;

        batch.draw(frame, x, y, DRAW_SIZE, DRAW_SIZE);
    }
}