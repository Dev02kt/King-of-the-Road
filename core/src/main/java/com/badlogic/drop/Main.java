package com.badlogic.drop;

import com.badlogic.drop.audio.AudioManager;
import com.badlogic.drop.car.CarSkin;
import com.badlogic.drop.multiplayer.MultiplayerClient;
import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;

/** Starts the game and switches between screens: main menu, lobby, then the race. */
public class Main extends Game {

    private MultiplayerClient multiplayerClient;
    private AudioManager audio;   // all music and sound effects, shared by every screen

    private final AuthService authService;
    private final String backendUrl;
    private final String webSocketUrl;

    // Receive browser-specific services and server addresses
    public Main(AuthService authService, String backendUrl, String webSocketUrl) {
        this.authService = authService;
        this.backendUrl = backendUrl;
        this.webSocketUrl = webSocketUrl;
    }

    public AuthService getAuthService() {
        return authService;
    }

    public void requestCreateLobby(MultiplayerClient.LobbyListener listener) {
        multiplayerClient.requestCreateLobby(listener);
    }

    public void requestJoinLobby(String code, MultiplayerClient.LobbyListener listener) {
        multiplayerClient.requestJoinLobby(code, listener);
    }

    public boolean requestStartGame(){
        return multiplayerClient.requestStartGame();
    }

    public AudioManager getAudio(){
        return audio;
    }

    private CarSkin selectedCar = CarSkin.RED;   // the car this player picked on CarSelectScreen

    public CarSkin getSelectedCar(){
        return selectedCar;
    }

    public void setSelectedCar(CarSkin car){
        selectedCar = car;
    }

    public MultiplayerClient getMultiplayerClient(){
        return multiplayerClient;
    }

    @Override
    public void create() {
        audio = new AudioManager();
        audio.preloadSounds();   // the browser decodes in the background; start now so it's done before the first sound

        multiplayerClient = new MultiplayerClient(room -> {
            if (getScreen() instanceof LobbyScreen) {
                ((LobbyScreen)getScreen()).updateRoster(room);
            }
        }, seconds -> {
            if (getScreen() instanceof LobbyScreen) {
                ((LobbyScreen)getScreen()).showCountdown(seconds);
            }
        }, map -> {
            if (getScreen() instanceof LobbyScreen) {
                ((LobbyScreen)getScreen()).startRace(map);
            }
        });
        multiplayerClient.connect(webSocketUrl);

        BackendClient backend = new BackendClient(backendUrl);   // debugging: logs whether the backend is reachable
        backend.checkBackend();

        setScreen(new MainMenuScreen(this));    // red car until the player picks another
    }

    @Override
    public void render() {
        audio.update(Gdx.graphics.getDeltaTime());   // music fades and retries on every screen
        super.render();                              // draws the current screen
    }

    @Override
    public void resize(int width, int height) {
        // A minimized desktop window reports 0 x 0; wait for a real size
        if(width <= 0 || height <= 0) return;

        // Forward the new dimensions so the active screen can update its own viewport.
        super.resize(width, height);
    }

    @Override
    public void pause() {
        super.pause();   // the screen stops its own sounds first (GameScreen stops the car loops)
        audio.pause();
    }

    @Override
    public void resume() {
        super.resume();
        audio.resume();
    }

    @Override
    public void dispose() {
        super.dispose();   // hides the current screen
        // Game doesn't dispose screens itself; menu and lobby dispose themselves when they switch
        if (getScreen() != null) {
            getScreen().dispose();
        }
        audio.dispose();
    }
}
