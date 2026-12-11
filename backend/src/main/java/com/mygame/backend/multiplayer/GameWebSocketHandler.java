package com.mygame.backend.multiplayer;

import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.socket.WebSocketSession;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// HANDLES NETWORKING FROM SERVER'S SIDE (HANDLES MULTIPLAYER LOGIC)
// this class handles multiplayer connections and messages on the server

public class GameWebSocketHandler extends TextWebSocketHandler {

    private final Map<String, Player> players = new ConcurrentHashMap<>();
    private LobbyManager lobbyManager = new LobbyManager();
    private final JsonMapper mapper = JsonMapper.builder().build();

    // a websocket session represents an established connection
    // (if someone opens two tabs, that's two sessions, so two players here is two sessions)

    // afterconnectionEstablished() is a callback method
    // it gets called when a connection is established
    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        Player player = new Player(session);

        players.put(player.getId(), player);
        broadcastPlayerCount();

        System.out.println("Player joined: " + player.getId());
        System.out.println("Players online: " + players.size());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {

        players.remove(session.getId());
        broadcastPlayerCount();

        System.out.println("Player disconnected: " + session.getId());
        System.out.println("Players online: " + players.size());
    }


    // This is the big boy method. This takes care of most things once the button event has been clicked
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        if ("CREATE_LOBBY".equals(message.getPayload())) {
            // Players are registered by this same session ID when they connect.
            Player player = players.get(session.getId());
            if (player != null) {
                System.out.println("Create Lobby requested by player " + player.getId());
                player.setPartyStatus(true);
                Lobby lobby = new Lobby(player);
                if(lobbyManager.addLobby(lobby)){
                    Map<String, Object> response = new HashMap<>();

                    response.put("type", "LOBBY_CREATED");
                    response.put("lobbyCode", lobby.getLobbyCode());
                    response.put("maxPlayers", 4);
                    response.put("currentPlayers", lobby.getPlayerCount());

                    // Convert the response map to a JSON string
                    String json = mapper.writeValueAsString(response);

                    // Send the JSON response back to the client
                    session.sendMessage(new TextMessage(json));

                }

            }
            return;
        }

    }


    private void broadcastPlayerCount() {

        String json = "{\"type\":\"PLAYER_COUNT\",\"count\":" + players.size() + "}";

        TextMessage message = new TextMessage(json);

        for (Player player : players.values()) {

            WebSocketSession session = player.getSession();

            if (session.isOpen()) {
                try {
                    synchronized (session) {
                        // sends websocket message to every connected client
                        // client recieves through onMessage()
                        session.sendMessage(message);
                    }
                } catch (IOException e) {
                    System.err.println("Failed to notify player: " + player.getId());
                }
            }
        }
    }

}


