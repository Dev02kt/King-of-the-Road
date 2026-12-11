package com.mygame.backend.multiplayer;

import java.util.concurrent.ConcurrentHashMap;

public class LobbyManager {

    // ConcurrentHashMap > HashMap as it is thread safe
    ConcurrentHashMap<Integer, Lobby> lobbies = new ConcurrentHashMap<Integer, Lobby>();

    public LobbyManager(){

    }

    // Method that adds a lobby to the concurrent hashmap,
    // additionally checks if the lobby code already exists
    public boolean addLobby(Lobby lobby){
        if(lobby.getLobbyStatus()){
            return lobbies.putIfAbsent(lobby.getLobbyCode(), lobby) == null;
        }

        return false;
    }

    // Method that removed a lobby
    public boolean removeLobby(Lobby lobby){
        return lobbies.remove(lobby.getLobbyCode(), lobby);
    }

}
