package com.badlogic.drop.car;

import com.badlogic.drop.WorldScale;

import com.badlogic.drop.map.Obstacle;
import com.badlogic.drop.map.ObstacleType;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Sprite;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Circle;
import com.badlogic.gdx.math.Intersector;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.drop.map.TrackProgress;

import java.util.List;
import com.badlogic.drop.multiplayer.RemoteCar;
import java.util.ArrayList;
import java.util.Comparator;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
/**
 * One player-controlled car: driving (speed, steering), its hitbox, its gas tanks, and how it is drawn.
 *
 * How the movement works, in plain terms:
 *  - The car has a HEADING (the direction it points, in degrees: 0 = right, 90 = up, 180 = left, 270 = down)
 *    and a SPEED (world units per second; negative means reversing).
 *  - W/S change the speed. A/D change the heading. Every frame the car moves "speed" units per second
 *    in the direction of "heading". That's it - no physics engine needed.
 *
 * All the numbers in the TUNING block are guesses meant to be played with.
 * Map scale for reference: one road tile is 125 units, the road itself is about 62 units wide,
 * obstacles are 10 units, and the follow camera shows 200 x 120 units.
 */
public class Car {

    private final ArrayList<LeaderboardEntry> leaderboard = new ArrayList<>();

    // ---------------- TUNING ----------------
    public static final float SIZE = 10f * WorldScale.FACTOR;                  // drawn width/height of the car, in world units (set to 5f initally)

    private static final float MAX_SPEED = 140f;           // top speed holding W default:70f
    private static final float BOOST_MAX_SPEED = 150f;     // top speed holding W + Left Shift (set to 60f initially)
    private static final float MAX_REVERSE_SPEED = 12f;   // top speed going backwards
    private static final float ACCELERATION = 30f;        // speed gained per second holding W
    private static final float BRAKE_DECELERATION = 70f;  // speed lost per second holding S while moving forward
    private static final float COAST_DECELERATION = 15f;  // speed lost per second with no key held

    private static final float TURN_SPEED = 160f;         // degrees per second at (or above) FULL_TURN_SPEED
    private static final float FULL_TURN_SPEED = 20f;     // below this speed you turn more slowly (no spinning in place)

    private static final int STARTING_GAS_TANKS = 5;          // "hearts" from the README
    private static final float INVULNERABLE_TIME = 1.5f;      // seconds of no damage (car flashes) after a hit
    public static final float EXPLOSION_SIZE = 36f * WorldScale.FACTOR;   // RemoteCar uses it too
    private static final float BOUNCE_BACK = 0.3f;            // after a hit, the car is thrown back at 30% of its speed
    private static final float OIL_SLIDE_TIME = 1.0f;         // seconds with no steering after hitting oil
    private static final float OIL_SPEED_KEPT = 0.6f;         // oil keeps 60% of your speed
    private static final float OIL_SPIN_SPEED = 360f;         // degrees per second the car spins while sliding
    private static final float OIL_COOLDOWN = 1.75f;          // after hitting oil, ignore oil for this long (no endless spin-outs)

    // how efficient the car is when not off the road: 1.0 not effected, anything less is penalizes
    private static final float OFF_ROAD_MULTIPLIER = 0.4f;

    // The hitbox is a circle a bit smaller than the sprite, because red-car.png has transparent padding.
    private static final float HITBOX_RADIUS = SIZE * 0.35f;

    // The car images are drawn with the nose pointing DOWN the screen. libGDX's 0 degrees points RIGHT,
    // so the sprite has to be turned 90 degrees to line up with the heading.
    // If the car ever looks like it is driving backwards or sideways, this is the number to change.
    private static final float SPRITE_ROTATION_OFFSET = 90f;
    // ----------------------------------------

    private final Sprite sprite;
    private final GasTankBar gasTankBar;
    private final Animation<TextureRegion> explosion;

    private float x;          // CENTER of the car in world coordinates
    private float y;
    private float heading;    // degrees
    private float speed;      // world units per second (negative = reversing)
    private float elapsed;    // seconds since spawn

    private BitmapFont car_font;

    private int gasTanks = STARTING_GAS_TANKS;
    private float explosionTimer = 0f;
    private float invulnerableTimer = 0f;
    private float slideTimer = 0f;
    private float oilCooldown = 0f;

    private boolean onRoad = true;

    private float trackPercentage = 0f;
    private int currentLap = 1;
    private boolean raceFinished = false;

    // Who hears about hits, oil and the explosion (for example CarSounds). Can be null.
    private CarListener listener;

    // What the driver is doing right now, so other code (like sound) can react to it
    private boolean accelerating;
    private boolean braking;
    private boolean reversing;
    private int steering;   // 1 = left, -1 = right, 0 = straight

