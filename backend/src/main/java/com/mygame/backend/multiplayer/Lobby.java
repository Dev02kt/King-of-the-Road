package com.mygame.backend.multiplayer;

import java.util.ArrayList;
import java.util.Random;

public class Lobby {
    private final int lobbyCode;
    private int timer = 10;
    private ArrayList<Player> lobbyPlayers = new ArrayList<Player>();

    private int generateLobbyCode(){
        Random rand = new Random();
        return rand.nextInt(999999 - 100000) + 1;
    }

    private void startGame(){
        
    }

    public Lobby(){
        lobbyCode = generateLobbyCode();
    }

    public void playerJoin(Player newPlayer){
        if(lobbyPlayers.size() < 4){
            lobbyPlayers.add(newPlayer);
            return;
        }



    } 

}
