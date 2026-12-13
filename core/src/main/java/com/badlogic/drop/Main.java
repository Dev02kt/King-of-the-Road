package com.badlogic.drop;

import com.badlogic.drop.map.RoadSegment;
import com.badlogic.drop.map.RoadType;
import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Sprite;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.drop.multiplayer.MultiplayerClient;

import com.badlogic.drop.map.GameMap;
import com.badlogic.drop.map.MapRenderer;


/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. */
public class Main extends Game {

    private static final float VEHICLE_SIZE = 5f;
    private static final float NORMAL_SPEED = 15f;
    private static final float SPRINT_SPEED = 25f;
    private boolean vehicleSpawned = false;
    private boolean overviewMode = false;


    // For FitViewport, we could potentially later change this to
    // an ExtendViewport
    private SpriteBatch spriteBatch;
    private Sprite redCar;
    private Texture redCarTexture;
    private Texture background;
    private Texture road;
    private OrthographicCamera camera;
    private FitViewport viewport;

    private GameMap currentMap;
    private MapRenderer mapRenderer;

    private MultiplayerClient multiplayerClient;

    public void requestCreateLobby(MultiplayerClient.LobbyListener listener) {
        multiplayerClient.requestCreateLobby(listener);
    }

    public void requestJoinLobby(String code, MultiplayerClient.LobbyListener listener) {
        multiplayerClient.requestJoinLobby(code, listener);
    }

    public boolean requestStartGame(){
        return multiplayerClient.requestStartGame();
    }

    private int minX = 0;
    private int maxX = 0;
    private int minY = 0;
    private int maxY = 0;

    @Override
    public void create() {
        multiplayerClient = new MultiplayerClient(room -> {
            if (getScreen() instanceof LobbyScreen) {
                ((LobbyScreen)getScreen()).updateRoster(room);
            }
        }, seconds -> {
            if (getScreen() instanceof LobbyScreen) {
                ((LobbyScreen)getScreen()).showCountdown(seconds);
            }
        }, () -> {
            if (getScreen() instanceof LobbyScreen) {
                ((LobbyScreen)getScreen()).startRace();
            }
        });
        multiplayerClient.connect();

        setScreen(new MainMenuScreen(this));

        redCarTexture = new Texture("vehicles/red-car.png");
        background = new Texture("temporary/pixel_art_grass_field.png");
        road = new Texture("temporary/road.png");
        spriteBatch = new SpriteBatch();
        mapRenderer = new MapRenderer();

        // For object's we will wish to rotate, scale, etc. it is better to be done as a Sprite
        redCar = new Sprite(redCarTexture);
        redCar.setSize(VEHICLE_SIZE, VEHICLE_SIZE);
        redCar.setOriginCenter();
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

    }

    @Override
    public void resize(int width, int height) {
        // If the window is minimized on a desktop (LWJGL3) platform, width and height are 0, which causes problems.
        // In that case, we don't resize anything, and wait for the window to be a normal size before updating.
        if(width <= 0 || height <= 0) return;

        viewport.update(width, height, false);

        // Forward the new dimensions so the active screen can update its own viewport.
        super.resize(width, height);
    }

    @Override
    public void render() {
        super.render();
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

                redCar.setCenter(spawnX, spawnY);

                vehicleSpawned = true;
                return;
            }
        }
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

    private void updateCamera(){

        float centerX = redCar.getX() + redCar.getWidth() / 2f;
        float centerY = redCar.getY() + redCar.getHeight() / 2f;

        camera.position.set(centerX, centerY, 0);

        camera.update();
    }

    private void input(){
        // deltaTime is essentially helping us to make sure that regardless of hardware (for the most part),
        // everyone's vehicles and environments are moving at the same speed/distance.
        float delta = Gdx.graphics.getDeltaTime();
        float currentSpeed = delta * (Gdx.input.isKeyPressed(Keys.SHIFT_LEFT) ? SPRINT_SPEED : NORMAL_SPEED);


        // The movement logic of the vehicle
        if(Gdx.input.isKeyPressed(Keys.W)){
            redCar.translateY(currentSpeed);
        }
        else if(Gdx.input.isKeyPressed(Keys.S)){
            redCar.translateY(-currentSpeed);
        }

        if(Gdx.input.isKeyPressed(Keys.A)){
            redCar.translateX(-currentSpeed);
        }
        else if(Gdx.input.isKeyPressed(Keys.D)){
            redCar.translateX(currentSpeed);
        }
    }

    private void logic(int browserWidth, int browserHeight){
        // This is where we are clamping the car to the road
        redCar.setX(MathUtils.clamp(redCar.getX(), (float)browserWidth / 4, ((float)browserWidth / 2) * (float)(1.5) - VEHICLE_SIZE));
        redCar.setY(MathUtils.clamp(redCar.getY(), 0, browserHeight - VEHICLE_SIZE));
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
                redCar.draw(spriteBatch);
            }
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

        redCarTexture.dispose();
        background.dispose();
        road.dispose();
    }
}