    // Reused every frame so we are not creating garbage 60 times a second.
    private final Circle hitbox = new Circle();
    private final Rectangle obstacleBounds = new Rectangle();

    private final GlyphLayout centeredLayout = new GlyphLayout();
    private String[] finalResults;

    public Car(Texture texture, GasTankBar gasTankBar, Animation<TextureRegion> explosion) {
        this.gasTankBar = gasTankBar;
        this.explosion = explosion;

        car_font = new BitmapFont();
        car_font.getData().setScale(1.2f);
        car_font.setUseIntegerPositions(false); // so the text shouldnt jitter

        sprite = new Sprite(texture);
        // Longest side = SIZE, keeping the image's own proportions so a non-square image isn't stretched.
        // The hitbox doesn't depend on the image at all (it's a fixed circle), so swapping images is safe.
        float longest = Math.max(texture.getWidth(), texture.getHeight());
        sprite.setSize(SIZE * texture.getWidth() / longest, SIZE * texture.getHeight() / longest);
        sprite.setOriginCenter();   // rotate around the middle of the car, not its bottom-left corner
    }

    /** Places the car at (centerX, centerY), pointing in headingDegrees, standing still. */
    public void spawn(float centerX, float centerY, float headingDegrees) {
        x = centerX;
        y = centerY;
        heading = headingDegrees;
        speed = 0f;
        elapsed = 0f;
        gasTanks = STARTING_GAS_TANKS;
        explosionTimer = 0f;
        invulnerableTimer = 0f;
        slideTimer = 0f;
        oilCooldown = 0f;
        sprite.setColor(Color.WHITE);
        syncSprite();
        onRoad = true;
        accelerating = false;
        braking = false;
        reversing = false;
        steering = 0;
        trackPercentage = 0f;
        currentLap = 1;
        raceFinished = false;
        finalResults = null;
    }

    /** Call once per frame, BEFORE checkCollisions. delta = seconds since the last frame. */
    public void update(float delta) {
        if (isDestroyed()) {
            speed = 0f;
            explosionTimer += delta;
            return;
        }

        if (raceFinished) {
            speed = 0f;
            accelerating = false;
            braking = false;
            reversing = false;
            steering = 0;
            return;
        }

        elapsed += delta;
        if (invulnerableTimer > 0f) invulnerableTimer -= delta;
        if (slideTimer > 0f) slideTimer -= delta;
        if (oilCooldown > 0f) oilCooldown -= delta;

        handleInput(delta);

        // Keep the heading between 0 and 360 so the number stays readable when debugging.
        heading = (heading % 360f + 360f) % 360f;

        // Move "speed" units per second in the direction the car is pointing.
        x += MathUtils.cosDeg(heading) * speed * delta;
        y += MathUtils.sinDeg(heading) * speed * delta;

        syncSprite();
    }

    private void drawCenteredText(SpriteBatch batch, float x, float y, String text) {
        centeredLayout.setText(car_font, text);
        car_font.draw(
            batch,
            centeredLayout,
            x - centeredLayout.width / 2f,
            y
        );
    }

    public void drawRaceResults(SpriteBatch batch, float width, float height)
    {
        float centerX = width / 2f;
        float centerY = height / 2f;

        float oldScaleX = car_font.getData().scaleX;
        float oldScaleY = car_font.getData().scaleY;

        if (finalResults != null)
        {
            car_font.getData().setScale(3f);
            car_font.setColor(Color.YELLOW);

            float top = centerY + (finalResults.length * 40f) / 2f;

            drawCenteredText(batch, centerX, top + 70f, "RACE COMPLETE");

            car_font.getData().setScale(2f);
            car_font.setColor(Color.WHITE);

            for (int i = 0; i < finalResults.length; i++)
            {
                drawCenteredText(
                    batch,
                    centerX,
                    top - i * 40f,
                    finalResults[i]
                );
            }
        }
        else if (raceFinished)
        {
            car_font.getData().setScale(3f);
            car_font.setColor(Color.GREEN);

            drawCenteredText(batch, centerX, centerY + 30f, "YOU FINISHED!");

            car_font.getData().setScale(1.5f);
            car_font.setColor(Color.WHITE);

            drawCenteredText(
                batch,
                centerX,
                centerY - 20f,
                "Waiting for other players..."
            );
        }
        else if (isDestroyed())
        {
            car_font.getData().setScale(3f);
            car_font.setColor(Color.RED);

            drawCenteredText(batch, centerX, centerY + 30f, "YOU CRASHED!");

            car_font.getData().setScale(1.5f);
            car_font.setColor(Color.WHITE);

            drawCenteredText(
                batch,
                centerX,
                centerY - 20f,
                "Waiting for other players..."
            );
        }

        car_font.getData().setScale(oldScaleX, oldScaleY);
        car_font.setColor(Color.WHITE);
    }

