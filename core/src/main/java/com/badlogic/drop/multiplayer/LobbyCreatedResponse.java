package com.badlogic.drop.multiplayer;

import com.badlogic.gdx.utils.JsonValue;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The server's snapshot of the waiting room after a membership change. */
public class LobbyCreatedResponse {
    private final String type;
    private final String lobbyCode;
    private final int maxPlayers;
    private final int currentPlayerCount;
    private final List<Member> players = new ArrayList<>();

    public LobbyCreatedResponse(JsonValue message) {
        // Read the wire fields explicitly so the HTML client can construct this object without reflection.
        type = message.getString("type");
        lobbyCode = message.getString("lobbyCode");
        maxPlayers = message.getInt("maxPlayers");
        currentPlayerCount = message.getInt("currentPlayers");
        for (JsonValue player = message.require("players").child; player != null; player = player.next) {
            players.add(new Member(player.getString("name"), player.getBoolean("isYou"), player.getBoolean("partyLeader")));
        }
    }

    public static final class Member {
        public final String name;
        public final boolean isYou;
        public final boolean partyLeader;

        private Member(String name, boolean isYou, boolean partyLeader) {
            this.name = name;
            this.isYou = isYou;
            this.partyLeader = partyLeader;
        }
    }

    public List<Member> getPlayers() {
        return Collections.unmodifiableList(players);
    }

    public String getType(){
        return type;
    }

    public String getLobbyCode(){
        return lobbyCode;
    }

    public int getMaxPlayers(){
        return maxPlayers;
    }

    public int getCurrentPlayerCount(){
        return currentPlayerCount;
    }

}

