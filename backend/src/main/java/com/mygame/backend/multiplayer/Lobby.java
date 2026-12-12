package com.mygame.backend.multiplayer;

import java.util.ArrayList;
import java.util.concurrent.ThreadLocalRandom;
import java.util.List;

public class Lobby {
    public static final int MAX_PLAYERS = 4;
    private final int lobbyCode;
    private int timer = 10;
    // Join order determines who inherits leadership when the first member leaves.
    private final List<Player> lobbyPlayers = new ArrayList<>();

    public Lobby(Player partyLeader) {
        lobbyCode = ThreadLocalRandom.current().nextInt(100_000, 1_000_000);
        lobbyPlayers.add(partyLeader);
    }

    public synchronized boolean playerJoin(Player player) {
        // Capacity and insertion must be checked together when two sessions request the last slot.
        if (lobbyPlayers.isEmpty() || lobbyPlayers.size() >= MAX_PLAYERS || lobbyPlayers.contains(player)) {
            return false;
        }
        return lobbyPlayers.add(player);
    }

    public synchronized void playerLeave(Player player) {
        lobbyPlayers.remove(player);
    }

    public synchronized List<Player> getPlayers() {
        return List.copyOf(lobbyPlayers);
    }

    public int getLobbyCode(){
        return lobbyCode;
    }

    public synchronized boolean getLobbyStatus(){
        return !lobbyPlayers.isEmpty();
    }

    public synchronized int getPlayerCount(){
        return lobbyPlayers.size();
    }

}
