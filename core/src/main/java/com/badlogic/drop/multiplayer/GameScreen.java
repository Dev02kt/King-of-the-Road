package com.badlogic.drop.multiplayer;

import com.badlogic.drop.Main;
import com.badlogic.drop.WorldScale;
import com.badlogic.drop.audio.AudioManager;
import com.badlogic.drop.audio.CarSounds;
import com.badlogic.drop.audio.MusicTrack;
import com.badlogic.drop.audio.Sfx;
import com.badlogic.drop.car.Car;
import com.badlogic.drop.car.CarSkin;
import com.badlogic.drop.car.GasTankBar;
import com.badlogic.drop.map.GameMap;
import com.badlogic.drop.map.MapRenderer;
import com.badlogic.drop.map.RoadSegment;
import com.badlogic.drop.map.RoadType;
import com.badlogic.drop.map.TrackProgress;
import com.badlogic.drop.ui.CountdownLight;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ObjectMap;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.graphics.g2d.BitmapFont;

// The race itself: map, car, countdown light, cameras, and the car's sounds.
// The lobby opens this screen once the server says the race has started.
public class GameScreen extends ScreenAdapter implements MultiplayerClient.RaceListener {

    // Speed, steering and collision numbers live at the top of car/Car.java

    // If the browser tab is hidden or the game stutters, one frame's delta can be huge (e.g. 2 seconds),
    // which would teleport the car straight through obstacles. Never simulate more than this in one frame.
    private static final float MAX_FRAME_DELTA = 1f / 30f;

    // countdown_beep.mp3 is about 0.38 seconds long (16 MP3 frames at 48 kHz) and stops abruptly,
    // which pops. It is faded to silence just before its end instead. If the file is replaced,
    // these must change: the fade has to finish before the sound itself ends.
    private static final float BEEP_FADE_START = 0.28f;    // seconds into the beep
    private static final float BEEP_FADE_LENGTH = 0.08f;   // seconds the fade takes

    // One copy of the grass picture covers this much of the world.
    // Smaller = finer grass. Keeps the picture's 1672 x 941 shape.
    private static final float GRASS_TILE_WIDTH = 250f * WorldScale.FACTOR;
    private static final float GRASS_TILE_HEIGHT = GRASS_TILE_WIDTH * 941f / 1672f;

    private static final float STATE_SEND_INTERVAL = 0.05f;   // send our car's position 20 times a second
    private float stateSendTimer = 0f;
    private final MultiplayerClient network;
    private final ObjectMap<String, RemoteCar> remoteCars = new ObjectMap<>();   // the other players, by id

    private Animation<TextureRegion> explosionAnimation;   // shared by our car and the other players' cars
    private boolean[] obstacleActive;                     // what we last knew about each obstacle, to spot new smashes
    private boolean sentDestroyed = false;                // we tell the others about our explosion only once

    private boolean vehicleSpawned = false;
    private boolean overviewMode = false;

    private final SpriteBatch spriteBatch;
    private final Car playerCar;
    private final TrackProgress trackProgress = new TrackProgress();
    private final Texture[] carTextures = new Texture[CarSkin.values().length];   // every car, for us and the others
    private final CarSkin mySkin;   // the car this player picked
    private final Texture background;
    private final Texture gasTankIcon;
    private final Texture explosionSheet;
    private OrthographicCamera camera;
    private ExtendViewport viewport;   // fills the whole window; shows more world instead of black bars

    private final BitmapFont remoteCarFont;

    private final GasTankBar gasTankBar;

    private final Texture countdownSheet;
    private final CountdownLight countdownLight;
    private final ScreenViewport hudViewport;   // a second camera that works in screen pixels, for things fixed on screen

    private GameMap currentMap;
    private final MapRenderer mapRenderer;

    private final AudioManager audio;      // shared with the other screens, owned by Main
    private final CarSounds carSounds;     // engine, screech, reverse beep, hits for the player's car

    private int minX = 0;
    private int maxX = 0;
    private int minY = 0;
    private int maxY = 0;