    private void handleInput(float delta) {
        boolean gas   = Gdx.input.isKeyPressed(Keys.W) || Gdx.input.isKeyPressed(Keys.UP);
        boolean brake = Gdx.input.isKeyPressed(Keys.S) || Gdx.input.isKeyPressed(Keys.DOWN);
        boolean left  = Gdx.input.isKeyPressed(Keys.A) || Gdx.input.isKeyPressed(Keys.LEFT);
        boolean right = Gdx.input.isKeyPressed(Keys.D) || Gdx.input.isKeyPressed(Keys.RIGHT);
        boolean boost = Gdx.input.isKeyPressed(Keys.SHIFT_LEFT);

        // Gas wins over the brake, matching the if/else below
        accelerating = gas;
        braking = !gas && brake && speed > 0f;
        reversing = !gas && brake && speed <= 0f;

        float topSpeed = (boost ? BOOST_MAX_SPEED : MAX_SPEED);

        // apply the off-road peanalty
        float efficiency = onRoad ? 1f : OFF_ROAD_MULTIPLIER;
        topSpeed *= efficiency;

        // ---- Speed ----
        if (gas) {
            if (speed < topSpeed) {
                speed = Math.min(speed + ACCELERATION * delta, topSpeed);
            }
        } else if (brake) {
            // Moving forward: S is a brake. Stopped or already reversing: S drives backwards.
            float rate = speed > 0f ? BRAKE_DECELERATION : ACCELERATION;
            speed = Math.max(speed - rate * delta, -MAX_REVERSE_SPEED);
        } else {
            // No pedal: roll gently toward a stop.
            speed = approach(speed, 0f, COAST_DECELERATION * delta);
        }

        // Let go of boost while above normal top speed: ease back down instead of snapping.
        if (speed > topSpeed) {
            speed = approach(speed, topSpeed, BRAKE_DECELERATION * delta);
        }

        // ---- Steering ----
        if (slideTimer > 0f) {
            heading += OIL_SPIN_SPEED * delta;   // spinning out on oil, no control
            steering = 0;
            return;
        }

        int steer = 0;
        if (left) steer += 1;     // counter-clockwise
        if (right) steer -= 1;    // clockwise
        steering = steer;

        // Turning depends on speed: a parked car can't turn, and when reversing the
        // sign flips so the car turns the way a real car does in reverse.
        float turnFactor = MathUtils.clamp(speed / FULL_TURN_SPEED, -1f, 1f);
        heading += steer * TURN_SPEED * turnFactor * delta;
    }

    /**
     * Checks this car against every obstacle still on the road and reacts to anything it touches.
     * Call once per frame, AFTER update.
     */
    public void checkCollisions(List<Obstacle> obstacles) {
        if (isDestroyed()) return;

        hitbox.set(x, y, HITBOX_RADIUS);

        for (Obstacle obstacle : obstacles) {
            if (!obstacle.isActive()) continue;

            obstacle.getHitbox(obstacleBounds);
            if (Intersector.overlaps(hitbox, obstacleBounds)) {
                onHit(obstacle);
            }
        }
    }

    private void onHit(Obstacle obstacle) {
        // Oil does no damage: it slows you down and spins you out. It stays on the road.
        if (obstacle.getType() == ObstacleType.OIL_SPILL) {
            if (oilCooldown <= 0f) {    // only trigger once, not every frame you overlap it
                slideTimer = OIL_SLIDE_TIME;
                oilCooldown = OIL_COOLDOWN;
                speed *= OIL_SPEED_KEPT;
                Gdx.app.log("Car", "Hit oil - sliding!");
                if (listener != null) listener.onOilSlide();
            }
            return;
        }

        // Every other obstacle is solid: costs one gas tank.
        if (invulnerableTimer > 0f) return;

        gasTanks--;
        invulnerableTimer = INVULNERABLE_TIME;
        speed = -speed * BOUNCE_BACK;   // knocked backwards
        obstacle.deactivate();          // smashed: it disappears so you can't hit it twice
        if (listener != null) listener.onObstacleHit(obstacle.getType());

        Gdx.app.log("Car", "Hit " + obstacle.getType() + ", gas tanks left: " + gasTanks);

        if (isDestroyed()) {
            speed = 0f;
            sprite.setColor(Color.DARK_GRAY);   // stand-in for an explosion
            Gdx.app.log("Car", "Out of gas tanks - car destroyed!");
            if (listener != null) listener.onDestroyed();
        }
    }

    public boolean isOnRoad() {
        return onRoad;
    }

    public void setOnRoad(boolean onRoad) {
        this.onRoad = onRoad;
    }

    public float getTrackPercentage() {
        return trackPercentage;
    }

    public void setTrackPercentage(float percentage) {
        this.trackPercentage = percentage;
    }

