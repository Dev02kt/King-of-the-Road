package com.badlogic.drop.multiplayer;

import com.badlogic.gdx.Gdx;
import com.github.czyzby.websocket.WebSocket;
import com.github.czyzby.websocket.WebSocketAdapter;
import com.github.czyzby.websocket.WebSocketListener;
import com.github.czyzby.websocket.WebSockets;
import com.badlogic.gdx.utils.Json;

// HANDLES NETWORKING FROM PLAYER'S SIDE
// this class connects the browser to the server
// it sends and receives messages

public class MultiplayerClient {

    private WebSocket socket;

    public boolean requestCreateLobby() {
        if (socket == null || !socket.isOpen()) {
            Gdx.app.log("Multiplayer", "Create Lobby needs an open connection.");
            return false;
        }

        // Spring identifies the sender from the connection carrying this message.
        // Brainstorm a method to possibly send a JSON file through the socket.send()
        socket.send("CREATE_LOBBY");
        return true;
    }

    public void connect() {

        // creates a new websocket object
        socket = WebSockets.newSocket("ws://localhost:8081/KOTR");


        // a listener is notified of websocket events
        // I create an adapter class because with it I can override the callbacks
        // that I am interested in
        socket.addListener(new WebSocketAdapter() {

            // called when a connection is established
            @Override
            public boolean onOpen(WebSocket webSocket) {
                Gdx.app.log("Multiplayer: ", "Connected to server.");

               // socket.send("Test1");

                return false;
            }

            // called when a message comes from the server
            @Override
            public boolean onMessage(WebSocket webSocket, String packet) {
                Gdx.app.log("Multiplayer: ", "Received: " + packet);
                
                Json json = new Json();
                
                // deserialize the JSON string into a LobbyCreatedResponse object
                LobbyCreatedResponse response = json.fromJson(LobbyCreatedResponse.class, packet);

                Gdx.app.log("Multiplayer: ", "Lobby code: " + response.lobbyCode);
                

                return false;
            }

            // called when connection closes or ends
            @Override
            public boolean onClose(WebSocket webSocket, int code, String reason) {
                Gdx.app.log("Multiplayer: ", "Disconnected: " + reason);
                return false;
            }

            // called when an error happens
            @Override
            public boolean onError(WebSocket webSocket, Throwable error) {
                Gdx.app.error("Multiplayer: ", "WebSocket error", error);
                return false;
            }
        });

        socket.connect(); // starts the connection
    }

}
