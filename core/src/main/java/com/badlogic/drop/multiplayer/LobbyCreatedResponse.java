package com.badlogic.drop.multiplayer;

// this class is a Data Transfer Object
// it holds the data from the server that is sent to the client

public class LobbyCreatedResponse {
    public String type;            // the type of message received
    public String lobbyCode;      
    public int maxPlayers;
    public int currentPlayerCount;

    
  // constructor is empty because libGDX populates the fields
  // automatically when the JSON is deserialized into this object
    public LobbyCreatedResponse() {

    }

}

