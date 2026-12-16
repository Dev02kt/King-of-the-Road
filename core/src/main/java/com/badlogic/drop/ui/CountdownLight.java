package com.badlogic.drop.ui;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/**
 * The off-3-2-1-GO traffic light shown at the top of the screen before the race starts.
 *
 * Sheet layout (countdown-light.png, 256x128 = 4 columns x 2 rows of 64x64 frames):
 *   grid[0][0] all off   grid[0][1] 1 red   grid[0][2] 2 red   grid[0][3] 3 red
 *   grid[1][0] green     (the other 3 squares are empty)
 *
 * Stages: 0 = all off, 1-3 = that many red lights, 4 = green (GREEN_STAGE).
 */
public class CountdownLight {

    public static final int GREEN_STAGE = 4;

    private static final float OFF_TIME = 1f;            // all lights off before the first red one
    private static final float SECONDS_PER_LIGHT = 1f;   // each red light lasts 1 second
    private static final int RED_LIGHTS = 3;
    private static final float GO_TIME = OFF_TIME + RED_LIGHTS * SECONDS_PER_LIGHT;   // when green shows
    private static final float GREEN_SHOW_TIME = 1f;      // green stays up 1 second after the race starts

    // Drawn size on screen, in PIXELS (each frame is 64x64, so 512 = 8x bigger).
    private static final float DRAW_SIZE = 512f;

    private final TextureRegion[] frames;   // one frame per stage
    private float time = 0f;   // seconds since the countdown started

    public CountdownLight(Texture sheet) {
        TextureRegion[][] grid = TextureRegion.split(sheet, 64, 64);

        // The 5 frames in the order they play, indexed by stage
        frames = new TextureRegion[] {
            grid[0][0],   // all off
            grid[0][1],   // 1 red   -> "3"
            grid[0][2],   // 2 red   -> "2"
            grid[0][3],   // 3 red   -> "1"
            grid[1][0]    // green   -> "GO"
        };
    }

    public void update(float delta) {
        time += delta;
    }

    /** 0 = all off, 1-3 = number of red lights, GREEN_STAGE = go. */
    public int getStage() {
        if (time < OFF_TIME) {
            return 0;
        }
        int redLightsOn = 1 + (int) ((time - OFF_TIME) / SECONDS_PER_LIGHT);
        return Math.min(redLightsOn, GREEN_STAGE);
    }

    /** True once the light is green: the cars may drive. */
    public boolean isRaceStarted() {
        return getStage() == GREEN_STAGE;
    }

    /** Start the countdown over (for a new round later). */
    public void reset() {
        time = 0f;
    }

    /** Draws in SCREEN pixels, so call it while the batch is using the HUD camera. */
    public void draw(SpriteBatch batch, float screenWidth, float screenHeight) {
        // Hide the light once green has been up for a moment.
        if (time >= GO_TIME + GREEN_SHOW_TIME) {
            return;
        }

        TextureRegion frame = frames[getStage()];

        // Centered left-to-right.
        float x = screenWidth / 2f - DRAW_SIZE / 2f;

        // The light only fills the middle strip of its 64x64 square; the top part of the square is empty.
        // Letting that empty part hang off the top of the screen puts the light itself near the top edge.
        float y = screenHeight - DRAW_SIZE * 0.75f;

        batch.draw(frame, x, y, DRAW_SIZE, DRAW_SIZE);
    }
}
