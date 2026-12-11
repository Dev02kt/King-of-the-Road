    package com.mygame.backend.multiplayer;

import org.springframework.web.socket.WebSocketSession;

public class Player {

    private final String id;
    private final WebSocketSession session;
    private boolean partyLeader = false;
    //private final String playerName;           This is for when cognito happens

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

    public boolean isPartyLeader(){
        return partyLeader;
    }

    public void setLeaderStatus(boolean status){
        partyLeader = status;
    }

}
