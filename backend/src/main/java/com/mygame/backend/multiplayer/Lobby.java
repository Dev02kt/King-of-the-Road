package com.mygame.backend.multiplayer;

import java.util.ArrayList;
import java.util.Random;

public class Lobby {
    private final int lobbyCode;
    private int timer = 10;
    private ArrayList<Player> lobbyPlayers = new ArrayList<Player>();
    int currentPlayerCount = 0;
    boolean isActive = false;

    private int generateLobbyCode(){
        Random rand = new Random();
        return rand.nextInt(999999 - 100000) + 1;
    }

    private void startGame(){

    }

    public Lobby(Player partyLeader){
        lobbyCode = generateLobbyCode();
        isActive = true;
        lobbyPlayers.add(partyLeader);
        currentPlayerCount++;
    }

    public void playerJoin(Player newPlayer){
        if(lobbyPlayers.size() < 4){
            lobbyPlayers.add(newPlayer);
            currentPlayerCount++;
            return;
        }

        // Still determining this
    }

    public void playerLeave(){

    }

    public int getLobbyCode(){
        return lobbyCode;
    }

    public boolean getLobbyStatus(){
        return isActive;
    }

    public int getPlayerCount(){
        return currentPlayerCount;
    }

}
