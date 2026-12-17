package com.mygame.backend.multiplayer;

import java.util.ArrayList;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.List;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

public class Lobby {

    private final Map<String, Integer> finishedPlayers = new LinkedHashMap<>();
    private final Map<String, Integer> destroyedPlayers = new LinkedHashMap<>();

    private boolean resultsPublished = false;

    private static final int COUNTDOWN_SECONDS = 10;
    private Long theNanos;

    public static final int MAX_PLAYERS = 4;
    private final int lobbyCode;
    // Join order determines who inherits leadership when the first member leaves.
    private final List<Player> lobbyPlayers = new ArrayList<>();

    public Lobby(Player partyLeader) {
        lobbyCode = ThreadLocalRandom.current().nextInt(100000, 1000000);
        partyLeader.setPlayerIndex(1); // host will always be 1
        lobbyPlayers.add(partyLeader);
    }

    public synchronized boolean playerJoin(Player player) {
        // Capacity and insertion must be checked together when two sessions request the last slot.

        if (lobbyPlayers.isEmpty() ||
            lobbyPlayers.size() >= MAX_PLAYERS ||
            lobbyPlayers.contains(player)) {
            return false;
        }

        for (int i = 1; i <= MAX_PLAYERS; i++) {
            boolean occupied = false;

            for (Player member : lobbyPlayers) {
                if (member.getPlayerIndex() == i) {
                    occupied = true;
                    break;
                }
            }

            if (!occupied) {
                player.setPlayerIndex(i);
                return lobbyPlayers.add(player);
            }
        }

        return false;
    }

    /*
        The synchronized method modifier is important for our multiplayer backend architecture because it helps to
        assert mutual exclusion, providing a visibiulity guarantee so that way threads never run into stale data and
        allows for reetrancy
     */

    public synchronized void playerLeave(Player player) {
        lobbyPlayers.remove(player);
    }

    public synchronized boolean tryStartCountdown(Player player){
        // Make sure at least 2 players are in the lobby
        if(lobbyPlayers.size() < 2 || theNanos != null){
            return false;
        }

        // Makes sure the player initiating it is the party leader
        if(lobbyPlayers.get(0) != player){
            return false;
        }

        theNanos = System.nanoTime() + TimeUnit.SECONDS.toNanos(COUNTDOWN_SECONDS);
        return true;
    }

    // Checks to see if the countdown has started
    public synchronized boolean hasStartedCountdown(){
        return theNanos != null;
    }

    public synchronized int getCountdownSecondsRemaining(){
        long remainingNanos = Math.max(0L, theNanos - System.nanoTime());
        // Round up so the first second of the countdown shows 10.
        return (int) Math.ceilDiv(remainingNanos, TimeUnit.SECONDS.toNanos(1));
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

    public synchronized void finishPlayer(Player player) {
        if (!lobbyPlayers.contains(player)) return;
        if (destroyedPlayers.containsKey(player.getId())) return;

        finishedPlayers.putIfAbsent(
            player.getId(),
            player.getPlayerIndex()
        );
    }

    public synchronized void destroyPlayer(Player player) {
        if (!lobbyPlayers.contains(player)) return;
        if (finishedPlayers.containsKey(player.getId())) return;

        destroyedPlayers.putIfAbsent(
            player.getId(),
            player.getPlayerIndex()
        );
    }

    public synchronized boolean isRaceOver() {
        for (Player player : lobbyPlayers) {
            String id = player.getId();

            if (!finishedPlayers.containsKey(id) &&
                !destroyedPlayers.containsKey(id)) {
                return false;
            }
        }

        return true;
    }

    public synchronized boolean hasPublishedResults() {
        return resultsPublished;
    }

    public synchronized void setResultsPublished() {
        resultsPublished = true;
    }

    public synchronized List<String> getRaceResults() {
        List<String> results = new ArrayList<>();

        int position = 1;

        for (int index : finishedPlayers.values()) {
            results.add(position + ". Player " + index);
            position++;
        }

        for (int index : destroyedPlayers.values()) {
            results.add("DNF - Player " + index);
        }

        return results;
    }

}
