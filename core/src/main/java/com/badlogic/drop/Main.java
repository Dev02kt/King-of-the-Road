package com.badlogic.drop;

import java.security.PrivateKey;

import com.badlogic.drop.car.Car;
import com.badlogic.drop.car.GasTankBar;
import com.badlogic.drop.map.RoadSegment;
import com.badlogic.drop.map.RoadType;
import com.badlogic.drop.ui.CountdownLight;
import com.badlogic.drop.map.GameMap;
import com.badlogic.drop.map.MapRenderer;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.drop.multiplayer.MultiplayerClient;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;

/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. */
public class Main implements ApplicationListener {

    // Speed, steering and collision numbers now live at the top of car/Car.java

    // If the browser tab is hidden or the game stutters, one frame's delta can be huge (e.g. 2 seconds),
    // which would teleport the car straight through obstacles. Never simulate more than this in one frame.
    private static final float MAX_FRAME_DELTA = 1f / 30f;
    private boolean vehicleSpawned = false;
    private boolean overviewMode = false;


    // For FitViewport, we could potentially later change this to
    // an ExtendViewport
    private SpriteBatch spriteBatch;
    private Car playerCar;
    private Texture redCarTexture;
    private Texture background;
    private Texture road;
    private Texture gasTankIcon;
    private Texture explosionSheet;
    private OrthographicCamera camera;
    private FitViewport viewport;

    private GasTankBar gasTankBar;

    private Texture countdownSheet;
    private CountdownLight countdownLight;
    private ScreenViewport hudViewport;   // a second camera that works in screen pixels, for things fixed on screen

    private GameMap currentMap;
    private MapRenderer mapRenderer;

    private MultiplayerClient multiplayerClient;

    private int minX = 0;
    private int maxX = 0;
    private int minY = 0;
    private int maxY = 0;

    @Override
    public void create() {
        redCarTexture = new Texture("vehicles/red-car.png");
        gasTankIcon = new Texture("ui/gas-tank.png");
        explosionSheet = new Texture("effects/explosion.png");
        background = new Texture("temporary/pixel_art_grass_field.png");
        road = new Texture("temporary/road.png");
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
        Animation<TextureRegion> explosionAnimation = new Animation<>(0.07f, explosionFrames);

        // The Car class owns the Sprite (so it can rotate it), plus speed, steering and collisions
        gasTankBar = new GasTankBar(gasTankIcon);
        explosionAnimation = new Animation<>(0.07f, explosionFrames);
        playerCar = new Car(redCarTexture, gasTankBar, explosionAnimation);


        viewport = new FitViewport(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        BackendClient backend = new BackendClient();   // creates a new BackendClient object so we could call checkBackend (debugging)
        backend.checkBackend();
        backend.requestMap(map -> {
            currentMap = map;
            configureCamera();
            spawnTestVehicle();

            if(vehicleSpawned){
                updateCamera();
            }
        });

        multiplayerClient = new MultiplayerClient();  // starts the WebSocket connection with
        multiplayerClient.connect();                  // the method defined in the multiplayer client

    }

    @Override
    public void resize(int width, int height) {
        // If the window is minimized on a desktop (LWJGL3) platform, width and height are 0, which causes problems.
        // In that case, we don't resize anything, and wait for the window to be a normal size before updating.
        if(width <= 0 || height <= 0) return;

        viewport.update(width, height, false);

        hudViewport.update(width, height, true);

        // Resize your application here. The parameters represent the new window size.
    }

    @Override
    public void render() {

        int browserWidth = Gdx.graphics.getWidth();
        int browserHeight = Gdx.graphics.getHeight();

        if(vehicleSpawned){
            float delta = Math.min(Gdx.graphics.getDeltaTime(), MAX_FRAME_DELTA);

            // The countdown always ticks; the car only moves once the light turns green
            countdownLight.update(delta);

            if(countdownLight.isRaceStarted()){
                // 1. Read keys and move the car   2. React to anything it now overlaps
                playerCar.update(delta);
                playerCar.checkCollisions(currentMap.getObstacles());
            }

            switchCamera();

            if(!overviewMode){
                updateCamera();
            }
        }

        draw(browserWidth, browserHeight);

    }

    private void testRoad(){

        int squareSize = currentMap.getSquareSize();

        float worldWidth = (maxX - minX + 1) * squareSize;
        float worldHeight = (maxY - minY + 1) * squareSize;

        viewport = new FitViewport(
            worldWidth + 100,
            worldHeight + 100,
            camera
        );

        float centerX = minX * squareSize + worldWidth / 2f;
        float centerY = minY * squareSize + worldHeight / 2f;

        camera.position.set(centerX, centerY, 0);

        viewport.update(
            Gdx.graphics.getWidth(),
            Gdx.graphics.getHeight(),
            false
        );

        camera.update();
    }

    private void playerCamera(){

        viewport = new FitViewport(200f, 120f, camera);

        viewport.update(
            Gdx.graphics.getWidth(),
            Gdx.graphics.getHeight(),
            false
        );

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

                float spawnX =
                    segment.getX() * squareSize + squareSize / 2f;

                float spawnY =
                    segment.getY() * squareSize + squareSize / 2f;

                playerCar.spawn(spawnX, spawnY, headingTowardNextSegment(i));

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

            if(minX > currentSegment.getX()){
                minX = currentSegment.getX();
            }

            if(maxX < currentSegment.getX()){
                maxX = currentSegment.getX();
            }

            if(minY > currentSegment.getY()){
                minY = currentSegment.getY();
            }

            if(maxY < currentSegment.getY()){
                maxY = currentSegment.getY();
            }
        }

        float worldWidth = (maxX - minX + 1) * squareSize;
        float worldHeight = (maxY - minY + 1) * squareSize;

        camera = new OrthographicCamera();

        viewport = new FitViewport(200f, 120f, camera);

        float centerX = minX * squareSize + worldWidth / 2f;
        float centerY = minY * squareSize + worldHeight / 2f;

        camera.position.set(centerX, centerY, 0);

        viewport.update(
            Gdx.graphics.getWidth(),
            Gdx.graphics.getHeight(),
            false
        );

        camera.update();
    }
    // todo: publish g
    private void updateCamera(){

        camera.position.set(playerCar.getCenterX(), playerCar.getCenterY(), 0);

        camera.update();
    }

    // This method is in charge of displaying the sprites onto the game screen
    private void draw(int browserWidth, int browserHeight){
        ScreenUtils.clear(Color.BLACK);
        viewport.apply();
        spriteBatch.setProjectionMatrix(viewport.getCamera().combined);


        spriteBatch.begin();

        if(currentMap != null){
            int squareSize = currentMap.getSquareSize();

            // Padding for the background
            float backgroundX = minX * squareSize - 150;
            float backgroundY = minY * squareSize - 150;

            float backgroundWidth = (maxX - minX + 1) * squareSize + 300;
            float backgroundHeight = (maxY - minY + 1) * squareSize + 300;

            spriteBatch.draw(background, backgroundX, backgroundY, backgroundWidth, backgroundHeight);

            mapRenderer.render(spriteBatch, currentMap);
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
        }

        spriteBatch.end();
    }

    @Override
    public void pause() {
        // Invoked when your application is paused.
    }

    @Override
    public void resume() {
        // Invoked when your application is resumed after pause.
    }

    @Override
    public void dispose() {
        spriteBatch.dispose();
        mapRenderer.dispose();
        countdownSheet.dispose();
        redCarTexture.dispose();
        gasTankIcon.dispose();
        explosionSheet.dispose();
        background.dispose();
        road.dispose();
    }
}