    public GameScreen(Main game, GameMap map) {
        audio = game.getAudio();
        network = game.getMultiplayerClient();
        network.setRaceListener(this);

        mySkin = game.getSelectedCar();
        for (CarSkin skin : CarSkin.values()) {
            carTextures[skin.ordinal()] = new Texture(skin.path);
        }
        gasTankIcon = new Texture("ui/gas-tank.png");
        explosionSheet = new Texture("effects/explosion.png");
        background = new Texture("temporary/pixel_art_grass_field.png");
        countdownSheet = new Texture("ui/countdown-light.png");
        countdownLight = new CountdownLight(countdownSheet);
        hudViewport = new ScreenViewport();
        hudViewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
        spriteBatch = new SpriteBatch();
        mapRenderer = new MapRenderer();

        TextureRegion[][] grid = TextureRegion.split(explosionSheet, 256, 256);

        Array<TextureRegion> explosionFrames = new Array<>();
        for (int row = 0; row < grid.length; row++) {              // top to bottom
            for (int col = 0; col < grid[row].length; col++) {     // left to right
                if (explosionFrames.size < 10) {                    // skip the 2 empty squares
                    explosionFrames.add(grid[row][col]);
                }
            }
        }
        // 0.07 seconds per frame x 10 frames = 0.7 second explosion
        explosionAnimation = new Animation<>(0.07f, explosionFrames);

        // The Car class owns the Sprite (so it can rotate it), plus speed, steering and collisions
        gasTankBar = new GasTankBar(gasTankIcon);
        playerCar = new Car(carTextures[mySkin.ordinal()], gasTankBar, explosionAnimation);
        carSounds = new CarSounds(audio, playerCar);

        viewport = new ExtendViewport(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        // The server sent the same map to everyone in the lobby
        currentMap = map;
        obstacleActive = new boolean[map.getObstacles().size()];
        for (int i = 0; i < obstacleActive.length; i++) {
            obstacleActive[i] = map.getObstacles().get(i).isActive();
        }
        configureCamera();
        spawnTestVehicle();

        if(vehicleSpawned){
            updateCamera();
        }

        remoteCarFont = new BitmapFont();
        remoteCarFont.getData().setScale(0.4f * WorldScale.FACTOR);
        remoteCarFont.setUseIntegerPositions(false);
    }

    @Override
    public void show() {
        // The menu and lobby used the mouse for buttons; the race takes input back for scroll-wheel zoom
        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override
            public boolean scrolled(float amountX, float amountY) {
                if (camera == null) {
                    return false;
                }
                camera.zoom += amountY * 0.1f;
                camera.zoom = MathUtils.clamp(camera.zoom, 0.5f, 3f);
                camera.update();
                return true;
            }
        });
    }

    @Override
    public void resize(int width, int height) {
        // If the window is minimized on a desktop (LWJGL3) platform, width and height are 0, which causes problems.
        if(width <= 0 || height <= 0) return;

        viewport.update(width, height, false);
        hudViewport.update(width, height, true);
    }

    @Override
    public void render(float frameDelta) {
        if(vehicleSpawned){
            float delta = Math.min(frameDelta, MAX_FRAME_DELTA);

            // The countdown always ticks; the car only moves once the light turns green
            int stageBefore = countdownLight.getStage();
            countdownLight.update(delta);
            playCountdownSound(stageBefore, countdownLight.getStage());

            if(countdownLight.isRaceStarted()){
                audio.playMusic(MusicTrack.RACE);   // starts on green; repeat calls do nothing

                // 1. Read keys and move the car   2. React to anything it now overlaps
                playerCar.update(delta);
                carSounds.update(delta);

                // on road detection
                playerCar.setOnRoad(
                    mapRenderer.isOnRoad(
                        currentMap,
                        playerCar.getCenterX(),
                        playerCar.getCenterY()
                    )
                );

                // track progress
                trackProgress.update(
                    currentMap,
                    playerCar.getCenterX(),
                    playerCar.getCenterY(),
                    playerCar.isOnRoad()
                );

                playerCar.setLapProgress(
                    trackProgress.getCurrentLap(),
                    trackProgress.isFinished()
                );

                playerCar.setTrackPercentage(
                    trackProgress.getPercentage()
                );

                playerCar.checkCollisions(
                    currentMap.getObstacles()
                );
                reportSmashesAndExplosion();
            }

            switchCamera();

            if(!overviewMode){
                updateCamera();
            }

            sendCarState(delta);
            for (RemoteCar remote : remoteCars.values()) {
                remote.update(delta);
            }
        }

        draw();
    }

    private void testRoad(){
        int squareSize = currentMap.getSquareSize();

        float worldWidth = (maxX - minX + 1) * squareSize;
        float worldHeight = (maxY - minY + 1) * squareSize;

        viewport = new ExtendViewport(worldWidth + 100, worldHeight + 100, camera);

        float centerX = minX * squareSize + worldWidth / 2f;
        float centerY = minY * squareSize + worldHeight / 2f;

        camera.position.set(centerX, centerY, 0);
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), false);
        camera.update();
    }

    private void playerCamera(){
        viewport = new ExtendViewport(200f, 120f, camera);
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), false);
        updateCamera();
    }

    private void switchCamera(){
        if(Gdx.input.isKeyJustPressed(Keys.TAB)){
            overviewMode = !overviewMode;

            if(overviewMode){
                testRoad();
            } else {
                playerCamera();
            }
        }
    }

    private void spawnTestVehicle(){
        int squareSize = currentMap.getSquareSize();

        for(int i = 0; i < 3 && i < currentMap.getRoads().size(); i++){
            RoadSegment segment = currentMap.getRoads().get(i);

            if(segment.getType() == RoadType.VERTICAL ||
                segment.getType() == RoadType.HORIZONTAL){

                float spawnX = segment.getX() * squareSize + squareSize / 2f;
                float spawnY = segment.getY() * squareSize + squareSize / 2f;

                playerCar.spawn(spawnX, spawnY, headingTowardNextSegment(i));
                trackProgress.reset(currentMap, i);

                vehicleSpawned = true;
                return;
            }
        }
    }

    // The roads list is in track order, so the next segment tells us which way the track goes.
    // Returns degrees: 0 = right, 90 = up, 180 = left, 270 = down.
    private float headingTowardNextSegment(int index){
        if(index + 1 >= currentMap.getRoads().size()){
            return 90f;
        }

        RoadSegment current = currentMap.getRoads().get(index);
        RoadSegment next = currentMap.getRoads().get(index + 1);

        float dx = next.getX() - current.getX();
        float dy = next.getY() - current.getY();

        return MathUtils.atan2(dy, dx) * MathUtils.radiansToDegrees;
    }

    private void configureCamera(){
        int squareSize = currentMap.getSquareSize();

        minX = currentMap.getRoads().get(0).getX();
        maxX = minX;
        minY = currentMap.getRoads().get(0).getY();
        maxY = minY;

        for(int i = 0; i < currentMap.getRoads().size(); i++){
            RoadSegment currentSegment = currentMap.getRoads().get(i);

            if(minX > currentSegment.getX()) minX = currentSegment.getX();
            if(maxX < currentSegment.getX()) maxX = currentSegment.getX();
            if(minY > currentSegment.getY()) minY = currentSegment.getY();
            if(maxY < currentSegment.getY()) maxY = currentSegment.getY();
        }

        float worldWidth = (maxX - minX + 1) * squareSize;
        float worldHeight = (maxY - minY + 1) * squareSize;

        camera = new OrthographicCamera();
        viewport = new ExtendViewport(200f, 120f, camera);

        float centerX = minX * squareSize + worldWidth / 2f;
        float centerY = minY * squareSize + worldHeight / 2f;

        camera.position.set(centerX, centerY, 0);
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), false);
        camera.update();
    }

    private void updateCamera(){
        camera.position.set(playerCar.getCenterX(), playerCar.getCenterY(), 0);
        camera.update();
    }

    // Draws the world (background, roads, obstacles, car), then the HUD on top
    private void draw(){
        ScreenUtils.clear(Color.BLACK);
        viewport.apply();
        spriteBatch.setProjectionMatrix(viewport.getCamera().combined);

        spriteBatch.begin();

        if(currentMap != null){
            // Tile grass over exactly what the camera can see, so it never runs out
            float viewWidth = viewport.getWorldWidth() * camera.zoom;
            float viewHeight = viewport.getWorldHeight() * camera.zoom;
            float left = camera.position.x - viewWidth / 2f;
            float bottom = camera.position.y - viewHeight / 2f;

            // Start on the tile grid so the grass stays put as the camera moves
            float startX = MathUtils.floor(left / GRASS_TILE_WIDTH) * GRASS_TILE_WIDTH;
            float startY = MathUtils.floor(bottom / GRASS_TILE_HEIGHT) * GRASS_TILE_HEIGHT;

            for(float gx = startX; gx < left + viewWidth; gx += GRASS_TILE_WIDTH){
                for(float gy = startY; gy < bottom + viewHeight; gy += GRASS_TILE_HEIGHT){
                    spriteBatch.draw(background, gx, gy, GRASS_TILE_WIDTH, GRASS_TILE_HEIGHT);
                }
            }

            mapRenderer.render(spriteBatch, currentMap, trackProgress);

            for (RemoteCar remote : remoteCars.values()) {
                remote.draw(spriteBatch, remoteCarFont);
            }
            if(vehicleSpawned){
                playerCar.draw(spriteBatch);
            }
        }

        spriteBatch.end();

        // ---- HUD pass: things fixed to the screen, drawn on top of the world ----

        hudViewport.apply();
        spriteBatch.setProjectionMatrix(hudViewport.getCamera().combined);
        spriteBatch.begin();

        if(vehicleSpawned){
            countdownLight.draw(spriteBatch, hudViewport.getWorldWidth(), hudViewport.getWorldHeight());

            playerCar.drawHUD(
                spriteBatch,
                hudViewport.getWorldWidth(),
                hudViewport.getWorldHeight()
            );

            playerCar.drawLeaderboard(
                spriteBatch,
                hudViewport.getWorldHeight(),
                remoteCars.values()
            );
        }

        spriteBatch.end();
    }

    // Beep each time a red light comes on, and a BOOOP when it turns green
    private void playCountdownSound(int stageBefore, int stageNow){
        if(stageNow == stageBefore){
            return;
        }

        if(stageNow == CountdownLight.GREEN_STAGE){
            audio.playExact(Sfx.COUNTDOWN_GO);
        }
        else if(stageNow > 0){
            audio.playWithFadeOut(Sfx.COUNTDOWN_BEEP, BEEP_FADE_START, BEEP_FADE_LENGTH);
        }
    }

    // Tells the other players where our car is, STATE_SEND_INTERVAL seconds apart
    private void sendCarState(float delta) {
        stateSendTimer += delta;

        if (stateSendTimer >= STATE_SEND_INTERVAL) {
            stateSendTimer = 0f;

            network.sendCarState(
                playerCar.getCenterX(),
                playerCar.getCenterY(),
                playerCar.getHeading(),
                mySkin.ordinal(),
                playerCar.getTrackPercentage()
            );
        }
    }

    // Tells the others about obstacles we just smashed and, once, about our car exploding
    private void reportSmashesAndExplosion(){
        for (int i = 0; i < obstacleActive.length; i++) {
            if (obstacleActive[i] && !currentMap.getObstacles().get(i).isActive()) {
                obstacleActive[i] = false;
                network.sendObstacleHit(i);
            }
        }
        if (playerCar.isDestroyed() && !sentDestroyed) {
            sentDestroyed = true;
            network.sendDestroyed();
        }
    }

    // Another player smashed obstacle number index: remove it here too
    @Override
    public void obstacleHit(int index){
        if (index < 0 || index >= obstacleActive.length) return;
        obstacleActive[index] = false;   // so we don't report it back
        currentMap.getObstacles().get(index).deactivate();
    }

    // Another player's car blew up: show the explosion, then stop drawing it
    @Override
    public void playerDestroyed(String id){
        RemoteCar remote = remoteCars.get(id);
        if (remote != null) {
            remote.explode();
        }
    }

    // Another player's position arrived: create their car the first time, then move it
    @Override
    public void playerMoved(String id, float x, float y, float heading,
                            int car, int playerIndex, float progress) {

        RemoteCar remote = remoteCars.get(id);

        if (remote == null) {
            remote = new RemoteCar(
                carTextures[CarSkin.fromIndex(car).ordinal()],
                explosionAnimation,
                x, y, heading, playerIndex
            );

            remoteCars.put(id, remote);
        }

        remote.moveTo(x, y, heading);
        remote.setTrackPercentage(progress);
    }

    @Override
    public void playerLeft(String id){
        remoteCars.remove(id);
    }

    @Override
    public void pause() {
        // Main pauses the shared audio right after this
        carSounds.pause();
    }

    @Override
    public void dispose() {
        network.setRaceListener(null);
        spriteBatch.dispose();
        mapRenderer.dispose();
        countdownSheet.dispose();
        for (Texture texture : carTextures) {
            texture.dispose();
        }
        gasTankIcon.dispose();
        explosionSheet.dispose();
        background.dispose();
        playerCar.dispose();
        remoteCarFont.dispose();
    }
}