    public void setLapProgress(int lap, boolean finished)
    {
        this.currentLap = lap;
        this.raceFinished = finished;
    }

    public boolean isFinished()
    {
        return this.raceFinished;
    }

    public void setRaceResults(String[] results) {
        finalResults = results;
    }

    // could be used for debugging and maybe use it for displaying the vehicle speed
    // method to draw text in respect to the car's location with offset
    // x, y, text
    private void drawText(SpriteBatch batch, float x, float y, String text)
    {
        car_font.draw(batch, text, x, y);
    }

    private static class LeaderboardEntry {
        String name;
        float progress;

        LeaderboardEntry(String name, float progress) {
            this.name = name;
            this.progress = progress;
        }
    }

    public void drawLeaderboard(SpriteBatch batch, float height,
                                Iterable<RemoteCar> remoteCars)
    {
        leaderboard.clear();

        leaderboard.add(new LeaderboardEntry("You", trackPercentage));

        for (RemoteCar remote : remoteCars)
        {
            leaderboard.add(new LeaderboardEntry(
                "Player " + remote.getPlayerIndex(),
                remote.getTrackPercentage()
            ));
        }

        leaderboard.sort(
            Comparator.comparingDouble(
                (LeaderboardEntry entry) -> entry.progress
            ).reversed()
        );

        float x = 10f;
        float y = height - 130f;
        float spacing = 20f;

        drawText(batch, x, y, "LEADERBOARD");

        y -= spacing;

        for (int i = 0; i < leaderboard.size(); i++)
        {
            LeaderboardEntry entry = leaderboard.get(i);

            car_font.setColor(entry.name.equals("You") ? Color.YELLOW : Color.WHITE);

            drawText(batch, x, y,
                (i + 1) + ". " + entry.name + " - " +
                    MathUtils.round(entry.progress) + "%"
            );

            y -= spacing;
        }

        car_font.setColor(Color.WHITE);
    }

    public void drawHUD(SpriteBatch batch, float width, float height)
    {
        float x = 10f;
        float y = height - 10f;
        float spacing = 20f;

        drawText(batch, x, y, "X: " + MathUtils.round(this.x));
        drawText(batch, x, y - spacing, "Y: " + MathUtils.round(this.y));
        drawText(batch, x, y - spacing * 2, "On Road: " + onRoad);
        drawText(batch, x, y - spacing * 3, "Progress: " + MathUtils.round(trackPercentage) + "%");
        drawText(batch, x, y - spacing * 4,
            raceFinished ? "Race Finished!" : "LAP: " + currentLap + "/" + TrackProgress.MAX_LAPS);
    }

    public void draw(SpriteBatch batch) {
        if (isDestroyed())
        {
            drawExplosion(batch);
            return;
        }

        gasTankBar.draw(batch, this);

        if (invulnerableTimer > 0f && ((int) (invulnerableTimer * 10f)) % 2 == 0)
        {
            return;
        }

        sprite.draw(batch);
    }

    private void drawExplosion(SpriteBatch batch)
    {
        boolean finished = explosion.isAnimationFinished(explosionTimer);

        // Show the gray wreck only while the fireball is still covering it; afterwards the car is gone.
        if (!finished)
        {
            sprite.draw(batch);

            TextureRegion frame = explosion.getKeyFrame(explosionTimer, false);

            // x, y is the car's CENTER; batch.draw wants the bottom-left corner.
            batch.draw(frame,
                x - EXPLOSION_SIZE / 2f,
                y - EXPLOSION_SIZE / 2f,
                EXPLOSION_SIZE, EXPLOSION_SIZE);
        }
    }

    /** Copies our position/heading onto the sprite. Sprite positions are its bottom-left corner, ours is the center. */
    private void syncSprite() {
        sprite.setCenter(x, y);
        sprite.setRotation(heading + SPRITE_ROTATION_OFFSET);
    }

    // aproaches a value towards a target value at a specified rate(step)
    private static float approach(float value, float target, float step) {
        if (value < target) return Math.min(value + step, target);
        return Math.max(value - step, target);
    }

    public float getCenterX()   { return x; }
    public float getCenterY()   { return y; }
    public float getSpeed()     { return speed; }
    public float getHeading()   { return heading; }
    public int getMaxGasTanks() { return STARTING_GAS_TANKS; }
    public int getGasTanks()    { return gasTanks; }
    public boolean isDestroyed() { return gasTanks <= 0; }

    public boolean isAccelerating() { return accelerating; }
    public boolean isBraking()      { return braking; }
    public boolean isReversing()    { return reversing; }
    public int getSteering()        { return steering; }
    public boolean isSliding()      { return slideTimer > 0f; }

    public void setListener(CarListener listener) { this.listener = listener; }

    /** Frees the font this car created. The textures are owned by Main, so they are disposed there. */
    public void dispose() {
        car_font.dispose();
    }
}
