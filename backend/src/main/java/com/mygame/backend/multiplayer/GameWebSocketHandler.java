package com.mygame.backend.multiplayer;

import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.socket.WebSocketSession;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// HANDLES NETWORKING FROM SERVER'S SIDE (HANDLES MULTIPLAYER LOGIC)
// this class handles multiplayer connections and messages on the server

public class GameWebSocketHandler extends TextWebSocketHandler {

    private final Map<String, Player> players = new ConcurrentHashMap<>();
    private final LobbyManager lobbyManager = new LobbyManager();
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

        Player player = players.remove(session.getId());
        if (player != null) {
            synchronized (player) {
                Lobby lobby = player.getLobby();
                if (lobby != null) {
                    synchronized (lobby) {
                        lobby.playerLeave(player);
                        player.setLobby(null);
                        if (lobby.getPlayerCount() == 0) {
                            lobbyManager.removeLobby(lobby);
                        } else {
                            publishRoster(lobby, null, "LOBBY_UPDATED");
                        }
                    }
                }
            }
        }
        broadcastPlayerCount();

        System.out.println("Player disconnected: " + session.getId());
        System.out.println("Players online: " + players.size());
    }


    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        String request = message.getPayload();
        boolean create = "CREATE_LOBBY".equals(request);
        if (!create && !request.equals("JOIN_LOBBY") && !request.startsWith("JOIN_LOBBY ")) return;

        Player player = players.get(session.getId());
        if (player == null) return;
        synchronized (player) {
            if (!session.isOpen() || players.get(player.getId()) != player) return;
            String failureType = create ? "LOBBY_CREATE_FAILED" : "LOBBY_JOIN_FAILED";
            if (player.getLobby() != null) {
                send(player, Map.of("type", failureType, "reason", "You are already in a lobby."));
                return;
            }
            if (create) {
                Lobby lobby = new Lobby(player);
                synchronized (lobby) {
                    if (!lobbyManager.addLobby(lobby)) {
                        send(player, Map.of("type", failureType, "reason", "Please try creating the lobby again."));
                        return;
                    }
                    player.setLobby(lobby);
                    publishRoster(lobby, player, "LOBBY_CREATED");
                }
                return;
            }
            String code = request.substring("JOIN_LOBBY".length()).trim();
            if (!code.matches("[1-9][0-9]{5}")) {
                send(player, Map.of("type", failureType, "reason", "Enter a six-digit lobby code."));
                return;
            }
            Lobby lobby = lobbyManager.findLobby(Integer.parseInt(code));
            if (lobby != null) {
                // Publish under the same room lock so all members see joins and departures in order.
                synchronized (lobby) {
                    if (lobby.playerJoin(player)) {
                        player.setLobby(lobby);
                        publishRoster(lobby, player, "LOBBY_JOINED");
                        return;
                    }
                    if (lobby.getLobbyStatus()) {
                        send(player, Map.of("type", failureType, "reason", "This lobby is full."));
                        return;
                    }
                }
            }
            send(player, Map.of("type", failureType, "reason", "Lobby not found."));
        }
    }

    private void publishRoster(Lobby lobby, Player entering, String confirmation) {
        List<Player> members = lobby.getPlayers();
        for (Player recipient : members) {
            // Session IDs serve as display names until Cognito. Each recipient has their own "You" row.
            var roster = members.stream().map(member -> Map.of(
                "name", member.getId(), "isYou", member == recipient, "partyLeader", member == members.get(0)
            )).toList();
            send(recipient, Map.of("type", recipient == entering ? confirmation : "LOBBY_UPDATED",
                "lobbyCode", lobby.getLobbyCode(), "maxPlayers", Lobby.MAX_PLAYERS,
                "players", roster, "currentPlayers", members.size()));
        }
    }

    private void send(Player player, Map<String, ?> payload) {
        WebSocketSession session = player.getSession();
        synchronized (session) {
            if (!session.isOpen()) return;
            try {
                session.sendMessage(new TextMessage(mapper.writeValueAsString(payload)));
            } catch (IOException | IllegalStateException e) {
                // A disconnect during delivery must not prevent the remaining members from receiving their roster.
                System.err.println("Could not notify player " + player.getId() + ": " + e.getMessage());
            }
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


