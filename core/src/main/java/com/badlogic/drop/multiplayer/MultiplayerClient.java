package com.badlogic.drop.multiplayer;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.github.czyzby.websocket.WebSocket;
import com.github.czyzby.websocket.WebSocketAdapter;
import com.github.czyzby.websocket.WebSockets;
import java.util.function.Consumer;

public class MultiplayerClient {
    private WebSocket socket;
    private final Consumer<LobbyCreatedResponse> rosterChanged;
    private final Consumer<Integer> countdownTick;
    private final Runnable raceStarted;
    private LobbyListener pending;

    public interface LobbyListener {
        void entered(LobbyCreatedResponse response);
        void failed(String reason);
    }

    public MultiplayerClient(Consumer<LobbyCreatedResponse> rosterChanged, Consumer<Integer> countdownTick, Runnable raceStarted) {
        this.rosterChanged = rosterChanged;
        this.countdownTick = countdownTick;
        this.raceStarted = raceStarted;
    }

    public void requestCreateLobby(LobbyListener listener) {
        request("CREATE_LOBBY", listener);
    }

    public void requestJoinLobby(String code, LobbyListener listener) {
        request("JOIN_LOBBY " + code, listener);
    }

    public boolean requestStartGame(){
        if(socket == null || !socket.isOpen()){
            return false;
        }

        try{
            socket.send("START_RACE");
            return true;
        } catch(RuntimeException e){
            Gdx.app.error("Multiplayer", "Could not send the start request.", e);
            return false;
        }
    }

    private void request(String command, LobbyListener listener) {
        if (pending != null) {
            listener.failed("A lobby request is already pending.");
            return;
        }
        if (socket == null || !socket.isOpen()) {
            listener.failed("Connect to the server and try again.");
            return;
        }
        pending = listener;
        try {
            socket.send(command);
        } catch (RuntimeException e) {
            failPending("Could not send the lobby request.");
        }
    }

    public void connect() {
        socket = WebSockets.newSocket("ws://localhost:8081/KOTR");
        socket.addListener(new WebSocketAdapter() {
            @Override
            public boolean onMessage(WebSocket webSocket, String packet) {
                // Dispatch in delivery order on the game thread, where Scene2D can safely change screens.
                Gdx.app.postRunnable(() -> receive(packet));
                return false;
            }

            @Override
            public boolean onClose(WebSocket webSocket, int code, String reason) {
                Gdx.app.postRunnable(() -> failPending("Disconnected from the server."));
                return false;
            }

            @Override
            public boolean onError(WebSocket webSocket, Throwable error) {
                Gdx.app.error("Multiplayer", "WebSocket error", error);
                Gdx.app.postRunnable(() -> failPending("Could not reach the server."));
                return false;
            }
        });
        socket.connect();
    }

    private void receive(String packet) {
        JsonValue message = new JsonReader().parse(packet);
        switch (message.getString("type", "")) {
            case "LOBBY_CREATED":
            case "LOBBY_JOINED":
                if (pending != null) {
                    LobbyCreatedResponse room;
                    try {
                        room = new LobbyCreatedResponse(message);
                    } catch (RuntimeException e) {
                        failPending("Could not read the lobby response.");
                        return;
                    }
                    LobbyListener listener = pending;
                    pending = null;
                    listener.entered(room);
                }
                break;
            case "LOBBY_UPDATED":
                rosterChanged.accept(new LobbyCreatedResponse(message));
                break;
            case "LOBBY_CREATE_FAILED":
            case "LOBBY_JOIN_FAILED":
                failPending(message.getString("reason"));
                break;
            // Every player gets these messages, including the player who clicked Start race.
            case "COUNTDOWN_TICK":
                countdownTick.accept(message.getInt("secondsRemaining"));
                break;
            case "RACE_STARTED":
                raceStarted.run();
                break;
            case "PLAYER_COUNT":
                Gdx.app.log("Multiplayer", "Players online: " + message.getInt("count"));
                break;
        }
    }

    private void failPending(String reason) {
        LobbyListener listener = pending;
        pending = null;
        if (listener != null) listener.failed(reason);
    }
}
