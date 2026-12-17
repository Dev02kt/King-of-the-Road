package com.mygame.backend.multiplayer;

import com.mygame.backend.generation.GameMapGenerator;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.socket.WebSocketSession;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

// HANDLES NETWORKING FROM SERVER'S SIDE (HANDLES MULTIPLAYER LOGIC)
// this class handles multiplayer connections and messages on the server

public class GameWebSocketHandler extends TextWebSocketHandler implements DisposableBean {

    private final Map<String, Player> players = new ConcurrentHashMap<>();
    private final LobbyManager lobbyManager = new LobbyManager();
    private final ScheduledExecutorService countdownScheduler = Executors.newSingleThreadScheduledExecutor();
    private final JsonMapper mapper = JsonMapper.builder().build();
    private final GameMapGenerator mapGenerator = new GameMapGenerator();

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
                        if (lobby.hasStartedCountdown() && lobby.getPlayerCount() > 0) {
                            publishRaceResults(lobby);
                        }
                        player.setLobby(null);
                        if (lobby.getPlayerCount() == 0) {
                            lobbyManager.removeLobby(lobby);
                        } else {
                            publishRoster(lobby, null, "LOBBY_UPDATED");
                            // Racers remove this player's car from their screens
                            for (Player member : lobby.getPlayers()) {
                                send(member, Map.of("type", "PLAYER_LEFT", "id", player.getId()));
                            }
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

        // A racer's position, about 20 times a second: "STATE x y heading"
        if (request.startsWith("STATE ")) {
            relayCarState(session, request);
            return;
        }

        // A racer smashed obstacle number n (same list order for everyone): "HIT n"
        if (request.startsWith("HIT ")) {
            relayObstacleHit(session, request);
            return;
        }

        // A racer ran out of gas tanks and exploded
        if ("DESTROYED".equals(request)) {
            Player player = players.get(session.getId());

            if (player != null) {
                relayToLobby(player, Map.of(
                    "type", "PLAYER_DESTROYED",
                    "id", player.getId()
                ));

                Lobby lobby = player.getLobby();

                if (lobby != null && lobby.hasStartedCountdown()) {
                    synchronized (lobby) {
                        lobby.destroyPlayer(player);
                        publishRaceResults(lobby);
                    }
                }
            }

            return;
        }

        boolean create = "CREATE_LOBBY".equals(request);
        boolean join = "JOIN_LOBBY".equals(request) || request.startsWith("JOIN_LOBBY ");
        boolean start = "START_RACE".equals(request);

        if(!create && !join && !start){
            return;
        }

        Player player = players.get(session.getId());
        if (player == null) return;
        synchronized (player) {
            if (!session.isOpen() || players.get(player.getId()) != player) return;
            if(start){
                Lobby lobby = player.getLobby();

                if (lobby != null) {
                    synchronized (lobby) {
                        if (lobby.tryStartCountdown(player)) {
                            publishCountdown(lobby);
                        }
                    }
                }
                return;
            }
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
                    if (lobby.hasStartedCountdown()) {
                        send(player, Map.of("type", failureType, "reason", "This lobby has already started its countdown."));
                        return;
                    }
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

    // Passes one player's car position on to everyone else in their lobby
    private void relayCarState(WebSocketSession session, String request) {
        Player player = players.get(session.getId());
        if (player == null) return;

        String[] parts = request.split(" ");
        if (parts.length != 6) return;

        float x, y, heading, progress;
        int car;

        try {
            x = Float.parseFloat(parts[1]);
            y = Float.parseFloat(parts[2]);
            heading = Float.parseFloat(parts[3]);
            car = Integer.parseInt(parts[4]);
            progress = Float.parseFloat(parts[5]);
        } catch (NumberFormatException e) {
            return;
        }

        if (!Float.isFinite(x) ||
            !Float.isFinite(y) ||
            !Float.isFinite(heading) ||
            !Float.isFinite(progress)) return;

        if (car < 0 || car > 15) return;

        progress = Math.max(0f, Math.min(100f, progress));

        if (progress >= 100f) {
            Lobby lobby = player.getLobby();

            if (lobby != null && lobby.hasStartedCountdown()) {
                synchronized (lobby) {
                    lobby.finishPlayer(player);
                    publishRaceResults(lobby);
                }
            }
        }

        relayToLobby(player, Map.of(
            "type", "PLAYER_STATE",
            "id", player.getId(),
            "x", x,
            "y", y,
            "heading", heading,
            "car", car,
            "playerIndex", player.getPlayerIndex(),
            "progress", progress
        ));
    }

    // Passes "obstacle n was smashed" on to everyone else in the lobby
    private void relayObstacleHit(WebSocketSession session, String request) {
        Player player = players.get(session.getId());
        if (player == null) return;

        int index;
        try {
            index = Integer.parseInt(request.substring("HIT ".length()).trim());
        } catch (NumberFormatException e) {
            return;
        }
        if (index < 0 || index > 100000) return;

        relayToLobby(player, Map.of("type", "OBSTACLE_HIT", "index", index));
    }

    // Sends a race message to every other player in the sender's lobby, once the race has started
    private void relayToLobby(Player sender, Map<String, ?> message) {
        Lobby lobby;
        synchronized (sender) {
            lobby = sender.getLobby();
        }
        if (lobby == null || !lobby.hasStartedCountdown()) return;

        for (Player member : lobby.getPlayers()) {
            if (member != sender) {
                send(member, message);
            }
        }
    }

    private void publishCountdown(Lobby lobby) {
        synchronized (lobby) {
            List<Player> members = lobby.getPlayers();
            if (members.isEmpty()) return;

            // Read the clock once so every player in this lobby gets the same number.
            int seconds = lobby.getCountdownSecondsRemaining();
            Map<String, ?> message = seconds == 0
                // One track for the whole lobby, so every player races the same map
                ? Map.of("type", "RACE_STARTED", "map", mapGenerator.generateMap())
                : Map.of("type", "COUNTDOWN_TICK", "secondsRemaining", seconds);
            for (Player member : members) {
                send(member, message);
            }

            // At zero everyone has received the start message and this timer is finished.
            if (seconds > 0) {
                countdownScheduler.schedule(() -> publishCountdown(lobby), 1, TimeUnit.SECONDS);
            }
        }
    }

    @Override
    public void destroy() {
        countdownScheduler.shutdownNow();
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

    private void publishRaceResults(Lobby lobby) {
        synchronized (lobby) {
            if (lobby.hasPublishedResults()) return;
            if (!lobby.isRaceOver()) return;

            lobby.setResultsPublished();

            Map<String, ?> message = Map.of(
                "type", "RACE_FINISHED",
                "results", lobby.getRaceResults()
            );

            for (Player member : lobby.getPlayers()) {
                send(member, message);
            }
        }
    }

}


