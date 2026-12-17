package com.mygame.backend.multiplayer;

import org.springframework.web.socket.WebSocketSession;

public class Player {

    private final String id;
    private final WebSocketSession session;
    // Membership changes and socket closure are serialized on this player.
    private Lobby lobby;
    private String username;
    private int playerIndex;

    public Player(WebSocketSession session) {
        this.session = session;
        this.id = session.getId();
        // this returns a unique identifier of a session
        // it just identifies the single connection not the player itself
    }

    public String getId() {
        return id;
    }

    public WebSocketSession getSession() {
        return session;
    }

    public Lobby getLobby() {
        return lobby;
    }

    public void setLobby(Lobby lobby) {
        this.lobby = lobby;
    }

    public int getPlayerIndex()
    {
        return playerIndex;
    }

    public void setPlayerIndex(int playerIndex)
    {
        this.playerIndex = playerIndex;
    }
}
